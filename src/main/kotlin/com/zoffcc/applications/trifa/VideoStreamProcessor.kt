import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap // <--- Required for the AWT bridge
import java.awt.image.BufferedImage
import java.awt.image.DataBufferInt
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread


private const val NO_FRAME_IDLE_AFTER_MS = 500
private const val IDLE_SLEEP_MS = 100L
private const val ACTIVE_SLEEP_MS = 5L

class VideoStreamProcessor {
    // Compose state that the UI will observe
    var composeBitmap by mutableStateOf<ImageBitmap?>(null)
        private set

    private var currentWidth = 0
    private var currentHeight = 0

    // We use AWT BufferedImage purely as a fast, raw int[] pixel buffer
    private var awtImage: BufferedImage? = null
    private var pixels: IntArray? = null

    // Threading: A single thread that only processes the LATEST frame
    // HINT: data and size must stay together in one object. as single variables the
    //       thread could read the new size with the old data, and read out of bounds
    private class VideoFrame(val yuvData: ByteArray, val width: Int, val height: Int)
    private val latestFrame = AtomicReference<VideoFrame?>(null)
    @Volatile private var isRunning = true

    private val processingThread = thread(name = "VideoConverterThread", start = true) {
        var lastFrameReceivedTime = System.currentTimeMillis()

        while (isRunning) {
            // take the latest frame out, so it is only shown once
            val frame = latestFrame.getAndSet(null)
            if (frame != null) {
                lastFrameReceivedTime = System.currentTimeMillis() // Reset the timer on every new frame

                val w = frame.width
                val h = frame.height

                // HINT: one bad frame must not end this thread, or there is no video until the next app start
                try
                {
                    if (isFrameComplete(frame))
                    {
                        updateResolution(w, h)
                        convertYuvToArgbFast(frame.yuvData, w, h)
                        composeBitmap = awtImage!!.toComposeImageBitmap()
                    }
                }
                catch (e: Throwable)
                {
                    e.printStackTrace()
                }
            }

            // Smart Sleep Logic:
            // If no frame has arrived for a while, sleep deeply.
            // Otherwise, sleep briefly to maintain low latency for active video.
            val timeSinceLastFrame = System.currentTimeMillis() - lastFrameReceivedTime
            val sleepTime = if (timeSinceLastFrame > NO_FRAME_IDLE_AFTER_MS) IDLE_SLEEP_MS else ACTIVE_SLEEP_MS

            try {
                Thread.sleep(sleepTime)
            } catch (_: InterruptedException) {
                // Expected when release() interrupts the thread during app shutdown
                break
            }
        }
    }

    fun processFrame(yuvBuffer: ByteBuffer, w: Int, h: Int) {
        // Rewind and copy immediately so native code can reuse the direct memory safely
        yuvBuffer.rewind()
        val data = ByteArray(yuvBuffer.capacity())
        yuvBuffer.get(data)

        latestFrame.set(VideoFrame(data, w, h))
    }

    /**
     * Check that the frame really contains as many bytes as its size needs.
     */
    private fun isFrameComplete(frame: VideoFrame): Boolean
    {
        // the U and V planes need at least 1 pixel
        if ((frame.width < 2) || (frame.height < 2))
        {
            return false
        }

        val ySize = frame.width.toLong() * frame.height
        val uvSize = (frame.width / 2).toLong() * (frame.height / 2)
        return frame.yuvData.size >= (ySize + uvSize + uvSize)
    }

    private fun updateResolution(w: Int, h: Int) {
        if (w != currentWidth || h != currentHeight) {
            currentWidth = w
            currentHeight = h
            // TYPE_INT_RGB gives us direct access to an int[] array
            awtImage = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
            pixels = (awtImage!!.raster.dataBuffer as DataBufferInt).data
        }
    }

    private fun convertYuvToArgbFast(yuv: ByteArray, w: Int, h: Int) {
        val pixels = this.pixels ?: return
        val frameSize = w * h
        // U and V have half the width and half the height, rounded down
        val uvWidth = w / 2
        val uvHeight = h / 2
        val uvSize = uvWidth * uvHeight

        // Direct array access is 10x-50x faster than setRGB()
        for (j in 0 until h) {
            for (i in 0 until w) {
                val yIndex = j * w + i
                // HINT: with an odd size the last row or column has no own U and V, so use the one before
                val uvRow = minOf(j / 2, uvHeight - 1)
                val uvColumn = minOf(i / 2, uvWidth - 1)
                val uvIndex = uvRow * uvWidth + uvColumn + frameSize

                val Y = (yuv[yIndex].toInt() and 0xFF)
                val U = (yuv[uvIndex].toInt() and 0xFF)
                val V = (yuv[uvIndex + uvSize].toInt() and 0xFF)

                var R = (Y + 1.4075 * (V - 128)).toInt()
                var G = (Y - 0.3455 * (U - 128) - (0.7169 * (V - 128))).toInt()
                var B = (Y + 1.7790 * (U - 128)).toInt()

                // Clamping
                if (R > 255) R = 255 else if (R < 0) R = 0
                if (G > 255) G = 255 else if (G < 0) G = 0
                if (B > 255) B = 255 else if (B < 0) B = 0

                // Direct memory write to the backing int[] array
                pixels[yIndex] = (0xFF shl 24) or (R shl 16) or (G shl 8) or B
            }
        }
    }

    fun clear() {
        // 1. Tell Compose to stop drawing the image (reveals the background color)
        composeBitmap = null
        // 2. Wipe the raw memory buffer to 0 (black/transparent) so no old pixels bleed into the next call
        pixels?.fill(0)
    }

    fun release() {
        isRunning = false
        processingThread.interrupt()
    }
}
