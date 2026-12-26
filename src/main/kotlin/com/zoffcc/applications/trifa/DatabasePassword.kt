@file:Suppress("FunctionName", "LocalVariableName", "SqlNoDataSourceInspection")

package com.zoffcc.applications.trifa

import com.zoffcc.applications.sorm.OrmaDatabase
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.sql.Connection
import java.sql.DriverManager

/**
 * Helpers to set or change the database password.
 *
 * OrmaDatabase.run_query_for_single_result() only logs SQL errors and then
 * carries on. That is not good enough here, because we replace the user's
 * database afterwards. Every function below throws an exception on any error.
 */
// how long to wait after asking the Tox thread to pause, so that it really has paused
const val HALT_TOX_THREAD_WAIT_MS = 100L

object DatabasePassword
{
    private const val TAG = "trifa.DbPassword"

    // sqlite's own internal tables are not always copied, so do not count them
    private const val COUNT_TABLES_SQL =
        "SELECT count(*) FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'"

    // the same table that HelperFriend.get_g_opts() reads
    private const val READ_GLOBAL_OPTION_SQL =
        "SELECT value FROM TRIFADatabaseGlobalsNew WHERE key = ?"

    /**
     * Put a text into single quotes, so it can be used inside an SQL command.
     */
    fun sql_quote(text: String): String
    {
        return "'" + text.replace("'", "''") + "'"
    }

    /**
     * Run one SQL command on the open database. Throws if the command fails.
     */
    fun run_sql_or_throw(sql: String)
    {
        OrmaDatabase.orma_global_writeLock.lock()
        try
        {
            OrmaDatabase.getSqldb().createStatement().use { statement ->
                statement.execute(sql)
            }
        }
        finally
        {
            OrmaDatabase.orma_global_writeLock.unlock()
        }
    }

    /**
     * Copy the open database into a new encrypted file, and check the copy.
     * If this throws, the new file is removed and the open database is unchanged.
     */
    fun export_encrypted_copy(encrypted_db_path: String, new_password: String)
    {
        try
        {
            run_sql_or_throw("ATTACH DATABASE " + sql_quote(encrypted_db_path) +
                    " AS encrypted KEY " + sql_quote(new_password))
            try
            {
                run_sql_or_throw("SELECT sqlcipher_export('encrypted')")
            }
            finally
            {
                run_sql_or_throw("DETACH DATABASE encrypted")
            }

            val tables_wanted = count_tables(OrmaDatabase.getSqldb())
            val tables_copied = check_database_file(encrypted_db_path, new_password)
            if (tables_copied != tables_wanted)
            {
                throw Exception("encrypted copy has $tables_copied tables, but should have $tables_wanted")
            }
        }
        catch (e: Exception)
        {
            File(encrypted_db_path).delete()
            throw e
        }
    }

    /**
     * Change the password of the open database, which must already be encrypted.
     * Throws if the database can not be opened with the new password afterwards.
     */
    fun change_password(new_password: String)
    {
        run_sql_or_throw("PRAGMA rekey = " + sql_quote(new_password))
        check_database_file(MainActivity.PREF__database_files_dir + "/main.db", new_password)
    }

    /**
     * Open a database file with the given password and let sqlite check it.
     * Throws if the file is missing, damaged, or the password is wrong.
     *
     * @return the number of tables in that database file
     */
    fun check_database_file(db_path: String, password: String): Long
    {
        // HINT: sqlite would silently create a missing file
        if (!File(db_path).exists())
        {
            throw Exception("database file is missing: $db_path")
        }

        DriverManager.getConnection("jdbc:sqlite:$db_path", null, password).use { connection ->
            connection.createStatement().use { statement ->
                statement.executeQuery("PRAGMA quick_check").use { result ->
                    if ((!result.next()) || (result.getString(1) != "ok"))
                    {
                        throw Exception("database file is damaged: $db_path")
                    }
                }
            }
            return count_tables(connection)
        }
    }

    /**
     * Reads one global option before Tox has opened the database. The
     * database is only open while this function runs.
     *
     * @return null if there is no database yet, no such option, or on any error
     */
    fun read_global_option(key: String, password: String): String?
    {
        val db_path = MainActivity.PREF__database_files_dir + File.separator + "main.db"
        // HINT: sqlite would silently create a missing file
        if (!File(db_path).exists())
        {
            return null
        }

        try
        {
            DriverManager.getConnection("jdbc:sqlite:$db_path", null, password).use { connection ->
                connection.prepareStatement(READ_GLOBAL_OPTION_SQL).use { statement ->
                    statement.setString(1, key)
                    statement.executeQuery().use { result ->
                        if (result.next())
                        {
                            return result.getString(1)
                        }
                    }
                }
            }
        }
        catch (e: Exception)
        {
            IgnoredErrors.log("DatabasePassword.kt:read_global_option", e)
        }
        return null
    }

    /**
     * Put new_file in the place of old_file. If this throws, old_file is still there.
     */
    fun replace_file(new_file: File, old_file: File)
    {
        Files.move(new_file.toPath(), old_file.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }

    /**
     * Open the main database again, after its file was replaced.
     */
    fun open_database(password: String)
    {
        OrmaDatabase.set_schema_upgrade_callback { old_version, new_version ->
            Log.i(TAG, "REAL:rekey:trying to upgrade schema from $old_version to $new_version")
            upgrade_db_schema_do(old_version, new_version)
        }
        TrifaToxService.orma = OrmaDatabase(MainActivity.PREF__database_files_dir + "/main.db",
            password, MainActivity.PREF__DB_wal_mode)
        OrmaDatabase.init(MainActivity.ORMA_CURRENT_DB_SCHEMA_VERSION)
    }

    private fun count_tables(connection: Connection): Long
    {
        connection.createStatement().use { statement ->
            statement.executeQuery(COUNT_TABLES_SQL).use { result ->
                result.next()
                return result.getLong(1)
            }
        }
    }

    /**
     * True if the database is open and can be used.
     */
    fun is_database_open(): Boolean
    {
        return (TrifaToxService.orma != null)
    }

    /**
     * Remembers the new password for this run and writes the Tox data
     * file again, encrypted with the new password.
     */
    fun use_new_password(new_password: String)
    {
        MainActivity.db_password = new_password
        MainActivity.password_hash = new_password
        HelperGeneric.update_savedata_file_wrapper()
    }

    /**
     * Turns a database without a password into an encrypted one, and
     * encrypts the Tox data file with the same password.
     *
     * The Tox thread is paused while this runs. Throws with a readable
     * message on any error. The old database is only replaced after the
     * encrypted copy was written and checked.
     */
    fun encrypt_unencrypted_database(newPasswordInput: String)
    {
        try
        {
            val dbDir = MainActivity.PREF__database_files_dir
            val originalDbPath = dbDir + File.separator + "main.db"
            val encryptedDbPath = dbDir + File.separator + "encrypted_temp.db"

            // remove leftover temp file from a previous failed attempt
            val leftover = File(encryptedDbPath)
            if (leftover.exists()) leftover.delete()

            MainActivity.HALT_TOX_THREAD = true
            Thread.sleep(HALT_TOX_THREAD_WAIT_MS)

            // 1. copy everything into a new encrypted database file, and check it
            //    HINT: this throws on any error, so we never delete a database without a good copy
            export_encrypted_copy(encryptedDbPath, newPasswordInput)

            // 2. swap files: the encrypted file replaces the original in one step
            val originalFile = File(originalDbPath)
            val encryptedFile = File(encryptedDbPath)

            TrifaToxService.orma = null
            try {
                OrmaDatabase.shutdown()
            } catch(e: java.lang.Exception) {
                e.printStackTrace()
            }

            try
            {
                replace_file(encryptedFile, originalFile)
            }
            catch (e: Exception)
            {
                // the original is still there, so keep using it with the old password
                encryptedFile.delete()
                open_database(MainActivity.db_password)
                throw java.lang.Exception("Failed to replace the database file: ${e.message}")
            }

            // update global passwords + re-encrypt tox save
            use_new_password(newPasswordInput)

            // re-initialize orma with the new password
            try {
                open_database(MainActivity.db_password)
            } catch (e: Exception) {
                e.printStackTrace()
                MainActivity.HALT_TOX_THREAD = false
                throw java.lang.Exception("Failed to re-initialize database: ${e.message}")
            }
        }
        finally
        {
            MainActivity.HALT_TOX_THREAD = false
        }
    }
}
