package com.zoffcc.applications.trifa;

/**
 * The callbacks of Tox that the tests listen to. A test only writes the
 * functions that it needs, all others do nothing.
 *
 * HINT: they are called in the thread that runs tox_iterate(), or in an audio/video thread.
 */
public interface TestCallbacks
{
    default void on_friend_connection_status(long friend_number, int connection_status)
    {
    }

    default void on_friend_request(String public_key_hex, String message, long length)
    {
    }

    /**
     * HINT: for a MessageV3 "raw_message" is the message id and "msgid" is the time it was sent.
     *       For a message without an id "raw_message" is null.
     */
    default void on_friend_message(long friend_number, int type, String message, long length, byte[] raw_message, long msgid)
    {
    }

    /**
     * HINT: the message id of a MessageV2 is at the start of "raw_message".
     */
    default void on_friend_message_v2(long friend_number, String message, long length, long ts_sec, long ts_ms, byte[] raw_message, long raw_message_length)
    {
    }

    default void on_friend_read_receipt_v2(long friend_number, long ts_sec, byte[] message_id)
    {
    }

    default void on_friend_lossless_packet(long friend_number, byte[] data, long length)
    {
    }

    default void on_friend_read_receipt(long friend_number, long message_id)
    {
    }

    default void on_file_recv_control(long friend_number, long file_number, int control)
    {
    }

    default void on_file_chunk_request(long friend_number, long file_number, long position, long length)
    {
    }

    default void on_file_recv(long friend_number, long file_number, int kind, long file_size, String filename, long filename_length)
    {
    }

    default void on_file_recv_chunk(long friend_number, long file_number, long position, byte[] data, long length)
    {
    }

    default void on_group_invite(long friend_number, byte[] invite_data, long length, String group_name)
    {
    }

    default void on_group_message(long group_number, long peer_id, int type, String message, long length, long message_id)
    {
    }

    default void on_group_private_message(long group_number, long peer_id, int type, String message, long length, long message_id)
    {
    }

    default void on_group_custom_packet(long group_number, long peer_id, byte[] data, long length)
    {
    }

    default void on_group_peer_join(long group_number, long peer_id)
    {
    }

    default void on_group_self_join(long group_number)
    {
    }

    default void on_call(long friend_number, int audio_enabled, int video_enabled)
    {
    }

    default void on_call_state(long friend_number, int call_state)
    {
    }

    default void on_audio_receive_frame(long friend_number, long sample_count, int channels, long sampling_rate)
    {
    }

    default void on_video_receive_frame(long friend_number, long frame_width_px, long frame_height_px, long ystride, long ustride, long vstride)
    {
    }
}
