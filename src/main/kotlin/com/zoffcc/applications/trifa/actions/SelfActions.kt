@file:Suppress("FunctionName", "LocalVariableName", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.HelperGeneric
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_group_get_number_groups
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_self_get_name
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_self_get_nospam
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_self_set_name
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_self_set_nospam
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_version_major
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_version_minor
import com.zoffcc.applications.trifa.MainActivity.Companion.tox_version_patch

/*
 * Our own Tox profile: name and nospam, and a few facts about the
 * running Tox core.
 *
 * settings and about screens -> SelfActions -> Tox core (MainActivity.tox_self_...)
 *
 * The functions never throw.
 */
object SelfActions
{
    /**
     * Our own name, or "" if it can not be read.
     */
    fun own_name(): String
    {
        try
        {
            return tox_self_get_name()!!
        }
        catch (e: Exception)
        {
            e.printStackTrace()
            return ""
        }
    }

    /**
     * Changes our own name and saves the Tox data file.
     */
    fun set_own_name(new_name: String): Boolean
    {
        try
        {
            if (tox_self_set_name(new_name) != 1)
            {
                return false
            }
            HelperGeneric.update_savedata_file_wrapper()
            return true
        }
        catch (_: Exception)
        {
            return false
        }
    }

    /**
     * The nospam part of our Tox ID as a number, or null if it can not be read.
     */
    fun nospam(): Long?
    {
        try
        {
            val value = tox_self_get_nospam()
            if (value == -1L)
            {
                return null
            }
            return value
        }
        catch (e: Exception)
        {
            e.printStackTrace()
            return null
        }
    }

    /**
     * Sets a new nospam value and saves the Tox data file. This changes our Tox ID.
     */
    fun set_nospam(new_value: Long): Boolean
    {
        try
        {
            tox_self_set_nospam(new_value)
            HelperGeneric.update_savedata_file_wrapper()
            return true
        }
        catch (_: Exception)
        {
            return false
        }
    }

    /**
     * How many groups we are in.
     */
    fun number_of_groups(): Long
    {
        return tox_group_get_number_groups()
    }

    /**
     * The version of the Tox core library, like "0.2.20".
     */
    fun toxcore_version(): String
    {
        return "" + tox_version_major() + "." + tox_version_minor() + "." + tox_version_patch()
    }
}
