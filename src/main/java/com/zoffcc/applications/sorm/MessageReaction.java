/* SPDX-License-Identifier: GPL-3.0-or-later
 * [sorma2], Java part of sorma2
 * Copyright (C) 2024 Zoff <zoff@zoff.cc>
 */

package com.zoffcc.applications.sorm;

import com.zoffcc.applications.sorm.Log;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static com.zoffcc.applications.sorm.OrmaDatabase.*;


@Table
public class MessageReaction
{
    private static final String TAG = "DB.MessageReaction";
    @PrimaryKey(autoincrement = true, auto = true)
    public long id; // unique id of this reaction in the database

    @Column(indexed = true, helpers = Column.Helpers.ALL)
    public String tox_friendpubkey; // the friend, never the relay

    @Column(indexed = true, helpers = Column.Helpers.ALL)
    public int direction = 0; // 0 -> the friend has reacted, 1 -> we have reacted

    @Column(indexed = true, helpers = Column.Helpers.ALL)
    public String message_id_hash = null; // Message.msg_id_hash of the message that it belongs to

    @Column(indexed = true, helpers = Column.Helpers.ALL)
    public String msg_id_hash = null; // 32byte hash of the reaction itself, used for the receipt

    @Column(indexed = true, helpers = Column.Helpers.ALL)
    public long ts_sec = 0L; // time of the reaction in seconds, the newest reaction is used

    @Column(indexed = true, helpers = Column.Helpers.ALL)
    public long ts_ms = 0L; // only the milliseconds part (0 - 999) of the time of the reaction

    @Column(indexed = true, helpers = Column.Helpers.ALL)
    public long rcvd_timestamp = 0L; // when we got the reaction, in milliseconds

    @Column(indexed = true, helpers = Column.Helpers.ALL)
    public String emoji = ""; // empty: the reaction was removed

    @Column(indexed = true, helpers = Column.Helpers.ALL)
    public String raw_msgv2_bytes = null; // to send the reaction again, NULL for received reactions

    @Column(indexed = true, helpers = Column.Helpers.ALL)
    public boolean read = false; // true -> the friend has sent the receipt

    @Column(indexed = true, helpers = Column.Helpers.ALL)
    public boolean msg_at_relay = false; // true -> the relay of the friend has the reaction

    public static MessageReaction deep_copy(MessageReaction in)
    {
        MessageReaction out = new MessageReaction();
        out.id = in.id;
        out.tox_friendpubkey = in.tox_friendpubkey;
        out.direction = in.direction;
        out.message_id_hash = in.message_id_hash;
        out.msg_id_hash = in.msg_id_hash;
        out.ts_sec = in.ts_sec;
        out.ts_ms = in.ts_ms;
        out.rcvd_timestamp = in.rcvd_timestamp;
        out.emoji = in.emoji;
        out.raw_msgv2_bytes = in.raw_msgv2_bytes;
        out.read = in.read;
        out.msg_at_relay = in.msg_at_relay;

        return out;
    }

    @Override
    public String toString()
    {
        return "id=" + id + ", tox_friendpubkey=" + tox_friendpubkey + ", direction=" + direction + ", message_id_hash=" + message_id_hash + ", msg_id_hash=" + msg_id_hash + ", ts_sec=" + ts_sec + ", ts_ms=" + ts_ms + ", rcvd_timestamp=" + rcvd_timestamp + ", emoji=" + emoji + ", raw_msgv2_bytes=" + raw_msgv2_bytes + ", read=" + read + ", msg_at_relay=" + msg_at_relay;
    }



    String sql_start = "";
    String sql_set = "";
    String sql_where = "where 1=1 "; // where
    String sql_orderby = ""; // order by
    String sql_limit = ""; // limit
    List<OrmaBindvar> bind_where_vars = new ArrayList<>();
    int bind_where_count = 0;
    List<OrmaBindvar> bind_set_vars = new ArrayList<>();
    int bind_set_count = 0;

    private String sanitizeColumnName(String input)
    {
        if (input == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < input.length(); i++)
        {
            char c = input.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_' || c == '-')
            {
                sb.append(c);
            }
            else
            {
                sb.append('_');
            }
        }
        return sb.toString();
    }

    public List<MessageReaction> toList()
    {
        return toList(null);
    }

    public List<MessageReaction> toList(String[] columns)
    {
        List<MessageReaction> list = new ArrayList<>();
        orma_global_sqltolist_lock.lock();
        PreparedStatement statement = null;
        boolean selectAll = (columns == null || columns.length == 0);
        Set<String> selectedCols = new LinkedHashSet<>();
        if (!selectAll) {
            for (String c : columns) {
                if (c == null || c.length() == 0) continue;
                selectedCols.add(sanitizeColumnName(c.toLowerCase()));
            }
            if (selectedCols.isEmpty()) selectAll = true;
        }
        try
        {
            if (!selectAll)
            {
                StringBuilder cols = new StringBuilder();
                boolean firstColumn = true;
                for (String col : selectedCols)
                {
                    if (!firstColumn) cols.append(", ");
                    cols.append("\"").append(col).append("\"");
                    firstColumn = false;
                }
                if (this.sql_start != null && this.sql_start.contains("*"))
                {
                    this.sql_start = this.sql_start.replace("*", cols.toString());
                }
                else
                {
                    this.sql_start = "SELECT " + cols.toString() + " FROM \"" + this.getClass().getSimpleName() + "\"";
                }
            }

            final String sql = this.sql_start + " " + this.sql_where + " " + this.sql_orderby + " " + this.sql_limit;
            log_bindvars_where(sql, bind_where_count, bind_where_vars);
            final long t1 = System.currentTimeMillis();
            statement = sqldb.prepareStatement(sql);
            if (!set_bindvars_where(statement, bind_where_count, bind_where_vars))
            {
                try
                {
                    statement.close();
                }
                catch (Exception ignored)
                {
                }
                return null;
            }
            ResultSet rs = statement.executeQuery();
            final long t2 = System.currentTimeMillis();
            if (ORMA_LONG_RUNNING_TRACE)
            {
                if ((t2 - t1) > ORMA_LONG_RUNNING_MS)
                {
                    Log.i(TAG, "long running (" + (t2 - t1)+ " ms) sql=" + sql);
                }
            }
            final long t3 = System.currentTimeMillis();
            while (rs.next())
            {
                MessageReaction out = new MessageReaction();
                if (selectAll || selectedCols.contains("id".toLowerCase())) out.id = rs.getLong("id");
                if (selectAll || selectedCols.contains("tox_friendpubkey".toLowerCase())) out.tox_friendpubkey = rs.getString("tox_friendpubkey");
                if (selectAll || selectedCols.contains("direction".toLowerCase())) out.direction = rs.getInt("direction");
                if (selectAll || selectedCols.contains("message_id_hash".toLowerCase())) out.message_id_hash = rs.getString("message_id_hash");
                if (selectAll || selectedCols.contains("msg_id_hash".toLowerCase())) out.msg_id_hash = rs.getString("msg_id_hash");
                if (selectAll || selectedCols.contains("ts_sec".toLowerCase())) out.ts_sec = rs.getLong("ts_sec");
                if (selectAll || selectedCols.contains("ts_ms".toLowerCase())) out.ts_ms = rs.getLong("ts_ms");
                if (selectAll || selectedCols.contains("rcvd_timestamp".toLowerCase())) out.rcvd_timestamp = rs.getLong("rcvd_timestamp");
                if (selectAll || selectedCols.contains("emoji".toLowerCase())) out.emoji = rs.getString("emoji");
                if (selectAll || selectedCols.contains("raw_msgv2_bytes".toLowerCase())) out.raw_msgv2_bytes = rs.getString("raw_msgv2_bytes");
                if (selectAll || selectedCols.contains("read".toLowerCase())) out.read = rs.getBoolean("read");
                if (selectAll || selectedCols.contains("msg_at_relay".toLowerCase())) out.msg_at_relay = rs.getBoolean("msg_at_relay");

                list.add(out);
            }
            final long t4 = System.currentTimeMillis();
            if (ORMA_LONG_RUNNING_TRACE)
            {
                if ((t4 - t3) > ORMA_LONG_RUNNING_MS)
                {
                    Log.i(TAG, "long running (" + (t4 - t3)+ " ms) fetch=" + sql);
                }
            }
            try
            {
                rs.close();
            }
            catch (Exception ignored)
            {
            }

            try
            {
                statement.close();
            }
            catch (Exception ignored)
            {
            }
        }
        catch (Exception e)
        {
            Log.i(TAG, "ERR:toList:001:" + e.getMessage());
            e.printStackTrace();
        }
        finally
        {
            try
            {
                statement.close();
            }
            catch (Exception ignored)
            {
            }
            orma_global_sqltolist_lock.unlock();
        }

        return list;
    }


    public long insert()
    {
        long ret = -1;

        orma_global_sqlinsert_lock.lock();
        PreparedStatement insert_pstmt = null;
        try
        {
            String insert_pstmt_sql = null;

            // @formatter:off
            insert_pstmt_sql ="insert into \"" + this.getClass().getSimpleName() + "\"" +
                    "("
                    + "\"tox_friendpubkey\""
                    + ",\"direction\""
                    + ",\"message_id_hash\""
                    + ",\"msg_id_hash\""
                    + ",\"ts_sec\""
                    + ",\"ts_ms\""
                    + ",\"rcvd_timestamp\""
                    + ",\"emoji\""
                    + ",\"raw_msgv2_bytes\""
                    + ",\"read\""
                    + ",\"msg_at_relay\""
                    + ")" +
                    "values" +
                    "("
                    + "?1"
                    + ",?2"
                    + ",?3"
                    + ",?4"
                    + ",?5"
                    + ",?6"
                    + ",?7"
                    + ",?8"
                    + ",?9"
                    + ",?10"
                    + ",?11"
                    + ")";

            insert_pstmt = sqldb.prepareStatement(insert_pstmt_sql);
            insert_pstmt.clearParameters();

            insert_pstmt.setString(1, this.tox_friendpubkey);
            insert_pstmt.setInt(2, this.direction);
            insert_pstmt.setString(3, this.message_id_hash);
            insert_pstmt.setString(4, this.msg_id_hash);
            insert_pstmt.setLong(5, this.ts_sec);
            insert_pstmt.setLong(6, this.ts_ms);
            insert_pstmt.setLong(7, this.rcvd_timestamp);
            insert_pstmt.setString(8, this.emoji);
            insert_pstmt.setString(9, this.raw_msgv2_bytes);
            insert_pstmt.setBoolean(10, this.read);
            insert_pstmt.setBoolean(11, this.msg_at_relay);
            // @formatter:on

            if (ORMA_TRACE)
            {
                Log.i(TAG, "sql=" + insert_pstmt);
            }

            final long t1 = System.currentTimeMillis();
            orma_semaphore_lastrowid_on_insert.acquire();
            final long t2 = System.currentTimeMillis();
            if (ORMA_LONG_RUNNING_TRACE)
            {
                if ((t2 - t1) > ORMA_LONG_RUNNING_MS)
                {
                    Log.i(TAG, "insertInto"+this.getClass().getSimpleName()+" acquire running long (" + (t2 - t1)+ " ms)");
                }
            }

            final long t3 = System.currentTimeMillis();
            insert_pstmt.executeUpdate();
            final long t4 = System.currentTimeMillis();
            if (ORMA_LONG_RUNNING_TRACE)
            {
                if ((t4 - t3) > ORMA_LONG_RUNNING_MS)
                {
                    Log.i(TAG, "insertInto"+this.getClass().getSimpleName()+" sql running long (" + (t4 - t3)+ " ms)");
                }
            }

            final long t5 = System.currentTimeMillis();
            insert_pstmt.close();
            final long t6 = System.currentTimeMillis();
            if (ORMA_LONG_RUNNING_TRACE)
            {
                if ((t6 - t5) > ORMA_LONG_RUNNING_MS)
                {
                    Log.i(TAG, "insertInto"+this.getClass().getSimpleName()+" statement close running long (" + (t6 - t5)+ " ms)");
                }
            }

            final long t7 = System.currentTimeMillis();
            ret = get_last_rowid_pstmt();
            final long t8 = System.currentTimeMillis();
            if (ORMA_LONG_RUNNING_TRACE)
            {
                if ((t8 - t7) > ORMA_LONG_RUNNING_MS)
                {
                    Log.i(TAG, "insertInto"+this.getClass().getSimpleName()+" getLastRowId running long (" + (t8 - t7)+ " ms)");
                }
            }

            orma_semaphore_lastrowid_on_insert.release();
        }
        catch (Exception e)
        {
            orma_semaphore_lastrowid_on_insert.release();
            Log.i(TAG, "ERR:insert:001:" + e.getMessage());
            throw new RuntimeException(e);
        }
        finally
        {
            try
            {
                insert_pstmt.close();
            }
            catch (Exception ignored)
            {
            }
            orma_global_sqlinsert_lock.unlock();
        }

        return ret;
    }

    public MessageReaction get(int i)
    {
        this.sql_limit = " limit " + i + ",1 ";
        return this.toList().get(0);
    }

    public void execute()
    {
        orma_global_sqlexecute_lock.lock();
        PreparedStatement statement = null;
        try
        {
            final String sql = this.sql_start + " " + this.sql_set + " " + this.sql_where;
            log_bindvars_where_and_set(sql, bind_where_count, bind_where_vars, bind_set_count, bind_set_vars);
            statement = sqldb.prepareStatement(sql);
            if (!set_bindvars_where_and_set(statement, bind_where_count, bind_where_vars, bind_set_count, bind_set_vars))
            {
                try
                {
                    statement.close();
                }
                catch (Exception ignored)
                {
                }
                orma_semaphore_lastrowid_on_insert.release();
                return;
            }
            statement.executeUpdate();
            try
            {
                statement.close();
            }
            catch (Exception ignored)
            {
            }
        }
        catch (Exception e2)
        {
            Log.i(TAG, "ERR:execute:001:" + e2.getMessage());
            e2.printStackTrace();
        }
        finally
        {
            try
            {
                statement.close();
            }
            catch (Exception ignored)
            {
            }
            orma_global_sqlexecute_lock.unlock();
        }
    }

    public int count()
    {
        int ret = 0;

        orma_global_sqlcount_lock.lock();
        PreparedStatement statement = null;
        try
        {
            this.sql_start = "SELECT count(*) as count FROM \"" + this.getClass().getSimpleName() + "\"";

            final String sql = this.sql_start + " " + this.sql_where + " " + this.sql_orderby + " " + this.sql_limit;
            log_bindvars_where(sql, bind_where_count, bind_where_vars);
            statement = sqldb.prepareStatement(sql);
            if (!set_bindvars_where(statement, bind_where_count, bind_where_vars))
            {
                try
                {
                    statement.close();
                }
                catch (Exception ignored)
                {
                }
                return 0;
            }
            ResultSet rs = statement.executeQuery();
            if (rs.next())
            {
                ret = rs.getInt("count");
            }
            try
            {
                rs.close();
            }
            catch (Exception ignored)
            {
            }

            try
            {
                statement.close();
            }
            catch (Exception ignored)
            {
            }
        }
        catch (Exception e)
        {
            Log.i(TAG, "ERR:count:001:" + e.getMessage());
            e.printStackTrace();
        }
        finally
        {
            try
            {
                statement.close();
            }
            catch (Exception ignored)
            {
            }
            orma_global_sqlcount_lock.unlock();
        }

        return ret;
    }

    public MessageReaction limit(int rowcount)
    {
        this.sql_limit = " limit " + rowcount + " ";
        return this;
    }

    public MessageReaction limit(int rowcount, int offset)
    {
        this.sql_limit = " limit " + offset + " , " + rowcount;
        return this;
    }

    // ----------------------------------- //
    // ----------------------------------- //
    // ----------------------------------- //


    // ----------------- Set funcs ---------------------- //
    public MessageReaction id(long id)
    {
        if (this.sql_set.equals(""))
        {
            this.sql_set = " set ";
        }
        else
        {
            this.sql_set = this.sql_set + " , ";
        }
        this.sql_set = this.sql_set + " \"id\"=?" + (BINDVAR_OFFSET_SET + bind_set_count) + " ";
        bind_set_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, id));
        bind_set_count++;
        return this;
    }

    public MessageReaction tox_friendpubkey(String tox_friendpubkey)
    {
        if (this.sql_set.equals(""))
        {
            this.sql_set = " set ";
        }
        else
        {
            this.sql_set = this.sql_set + " , ";
        }
        this.sql_set = this.sql_set + " \"tox_friendpubkey\"=?" + (BINDVAR_OFFSET_SET + bind_set_count) + " ";
        bind_set_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, tox_friendpubkey));
        bind_set_count++;
        return this;
    }

    public MessageReaction direction(int direction)
    {
        if (this.sql_set.equals(""))
        {
            this.sql_set = " set ";
        }
        else
        {
            this.sql_set = this.sql_set + " , ";
        }
        this.sql_set = this.sql_set + " \"direction\"=?" + (BINDVAR_OFFSET_SET + bind_set_count) + " ";
        bind_set_vars.add(new OrmaBindvar(BINDVAR_TYPE_Int, direction));
        bind_set_count++;
        return this;
    }

    public MessageReaction message_id_hash(String message_id_hash)
    {
        if (this.sql_set.equals(""))
        {
            this.sql_set = " set ";
        }
        else
        {
            this.sql_set = this.sql_set + " , ";
        }
        this.sql_set = this.sql_set + " \"message_id_hash\"=?" + (BINDVAR_OFFSET_SET + bind_set_count) + " ";
        bind_set_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, message_id_hash));
        bind_set_count++;
        return this;
    }

    public MessageReaction msg_id_hash(String msg_id_hash)
    {
        if (this.sql_set.equals(""))
        {
            this.sql_set = " set ";
        }
        else
        {
            this.sql_set = this.sql_set + " , ";
        }
        this.sql_set = this.sql_set + " \"msg_id_hash\"=?" + (BINDVAR_OFFSET_SET + bind_set_count) + " ";
        bind_set_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, msg_id_hash));
        bind_set_count++;
        return this;
    }

    public MessageReaction ts_sec(long ts_sec)
    {
        if (this.sql_set.equals(""))
        {
            this.sql_set = " set ";
        }
        else
        {
            this.sql_set = this.sql_set + " , ";
        }
        this.sql_set = this.sql_set + " \"ts_sec\"=?" + (BINDVAR_OFFSET_SET + bind_set_count) + " ";
        bind_set_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, ts_sec));
        bind_set_count++;
        return this;
    }

    public MessageReaction ts_ms(long ts_ms)
    {
        if (this.sql_set.equals(""))
        {
            this.sql_set = " set ";
        }
        else
        {
            this.sql_set = this.sql_set + " , ";
        }
        this.sql_set = this.sql_set + " \"ts_ms\"=?" + (BINDVAR_OFFSET_SET + bind_set_count) + " ";
        bind_set_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, ts_ms));
        bind_set_count++;
        return this;
    }

    public MessageReaction rcvd_timestamp(long rcvd_timestamp)
    {
        if (this.sql_set.equals(""))
        {
            this.sql_set = " set ";
        }
        else
        {
            this.sql_set = this.sql_set + " , ";
        }
        this.sql_set = this.sql_set + " \"rcvd_timestamp\"=?" + (BINDVAR_OFFSET_SET + bind_set_count) + " ";
        bind_set_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, rcvd_timestamp));
        bind_set_count++;
        return this;
    }

    public MessageReaction emoji(String emoji)
    {
        if (this.sql_set.equals(""))
        {
            this.sql_set = " set ";
        }
        else
        {
            this.sql_set = this.sql_set + " , ";
        }
        this.sql_set = this.sql_set + " \"emoji\"=?" + (BINDVAR_OFFSET_SET + bind_set_count) + " ";
        bind_set_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, emoji));
        bind_set_count++;
        return this;
    }

    public MessageReaction raw_msgv2_bytes(String raw_msgv2_bytes)
    {
        if (this.sql_set.equals(""))
        {
            this.sql_set = " set ";
        }
        else
        {
            this.sql_set = this.sql_set + " , ";
        }
        this.sql_set = this.sql_set + " \"raw_msgv2_bytes\"=?" + (BINDVAR_OFFSET_SET + bind_set_count) + " ";
        bind_set_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, raw_msgv2_bytes));
        bind_set_count++;
        return this;
    }

    public MessageReaction read(boolean read)
    {
        if (this.sql_set.equals(""))
        {
            this.sql_set = " set ";
        }
        else
        {
            this.sql_set = this.sql_set + " , ";
        }
        this.sql_set = this.sql_set + " \"read\"=?" + (BINDVAR_OFFSET_SET + bind_set_count) + " ";
        bind_set_vars.add(new OrmaBindvar(BINDVAR_TYPE_Boolean, read));
        bind_set_count++;
        return this;
    }

    public MessageReaction msg_at_relay(boolean msg_at_relay)
    {
        if (this.sql_set.equals(""))
        {
            this.sql_set = " set ";
        }
        else
        {
            this.sql_set = this.sql_set + " , ";
        }
        this.sql_set = this.sql_set + " \"msg_at_relay\"=?" + (BINDVAR_OFFSET_SET + bind_set_count) + " ";
        bind_set_vars.add(new OrmaBindvar(BINDVAR_TYPE_Boolean, msg_at_relay));
        bind_set_count++;
        return this;
    }


    // ----------------- Eq/Gt/Lt funcs ----------------- //
    public MessageReaction idEq(long id)
    {
        this.sql_where = this.sql_where + " and \"id\"=?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, id));
        bind_where_count++;
        return this;
    }

    public MessageReaction idNotEq(long id)
    {
        this.sql_where = this.sql_where + " and \"id\"<>?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, id));
        bind_where_count++;
        return this;
    }

    public MessageReaction idLt(long id)
    {
        this.sql_where = this.sql_where + " and \"id\"<?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, id));
        bind_where_count++;
        return this;
    }

    public MessageReaction idLe(long id)
    {
        this.sql_where = this.sql_where + " and \"id\"<=?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, id));
        bind_where_count++;
        return this;
    }

    public MessageReaction idGt(long id)
    {
        this.sql_where = this.sql_where + " and \"id\">?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, id));
        bind_where_count++;
        return this;
    }

    public MessageReaction idGe(long id)
    {
        this.sql_where = this.sql_where + " and \"id\">=?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, id));
        bind_where_count++;
        return this;
    }

    public MessageReaction idBetween(long id1, long id2)
    {
        this.sql_where = this.sql_where + " and \"id\">?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " and id<?" + (BINDVAR_OFFSET_WHERE + 1 + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, id1));
        bind_where_count++;
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, id2));
        bind_where_count++;
        return this;
    }

    public MessageReaction idIsNull()
    {
        this.sql_where = this.sql_where + " and \"id\" IS NULL ";
        return this;
    }

    public MessageReaction idIsNotNull()
    {
        this.sql_where = this.sql_where + " and \"id\" IS NOT NULL ";
        return this;
    }

    public MessageReaction tox_friendpubkeyEq(String tox_friendpubkey)
    {
        this.sql_where = this.sql_where + " and \"tox_friendpubkey\"=?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, tox_friendpubkey));
        bind_where_count++;
        return this;
    }

    public MessageReaction tox_friendpubkeyNotEq(String tox_friendpubkey)
    {
        this.sql_where = this.sql_where + " and \"tox_friendpubkey\"<>?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, tox_friendpubkey));
        bind_where_count++;
        return this;
    }

    public MessageReaction tox_friendpubkeyIsNull()
    {
        this.sql_where = this.sql_where + " and \"tox_friendpubkey\" IS NULL ";
        return this;
    }

    public MessageReaction tox_friendpubkeyIsNotNull()
    {
        this.sql_where = this.sql_where + " and \"tox_friendpubkey\" IS NOT NULL ";
        return this;
    }

    public MessageReaction tox_friendpubkeyLike(String tox_friendpubkey)
    {
        this.sql_where = this.sql_where + " and \"tox_friendpubkey\" LIKE ?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ESCAPE '\\' ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, tox_friendpubkey));
        bind_where_count++;
        return this;
    }

    public MessageReaction tox_friendpubkeyNotLike(String tox_friendpubkey)
    {
        this.sql_where = this.sql_where + " and \"tox_friendpubkey\" NOT LIKE ?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ESCAPE '\\' ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, tox_friendpubkey));
        bind_where_count++;
        return this;
    }

    public MessageReaction directionEq(int direction)
    {
        this.sql_where = this.sql_where + " and \"direction\"=?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Int, direction));
        bind_where_count++;
        return this;
    }

    public MessageReaction directionNotEq(int direction)
    {
        this.sql_where = this.sql_where + " and \"direction\"<>?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Int, direction));
        bind_where_count++;
        return this;
    }

    public MessageReaction directionLt(int direction)
    {
        this.sql_where = this.sql_where + " and \"direction\"<?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Int, direction));
        bind_where_count++;
        return this;
    }

    public MessageReaction directionLe(int direction)
    {
        this.sql_where = this.sql_where + " and \"direction\"<=?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Int, direction));
        bind_where_count++;
        return this;
    }

    public MessageReaction directionGt(int direction)
    {
        this.sql_where = this.sql_where + " and \"direction\">?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Int, direction));
        bind_where_count++;
        return this;
    }

    public MessageReaction directionGe(int direction)
    {
        this.sql_where = this.sql_where + " and \"direction\">=?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Int, direction));
        bind_where_count++;
        return this;
    }

    public MessageReaction directionBetween(int direction1, int direction2)
    {
        this.sql_where = this.sql_where + " and \"direction\">?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " and direction<?" + (BINDVAR_OFFSET_WHERE + 1 + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Int, direction1));
        bind_where_count++;
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Int, direction2));
        bind_where_count++;
        return this;
    }

    public MessageReaction directionIsNull()
    {
        this.sql_where = this.sql_where + " and \"direction\" IS NULL ";
        return this;
    }

    public MessageReaction directionIsNotNull()
    {
        this.sql_where = this.sql_where + " and \"direction\" IS NOT NULL ";
        return this;
    }

    public MessageReaction message_id_hashEq(String message_id_hash)
    {
        this.sql_where = this.sql_where + " and \"message_id_hash\"=?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, message_id_hash));
        bind_where_count++;
        return this;
    }

    public MessageReaction message_id_hashNotEq(String message_id_hash)
    {
        this.sql_where = this.sql_where + " and \"message_id_hash\"<>?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, message_id_hash));
        bind_where_count++;
        return this;
    }

    public MessageReaction message_id_hashIsNull()
    {
        this.sql_where = this.sql_where + " and \"message_id_hash\" IS NULL ";
        return this;
    }

    public MessageReaction message_id_hashIsNotNull()
    {
        this.sql_where = this.sql_where + " and \"message_id_hash\" IS NOT NULL ";
        return this;
    }

    public MessageReaction message_id_hashLike(String message_id_hash)
    {
        this.sql_where = this.sql_where + " and \"message_id_hash\" LIKE ?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ESCAPE '\\' ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, message_id_hash));
        bind_where_count++;
        return this;
    }

    public MessageReaction message_id_hashNotLike(String message_id_hash)
    {
        this.sql_where = this.sql_where + " and \"message_id_hash\" NOT LIKE ?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ESCAPE '\\' ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, message_id_hash));
        bind_where_count++;
        return this;
    }

    public MessageReaction msg_id_hashEq(String msg_id_hash)
    {
        this.sql_where = this.sql_where + " and \"msg_id_hash\"=?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, msg_id_hash));
        bind_where_count++;
        return this;
    }

    public MessageReaction msg_id_hashNotEq(String msg_id_hash)
    {
        this.sql_where = this.sql_where + " and \"msg_id_hash\"<>?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, msg_id_hash));
        bind_where_count++;
        return this;
    }

    public MessageReaction msg_id_hashIsNull()
    {
        this.sql_where = this.sql_where + " and \"msg_id_hash\" IS NULL ";
        return this;
    }

    public MessageReaction msg_id_hashIsNotNull()
    {
        this.sql_where = this.sql_where + " and \"msg_id_hash\" IS NOT NULL ";
        return this;
    }

    public MessageReaction msg_id_hashLike(String msg_id_hash)
    {
        this.sql_where = this.sql_where + " and \"msg_id_hash\" LIKE ?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ESCAPE '\\' ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, msg_id_hash));
        bind_where_count++;
        return this;
    }

    public MessageReaction msg_id_hashNotLike(String msg_id_hash)
    {
        this.sql_where = this.sql_where + " and \"msg_id_hash\" NOT LIKE ?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ESCAPE '\\' ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, msg_id_hash));
        bind_where_count++;
        return this;
    }

    public MessageReaction ts_secEq(long ts_sec)
    {
        this.sql_where = this.sql_where + " and \"ts_sec\"=?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, ts_sec));
        bind_where_count++;
        return this;
    }

    public MessageReaction ts_secNotEq(long ts_sec)
    {
        this.sql_where = this.sql_where + " and \"ts_sec\"<>?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, ts_sec));
        bind_where_count++;
        return this;
    }

    public MessageReaction ts_secLt(long ts_sec)
    {
        this.sql_where = this.sql_where + " and \"ts_sec\"<?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, ts_sec));
        bind_where_count++;
        return this;
    }

    public MessageReaction ts_secLe(long ts_sec)
    {
        this.sql_where = this.sql_where + " and \"ts_sec\"<=?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, ts_sec));
        bind_where_count++;
        return this;
    }

    public MessageReaction ts_secGt(long ts_sec)
    {
        this.sql_where = this.sql_where + " and \"ts_sec\">?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, ts_sec));
        bind_where_count++;
        return this;
    }

    public MessageReaction ts_secGe(long ts_sec)
    {
        this.sql_where = this.sql_where + " and \"ts_sec\">=?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, ts_sec));
        bind_where_count++;
        return this;
    }

    public MessageReaction ts_secBetween(long ts_sec1, long ts_sec2)
    {
        this.sql_where = this.sql_where + " and \"ts_sec\">?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " and ts_sec<?" + (BINDVAR_OFFSET_WHERE + 1 + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, ts_sec1));
        bind_where_count++;
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, ts_sec2));
        bind_where_count++;
        return this;
    }

    public MessageReaction ts_secIsNull()
    {
        this.sql_where = this.sql_where + " and \"ts_sec\" IS NULL ";
        return this;
    }

    public MessageReaction ts_secIsNotNull()
    {
        this.sql_where = this.sql_where + " and \"ts_sec\" IS NOT NULL ";
        return this;
    }

    public MessageReaction ts_msEq(long ts_ms)
    {
        this.sql_where = this.sql_where + " and \"ts_ms\"=?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, ts_ms));
        bind_where_count++;
        return this;
    }

    public MessageReaction ts_msNotEq(long ts_ms)
    {
        this.sql_where = this.sql_where + " and \"ts_ms\"<>?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, ts_ms));
        bind_where_count++;
        return this;
    }

    public MessageReaction ts_msLt(long ts_ms)
    {
        this.sql_where = this.sql_where + " and \"ts_ms\"<?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, ts_ms));
        bind_where_count++;
        return this;
    }

    public MessageReaction ts_msLe(long ts_ms)
    {
        this.sql_where = this.sql_where + " and \"ts_ms\"<=?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, ts_ms));
        bind_where_count++;
        return this;
    }

    public MessageReaction ts_msGt(long ts_ms)
    {
        this.sql_where = this.sql_where + " and \"ts_ms\">?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, ts_ms));
        bind_where_count++;
        return this;
    }

    public MessageReaction ts_msGe(long ts_ms)
    {
        this.sql_where = this.sql_where + " and \"ts_ms\">=?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, ts_ms));
        bind_where_count++;
        return this;
    }

    public MessageReaction ts_msBetween(long ts_ms1, long ts_ms2)
    {
        this.sql_where = this.sql_where + " and \"ts_ms\">?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " and ts_ms<?" + (BINDVAR_OFFSET_WHERE + 1 + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, ts_ms1));
        bind_where_count++;
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, ts_ms2));
        bind_where_count++;
        return this;
    }

    public MessageReaction ts_msIsNull()
    {
        this.sql_where = this.sql_where + " and \"ts_ms\" IS NULL ";
        return this;
    }

    public MessageReaction ts_msIsNotNull()
    {
        this.sql_where = this.sql_where + " and \"ts_ms\" IS NOT NULL ";
        return this;
    }

    public MessageReaction rcvd_timestampEq(long rcvd_timestamp)
    {
        this.sql_where = this.sql_where + " and \"rcvd_timestamp\"=?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, rcvd_timestamp));
        bind_where_count++;
        return this;
    }

    public MessageReaction rcvd_timestampNotEq(long rcvd_timestamp)
    {
        this.sql_where = this.sql_where + " and \"rcvd_timestamp\"<>?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, rcvd_timestamp));
        bind_where_count++;
        return this;
    }

    public MessageReaction rcvd_timestampLt(long rcvd_timestamp)
    {
        this.sql_where = this.sql_where + " and \"rcvd_timestamp\"<?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, rcvd_timestamp));
        bind_where_count++;
        return this;
    }

    public MessageReaction rcvd_timestampLe(long rcvd_timestamp)
    {
        this.sql_where = this.sql_where + " and \"rcvd_timestamp\"<=?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, rcvd_timestamp));
        bind_where_count++;
        return this;
    }

    public MessageReaction rcvd_timestampGt(long rcvd_timestamp)
    {
        this.sql_where = this.sql_where + " and \"rcvd_timestamp\">?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, rcvd_timestamp));
        bind_where_count++;
        return this;
    }

    public MessageReaction rcvd_timestampGe(long rcvd_timestamp)
    {
        this.sql_where = this.sql_where + " and \"rcvd_timestamp\">=?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, rcvd_timestamp));
        bind_where_count++;
        return this;
    }

    public MessageReaction rcvd_timestampBetween(long rcvd_timestamp1, long rcvd_timestamp2)
    {
        this.sql_where = this.sql_where + " and \"rcvd_timestamp\">?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " and rcvd_timestamp<?" + (BINDVAR_OFFSET_WHERE + 1 + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, rcvd_timestamp1));
        bind_where_count++;
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Long, rcvd_timestamp2));
        bind_where_count++;
        return this;
    }

    public MessageReaction rcvd_timestampIsNull()
    {
        this.sql_where = this.sql_where + " and \"rcvd_timestamp\" IS NULL ";
        return this;
    }

    public MessageReaction rcvd_timestampIsNotNull()
    {
        this.sql_where = this.sql_where + " and \"rcvd_timestamp\" IS NOT NULL ";
        return this;
    }

    public MessageReaction emojiEq(String emoji)
    {
        this.sql_where = this.sql_where + " and \"emoji\"=?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, emoji));
        bind_where_count++;
        return this;
    }

    public MessageReaction emojiNotEq(String emoji)
    {
        this.sql_where = this.sql_where + " and \"emoji\"<>?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, emoji));
        bind_where_count++;
        return this;
    }

    public MessageReaction emojiIsNull()
    {
        this.sql_where = this.sql_where + " and \"emoji\" IS NULL ";
        return this;
    }

    public MessageReaction emojiIsNotNull()
    {
        this.sql_where = this.sql_where + " and \"emoji\" IS NOT NULL ";
        return this;
    }

    public MessageReaction emojiLike(String emoji)
    {
        this.sql_where = this.sql_where + " and \"emoji\" LIKE ?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ESCAPE '\\' ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, emoji));
        bind_where_count++;
        return this;
    }

    public MessageReaction emojiNotLike(String emoji)
    {
        this.sql_where = this.sql_where + " and \"emoji\" NOT LIKE ?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ESCAPE '\\' ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, emoji));
        bind_where_count++;
        return this;
    }

    public MessageReaction raw_msgv2_bytesEq(String raw_msgv2_bytes)
    {
        this.sql_where = this.sql_where + " and \"raw_msgv2_bytes\"=?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, raw_msgv2_bytes));
        bind_where_count++;
        return this;
    }

    public MessageReaction raw_msgv2_bytesNotEq(String raw_msgv2_bytes)
    {
        this.sql_where = this.sql_where + " and \"raw_msgv2_bytes\"<>?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, raw_msgv2_bytes));
        bind_where_count++;
        return this;
    }

    public MessageReaction raw_msgv2_bytesIsNull()
    {
        this.sql_where = this.sql_where + " and \"raw_msgv2_bytes\" IS NULL ";
        return this;
    }

    public MessageReaction raw_msgv2_bytesIsNotNull()
    {
        this.sql_where = this.sql_where + " and \"raw_msgv2_bytes\" IS NOT NULL ";
        return this;
    }

    public MessageReaction raw_msgv2_bytesLike(String raw_msgv2_bytes)
    {
        this.sql_where = this.sql_where + " and \"raw_msgv2_bytes\" LIKE ?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ESCAPE '\\' ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, raw_msgv2_bytes));
        bind_where_count++;
        return this;
    }

    public MessageReaction raw_msgv2_bytesNotLike(String raw_msgv2_bytes)
    {
        this.sql_where = this.sql_where + " and \"raw_msgv2_bytes\" NOT LIKE ?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ESCAPE '\\' ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_String, raw_msgv2_bytes));
        bind_where_count++;
        return this;
    }

    public MessageReaction readEq(boolean read)
    {
        this.sql_where = this.sql_where + " and \"read\"=?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Boolean, read));
        bind_where_count++;
        return this;
    }

    public MessageReaction readNotEq(boolean read)
    {
        this.sql_where = this.sql_where + " and \"read\"<>?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Boolean, read));
        bind_where_count++;
        return this;
    }

    public MessageReaction readIsNull()
    {
        this.sql_where = this.sql_where + " and \"read\" IS NULL ";
        return this;
    }

    public MessageReaction readIsNotNull()
    {
        this.sql_where = this.sql_where + " and \"read\" IS NOT NULL ";
        return this;
    }

    public MessageReaction msg_at_relayEq(boolean msg_at_relay)
    {
        this.sql_where = this.sql_where + " and \"msg_at_relay\"=?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Boolean, msg_at_relay));
        bind_where_count++;
        return this;
    }

    public MessageReaction msg_at_relayNotEq(boolean msg_at_relay)
    {
        this.sql_where = this.sql_where + " and \"msg_at_relay\"<>?" + (BINDVAR_OFFSET_WHERE + bind_where_count) + " ";
        bind_where_vars.add(new OrmaBindvar(BINDVAR_TYPE_Boolean, msg_at_relay));
        bind_where_count++;
        return this;
    }

    public MessageReaction msg_at_relayIsNull()
    {
        this.sql_where = this.sql_where + " and \"msg_at_relay\" IS NULL ";
        return this;
    }

    public MessageReaction msg_at_relayIsNotNull()
    {
        this.sql_where = this.sql_where + " and \"msg_at_relay\" IS NOT NULL ";
        return this;
    }


    // ----------------- OrderBy funcs ------------------ //
    public MessageReaction orderByIdAsc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"id\" ASC ";
        return this;
    }

    public MessageReaction orderByIdDesc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"id\" DESC ";
        return this;
    }

    public MessageReaction orderByTox_friendpubkeyAsc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"tox_friendpubkey\" ASC ";
        return this;
    }

    public MessageReaction orderByTox_friendpubkeyDesc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"tox_friendpubkey\" DESC ";
        return this;
    }

    public MessageReaction orderByDirectionAsc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"direction\" ASC ";
        return this;
    }

    public MessageReaction orderByDirectionDesc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"direction\" DESC ";
        return this;
    }

    public MessageReaction orderByMessage_id_hashAsc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"message_id_hash\" ASC ";
        return this;
    }

    public MessageReaction orderByMessage_id_hashDesc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"message_id_hash\" DESC ";
        return this;
    }

    public MessageReaction orderByMsg_id_hashAsc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"msg_id_hash\" ASC ";
        return this;
    }

    public MessageReaction orderByMsg_id_hashDesc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"msg_id_hash\" DESC ";
        return this;
    }

    public MessageReaction orderByTs_secAsc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"ts_sec\" ASC ";
        return this;
    }

    public MessageReaction orderByTs_secDesc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"ts_sec\" DESC ";
        return this;
    }

    public MessageReaction orderByTs_msAsc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"ts_ms\" ASC ";
        return this;
    }

    public MessageReaction orderByTs_msDesc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"ts_ms\" DESC ";
        return this;
    }

    public MessageReaction orderByRcvd_timestampAsc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"rcvd_timestamp\" ASC ";
        return this;
    }

    public MessageReaction orderByRcvd_timestampDesc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"rcvd_timestamp\" DESC ";
        return this;
    }

    public MessageReaction orderByEmojiAsc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"emoji\" ASC ";
        return this;
    }

    public MessageReaction orderByEmojiDesc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"emoji\" DESC ";
        return this;
    }

    public MessageReaction orderByRaw_msgv2_bytesAsc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"raw_msgv2_bytes\" ASC ";
        return this;
    }

    public MessageReaction orderByRaw_msgv2_bytesDesc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"raw_msgv2_bytes\" DESC ";
        return this;
    }

    public MessageReaction orderByReadAsc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"read\" ASC ";
        return this;
    }

    public MessageReaction orderByReadDesc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"read\" DESC ";
        return this;
    }

    public MessageReaction orderByMsg_at_relayAsc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"msg_at_relay\" ASC ";
        return this;
    }

    public MessageReaction orderByMsg_at_relayDesc()
    {
        if (this.sql_orderby.equals(""))
        {
            this.sql_orderby = " order by ";
        }
        else
        {
            this.sql_orderby = this.sql_orderby + " , ";
        }
        this.sql_orderby = this.sql_orderby + " \"msg_at_relay\" DESC ";
        return this;
    }



}

