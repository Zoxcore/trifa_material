@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection", "PackageDirectoryMismatch")

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import kotlin.math.abs

// ---------------------------------------------------------------------------
// Reads a small waveform out of an audio file.
//
// The result is one amplitude per bar, so the UI never has to touch the audio
// data itself. Everything here runs away from the UI thread and the result is
// cached, which keeps a long list of audio messages cheap to scroll.
//
// WAV, AIFF and AU are decoded by the JDK itself. MP3 is decoded by the
// mp3spi service provider added to the build. Anything else keeps the
// placeholder waveform.
// ---------------------------------------------------------------------------

/**
 * A finished waveform: one amplitude per bar plus the length of the clip.
 */
class AudioWaveformData(val peaks: FloatArray,
                        val duration_ms: Long)

object AudioWaveformExtractor
{
    // How many samples we fold into one intermediate peak. The intermediate
    // peaks are folded again into the final bar count at the end. Doing it in
    // two steps means we never have to hold the whole decoded file in memory
    // and we do not need to know the length before we start.
    private const val SAMPLES_PER_BLOCK = 2048

    // Safety stop so a very long file cannot spin forever.
    private const val MAX_SAMPLES_TO_READ = 200_000_000L

    // How many finished waveforms we keep. Old ones drop out automatically.
    private const val CACHE_MAX_ENTRIES = 64

    // Read chunk size.
    private const val READ_BUFFER_SIZE = 16 * 1024

    // Formats we can read. WAV, AIFF and AU are decoded by the JDK itself.
    // MP3 is decoded by the mp3spi service provider, which registers itself
    // with javax.sound.sampled, so the very same code below reads it too.
    private val SUPPORTED_EXTENSIONS = arrayOf(
        ".wav", ".wave", ".aiff", ".aif", ".au", ".snd", ".mp3"
    )

    // Cache of finished results. A null entry means "we tried and it did not
    // work", so a broken file is not retried on every scroll.
    private val cache = object : LinkedHashMap<String, AudioWaveformData?>(16, 0.75f, true)
    {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, AudioWaveformData?>?): Boolean
        {
            return size > CACHE_MAX_ENTRIES
        }
    }

    private val cache_lock = Any()

    /**
     * True when this file is in a format we can read a waveform from.
     */
    fun is_supported(fullpath: String?): Boolean
    {
        try
        {
            if (fullpath == null)
            {
                return false
            }
            val lower_case_name = fullpath.lowercase()
            for (extension in SUPPORTED_EXTENSIONS)
            {
                if (lower_case_name.endsWith(extension))
                {
                    return true
                }
            }
        }
        catch(_: Exception)
        {
        }
        return false
    }

    /**
     * Loads the waveform on a background thread. Returns null when the format
     * is not supported or the file could not be read.
     */
    suspend fun load(fullpath: String): AudioWaveformData?
    {
        return withContext(Dispatchers.IO) {
            load_blocking(fullpath)
        }
    }

    /**
     * The same work without coroutines, so it can also be called from plain
     * Java or from a test. Never throws: a failure simply returns null.
     */
    fun load_blocking(fullpath: String): AudioWaveformData?
    {
        if (!is_supported(fullpath))
        {
            return null
        }

        val key = cache_key(fullpath)
        synchronized(cache_lock) {
            if (cache.containsKey(key))
            {
                return cache[key]
            }
        }

        var result: AudioWaveformData? = null
        try
        {
            result = extract(fullpath)
        }
        catch(_: Exception)
        {
            result = null
        }
        catch(_: Throwable)
        {
            // A decoder can also fail with an Error, for example when a
            // service provider is missing. Never let that reach the UI.
            result = null
        }

        synchronized(cache_lock) {
            cache[key] = result
        }
        return result
    }

    /**
     * The cache key includes size and modification time, so replacing a file
     * on disk gives a fresh waveform instead of a stale one.
     */
    private fun cache_key(fullpath: String): String
    {
        var size = -1L
        var modified = -1L
        try
        {
            val file = File(fullpath)
            size = file.length()
            modified = file.lastModified()
        }
        catch(_: Exception)
        {
        }
        return fullpath + "|" + size + "|" + modified
    }

    /**
     * Decodes the file and folds it down to one peak per bar.
     */
    private fun extract(fullpath: String): AudioWaveformData?
    {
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

            // Ask for plain 16 bit PCM. Keep the original channel count:
            // forcing mono here makes some decoders throw.
            val pcm_format = AudioFormat(sample_rate, 16, channels, true, false)
            pcm_stream = AudioSystem.getAudioInputStream(pcm_format, raw_stream)

            val block_peaks = ArrayList<Float>()
            val buffer = ByteArray(READ_BUFFER_SIZE)

            var block_max = 0
            var samples_in_block = 0
            var total_samples = 0L

            // A read can split a 16 bit sample across two chunks, so remember
            // a leftover byte between reads.
            var has_pending_byte = false
            var pending_byte = 0

            while (true)
            {
                val read_count = pcm_stream.read(buffer)
                if (read_count == -1)
                {
                    break
                }
                if (read_count == 0)
                {
                    // A zero read is allowed and does not mean end of file.
                    continue
                }
                if (total_samples >= MAX_SAMPLES_TO_READ)
                {
                    break
                }

                var index = 0
                if (has_pending_byte)
                {
                    val sample = read_sample(pending_byte, buffer[0].toInt())
                    if (sample > block_max)
                    {
                        block_max = sample
                    }
                    samples_in_block = samples_in_block + 1
                    total_samples = total_samples + 1
                    has_pending_byte = false
                    index = 1
                }

                while ((index + 1) < read_count)
                {
                    val sample = read_sample(buffer[index].toInt(), buffer[index + 1].toInt())
                    if (sample > block_max)
                    {
                        block_max = sample
                    }
                    samples_in_block = samples_in_block + 1
                    total_samples = total_samples + 1
                    index = index + 2

                    if (samples_in_block >= SAMPLES_PER_BLOCK)
                    {
                        block_peaks.add(block_max.toFloat() / 32768f)
                        block_max = 0
                        samples_in_block = 0
                    }
                }

                if (index < read_count)
                {
                    pending_byte = buffer[index].toInt()
                    has_pending_byte = true
                }
            }

            if (samples_in_block > 0)
            {
                block_peaks.add(block_max.toFloat() / 32768f)
            }

            if ((block_peaks.size == 0) || (total_samples == 0L))
            {
                return null
            }

            val duration_ms = ((total_samples / channels) * 1000L) / sample_rate.toLong()
            val peaks = fold_to_bars(block_peaks, AUDIO_WAVEFORM_BAR_COUNT)
            return AudioWaveformData(peaks, duration_ms)
        }
        finally
        {
            close_quietly(pcm_stream)
            close_quietly(raw_stream)
        }
    }

    /**
     * Combines two bytes into one signed 16 bit sample and returns its size.
     */
    private fun read_sample(low_byte: Int, high_byte: Int): Int
    {
        val combined = ((low_byte and 0xff) or (high_byte shl 8)).toShort()
        return abs(combined.toInt())
    }

    /**
     * Folds the intermediate peaks down to the final number of bars and
     * scales them so the loudest bar reaches the top. Without that scaling a
     * quietly recorded message would be a nearly invisible flat line.
     */
    private fun fold_to_bars(block_peaks: ArrayList<Float>, bar_count: Int): FloatArray
    {
        val peaks = FloatArray(bar_count)
        val total = block_peaks.size

        var loudest = 0f
        for (i in 0 until total)
        {
            if (block_peaks[i] > loudest)
            {
                loudest = block_peaks[i]
            }
        }

        for (bar in 0 until bar_count)
        {
            val start = (total.toLong() * bar) / bar_count
            var end = (total.toLong() * (bar + 1)) / bar_count
            if (end <= start)
            {
                end = start + 1
            }
            if (end > total)
            {
                end = total.toLong()
            }

            var peak = 0f
            var index = start
            while (index < end)
            {
                val value = block_peaks[index.toInt()]
                if (value > peak)
                {
                    peak = value
                }
                index = index + 1
            }

            if (loudest > 0f)
            {
                peak = peak / loudest
            }
            peaks[bar] = peak
        }
        return peaks
    }

    private fun close_quietly(stream: AudioInputStream?)
    {
        try
        {
            stream?.close()
        }
        catch(_: Exception)
        {
        }
    }
}

/**
 * Formats milliseconds as m:ss, the short form used in the audio bubble.
 */
fun format_audio_time(milliseconds: Long): String
{
    var total_seconds = milliseconds / 1000L
    if (total_seconds < 0L)
    {
        total_seconds = 0L
    }
    val minutes = total_seconds / 60L
    val seconds = total_seconds % 60L
    var second_text = seconds.toString()
    if (seconds < 10L)
    {
        second_text = "0" + second_text
    }
    return minutes.toString() + ":" + second_text
}
