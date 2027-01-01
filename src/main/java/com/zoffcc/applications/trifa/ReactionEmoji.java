/**
 * [TRIfA], Java part of Tox Reference Implementation for Android
 * Copyright (C) 2026 Zoff <zoff@zoff.cc>
 * <p>
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License
 * version 2 as published by the Free Software Foundation.
 * <p>
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 * <p>
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the
 * Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor,
 * Boston, MA  02110-1301, USA.
 */

package com.zoffcc.applications.trifa;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

import static com.zoffcc.applications.trifa.ToxVars.TOX_MESSAGEV2_REACTION_MAX_EMOJI_LENGTH;

/**
 * Checks the emoji of a reaction that we got from a friend. He can send any bytes, so only
 * exactly one emoji is accepted: no text, nothing invisible, and nothing that changes the
 * writing direction.
 * <p>
 * The emojis are not compared with a list, or else new emojis would never work.
 */
final class ReactionEmoji
{
    // these are only allowed after an emoji, they change how it looks
    private static final int JOINER = 0x200D;
    private static final int COLORFUL_STYLE = 0xFE0F;
    private static final int KEYCAP = 0x20E3;
    private static final int SKIN_COLOR_FIRST = 0x1F3FB;
    private static final int SKIN_COLOR_LAST = 0x1F3FF;
    private static final int FLAG_TAG_FIRST = 0xE0020;
    private static final int FLAG_TAG_LAST = 0xE007F;

    // a flag of a country is made of 2 of these letters
    private static final int FLAG_LETTER_FIRST = 0x1F1E6;
    private static final int FLAG_LETTER_LAST = 0x1F1FF;

    // here are all the emojis, and some other symbols that are harmless
    private static final int[][] EMOJI_RANGES = {{0x2190, 0x2BFF}, {0x1F000, 0x1FAFF}};
    private static final int[] SINGLE_EMOJIS = {0x00A9, 0x00AE, 0x203C, 0x2049, 0x2122, 0x2139, 0x3030, 0x303D, 0x3297, 0x3299};

    private static final String KEYCAP_CHARACTERS = "0123456789#*";

    private ReactionEmoji()
    {
    }

    /** @return the emoji, or null if the bytes are not exactly one emoji */
    static String from_bytes(final byte[] bytes)
    {
        if ((bytes.length < 1) || (bytes.length > TOX_MESSAGEV2_REACTION_MAX_EMOJI_LENGTH))
        {
            return null;
        }

        try
        {
            // HINT: "new String()" would just replace broken bytes, this one throws an exception
            final String text = StandardCharsets.UTF_8.newDecoder().
                    onMalformedInput(CodingErrorAction.REPORT).
                    onUnmappableCharacter(CodingErrorAction.REPORT).
                    decode(ByteBuffer.wrap(bytes)).
                    toString();
            return is_one_emoji(text) ? text : null;
        }
        catch (CharacterCodingException e)
        {
            return null;
        }
    }

    static boolean is_one_emoji(final String text)
    {
        if (is_keycap(text))
        {
            return true;
        }

        boolean need_emoji = true;
        boolean need_second_flag_letter = false;
        int position = 0;
        while (position < text.length())
        {
            final int code = text.codePointAt(position);
            position += Character.charCount(code);

            if (need_second_flag_letter)
            {
                if (!is_flag_letter(code))
                {
                    return false;
                }
                need_second_flag_letter = false;
            }
            else if (code == JOINER)
            {
                if (need_emoji)
                {
                    return false;
                }
                need_emoji = true;
            }
            else if (is_addition(code))
            {
                if (need_emoji)
                {
                    return false;
                }
            }
            else
            {
                // without a joiner this would be a second emoji
                if ((!need_emoji) || (!is_emoji(code)))
                {
                    return false;
                }
                need_emoji = false;
                need_second_flag_letter = is_flag_letter(code);
            }
        }
        return (!need_emoji) && (!need_second_flag_letter);
    }

    /** A digit in a box: the digit, maybe the colorful style, and the box. */
    private static boolean is_keycap(final String text)
    {
        if ((text.isEmpty()) || (KEYCAP_CHARACTERS.indexOf(text.charAt(0)) < 0))
        {
            return false;
        }
        final String box = text.substring(1);
        final String only_box = String.valueOf((char) KEYCAP);
        return (box.equals(only_box)) || (box.equals((char) COLORFUL_STYLE + only_box));
    }

    private static boolean is_addition(final int code)
    {
        return (code == COLORFUL_STYLE) ||
               ((code >= SKIN_COLOR_FIRST) && (code <= SKIN_COLOR_LAST)) ||
               ((code >= FLAG_TAG_FIRST) && (code <= FLAG_TAG_LAST));
    }

    private static boolean is_flag_letter(final int code)
    {
        return (code >= FLAG_LETTER_FIRST) && (code <= FLAG_LETTER_LAST);
    }

    private static boolean is_emoji(final int code)
    {
        for (int[] range : EMOJI_RANGES)
        {
            if ((code >= range[0]) && (code <= range[1]))
            {
                return true;
            }
        }
        for (int single_emoji : SINGLE_EMOJIS)
        {
            if (code == single_emoji)
            {
                return true;
            }
        }
        return false;
    }
}
