@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection", "PackageDirectoryMismatch")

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

    private var pcm_sample_rate = 44100f
    private var pcm_channels = 2
    private var frame_size = 4

    // Length handed to us by the bubble, which already shows it. Compressed
    // formats do not report their length, so this is where it comes from.
    private var known_duration_ms = 0L

    private var worker: Thread? = null

    @Volatile
    private var keep_running = false

    @Volatile
    private var paused = false

    // A seek request from the UI, in milliseconds. -1 means "no request".
    private val seek_request_ms = AtomicLong(-1L)

    // The speed the sound line is currently opened with.
    private var line_speed_index = 0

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
            if (is_active(fullpath))
            {
                if (is_loading)
                {
                    return
                }

                val worker_alive = (worker != null) && (worker!!.isAlive)
                if (!worker_alive)
                {
                    // The clip finished or failed earlier and its thread is
                    // gone. Start over from the beginning. The file has to be
                    // opened again, because streaming keeps no decoded data.
                    has_error = false
                    position_ms = 0L
                    is_loading = true
                    seek_request_ms.set(-1L)
                    known_duration_ms = clip_duration_ms
                    start_worker(fullpath)
                    return
                }

                if (is_playing)
                {
                    paused = true
                    is_playing = false
                }
                else
                {
                    paused = false
                    is_playing = true
                }
                return
            }

            stop()
            active_path = fullpath
            has_error = false
            position_ms = 0L
            duration_ms = 0L
            is_loading = true
            known_duration_ms = clip_duration_ms
            start_worker(fullpath)
        }
        catch(_: Exception)
        {
            fail()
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
            seek_request_ms.set(target_ms)

            val path = active_path
            val worker_alive = (worker != null) && (worker!!.isAlive)
            if ((path != null) && !worker_alive && !is_loading)
            {
                // The clip had finished, so its thread is gone and nobody
                // would pick the request up. Start it again; the loop applies
                // the pending seek before it plays anything.
                has_error = false
                is_loading = true
                position_ms = target_ms
                start_worker(path)
            }
        }
        catch(_: Exception)
        {
        }
    }

    /**
     * Stops playback and releases the sound line.
     */
    fun stop()
    {
        keep_running = false
        val old_worker = worker
        worker = null
        try
        {
            // The worker owns the file streams and closes them in its finally
            // block, so interrupting it is what releases the file.
            old_worker?.interrupt()
        }
        catch(_: Exception)
        {
        }
        paused = false
        is_playing = false
        is_loading = false
        position_ms = 0L
        duration_ms = 0L
        active_path = null
        known_duration_ms = 0L
        seek_request_ms.set(-1L)
    }

    private fun fail()
    {
        // Keep the path, otherwise the bubble would no longer know the error
        // belongs to it and the user would see nothing happen at all.
        val failed_path = active_path
        stop()
        active_path = failed_path
        has_error = true
    }

    /**
     * Starts the background thread that opens the file and plays it.
     */
    private fun start_worker(fullpath: String)
    {
        keep_running = true
        line_speed_index = speed_index
        val thread = Thread {
            run_worker(fullpath)
        }
        thread.name = "AudioBubblePlayer"
        // A daemon thread never keeps the application alive on exit.
        thread.isDaemon = true
        worker = thread
        thread.start()
    }

    private fun run_worker(fullpath: String)
    {
        // Held only so the finally block can always close things, even after
        // the line was reopened for a speed change or the file for a seek.
        var line_for_cleanup: SourceDataLine? = null
        var source_for_cleanup: PcmSource? = null
        try
        {
            // Only play what we can really decode. The bubble already greys
            // out the button for other formats, but the MP3 reader will
            // happily claim an M4A file and then hand back nothing, which
            // would look like a clip that plays but makes no sound.
            if (!AudioWaveformExtractor.is_supported(fullpath))
            {
                fail()
                return
            }

            if (!audio_file_size_is_ok(fullpath))
            {
                fail()
                return
            }

            val first_source = open_pcm(fullpath)
            if (first_source == null)
            {
                fail()
                return
            }
            // Non-null local, so the loop below needs no !! or ?. everywhere.
            // The nullable copy above is only for the finally block.
            var source: PcmSource = first_source
            source_for_cleanup = source

            pcm_sample_rate = source.sample_rate
            pcm_channels = source.channels
            frame_size = source.frame_size

            duration_ms = find_duration_ms(source, fullpath)
            is_loading = false
            is_playing = true
            paused = false

            val opened = open_line(SPEEDS[line_speed_index])
            if (opened == null)
            {
                fail()
                return
            }
            // From here on the line is never null, which keeps the loop
            // below simple to read.
            var line: SourceDataLine = opened
            line_for_cleanup = line
            line.start()

            var frames_played = 0L
            var wrote_anything = false
            var last_reported_ms = -1L
            val buffer = ByteArray(WRITE_CHUNK_BYTES)

            while (keep_running)
            {
                // ---- a new speed means reopening the line ----
                if (line_speed_index != speed_index)
                {
                    line_speed_index = speed_index
                    close_line(line)
                    val reopened = open_line(SPEEDS[line_speed_index])
                    if (reopened == null)
                    {
                        fail()
                        return
                    }
                    line = reopened
                    line_for_cleanup = line
                    line.start()
                }

                // ---- a seek request from the UI ----
                val requested_ms = seek_request_ms.getAndSet(-1L)
                if (requested_ms >= 0L)
                {
                    try
                    {
                        line.flush()
                    }
                    catch(_: Exception)
                    {
                    }

                    is_loading = true
                    val target_frames = ms_to_frames(requested_ms)
                    val reopened_source = seek_source(fullpath, target_frames)
                    is_loading = false

                    if (reopened_source == null)
                    {
                        // Could not get there. Stop instead of playing the
                        // wrong part of the file.
                        fail()
                        return
                    }
                    close_pcm(source)
                    source = reopened_source
                    source_for_cleanup = source
                    // Use where we really landed, not where we asked to go.
                    frames_played = source.start_frames
                    last_reported_ms = -1L
                    position_ms = frames_to_ms(frames_played)
                }

                if (paused)
                {
                    try
                    {
                        line.stop()
                    }
                    catch(_: Exception)
                    {
                    }
                    Thread.sleep(20L)
                    continue
                }

                try
                {
                    line.start()
                }
                catch(_: Exception)
                {
                }

                val read_count = source.pcm_stream.read(buffer)
                if (read_count == -1)
                {
                    // Reached the end. Drain, then fall back to the start.
                    try
                    {
                        line.drain()
                    }
                    catch(_: Exception)
                    {
                    }
                    break
                }
                if (read_count == 0)
                {
                    // A zero read is allowed and is not the end of the file.
                    continue
                }

                // Never write half a frame, otherwise the channels swap.
                val count = read_count - (read_count % frame_size)
                if (count <= 0)
                {
                    continue
                }

                line.write(buffer, 0, count)
                wrote_anything = true
                frames_played = frames_played + (count / frame_size)

                val now_ms = frames_to_ms(frames_played)
                if ((now_ms - last_reported_ms) >= POSITION_UPDATE_MS)
                {
                    last_reported_ms = now_ms
                    position_ms = now_ms
                }
            }

            close_line(line)
            line_for_cleanup = null
            close_pcm(source)
            source_for_cleanup = null

            if (keep_running && !wrote_anything)
            {
                // The file opened but gave us no audio at all, for example an
                // empty WAV. Say so instead of pretending it played.
                fail()
                return
            }

            if (keep_running)
            {
                // Finished normally: stay on this clip, ready to replay.
                is_playing = false
                paused = true
                if (duration_ms > 0L)
                {
                    position_ms = duration_ms
                }
                seek_request_ms.set(-1L)
            }
        }
        catch(_: InterruptedException)
        {
            // stop() interrupted us. Nothing to report.
        }
        catch(_: Exception)
        {
            fail()
        }
        catch(_: Throwable)
        {
            fail()
        }
        finally
        {
            close_line(line_for_cleanup)
            close_pcm(source_for_cleanup)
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
     * waveform extractor, which has usually already decoded the file and
     * cached the answer.
     */
    private fun find_duration_ms(source: PcmSource, fullpath: String): Long
    {
        if (source.total_frames > 0L)
        {
            return frames_to_ms(source.total_frames)
        }
        if (known_duration_ms > 0L)
        {
            return known_duration_ms
        }
        try
        {
            val cached = AudioWaveformExtractor.cached(fullpath)
            if (cached != null)
            {
                return cached.duration_ms
            }
            // Not decoded yet. This runs on our own worker thread and the
            // extractor caches the result, so the bubble gets it for free.
            val loaded = AudioWaveformExtractor.load_blocking(fullpath)
            if (loaded != null)
            {
                return loaded.duration_ms
            }
        }
        catch(_: Exception)
        {
        }
        catch(_: Throwable)
        {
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
    private fun seek_source(fullpath: String, target_frames: Long): PcmSource?
    {
        var source: PcmSource? = null
        try
        {
            source = open_pcm(fullpath)
            if (source == null)
            {
                return null
            }

            val wanted_bytes = target_frames * source.frame_size
            var bytes_to_skip = wanted_bytes
            val scratch = ByteArray(SKIP_CHUNK_BYTES)
            while ((bytes_to_skip > 0L) && keep_running)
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

            if (!keep_running)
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
    private fun open_line(speed: Float): SourceDataLine?
    {
        try
        {
            val format = AudioFormat(pcm_sample_rate * speed, 16, pcm_channels, true, false)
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
        catch(_: Exception)
        {
        }
        try
        {
            line?.close()
        }
        catch(_: Exception)
        {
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
        catch(_: Exception)
        {
        }
    }

    private fun frames_to_ms(frames: Long): Long
    {
        if (pcm_sample_rate <= 0f)
        {
            return 0L
        }
        return (frames * 1000L) / pcm_sample_rate.toLong()
    }

    private fun ms_to_frames(milliseconds: Long): Long
    {
        if (pcm_sample_rate <= 0f)
        {
            return 0L
        }
        return (milliseconds * pcm_sample_rate.toLong()) / 1000L
    }
}
