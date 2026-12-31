import com.zoffcc.applications.trifa.MainActivity;
import com.zoffcc.applications.trifa.TestCallbacks;
import java.io.File;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * "Bob", the second client in TestHardTwoClients. He runs in his own process.
 *
 * He accepts everything and sends it back: messages (all 3 versions), packets
 * and group messages. For a MessageV2 he also sends a receipt. For a file he sends back the checksum, and in a call he sends
 * back how many frames came in.
 */
public class HardTestEchoClient implements TestCallbacks
{
    // HINT: the first byte of a packet is the type. The library gives us only the types
    //       176 and 181 from a friend, and it sends some other types by itself
    public static final byte TEST_PACKET_TYPE = (byte) 181;

    /**
     * Something that Bob wants to send. It returns false if it must be tried again later.
     */
    private interface Answer
    {
        boolean send();
    }

    private final ConcurrentLinkedQueue<Answer> answers = new ConcurrentLinkedQueue<>();
    private final Map<Long, MessageDigest> open_files = new HashMap<>();
    private final AtomicInteger video_frames = new AtomicInteger();
    private final AtomicInteger audio_frames = new AtomicInteger();
    private ByteBuffer video_buffer;
    private ByteBuffer audio_buffer;

    /**
     * Runs until Alice stops this process, or until her process is gone. The own Tox ID is written into a file for her.
     */
    public static void run(String tox_id_file) throws Exception
    {
        HardTestEchoClient bob = new HardTestEchoClient();
        MainActivity.test_callbacks = bob;
        HardTestTox.start(HardTestTox.new_data_dir(), true);
        bob.video_buffer = ByteBuffer.allocateDirect(1920 * 1080 * 3 / 2);
        bob.audio_buffer = ByteBuffer.allocateDirect(48000 * 2 * 2);
        MainActivity.set_JNI_video_buffer(bob.video_buffer, 640, 480);
        MainActivity.set_JNI_audio_buffer2(bob.audio_buffer);

        File temp_file = new File(tox_id_file + ".tmp");
        Files.write(temp_file.toPath(), MainActivity.get_my_toxid().getBytes("UTF-8"));
        temp_file.renameTo(new File(tox_id_file));

        // HINT: if Alice crashes, she can not stop Bob anymore. He must not run forever
        ProcessHandle alice = ProcessHandle.current().parent().get();
        while (alice.isAlive())
        {
            MainActivity.tox_iterate();
            Answer answer;
            while (((answer = bob.answers.peek()) != null) && answer.send())
            {
                bob.answers.remove();
            }
            Thread.sleep(2);
        }
    }

    @Override
    public void on_friend_request(String public_key_hex, String message, long length)
    {
        MainActivity.tox_friend_add_norequest(public_key_hex);
    }

    @Override
    public void on_friend_message(long friend_number, int type, String message, long length, byte[] raw_message, long msgid)
    {
        if (message.equals("how many frames?"))
        {
            answers.add(() -> send_text(friend_number, "video " + video_frames.get() + " audio " + audio_frames.get()));
        }
        else if (raw_message != null)
        {
            // it is a MessageV3: send it back with the same id and the same time
            answers.add(() -> HardTestTox.send_message_v3(friend_number, message, raw_message, msgid));
        }
        else
        {
            answers.add(() -> send_text(friend_number, message));
        }
    }

    @Override
    public void on_friend_message_v2(long friend_number, String message, long length, long ts_sec, long ts_ms, byte[] raw_message, long raw_message_length)
    {
        ByteBuffer message_id = ByteBuffer.allocateDirect(HardTestTox.MESSAGE_ID_BYTES);
        message_id.put(raw_message, 0, HardTestTox.MESSAGE_ID_BYTES);
        answers.add(() -> MainActivity.tox_util_friend_send_msg_receipt_v2(friend_number, ts_sec, message_id) == 0);
        answers.add(() -> HardTestTox.send_message_v2(friend_number, message, new byte[HardTestTox.MESSAGE_ID_BYTES]));
    }

    @Override
    public void on_friend_lossless_packet(long friend_number, byte[] data, long length)
    {
        if (data[0] == TEST_PACKET_TYPE)
        {
            answers.add(() -> MainActivity.tox_friend_send_lossless_packet(friend_number, data, (int) length) >= 0);
        }
    }

    @Override
    public void on_file_recv(long friend_number, long file_number, int kind, long file_size, String filename, long filename_length)
    {
        open_files.put(file_number, new_checksum());
        int accept = 0;
        MainActivity.tox_file_control(friend_number, file_number, accept);
    }

    @Override
    public void on_file_recv_chunk(long friend_number, long file_number, long position, byte[] data, long length)
    {
        if (length > 0)
        {
            open_files.get(file_number).update(data, 0, (int) length);
        }
        else
        {
            String checksum = to_hex(open_files.remove(file_number));
            answers.add(() -> send_text(friend_number, checksum));
        }
    }

    @Override
    public void on_group_invite(long friend_number, byte[] invite_data, long length, String group_name)
    {
        ByteBuffer invite = ByteBuffer.allocateDirect((int) length);
        invite.put(invite_data, 0, (int) length);
        answers.add(() ->
        {
            long group = MainActivity.tox_group_invite_accept(friend_number, invite, length, "Bob", null);
            System.out.println("group invite accepted: " + group);
            return group >= 0;
        });
    }

    @Override
    public void on_group_self_join(long group_number)
    {
        System.out.println("I am in the group now: " + group_number);
    }

    @Override
    public void on_group_message(long group_number, long peer_id, int type, String message, long length, long message_id)
    {
        answers.add(() -> MainActivity.tox_group_send_message(group_number, 0, message) >= 0);
    }

    @Override
    public void on_group_private_message(long group_number, long peer_id, int type, String message, long length, long message_id)
    {
        answers.add(() -> MainActivity.tox_group_send_private_message(group_number, peer_id, 0, message) >= 0);
    }

    @Override
    public void on_group_custom_packet(long group_number, long peer_id, byte[] data, long length)
    {
        if (data[0] == TEST_PACKET_TYPE)
        {
            answers.add(() -> MainActivity.tox_group_send_custom_packet(group_number, 1, data, (int) length) >= 0);
        }
    }

    @Override
    public void on_call(long friend_number, int audio_enabled, int video_enabled)
    {
        answers.add(() ->
        {
            MainActivity.set_call_slot(friend_number, 0);
            MainActivity.toxav_answer(friend_number, 64, 1000);
            return true;
        });
    }

    @Override
    public void on_video_receive_frame(long friend_number, long width, long height, long ystride, long ustride, long vstride)
    {
        video_frames.incrementAndGet();
    }

    @Override
    public void on_audio_receive_frame(long friend_number, long sample_count, int channels, long sampling_rate)
    {
        audio_frames.incrementAndGet();
    }

    private static boolean send_text(long friend_number, String text)
    {
        return MainActivity.tox_friend_send_message(friend_number, 0, text) >= 0;
    }

    public static MessageDigest new_checksum()
    {
        try
        {
            return MessageDigest.getInstance("SHA-256");
        }
        catch (Exception e)
        {
            throw new IllegalStateException(e);
        }
    }

    public static String to_hex(MessageDigest checksum)
    {
        return String.format("%064x", new BigInteger(1, checksum.digest()));
    }
}
