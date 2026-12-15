@file:Suppress("FunctionName", "LocalVariableName", "SqlNoDataSourceInspection")

package com.zoffcc.applications.trifa

import com.zoffcc.applications.sorm.OrmaDatabase
import java.io.File
import java.sql.Connection
import java.sql.DriverManager

/**
 * Helpers to set or change the database password.
 *
 * OrmaDatabase.run_query_for_single_result() only logs SQL errors and then
 * carries on. That is not good enough here, because we replace the user's
 * database afterwards. Every function below throws an exception on any error.
 */
object DatabasePassword
{
    // sqlite's own internal tables are not always copied, so do not count them
    private const val COUNT_TABLES_SQL =
        "SELECT count(*) FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%'"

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

    private fun count_tables(connection: Connection): Long
    {
        connection.createStatement().use { statement ->
            statement.executeQuery(COUNT_TABLES_SQL).use { result ->
                result.next()
                return result.getLong(1)
            }
        }
    }
}
