@file:Suppress("FunctionName", "LocalVariableName")

package com.zoffcc.applications.trifa.avatar

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.roundToInt

/*
 * The placeholder avatar: the picture of a friend who has not set an
 * avatar picture. It is 5 x 5 colored dots, made from the public key of
 * the friend. The same key always gives the same picture.
 *
 * The algorithm is the ToxIdenticon of the Tox Client Standard, exactly as
 * it is described step by step in
 *   https://github.com/zoff99/trifa_ma/blob/master/IDENTICON.md
 * so TRIfA on Android and other Tox clients show the same picture.
 *
 *   hash = SHA-256 of the 32 bytes of the public key
 *
 *   hash byte:  0 ............. 14 | 15 ... 19 | 20 ...... 25 | 26 ..... 31
 *   used for:   dots               | not used  | light color  | dark color
 *
 * Everything about the placeholder avatar is in this file:
 *   PlaceholderAvatar.create()   the algorithm, no UI code
 *   PlaceholderAvatar.draw()     draws it
 *   PlaceholderAvatarPicture()   the composable that the UI uses
 */

/**
 * A finished placeholder avatar: 2 colors and which of the 5 x 5 dots are light.
 * [light_dots] is used as light_dots[row][column]. All other dots are dark.
 */
class PlaceholderAvatarData(val dark_color: Color,
                            val light_color: Color,
                            val light_dots: Array<BooleanArray>)

object PlaceholderAvatar
{
    const val DOTS_PER_ROW = 5
    private const val CENTER_COLUMN = 2
    // HINT: a row of dots uses 3 hash bytes: center column, the 2 columns next to it, the 2 outer columns
    private const val HASH_BYTES_PER_ROW = 3

    private const val PUBLIC_KEY_HEX_LENGTH = 64
    private const val PUBLIC_KEY_BYTES = 32
    private const val HEX_RADIX = 16

    private const val COLOR_BYTES = 6
    private const val DARK_COLOR_FIRST_HASH_BYTE = 26
    private const val LIGHT_COLOR_FIRST_HASH_BYTE = 20
    private const val DARK_COLOR_LIGHTNESS = 0.3
    private const val LIGHT_COLOR_LIGHTNESS = 0.8
    private const val COLOR_SATURATION = 0.5
    // HINT: 0xFFFFFFFFFFFF, the biggest number that 6 bytes can hold
    private const val BIGGEST_6_BYTE_NUMBER = 281474976710655.0
    private const val BYTE_VALUES = 256L
    private const val COLOR_PART_MAX = 255

    // HINT: the sizes of the drawing, as parts of a picture that is 275 units wide.
    //       The border is there because the avatar is shown as a circle. Without
    //       it the circle would cut off much more of the dots in the corners.
    private const val PICTURE_UNITS = 275f
    private const val DOT_UNITS = 40f
    private const val BORDER_UNITS = 37f

    /**
     * Makes the placeholder avatar for a public key (64 hex characters). A
     * full Tox ID (76 hex characters) also works, only its first 64
     * characters are used.
     *
     * Never throws. If [public_key] is not a valid key the picture is made
     * from the text itself, so it is still always the same picture for the
     * same text.
     */
    fun create(public_key: String?): PlaceholderAvatarData
    {
        val hash = sha256(key_bytes(public_key))
        val dark_color = color_from_hash(hash, DARK_COLOR_FIRST_HASH_BYTE, DARK_COLOR_LIGHTNESS)
        val light_color = color_from_hash(hash, LIGHT_COLOR_FIRST_HASH_BYTE, LIGHT_COLOR_LIGHTNESS)
        val light_dots = Array(DOTS_PER_ROW) { BooleanArray(DOTS_PER_ROW) }
        for (row in 0 until DOTS_PER_ROW)
        {
            for (column in 0 until DOTS_PER_ROW)
            {
                light_dots[row][column] = is_light_dot(hash, row, column)
            }
        }
        return PlaceholderAvatarData(dark_color, light_color, light_dots)
    }

    /**
     * Draws the avatar into a square of [picture_size] pixels: the whole
     * square in the dark color, then one light square for each light dot.
     */
    fun draw(scope: DrawScope, avatar: PlaceholderAvatarData, picture_size: Float)
    {
        scope.drawRect(color = avatar.dark_color, topLeft = Offset.Zero, size = Size(picture_size, picture_size))
        for (row in 0 until DOTS_PER_ROW)
        {
            for (column in 0 until DOTS_PER_ROW)
            {
                if (avatar.light_dots[row][column])
                {
                    // HINT: the edges are rounded to whole pixels, so that 2 light
                    //       dots next to each other have no thin dark line between them
                    val left = dot_edge(column, picture_size)
                    val right = dot_edge(column + 1, picture_size)
                    val top = dot_edge(row, picture_size)
                    val bottom = dot_edge(row + 1, picture_size)
                    scope.drawRect(color = avatar.light_color,
                        topLeft = Offset(left, top),
                        size = Size(right - left, bottom - top))
                }
            }
        }
    }

    /**
     * The pixel position where dot number [dot_index] of a row (or of a column) starts.
     */
    private fun dot_edge(dot_index: Int, picture_size: Float): Float
    {
        val edge_units = BORDER_UNITS + (dot_index * DOT_UNITS)
        return (edge_units * picture_size / PICTURE_UNITS).roundToInt().toFloat()
    }

    /**
     * Step 1 of the algorithm: the 32 bytes of the public key.
     */
    private fun key_bytes(public_key: String?): ByteArray
    {
        if (public_key == null)
        {
            return ByteArray(0)
        }
        if (public_key.length < PUBLIC_KEY_HEX_LENGTH)
        {
            return public_key.toByteArray(Charsets.UTF_8)
        }
        val bytes = ByteArray(PUBLIC_KEY_BYTES)
        for (i in 0 until PUBLIC_KEY_BYTES)
        {
            // HINT: Character.digit() gives -1 for a character that is not a hex digit
            val high_digit = Character.digit(public_key[i * 2], HEX_RADIX)
            val low_digit = Character.digit(public_key[(i * 2) + 1], HEX_RADIX)
            if ((high_digit < 0) || (low_digit < 0))
            {
                // HINT: not hex characters, so this is not a public key
                return public_key.toByteArray(Charsets.UTF_8)
            }
            bytes[i] = ((high_digit * HEX_RADIX) + low_digit).toByte()
        }
        return bytes
    }

    /**
     * Step 2: the SHA-256 hash, as 32 numbers from 0 to 255 (a Kotlin Byte would be -128 to 127).
     */
    private fun sha256(bytes: ByteArray): IntArray
    {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val hash = IntArray(digest.size)
        for (i in digest.indices)
        {
            hash[i] = digest[i].toInt() and 0xFF
        }
        return hash
    }

    /**
     * Step 3: 6 hash bytes, starting at [first_byte], choose the hue of a color.
     */
    private fun color_from_hash(hash: IntArray, first_byte: Int, lightness: Double): Color
    {
        // 3a: read the 6 bytes as 1 big number, the first byte is the most significant one
        var number = 0L
        for (i in 0 until COLOR_BYTES)
        {
            number = (number * BYTE_VALUES) + hash[first_byte + i]
        }
        // 3b: scale it to 0.0 ... 1.0
        val hue = number / BIGGEST_6_BYTE_NUMBER
        // 3c: hue, saturation and lightness (HSL) to red, green and blue
        val high: Double
        if (lightness < 0.5)
        {
            high = lightness * (1.0 + COLOR_SATURATION)
        }
        else
        {
            high = lightness + COLOR_SATURATION - (lightness * COLOR_SATURATION)
        }
        val low = (2.0 * lightness) - high
        val red = color_part(low, high, hue + (1.0 / 3.0))
        val green = color_part(low, high, hue)
        val blue = color_part(low, high, hue - (1.0 / 3.0))
        return Color(red, green, blue)
    }

    /**
     * One of red, green or blue as a number from 0 to 255. The decimal
     * places are cut off, not rounded.
     */
    private fun color_part(low: Double, high: Double, position_on_color_wheel: Double): Int
    {
        var p = position_on_color_wheel
        if (p < 0.0)
        {
            p = p + 1.0
        }
        if (p > 1.0)
        {
            p = p - 1.0
        }
        val part: Double
        if (p < (1.0 / 6.0))
        {
            part = low + ((high - low) * 6.0 * p)
        }
        else if (p < (1.0 / 2.0))
        {
            part = high
        }
        else if (p < (2.0 / 3.0))
        {
            part = low + ((high - low) * ((2.0 / 3.0) - p) * 6.0)
        }
        else
        {
            part = low
        }
        return (part * COLOR_PART_MAX).toInt().coerceIn(0, COLOR_PART_MAX)
    }

    /**
     * Step 4: 1 hash byte decides about 1 dot. An odd byte is a light dot,
     * an even byte is a dark dot. The right side of the picture is the
     * mirror image of the left side.
     */
    private fun is_light_dot(hash: IntArray, row: Int, column: Int): Boolean
    {
        val distance_to_center = abs(column - CENTER_COLUMN)
        val position = (row * HASH_BYTES_PER_ROW) + distance_to_center
        return (hash[position] % 2) == 1
    }
}

/**
 * Shows the placeholder avatar of [public_key]. [modifier] must give it
 * its size (and its shape, for example a circle).
 */
@Composable
fun PlaceholderAvatarPicture(public_key: String?, modifier: Modifier)
{
    // HINT: the avatar is only calculated again when the key changes
    val avatar = remember(public_key) { PlaceholderAvatar.create(public_key) }
    Canvas(modifier) {
        // HINT: the smaller side is used, so the dots stay square in any case
        PlaceholderAvatar.draw(this, avatar, minOf(size.width, size.height))
    }
}
