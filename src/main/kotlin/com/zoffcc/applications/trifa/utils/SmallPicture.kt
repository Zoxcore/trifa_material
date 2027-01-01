@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection")

package com.zoffcc.applications.trifa.utils

import com.zoffcc.applications.trifa.IgnoredErrors
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image
import org.jetbrains.skia.Rect
import org.jetbrains.skia.SamplingMode
import org.jetbrains.skia.Surface
import java.io.File

/*
 * Makes a picture so small that it can be sent to a group.
 */

// a picture that needs more memory when it is unpacked is not loaded. It is enough for 50 megapixels
private const val MAX_UNPACKED_BYTES = 200L * 1024L * 1024L
private const val BYTES_PER_PIXEL = 4L
// a picture file that is bigger is not loaded
private const val MAX_FILE_BYTES = 50L * 1024L * 1024L

// the largest size of the first try, in pixels. A smaller picture keeps its size
private const val FIRST_WIDTH = 800
private const val FIRST_HEIGHT = 4000
// every try is a bit less wide than the one before
private const val WIDTH_STEP = 10
// when the worst quality is still too big, the width is halved until it would be less than this
private const val SMALLEST_WIDTH = 30

// 100 is the best quality, 0 the worst
private val QUALITIES = intArrayOf(70, 60, 50, 40, 30, 20, 10, 5, 2, 0)

/**
 * Returns the picture in [file] (PNG, JPEG, GIF, WEBP ...) as a WEBP picture
 * with at most [max_bytes] bytes. Returns null if it is not a picture, if it
 * is too large to be loaded, or if it can not be made so small. Never throws.
 */
fun make_small_picture(file: File, max_bytes: Int): ByteArray?
{
    try
    {
        if (file.length() > MAX_FILE_BYTES)
        {
            return null
        }
        Image.makeFromEncoded(file.readBytes()).use { image ->
            // HINT: until here only the size of the picture is known, no pixels are loaded yet
            val unpacked_bytes = image.width.toLong() * image.height.toLong() * BYTES_PER_PIXEL
            if (unpacked_bytes > MAX_UNPACKED_BYTES)
            {
                return null
            }

            val first_width = get_first_width(image)
            halve_until_nearly_small(image, first_width).use { nearly_small_image ->
                return try_all_qualities(nearly_small_image, first_width, max_bytes)
            }
        }
    }
    catch (e: Throwable)
    {
        // HINT: Throwable, because a broken or huge picture can also end in an OutOfMemoryError
        IgnoredErrors.log("SmallPicture.kt:make_small_picture", e)
    }
    return null
}

/** Returns the width of the first try, so that the picture fits into FIRST_WIDTH and FIRST_HEIGHT. */
private fun get_first_width(image: Image): Int
{
    val width_for_height = (image.width.toLong() * FIRST_HEIGHT) / image.height
    return minOf(image.width.toLong(), FIRST_WIDTH.toLong(), width_for_height).toInt().coerceAtLeast(1)
}

/**
 * Halves the picture until it is less than 2 times as wide as [first_width].
 * HINT: a big picture must not be made small in only one step, then many
 *       of its pixels would just be left out.
 */
private fun halve_until_nearly_small(image: Image, first_width: Int): Image
{
    var width = image.width
    if (width >= (2 * first_width))
    {
        width = width / 2
    }
    // HINT: this loads the pixels. A big picture is halved right here, so there
    //       is never a second copy of it in the full size
    var result = scale_picture(image, width)
    while (result.width >= (2 * first_width))
    {
        val half = scale_picture(result, result.width / 2)
        result.close()
        result = half
    }
    return result
}

/** Returns the first WEBP picture that has at most [max_bytes] bytes, or null if there is none. */
private fun try_all_qualities(image: Image, first_width: Int, max_bytes: Int): ByteArray?
{
    var width = first_width
    for (quality in QUALITIES)
    {
        val small_picture = encode_picture(image, width, quality)
        if ((small_picture != null) && (small_picture.size <= max_bytes))
        {
            return small_picture
        }
        width = maxOf(width - WIDTH_STEP, 1)
    }

    width = width / 2
    while (width >= SMALLEST_WIDTH)
    {
        val small_picture = encode_picture(image, width, QUALITIES.last())
        if ((small_picture != null) && (small_picture.size <= max_bytes))
        {
            return small_picture
        }
        width = width / 2
    }
    return null
}

/** Returns [image] with this [width] as a WEBP picture, or null if that is not possible. */
private fun encode_picture(image: Image, width: Int, quality: Int): ByteArray?
{
    if (image.width == width)
    {
        return image.encodeToData(EncodedImageFormat.WEBP, quality)?.use { it.bytes }
    }
    // HINT: first exactly double the width, and then the half of it. So every pixel of the
    //       picture counts the same, and small text in screenshots stays sharp
    scale_picture(image, 2 * width).use { double_image ->
        scale_picture(double_image, width).use { small_image ->
            return small_image.encodeToData(EncodedImageFormat.WEBP, quality)?.use { it.bytes }
        }
    }
}

/** Returns a new picture with this [width], the height fits to it. */
private fun scale_picture(image: Image, width: Int): Image
{
    val scale = width.toFloat() / image.width.toFloat()
    val height = (image.height * scale).toInt().coerceAtLeast(1)
    Surface.makeRasterN32Premul(width, height).use { surface ->
        surface.canvas.drawImageRect(
            image = image,
            src = Rect.makeWH(image.width.toFloat(), image.height.toFloat()),
            dst = Rect.makeWH(width.toFloat(), height.toFloat()),
            samplingMode = SamplingMode.LINEAR,
            paint = null,
            strict = true
        )
        return surface.makeImageSnapshot()
    }
}
