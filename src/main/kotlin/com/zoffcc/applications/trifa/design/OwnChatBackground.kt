@file:Suppress("FunctionName", "LocalVariableName")

package com.zoffcc.applications.trifa.design

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import com.zoffcc.applications.trifa.IgnoredErrors
import com.zoffcc.applications.trifa.design.components.decode_picture_scaled
import global_prefs
import org.jetbrains.skia.Codec
import org.jetbrains.skia.Data
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import org.jetbrains.skia.Image as SkiaImage

/**
 * The picture that the user has chosen as the background of all chats.
 *
 *   - the app keeps its own smaller copy of the picture in the data folder,
 *     so the original can be moved or deleted
 *   - the copy is a normal picture file, it is not encrypted
 *   - if there is no copy, or it can not be read, [picture] is null and
 *     the background of the current look is shown
 *
 * [picture] and [brightness] can be read from any thread. When one of them
 * changes, everything that shows the background is drawn again.
 */
object OwnChatBackground
{
    private const val PREF_BRIGHTNESS = "main.chat_background_brightness"
    private const val FILE_NAME = "chat_background.webp"
    private const val TEMP_FILE_NAME = "chat_background.tmp"
    private const val FILE_QUALITY = 90
    // HINT: the longer side of the copy. This is enough for a large window
    private const val MAX_SIDE = 2560
    // HINT: a larger picture could use up all the memory while it is loaded
    private const val MAX_FILE_BYTES = 50L * 1024L * 1024L
    private const val MAX_PIXELS = 100L * 1000L * 1000L

    /** 1.0 would be fully white, -1.0 fully black. The slider stops before that. */
    const val MAX_BRIGHTNESS = 0.6f

    // HINT: "." is only used until load() is called for the first time
    private var folder = File(".")

    var picture: ImageBitmap? by mutableStateOf(null)
        private set

    var brightness: Float by mutableStateOf(0f)
        private set

    /**
     * Loads the picture from [data_folder]. Call it when the app starts and
     * when the user changes the data folder. Never throws. Call this on a
     * background thread.
     */
    fun load(data_folder: String)
    {
        folder = File(data_folder)
        picture = read_picture(File(folder, FILE_NAME))
        try
        {
            brightness = limit_brightness(global_prefs.getFloat(PREF_BRIGHTNESS, 0f))
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("OwnChatBackground.kt:load", e)
        }
    }

    /**
     * Uses the picture in [picture_file] from now on. Returns false if that
     * is not possible, then nothing changes. Never throws. Call this on a
     * background thread.
     */
    fun choose(picture_file: File): Boolean
    {
        val new_picture = read_picture(picture_file)
        if (new_picture == null)
        {
            return false
        }
        if (!save_picture(new_picture))
        {
            return false
        }
        picture = new_picture
        return true
    }

    /**
     * Goes back to the background of the current look, and deletes our copy.
     * Never throws. Call this on a background thread.
     */
    fun remove()
    {
        picture = null
        try
        {
            Files.deleteIfExists(File(folder, FILE_NAME).toPath())
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("OwnChatBackground.kt:remove", e)
        }
    }

    /** Shows the background darker (below 0) or lighter (above 0). It is not saved yet. */
    fun change_brightness(new_brightness: Float)
    {
        brightness = limit_brightness(new_brightness)
    }

    /** Saves the brightness, so that it is the same after a restart. */
    fun save_brightness()
    {
        try
        {
            global_prefs.putFloat(PREF_BRIGHTNESS, brightness)
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("OwnChatBackground.kt:save_brightness", e)
        }
    }

    /** The color that is painted over the background to make it darker or lighter. */
    fun brightness_color(): Color
    {
        if (brightness < 0f)
        {
            return Color.Black.copy(alpha = -brightness)
        }
        return Color.White.copy(alpha = brightness)
    }

    private fun limit_brightness(value: Float): Float
    {
        if (value.isNaN())
        {
            return 0f
        }
        return value.coerceIn(-MAX_BRIGHTNESS, MAX_BRIGHTNESS)
    }

    /** Returns null if the file is missing, too large, broken, or not a picture. Never throws. */
    private fun read_picture(file: File): ImageBitmap?
    {
        try
        {
            if (!file.isFile || (file.length() > MAX_FILE_BYTES))
            {
                return null
            }
            val file_bytes = file.readBytes()
            if (!is_complete_picture(file_bytes))
            {
                return null
            }
            return decode_picture_scaled(file_bytes, MAX_SIDE)
        }
        catch (e: Throwable)
        {
            // HINT: Throwable, because a broken or huge picture can also end in an OutOfMemoryError
            IgnoredErrors.log("OwnChatBackground.kt:read_picture", e)
            return null
        }
    }

    /**
     * Returns false if the picture has too many pixels. Throws if it is not
     * a picture, or if a part of it is missing or damaged.
     */
    private fun is_complete_picture(file_bytes: ByteArray): Boolean
    {
        Data.makeFromBytes(file_bytes).use { data ->
            Codec.makeFromData(data).use { codec ->
                // HINT: this is only the size from the start of the file, no pixels are loaded yet
                if ((codec.width.toLong() * codec.height.toLong()) > MAX_PIXELS)
                {
                    return false
                }
                // HINT: this loads all the pixels once, and throws if some are missing.
                //       Without this check a half picture would be shown with an empty area
                codec.readPixels().close()
                return true
            }
        }
    }

    /** Writes our copy. Returns false if that is not possible. Never throws. */
    private fun save_picture(new_picture: ImageBitmap): Boolean
    {
        val temp_file = File(folder, TEMP_FILE_NAME)
        try
        {
            folder.mkdirs()
            val file_bytes = SkiaImage.makeFromBitmap(new_picture.asSkiaBitmap()).use { image ->
                image.encodeToData(EncodedImageFormat.WEBP, FILE_QUALITY)?.use { it.bytes }
            }
            if (file_bytes == null)
            {
                return false
            }
            // HINT: first a temporary file. So a full disk can not leave us with half a picture
            temp_file.writeBytes(file_bytes)
            Files.move(temp_file.toPath(), File(folder, FILE_NAME).toPath(), StandardCopyOption.REPLACE_EXISTING)
            return true
        }
        catch (e: Throwable)
        {
            IgnoredErrors.log("OwnChatBackground.kt:save_picture", e)
            temp_file.delete()
            return false
        }
    }
}
