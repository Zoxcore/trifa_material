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
 * The emoji reactions to messages (MessageV2 "reaction"), only in chats with one friend.
 *
 * HINT: everybody has only 1 reaction for each message. So there is never more than 1 row for the
 *       same "tox_friendpubkey", "direction" and "message_id_hash". A newer reaction replaces it.
 *       A removed reaction stays here with an empty "emoji", or else an older one could come back.
 */
@Table
public class MessageReaction
{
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

    @Column(helpers = Column.Helpers.ALL)
    public long ts_sec = 0L; // time of the reaction in seconds, the newest reaction is used

    @Column(helpers = Column.Helpers.ALL, defaultExpr = "0")
    public long ts_ms = 0L; // only the milliseconds part (0 - 999) of the time of the reaction

    @Column(helpers = Column.Helpers.ALL, defaultExpr = "0")
    public long rcvd_timestamp = 0L; // when we got the reaction, in milliseconds

    @Column(helpers = Column.Helpers.ALL, defaultExpr = "")
    public String emoji = ""; // empty: the reaction was removed

    @Column(helpers = Column.Helpers.ALL)
    @Nullable
    public String raw_msgv2_bytes = null; // to send the reaction again, NULL for received reactions

    @Column(indexed = true, defaultExpr = "false", helpers = Column.Helpers.ALL)
    public boolean read = false; // true -> the friend has sent the receipt

    @Column(indexed = true, defaultExpr = "false", helpers = Column.Helpers.ALL)
    public boolean msg_at_relay = false; // true -> the relay of the friend has the reaction

    // ______@@SORMA_END@@______

