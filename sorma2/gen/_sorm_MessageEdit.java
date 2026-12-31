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

package com.zoffcc.applications.sorm;

/*
 * The new texts of messages that were edited (MessageV2 "correct").
 *
 * HINT: at the first edit the original text is also saved here. In that row
 *       "msg_id_hash" and "alter_id_hash" are the same.
 *       "Message.text" always has the newest text.
 */
@Table
public class MessageEdit
{
    @PrimaryKey(autoincrement = true, auto = true)
    public long id; // unique id of this edit in the database

    @Column(indexed = true, helpers = Column.Helpers.ALL)
    public String tox_friendpubkey; // the friend, never the relay

    @Column(indexed = true, helpers = Column.Helpers.ALL)
    public int direction = 0; // 0 -> edit received, 1 -> edit sent

    @Column(indexed = true, helpers = Column.Helpers.ALL)
    public String alter_id_hash = null; // Message.msg_id_hash of the original message

    @Column(indexed = true, helpers = Column.Helpers.ALL)
    public String msg_id_hash = null; // 32byte hash of the edit itself, used for the receipt

    @Column(indexed = true, helpers = Column.Helpers.ALL)
    public long ts_sec = 0L; // time of the edit in seconds, the newest edit is shown

    @Column(helpers = Column.Helpers.ALL, defaultExpr = "0")
    public long ts_ms = 0L; // only the milliseconds part (0 - 999) of the time of the edit

    @Column(helpers = Column.Helpers.ALL, defaultExpr = "0")
    public long rcvd_timestamp = 0L; // when we got the edit, in milliseconds

    @Column(helpers = Column.Helpers.ALL)
    public String text = null;

    @Column(helpers = Column.Helpers.ALL)
    @Nullable
    public String raw_msgv2_bytes = null; // to send the edit again, NULL for received edits

    @Column(indexed = true, defaultExpr = "false", helpers = Column.Helpers.ALL)
    public boolean read = false; // true -> the friend has sent the receipt

    @Column(indexed = true, defaultExpr = "false", helpers = Column.Helpers.ALL)
    public boolean msg_at_relay = false; // true -> the relay of the friend has the edit

    // ______@@SORMA_END@@______
