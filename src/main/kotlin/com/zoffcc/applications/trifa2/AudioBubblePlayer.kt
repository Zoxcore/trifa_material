@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection", "PackageDirectoryMismatch")

import com.zoffcc.applications.trifa.IgnoredErrors
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.util.concurrent.atomic.AtomicLong
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import javax.sound.sampled.DataLine
import javax.sound.sampled.SourceDataLine

// HINT: the player thread waits this long before it tries again after an error
private const val WORKER_RETRY_SLEEP_MS = 20L

// ---------------------------------------------------------------------------
// Plays the audio file shown in an audio bubble.
//
// Only one clip plays at a time. Starting another one stops the first, which
// is what a chat player is expected to do.
//
// The file is STREAMED: one small chunk is decoded, handed to the sound line,
// and then the next chunk is read. The sound line blocks once its own buffer
// is full, so the pacing happens for free and nothing reads ahead. Memory
// therefore does not depend on the length of the clip, and a long recording
// plays just as well as a short one.
//
// The price is that seeking cannot jump directly: compressed audio has to be
// decoded from the start, so a seek reopens the file and decodes forward to
// the requested place, discarding the samples. The bubble shows its loading
// state while that runs.
//
// Each start gets its OWN PlaybackWorker. A worker owns its cancel flag, its
// sound line, its pause state and its seek request. Only the worker that is
// still the current one may update the UI. This matters because a sound-line
// write can survive an interrupt: if an old worker shared one global "keep
// running" flag, the next start could set that flag back to true and the old
// worker would resume beside the new one. That produced two copies of the
// same audio and a play time that flickered between two values.
//
// The app already uses javax.sound.sampled for calls, so this needs no new
// audio backend and no new dependency.
// ---------------------------------------------------------------------------

object AudioBubblePlayer
{
    // Playback speeds offered by the chip in the bubble.
    val SPEEDS = floatArrayOf(1.0f, 1.5f, 2.0f)

    // How much data we hand to the sound line in one go.
    private const val WRITE_CHUNK_BYTES = 8192

    // The sound line's own buffer. This is the only sizeable allocation the
    // player makes, and it is fixed, so a three hour file uses the same
    // memory as a three second one.
    private const val LINE_BUFFER_BYTES = 32 * 1024

    // Scratch buffer used while decoding forward to a seek position.
    private const val SKIP_CHUNK_BYTES = 16 * 1024

    // Only push a new position to the UI this often, so a playing clip does
    // not recompose the whole message list on every write.
    private const val POSITION_UPDATE_MS = 100L

    // ---- state the bubble reads. Compose recomposes when these change. ----

    var active_path by mutableStateOf<String?>(null)
        private set

    var is_playing by mutableStateOf(false)
        private set

    var is_loading by mutableStateOf(false)
        private set

    var position_ms by mutableStateOf(0L)
        private set

    var duration_ms by mutableStateOf(0L)
        private set

    var speed_index by mutableStateOf(0)
        private set

    // Set when the clip could not be played, so the bubble can say so.
    var has_error by mutableStateOf(false)
        private set

    // ---- internal playback state ----

    // Guards which worker is current and all UI state changes. A worker may
    // only publish state while it holds this lock and is still current.
    private val state_lock = Any()

    private var worker: PlaybackWorker? = null

    /**
     * One playback attempt. Everything that belongs to a single start lives
     * here, not in the shared player object, so an old attempt cannot steer
     * a new one.
     */
    private class PlaybackWorker(val fullpath: String,
                                 val clip_duration_ms: Long,
                                 initial_seek_ms: Long)
    {
        val seek_request_ms = AtomicLong(initial_seek_ms)

        @Volatile
        var keep_running = true

        @Volatile
        var paused = false

        @Volatile
        var loading = true

        @Volatile
        var finished = false

        @Volatile
        var line: SourceDataLine? = null

        lateinit var thread: Thread

        var sample_rate = 44100f
        var channels = 2
        var frame_size = 4
        var line_speed_index = 0

        /**
         * Silences this attempt for good. Called with state_lock held when
         * the player detaches this worker, so no later UI update can come
         * from it. The line is stopped, flushed and closed because a blocked
         * write does not always react to Thread.interrupt().
         */
        fun cancel()
        {
            synchronized(this) {
                keep_running = false
                val old_line = line
                line = null
                try
                {
                    old_line?.stop()
                }
                catch(e: Exception)
                {
                    IgnoredErrors.log("AudioBubblePlayer.kt:cancel", e)
                }
                try
                {
                    // Discard queued audio as well, otherwise a stopped line
                    // can still hold a fraction of a second of sound.
                    old_line?.flush()
                }
                catch(e: Exception)
                {
                    IgnoredErrors.log("AudioBubblePlayer.kt:cancel#2", e)
                }
                try
                {
                    old_line?.close()
                }
                catch(e: Exception)
                {
                    IgnoredErrors.log("AudioBubblePlayer.kt:cancel#3", e)
                }
            }

            if (Thread.currentThread() !== thread)
            {
                try
                {
                    thread.interrupt()
                }
                catch(e: Exception)
                {
                    IgnoredErrors.log("AudioBubblePlayer.kt:cancel#4", e)
                }
            }
        }
    }

    /**
     * True when [fullpath] is the clip this player currently holds.
     */
    fun is_active(fullpath: String): Boolean
    {
        return active_path == fullpath
    }

    /**
     * The label for the speed chip, for example "1.5x".
     */
    fun speed_label(): String
    {
        val speed = SPEEDS[speed_index]
        if (speed == 1.0f)
        {
            return "1x"
        }
        if (speed == 1.5f)
        {
            return "1.5x"
        }
        return "2x"
    }

    /**
     * Play, pause or resume the given file, without a known length.
     */
    fun toggle(fullpath: String)
    {
        toggle(fullpath, 0L)
    }

    /**
     * Play, pause or resume the given file.
     *
     * Pressing the button on the clip that is already playing pauses it.
     * Pressing it on a different clip stops the old one and starts the new.
     *
     * [clip_duration_ms] is the length the bubble already displays. Pass 0
     * when it is not known; the player then tries to work it out itself.
     */
    fun toggle(fullpath: String, clip_duration_ms: Long)
    {
        try
        {
            synchronized(state_lock) {
                val current = worker
                if ((current != null) &&
                    (current.fullpath == fullpath) &&
                    current.keep_running &&
                    !current.finished &&
                    current.thread.isAlive)
                {
                    if (current.loading)
                    {
                        return
                    }

                    if (is_playing)
                    {
                        current.paused = true
                        is_playing = false
                    }
                    else
                    {
                        current.paused = false
                        is_playing = true
                    }
                    return
                }

                stop_locked()
                active_path = fullpath
                has_error = false
                position_ms = 0L
                duration_ms = 0L
                is_loading = true
                start_worker(fullpath, clip_duration_ms, -1L)
            }
        }
        catch(_: Exception)
        {
            synchronized(state_lock) {
                stop_locked()
                active_path = fullpath
                has_error = true
            }
        }
    }

    /**
     * Steps to the next playback speed. The sound line is reopened by the
     * playback loop, so this is safe to call while playing.
     */
    fun cycle_speed()
    {
        speed_index = (speed_index + 1) % SPEEDS.size
    }

    /**
     * Jumps to a position given as a fraction of the whole clip, 0..1.
     *
     * Needs a known length. Without one there is nothing to take a fraction
     * of, so the request is ignored rather than guessed at.
     */
    fun seek(fraction: Float)
    {
        try
        {
            synchronized(state_lock) {
                val current = worker
                if (current == null)
                {
                    return
                }
                val total_ms = duration_ms
                if (total_ms <= 0L)
                {
                    return
                }
                var value = fraction
                if (value < 0f)
                {
                    value = 0f
                }
                if (value > 1f)
                {
                    value = 1f
                }
                val target_ms = (total_ms.toDouble() * value.toDouble()).toLong()

                if (current.keep_running && !current.finished && current.thread.isAlive)
                {
                    current.seek_request_ms.set(target_ms)
                    return
                }

                // The clip had finished, so its thread is gone or going.
                // Start a fresh attempt at the requested place instead of
                // leaving a seek request nobody will ever read.
                val path = current.fullpath
                val known_ms = current.clip_duration_ms
                stop_locked()
                active_path = path
                has_error = false
                position_ms = target_ms
                duration_ms = 0L
                is_loading = true
                start_worker(path, known_ms, target_ms)
            }
        }
        catch(e: Exception)
        {
            IgnoredErrors.log("AudioBubblePlayer.kt:seek", e)
        }
    }

    /**
     * Stops playback and releases the sound line.
     */
    fun stop()
    {
        synchronized(state_lock) {
            stop_locked()
        }
    }

    /**
     * Detaches and cancels the current worker and clears the shared UI state.
     * Must be called with state_lock held.
     */
    private fun stop_locked()
    {
        val old_worker = worker
        worker = null
        if (old_worker != null)
        {
            old_worker.keep_running = false
        }
        is_playing = false
        is_loading = false
        position_ms = 0L
        duration_ms = 0L
        active_path = null
        if (old_worker != null)
        {
            old_worker.cancel()
        }
    }

    /**
     * Reports a failure, but only if this worker is still the current one.
     * A late failure from an already replaced attempt must not erase the
     * state of the clip that is playing now.
     */
    private fun fail(playback: PlaybackWorker)
    {
        synchronized(state_lock) {
            if ((worker !== playback) || !playback.keep_running)
            {
                return
            }
            val failed_path = playback.fullpath
            worker = null
            playback.keep_running = false
            is_playing = false
            is_loading = false
            position_ms = 0L
            duration_ms = 0L
            active_path = failed_path
            has_error = true
            playback.cancel()
        }
    }

    /**
     * Runs [action] only when [playback] is still the current attempt. This
     * is the single gate for worker-to-UI updates, so an old worker cannot
     * make the position flicker between its value and the new worker's.
     */
    private fun if_current(playback: PlaybackWorker, action: () -> Unit)
    {
        synchronized(state_lock) {
            if ((worker === playback) && playback.keep_running)
            {
                action()
            }
        }
    }

    /**
     * Starts the background thread that opens the file and plays it.
     * Must be called with state_lock held.
     */
    private fun start_worker(fullpath: String, clip_duration_ms: Long, initial_seek_ms: Long)
    {
        val playback = PlaybackWorker(fullpath, clip_duration_ms, initial_seek_ms)
        playback.line_speed_index = speed_index
        val thread = Thread {
            run_worker(playback)
        }
        thread.name = "AudioBubblePlayer"
        // A daemon thread never keeps the application alive on exit.
        thread.isDaemon = true
        playback.thread = thread
        worker = playback
        thread.start()
    }

    private fun run_worker(playback: PlaybackWorker)
    {
        // Held only so the finally block can always close things, even after
        // the line was reopened for a speed change or the file for a seek.
        var line_for_cleanup: SourceDataLine? = null
        var source_for_cleanup: PcmSource? = null
        try
        {
            if (!playback.keep_running)
            {
                return
            }

            // Only play what we can really decode. The bubble already greys
            // out the button for other formats, but the MP3 reader will
            // happily claim an M4A file and then hand back nothing, which
            // would look like a clip that plays but makes no sound.
            if (!AudioWaveformExtractor.is_supported(playback.fullpath))
            {
                fail(playback)
                return
            }

            if (!audio_file_size_is_ok(playback.fullpath))
            {
                fail(playback)
                return
            }

            val first_source = open_pcm(playback.fullpath)
            if (first_source == null)
            {
                fail(playback)
                return
            }
            if (!playback.keep_running)
            {
                close_pcm(first_source)
                return
            }
            // Non-null local, so the loop below needs no !! or ?. everywhere.
            // The nullable copy above is only for the finally block.
            var source: PcmSource = first_source
            source_for_cleanup = source

            playback.sample_rate = source.sample_rate
            playback.channels = source.channels
            playback.frame_size = source.frame_size

            val found_duration_ms = find_duration_ms(playback, source)
            if (!playback.keep_running)
            {
                return
            }
            if_current(playback) {
                duration_ms = found_duration_ms
                is_loading = false
                playback.loading = false
                is_playing = true
                playback.paused = false
            }

            val opened = open_line(playback, SPEEDS[playback.line_speed_index])
            if (opened == null)
            {
                fail(playback)
                return
            }
            // From here on the line is never null, which keeps the loop
            // below simple to read.
            var line: SourceDataLine = opened
            line_for_cleanup = line
            playback.line = line
            if (!start_line_if_running(playback, line))
            {
                return
            }

            var frames_played = 0L
            var wrote_anything = false
            var last_reported_ms = -1L
            val buffer = ByteArray(WRITE_CHUNK_BYTES)

            while (playback.keep_running)
            {
                // ---- a new speed means reopening the line ----
                if (playback.line_speed_index != speed_index)
                {
                    playback.line_speed_index = speed_index
                    close_line(line)
                    playback.line = null
                    val reopened = open_line(playback, SPEEDS[playback.line_speed_index])
                    if (reopened == null)
                    {
                        fail(playback)
                        return
                    }
                    line = reopened
                    line_for_cleanup = line
                    playback.line = line
                    if (!start_line_if_running(playback, line))
                    {
                        return
                    }
                }

                // ---- a seek request from the UI ----
                val requested_ms = playback.seek_request_ms.getAndSet(-1L)
                if (requested_ms >= 0L)
                {
                    try
                    {
                        line.flush()
                    }
                    catch(e: Exception)
                    {
                        IgnoredErrors.log("AudioBubblePlayer.kt:run_worker", e)
                    }

                    if_current(playback) {
                        is_loading = true
                        playback.loading = true
                    }
                    val target_frames = ms_to_frames(playback, requested_ms)
                    val reopened_source = seek_source(playback, target_frames)
                    if_current(playback) {
                        is_loading = false
                        playback.loading = false
                    }

                    if (reopened_source == null)
                    {
                        // Could not get there, or we were stopped while
                        // decoding forward. Stop instead of playing the
                        // wrong part of the file.
                        if (playback.keep_running)
                        {
                            fail(playback)
                        }
                        return
                    }
                    close_pcm(source)
                    source = reopened_source
                    source_for_cleanup = source
                    // Use where we really landed, not where we asked to go.
                    frames_played = source.start_frames
                    last_reported_ms = -1L
                    if_current(playback) {
                        position_ms = frames_to_ms(playback, frames_played)
                    }
                }

                if (playback.paused)
                {
                    try
                    {
                        line.stop()
                    }
                    catch(e: Exception)
                    {
                        IgnoredErrors.log("AudioBubblePlayer.kt:run_worker#2", e)
                    }
                    Thread.sleep(WORKER_RETRY_SLEEP_MS)
                    continue
                }

                if (!start_line_if_running(playback, line))
                {
                    return
                }

                val read_count = source.pcm_stream.read(buffer)
                if (!playback.keep_running)
                {
                    break
                }
                if (read_count == -1)
                {
                    // Reached the end. Drain, then fall back to the start.
                    try
                    {
                        line.drain()
                    }
                    catch(e: Exception)
                    {
                        IgnoredErrors.log("AudioBubblePlayer.kt:run_worker#3", e)
                    }
                    break
                }
                if (read_count == 0)
                {
                    // A zero read is allowed and is not the end of the file.
                    continue
                }

                // Never write half a frame, otherwise the channels swap.
                val count = read_count - (read_count % playback.frame_size)
                if (count <= 0)
                {
                    continue
                }

                line.write(buffer, 0, count)
                if (!playback.keep_running)
                {
                    break
                }
                wrote_anything = true
                frames_played = frames_played + (count / playback.frame_size)

                val now_ms = frames_to_ms(playback, frames_played)
                if ((now_ms - last_reported_ms) >= POSITION_UPDATE_MS)
                {
                    last_reported_ms = now_ms
                    if_current(playback) {
                        position_ms = now_ms
                    }
                }
            }

            close_line(line)
            line_for_cleanup = null
            playback.line = null
            close_pcm(source)
            source_for_cleanup = null

            if (playback.keep_running && !wrote_anything && (frames_played == 0L))
            {
                // The file opened but gave us no audio at all, for example an
                // empty WAV. Say so instead of pretending it played.
                fail(playback)
                return
            }

            if (playback.keep_running)
            {
                // Finished normally: stay on this clip, ready to replay.
                playback.finished = true
                playback.paused = true
                if_current(playback) {
                    is_playing = false
                    playback.loading = false
                    if (duration_ms > 0L)
                    {
                        position_ms = duration_ms
                    }
                }
            }
        }
        catch(_: InterruptedException)
        {
        }
        catch(_: Exception)
        {
            fail(playback)
        }
        catch(_: Throwable)
        {
            fail(playback)
        }
        finally
        {
            close_line(line_for_cleanup)
            close_pcm(source_for_cleanup)
        }
    }

    /**
     * Starts a line only while this attempt is still running. The lock is the
     * same one cancel() takes, so a line cannot be started after it has been
     * cancelled and closed.
     */
    private fun start_line_if_running(playback: PlaybackWorker, line: SourceDataLine): Boolean
    {
        synchronized(playback) {
            if (!playback.keep_running)
            {
                return false
            }
            try
            {
                line.start()
            }
            catch(e: Exception)
            {
                IgnoredErrors.log("AudioBubblePlayer.kt:start_line_if_running", e)
            }
            return true
        }
    }

    /**
     * An opened audio file, already converted to 16 bit little endian PCM.
     *
     * [total_frames] is -1 when the decoder does not know the length, which
     * is the normal case for MP3.
     */
    private class PcmSource(val raw_stream: AudioInputStream,
                            val pcm_stream: AudioInputStream,
                            val sample_rate: Float,
                            val channels: Int,
                            val total_frames: Long)
    {
        val frame_size: Int = 2 * channels

        // Where in the clip this stream is positioned. Normally 0; after a
        // seek it is the frame we actually managed to decode forward to,
        // which can be short of the request if the file ends earlier.
        var start_frames = 0L
    }

    /**
     * Opens [fullpath] and converts it to 16 bit PCM. Returns null when the
     * file cannot be read or no decoder is available. Never throws.
     */
    private fun open_pcm(fullpath: String): PcmSource?
    {
        var raw_stream: AudioInputStream? = null
        try
        {
            raw_stream = AudioSystem.getAudioInputStream(File(fullpath))
            val source_format = raw_stream.format

            var channels = source_format.channels
            if (channels < 1)
            {
                channels = 1
            }
            var sample_rate = source_format.sampleRate
            if (sample_rate <= 0f)
            {
                sample_rate = 44100f
            }

            // Keep the original channel count. Forcing mono here makes some
            // decoders throw.
            val pcm_format = AudioFormat(sample_rate, 16, channels, true, false)
            val pcm_stream = AudioSystem.getAudioInputStream(pcm_format, raw_stream)

            var total_frames = -1L
            if (pcm_stream.frameLength > 0L)
            {
                total_frames = pcm_stream.frameLength
            }
            else if (raw_stream.frameLength > 0L)
            {
                total_frames = raw_stream.frameLength
            }

            return PcmSource(raw_stream, pcm_stream, sample_rate, channels, total_frames)
        }
        catch(_: Exception)
        {
            close_stream(raw_stream)
            return null
        }
        catch(_: Throwable)
        {
            // A missing service provider can fail with an Error. Never let
            // that reach the UI.
            close_stream(raw_stream)
            return null
        }
    }

    /**
     * Works out how long the clip is.
     *
     * WAV reports its length, so that is used first. MP3 does not, so we take
     * the length the bubble handed us, and if that is missing we ask the
     * waveform extractor, which has usually decoded the file already and
     * cached the answer.
     */
    private fun find_duration_ms(playback: PlaybackWorker, source: PcmSource): Long
    {
        if (source.total_frames > 0L)
        {
            return frames_to_ms(playback, source.total_frames)
        }
        if (playback.clip_duration_ms > 0L)
        {
            return playback.clip_duration_ms
        }
        if (!playback.keep_running)
        {
            return 0L
        }
        try
        {
            val cached = AudioWaveformExtractor.cached(playback.fullpath)
            if (cached != null)
            {
                return cached.duration_ms
            }
            // Not decoded yet. This runs on our own worker thread and the
            // extractor caches the result, so the bubble gets it for free.
            val loaded = AudioWaveformExtractor.load_blocking(playback.fullpath)
            if (loaded != null)
            {
                return loaded.duration_ms
            }
        }
        catch(e: Exception)
        {
            IgnoredErrors.log("AudioBubblePlayer.kt:find_duration_ms", e)
        }
        catch(e: Throwable)
        {
            IgnoredErrors.log("AudioBubblePlayer.kt:find_duration_ms#2", e)
        }
        // Unknown. Playback still works, only seeking is unavailable.
        return 0L
    }

    /**
     * Reopens the file and decodes forward to [target_frames], throwing the
     * samples away. Compressed audio cannot be jumped into directly.
     *
     * Returns the reopened source positioned there, or null if we were
     * stopped or the file could not be read again.
     */
    private fun seek_source(playback: PlaybackWorker, target_frames: Long): PcmSource?
    {
        var source: PcmSource? = null
        try
        {
            source = open_pcm(playback.fullpath)
            if (source == null)
            {
                return null
            }

            val wanted_bytes = target_frames * source.frame_size
            var bytes_to_skip = wanted_bytes
            val scratch = ByteArray(SKIP_CHUNK_BYTES)
            while ((bytes_to_skip > 0L) && playback.keep_running)
            {
                var want = SKIP_CHUNK_BYTES.toLong()
                if (bytes_to_skip < want)
                {
                    want = bytes_to_skip
                }
                want = want - (want % source.frame_size)
                if (want <= 0L)
                {
                    break
                }
                val read_count = source.pcm_stream.read(scratch, 0, want.toInt())
                if (read_count == -1)
                {
                    // The file is shorter than the requested position.
                    break
                }
                if (read_count == 0)
                {
                    continue
                }
                bytes_to_skip = bytes_to_skip - read_count
            }

            if (!playback.keep_running)
            {
                close_pcm(source)
                return null
            }
            // Report the position we actually reached. If the file ended
            // before the requested place, this is shorter than the request.
            source.start_frames = (wanted_bytes - bytes_to_skip) / source.frame_size
            return source
        }
        catch(_: Exception)
        {
            close_pcm(source)
            return null
        }
        catch(_: Throwable)
        {
            close_pcm(source)
            return null
        }
    }

    /**
     * Opens the sound line. The speed is applied by asking for a higher
     * sample rate, which also raises the pitch. That is the simple approach
     * the desktop player uses; it needs no extra library.
     */
    private fun open_line(playback: PlaybackWorker, speed: Float): SourceDataLine?
    {
        try
        {
            val format = AudioFormat(playback.sample_rate * speed, 16, playback.channels, true, false)
            val info = DataLine.Info(SourceDataLine::class.java, format)
            if (!AudioSystem.isLineSupported(info))
            {
                return null
            }
            val line = AudioSystem.getLine(info) as SourceDataLine
            line.open(format, LINE_BUFFER_BYTES)
            return line
        }
        catch(_: Exception)
        {
            return null
        }
        catch(_: Throwable)
        {
            return null
        }
    }

    private fun close_line(line: SourceDataLine?)
    {
        try
        {
            line?.stop()
        }
        catch(e: Exception)
        {
            IgnoredErrors.log("AudioBubblePlayer.kt:close_line", e)
        }
        try
        {
            line?.close()
        }
        catch(e: Exception)
        {
            IgnoredErrors.log("AudioBubblePlayer.kt:close_line#2", e)
        }
    }

    private fun close_pcm(source: PcmSource?)
    {
        if (source == null)
        {
            return
        }
        if (source.pcm_stream !== source.raw_stream)
        {
            close_stream(source.pcm_stream)
        }
        close_stream(source.raw_stream)
    }

    private fun close_stream(stream: AudioInputStream?)
    {
        try
        {
            stream?.close()
        }
        catch(e: Exception)
        {
            IgnoredErrors.log("AudioBubblePlayer.kt:close_stream", e)
        }
    }

    private fun frames_to_ms(playback: PlaybackWorker, frames: Long): Long
    {
        if (playback.sample_rate <= 0f)
        {
            return 0L
        }
        return (frames * 1000L) / playback.sample_rate.toLong()
    }

    private fun ms_to_frames(playback: PlaybackWorker, milliseconds: Long): Long
    {
        if (playback.sample_rate <= 0f)
        {
            return 0L
        }
        return (milliseconds * playback.sample_rate.toLong()) / 1000L
    }
}
