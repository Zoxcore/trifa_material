@file:Suppress("FunctionName", "LocalVariableName", "PackageDirectoryMismatch")

import com.zoffcc.applications.trifa.ToxVars.TOX_ADDRESS_SIZE

/*
 * Checks for a Tox ID that the user typed or pasted.
 *
 * A Tox ID is 76 hex letters: 64 for the public key, 8 for the nospam value
 * and 4 for a checksum. The checksum finds typing errors.
 */

private const val TOX_ID_LINK_PREFIX = "tox:"
private const val TOX_ID_CHECKSUM_BYTES = 2
private const val HEX_LETTERS = "0123456789ABCDEF"

/**
 * Removes what often comes with a pasted Tox ID: spaces, line ends and "tox:"
 * at the start. The result has only capital letters.
 */
fun clean_tox_id(text: String): String
{
    val without_spaces = text.filterNot { it.isWhitespace() }
    val without_prefix = without_spaces.replaceFirst(TOX_ID_LINK_PREFIX, "", ignoreCase = true)
    return without_prefix.uppercase()
}

/**
 * True if [toxid] has the right length, only hex letters and the right
 * checksum. Use clean_tox_id() before. Never throws.
 */
fun is_valid_tox_id(toxid: String): Boolean
{
    if (toxid.length != (TOX_ADDRESS_SIZE * 2))
    {
        return false
    }
    // HINT: the bytes at an even position and those at an odd position make
    //       one byte of the checksum each. With the checksum itself both are 0
    val checksum = IntArray(TOX_ID_CHECKSUM_BYTES)
    for (i in 0 until TOX_ADDRESS_SIZE)
    {
        val high = HEX_LETTERS.indexOf(toxid[i * 2])
        val low = HEX_LETTERS.indexOf(toxid[(i * 2) + 1])
        if ((high < 0) || (low < 0))
        {
            return false
        }
        val slot = i % TOX_ID_CHECKSUM_BYTES
        checksum[slot] = checksum[slot] xor ((high * 16) + low)
    }
    return (checksum[0] == 0) && (checksum[1] == 0)
}
