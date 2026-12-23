@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import com.zoffcc.applications.sorm.OrmaDatabase
import com.zoffcc.applications.sorm.OrmaDatabase.set_schema_upgrade_callback
import com.zoffcc.applications.trifa.Log
import com.zoffcc.applications.trifa.MainActivity
import com.zoffcc.applications.trifa.TAG
import com.zoffcc.applications.trifa.TrifaToxService.Companion.orma
import java.io.File

/*
 * Checks if a password can open the database, before Tox is started.
 *
 * Used by the Unlock dialog and by the start button (to see if a password is needed at all).
 */

private const val TAG = "trifa.DatabasePassword"

/**
 * Attempts to open the database with the given password and checks if it's valid.
 * Returns true if the database opens successfully and PRAGMA cipher_version returns a valid string.
 */
fun testDatabasePassword(password: String): Boolean {
    var debug__cipher_version: String? = null
    val dbPath = MainActivity.PREF__database_files_dir + java.io.File.separator + "main.db"

    try {
        // Attempt to open the DB with the entered password
        set_schema_upgrade_callback { old_version, new_version ->
            Log.i(TAG, "PW:CHECK:trying to upgrade schema from " + old_version + " to " + new_version)
        }
        orma = OrmaDatabase(dbPath, password, false)
        OrmaDatabase.init(1)
        debug__cipher_version = OrmaDatabase.run_query_for_single_result("PRAGMA cipher_version")
    } catch (e: java.lang.Exception) {
        e.printStackTrace()
    } finally {
        orma = null
        try {
            OrmaDatabase.shutdown()
        } catch(e: java.lang.Exception) {
            e.printStackTrace()
        }
    }

    return debug__cipher_version != null && debug__cipher_version.length >= 1
}
