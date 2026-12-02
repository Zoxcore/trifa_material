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
// The clip is decoded once into memory as plain PCM and then written to a
// SourceDataLine. Keeping the decoded data in memory makes seeking instant
// and keeps the playback loop very short and easy to follow.
//
// The app already uses javax.sound.sampled for calls, so this needs no new
// audio backend and no new dependency.
// ---------------------------------------------------------------------------

object AudioBubblePlayer
{
    // Playback speeds offered by the chip in the bubble.
    val SPEEDS = floatArrayOf(1.0f, 1.5f, 2.0f)

    // Upper limit for the decoded clip. 32 MB is roughly three minutes of
    // stereo CD quality audio, or six minutes of mono voice. Longer files
    // keep the placeholder and can still be opened with an external player
    // by clicking the bubble.
    //
    // The decoder below collects the pieces and then copies them into one
    // array, so the peak while decoding is about twice this number. Keep
    // that in mind before raising it.
    private const val MAX_PCM_BYTES = 32L * 1024L * 1024L

    // How much data we hand to the sound line in one go.
    private const val WRITE_CHUNK_BYTES = 8192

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

    private var pcm_data: ByteArray? = null
    private var pcm_sample_rate = 44100f
    private var pcm_channels = 2
    private var frame_size = 4

    private var worker: Thread? = null

    @Volatile
    private var keep_running = false

    @Volatile
    private var paused = false

    // A seek request from the UI, in bytes. -1 means "no request".
    private val seek_request = AtomicLong(-1L)

    // The speed the sound line is currently opened with.
    private var line_speed_index = 0

    private val state_lock = Any()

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
     * Play, pause or resume the given file.
     *
     * Pressing the button on the clip that is already playing pauses it.
     * Pressing it on a different clip stops the old one and starts the new.
     */
    fun toggle(fullpath: String)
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
                    // gone. Start over from the beginning. The decoded data
                    // is still held, so this does not decode again.
                    has_error = false
                    position_ms = 0L
                    is_loading = true
                    seek_request.set(-1L)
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
     */
    fun seek(fraction: Float)
    {
        try
        {
            val data = pcm_data
            if (data == null)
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
            var target = (data.size.toLong() * value.toDouble()).toLong()
            // Always land on a frame boundary, otherwise the channels swap.
            target = target - (target % frame_size)
            seek_request.set(target)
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
            old_worker?.interrupt()
        }
        catch(_: Exception)
        {
        }
        pcm_data = null
        paused = false
        is_playing = false
        is_loading = false
        position_ms = 0L
        duration_ms = 0L
        active_path = null
        seek_request.set(-1L)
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
     * Starts the background thread that decodes the file and then plays it.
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
        // Held only so the finally block can always close the line, even
        // when it was reopened after a speed change.
        var line_for_cleanup: SourceDataLine? = null
        try
        {
            if (pcm_data == null)
            {
                if (!decode_into_memory(fullpath))
                {
                    fail()
                    return
                }
            }
            val data = pcm_data
            if ((data == null) || (data.size == 0))
            {
                fail()
                return
            }

            duration_ms = frames_to_ms(data.size.toLong() / frame_size)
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

            var offset = 0L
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
                val requested = seek_request.getAndSet(-1L)
                if (requested >= 0L)
                {
                    offset = requested
                    try
                    {
                        line.flush()
                    }
                    catch(_: Exception)
                    {
                    }
                    last_reported_ms = -1L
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

                if (offset >= data.size)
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

                var count = WRITE_CHUNK_BYTES.toLong()
                if ((data.size - offset) < count)
                {
                    count = data.size - offset
                }
                // Never write half a frame.
                count = count - (count % frame_size)
                if (count <= 0L)
                {
                    break
                }

                System.arraycopy(data, offset.toInt(), buffer, 0, count.toInt())
                line.write(buffer, 0, count.toInt())
                offset = offset + count

                val now_ms = frames_to_ms(offset / frame_size)
                if ((now_ms - last_reported_ms) >= POSITION_UPDATE_MS)
                {
                    last_reported_ms = now_ms
                    position_ms = now_ms
                }
            }

            close_line(line)
            line_for_cleanup = null

            if (keep_running)
            {
                // Finished normally: stay on this clip, ready to replay.
                is_playing = false
                paused = true
                position_ms = duration_ms
                seek_request.set(0L)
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
        }
    }

    /**
     * Decodes the whole file into [pcm_data]. Returns false when the format
     * cannot be read or the clip is larger than our memory limit.
     */
    private fun decode_into_memory(fullpath: String): Boolean
    {
        // Reject oversized files before opening them. The decoded data can
        // be much larger than the file itself, so this is only a first gate;
        // MAX_PCM_BYTES below is the real limit.
        if (!audio_file_size_is_ok(fullpath))
        {
            return false
        }

        var raw_stream: AudioInputStream? = null
        var pcm_stream: AudioInputStream? = null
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

            val pcm_format = AudioFormat(sample_rate, 16, channels, true, false)
            pcm_stream = AudioSystem.getAudioInputStream(pcm_format, raw_stream)

            pcm_sample_rate = sample_rate
            pcm_channels = channels
            frame_size = 2 * channels

            val collected = ArrayList<ByteArray>()
            var total = 0L
            val buffer = ByteArray(64 * 1024)
            while (true)
            {
                if (!keep_running)
                {
                    return false
                }
                val read_count = pcm_stream.read(buffer)
                if (read_count == -1)
                {
                    break
                }
                if (read_count == 0)
                {
                    // A zero read is allowed and is not the end of the file.
                    continue
                }
                total = total + read_count
                if (total > MAX_PCM_BYTES)
                {
                    return false
                }
                val piece = ByteArray(read_count)
                System.arraycopy(buffer, 0, piece, 0, read_count)
                collected.add(piece)
            }

            if (total == 0L)
            {
                return false
            }

            val data = ByteArray(total.toInt())
            var position = 0
            for (piece in collected)
            {
                System.arraycopy(piece, 0, data, position, piece.size)
                position = position + piece.size
            }
            synchronized(state_lock) {
                pcm_data = data
            }
            return true
        }
        catch(_: Exception)
        {
            return false
        }
        catch(_: Throwable)
        {
            return false
        }
        finally
        {
            try
            {
                pcm_stream?.close()
            }
            catch(_: Exception)
            {
            }
            try
            {
                raw_stream?.close()
            }
            catch(_: Exception)
            {
            }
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
            line.open(format)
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

    private fun frames_to_ms(frames: Long): Long
    {
        if (pcm_sample_rate <= 0f)
        {
            return 0L
        }
        return (frames * 1000L) / pcm_sample_rate.toLong()
    }
}
