@file:Suppress("LocalVariableName", "FunctionName", "ConvertToStringTemplate", "SpellCheckingInspection")

import com.zoffcc.applications.trifa.Log
import com.zoffcc.applications.trifa.MainActivity
import java.io.File
import java.sql.DriverManager

/*
 * Checks if a password can open the database, before Tox is started.
 *
 * Used by the Unlock dialog and by the start button (to see if a password is needed at all).
 */

private const val TAG = "trifa.DatabasePassword"

/**
 * Returns true if the database can be read with this password, and only
 * if the sqlite library can encrypt (then it has a cipher version).
 *
 * HINT: never use OrmaDatabase.init() here. It also writes the schema version
 *       into the database, and then all upgrade scripts run again at the next open.
 */
fun testDatabasePassword(password: String): Boolean
{
    val db_path = MainActivity.PREF__database_files_dir + File.separator + "main.db"

    try
    {
        DriverManager.getConnection("jdbc:sqlite:$db_path", null, password).use { connection ->
            connection.createStatement().use { statement ->
                // HINT: this read fails if the password is wrong
                statement.executeQuery("SELECT count(*) FROM sqlite_master").use { result ->
                    result.next()
                }
                statement.executeQuery("PRAGMA cipher_version").use { result ->
                    if (result.next())
                    {
                        return !result.getString(1).isNullOrEmpty()
                    }
                }
            }
        }
    }
    catch (e: Exception)
    {
        Log.i(TAG, "PW:CHECK:can not open the database with this password: " + e.message)
    }
    return false
}
