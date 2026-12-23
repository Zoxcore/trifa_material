/**
 * [TRIfA], Java part of Tox Reference Implementation for Android
 * Copyright (C) 2017 Zoff <zoff@zoff.cc>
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

import static com.zoffcc.applications.trifa.HelperFiletransfer.sha256;

public class Identicon
{
    private static final String TAG = "trifa.Identicon";

    static int COLORS = 2;
    static int IDENTICON_ROWS = 5;
    static int ACTIVE_COLS = (IDENTICON_ROWS + 1) / 2;
    static int IDENTICON_COLOR_BYTES = 6;
    static int HASH_MIN_LEN = ACTIVE_COLS * IDENTICON_ROWS + COLORS * IDENTICON_COLOR_BYTES;

    static class Identicon_data
    {
        int color_a;
        int color_b;
        boolean[][] dot_color;
    }

    static Identicon_data create_identicon(String input)
    {
        Identicon_data ret = new Identicon_data();

        byte[] pubkey_as_unsigned_bytes = new byte[input.length() / 2];

        int jj;
        for (jj = 0; jj < (input.length() / 2); jj++)
        {
            String hex_ = "0x" + input.substring(jj * 2, (jj * 2) + 2).toLowerCase();
            int cur_byte = Integer.decode(hex_);
            pubkey_as_unsigned_bytes[jj] = (byte) cur_byte;
        }

        byte[] hash = sha256(pubkey_as_unsigned_bytes);

        int[] c = new int[COLORS];

        for (int colorIndex = 0; colorIndex < COLORS; colorIndex++)
        {
            // 79d2cb856b57
            String hashpart_as_hex_string = bytesToHex(hash).toLowerCase().
                    substring(bytesToHex(hash).length() - (12 * (colorIndex + 1)), bytesToHex(hash).length() - (12 * colorIndex));

            float hue = bytesToColor(hashpart_as_hex_string);

            float lig = (float) colorIndex / (float) COLORS + 0.3f; // 0.5 and 0.8
            float sat = 0.5f;

            int[] c2 = HSL_RGB.hslToRgb(hue, sat, lig);
            c[colorIndex] = Color.rgb(c2[0], c2[1], c2[2]);
        }

        // save calculated color values
        ret.color_a = c[0];
        ret.color_b = c[1];

        ret.dot_color = new boolean[IDENTICON_ROWS][ACTIVE_COLS];

        String first_20_hex_bytes = bytesToHex(hash).toLowerCase().substring(0, 40);

        // compute the block colors from the hash
        for (int row = 0; row < IDENTICON_ROWS; ++row)
        {
            for (int col = 0; col < ACTIVE_COLS; ++col)
            {
                int hashIdx = row * ACTIVE_COLS + col;

                String cur_hex_byte = first_20_hex_bytes.substring(hashIdx * 2, (hashIdx * 2) + 2);

                int right_most_bit = Integer.decode("0x" + cur_hex_byte);

                int colorIndex = right_most_bit % COLORS;

                ret.dot_color[row][col] = colorIndex != 0;
            }
        }

        return ret;
    }

    private final static char[] hexArray = "0123456789ABCDEF".toCharArray();

    public static String bytesToHex(byte[] bytes)
    {
        char[] hexChars = new char[bytes.length * 2];
        for (int j = 0; j < bytes.length; j++)
        {
            int v = bytes[j] & 0xFF;
            hexChars[j * 2] = hexArray[v >>> 4];
            hexChars[j * 2 + 1] = hexArray[v & 0x0F];
        }
        return new String(hexChars);
    }

    static int bytesChr(byte data)
    {
        int reta = data;
        if (reta < 0)
        {
            // convert to unsigned int
            reta = 256 + data;
        }
        Log.i(TAG, "bytesChr:ret[a]=" + reta);
        return reta;
    }

    /**
     * @return Value in the range of 0.0..1.0
     * @brief Converts a series of IDENTICON_COLOR_BYTES bytes to a value in the range 0.0..1.0
     */
    static float bytesToColor(String as_hex_string)
    {
        // 79d2cb856b57
        // 3edc675d3543

        long maximum = Long.decode("0x" + "ffffffffffff"); // 281474976710655L;
        long hue = Long.decode("0x" + as_hex_string);

        // normalize to 0.0 ... 1.0
        float ret = (float) ((double) hue / (double) maximum);

        return ret;
    }

    public static void create_avatar_identicon_for_pubkey(String pubkey)
    {
        try
        {
            if (pubkey.length() >= ToxVars.TOX_PUBLIC_KEY_SIZE * 2)
            {

                Identicon.Identicon_data id_data = Identicon.create_identicon(pubkey.substring(0, (ToxVars.TOX_PUBLIC_KEY_SIZE * 2)));
                int w = 275;
                int h = 275;
                int w_icon = 200;
                int h_icon = 200;
                int w_offset = (w - w_icon) / 2;
                int h_offset = (h - h_icon) / 2;

                /*
                Bitmap.Config conf = Bitmap.Config.ARGB_8888; // see other conf types
                Bitmap bmp = Bitmap.createBitmap(w, h, conf); // this creates a MUTABLE bitmap
                Canvas canvas = new Canvas(bmp);

                Paint p0 = new Paint();
                p0.setColor(id_data.color_a);
                p0.setStyle(Paint.Style.FILL);

                Paint p1 = new Paint();
                p1.setColor(id_data.color_b);
                p1.setStyle(Paint.Style.FILL);

                canvas.drawColor(id_data.color_a);

                int x1 = 0;
                int y1 = 0;
                int x2 = 0;
                int y2 = 0;
                int dot_width = w_icon / IDENTICON_ROWS;
                int dot_height = h_icon / IDENTICON_ROWS;
                int columnIdx;

                for (int row = 0; row < IDENTICON_ROWS; ++row)
                {
                    for (int col = 0; col < IDENTICON_ROWS; ++col)
                    {
                        columnIdx = Math.abs((col * 2 - (IDENTICON_ROWS - 1)) / 2);

                        x1 = col * dot_width;
                        x2 = (col + 1) * dot_width;
                        y1 = row * dot_height;
                        y2 = (row + 1) * dot_height;

                        if (id_data.dot_color[row][columnIdx] == true)
                        {
                            canvas.drawRect(x1 + w_offset, y1 + h_offset, x2 + w_offset, y2 + h_offset, p1);
                        }
                        else
                        {
                            canvas.drawRect(x1 + w_offset, y1 + h_offset, x2 + w_offset, y2 + h_offset, p0);
                        }
                    }
                }
                 */
            }
        }
        catch (Exception e)
        {
            e.printStackTrace();
            Log.i(TAG, "create_avatar_identicon_for_pubkey:EE:" + e.getMessage());
        }

    }
}
