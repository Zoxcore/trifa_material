import com.zoffcc.applications.trifa.MainActivity;
import com.zoffcc.applications.trifa.TestCallbacks;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * HARD TEST: two real clients on this computer talk to each other.
 *
 * "Alice" is this process. "Bob" is a second process, he sends everything
 * back (see HardTestEchoClient). So Alice can check that nothing was lost or
 * changed. They find each other with the local discovery, no internet is needed.
 */
public class TestHardTwoClients
{
    private static final int MAX_WAIT_SECONDS = 60;
    private static final int MAX_MESSAGE_BYTES = 1372;
    private static final int WAIT_BEFORE_INVITE_MS = 10 * 1000;

    private static final BlockingQueue<String> messages = new LinkedBlockingQueue<>();
    private static final BlockingQueue<String> messages_v2 = new LinkedBlockingQueue<>();
    private static final BlockingQueue<byte[]> receipts_v2 = new LinkedBlockingQueue<>();
    private static final BlockingQueue<MessageV3> messages_v3 = new LinkedBlockingQueue<>();
    private static final BlockingQueue<byte[]> packets = new LinkedBlockingQueue<>();
    private static final BlockingQueue<String> group_messages = new LinkedBlockingQueue<>();
    private static final BlockingQueue<String> private_messages = new LinkedBlockingQueue<>();
    private static final BlockingQueue<byte[]> group_packets = new LinkedBlockingQueue<>();
    private static final BlockingQueue<Runnable> work_for_tox_loop = new LinkedBlockingQueue<>();
    // the key is the file number
    private static final Map<Long, byte[]> files_to_send = new ConcurrentHashMap<>();
    private static volatile boolean friend_is_online = false;
    private static volatile long group_peer_id = -1;
    private static volatile int call_state = 0;

    private static Process bob;
    private static volatile boolean stop_loop = false;
    private static Thread loop_thread;

    private interface Condition
    {
        boolean is_true();
    }

    private static class MessageV3
    {
        final String text;
        final byte[] message_id;
        final long time_seconds;

        MessageV3(String text, byte[] message_id, long time_seconds)
        {
            this.text = text;
            this.message_id = message_id;
            this.time_seconds = time_seconds;
        }
    }

    /**
     * What Tox tells Alice.
     */
    private static class AliceCallbacks implements TestCallbacks
    {
        @Override
        public void on_friend_connection_status(long friend_number, int connection_status)
        {
            friend_is_online = (connection_status != 0);
        }

        @Override
        public void on_friend_message(long friend_number, int type, String message, long length, byte[] raw_message, long msgid)
        {
            if (raw_message != null)
            {
                messages_v3.add(new MessageV3(message, raw_message, msgid));
            }
            else
            {
                messages.add(message);
            }
        }

        @Override
        public void on_friend_message_v2(long friend_number, String message, long length, long ts_sec, long ts_ms, byte[] raw_message, long raw_message_length)
        {
            messages_v2.add(message);
        }

        @Override
        public void on_friend_read_receipt_v2(long friend_number, long ts_sec, byte[] message_id)
        {
            receipts_v2.add(message_id);
        }

        @Override
        public void on_friend_lossless_packet(long friend_number, byte[] data, long length)
        {
            if (data[0] == HardTestEchoClient.TEST_PACKET_TYPE)
            {
                packets.add(Arrays.copyOf(data, (int) length));
            }
        }

        @Override
        public void on_file_chunk_request(long friend_number, long file_number, long position, long length)
        {
            byte[] content = files_to_send.get(file_number);
            if ((length == 0) || (content == null))
            {
                return;
            }
            ByteBuffer chunk = ByteBuffer.allocateDirect((int) length);
            chunk.put(content, (int) position, (int) length);
            MainActivity.tox_file_send_chunk(friend_number, file_number, position, chunk, length);
        }

        @Override
        public void on_group_peer_join(long group_number, long peer_id)
        {
            group_peer_id = peer_id;
        }

        @Override
        public void on_group_message(long group_number, long peer_id, int type, String message, long length, long message_id)
        {
            group_messages.add(message);
        }

        @Override
        public void on_group_private_message(long group_number, long peer_id, int type, String message, long length, long message_id)
        {
            private_messages.add(message);
        }

        @Override
        public void on_group_custom_packet(long group_number, long peer_id, byte[] data, long length)
        {
            if (data[0] == HardTestEchoClient.TEST_PACKET_TYPE)
            {
                group_packets.add(Arrays.copyOf(data, (int) length));
            }
        }

        @Override
        public void on_call_state(long friend_number, int new_call_state)
        {
            call_state = new_call_state;
        }
    }

    public static void run_messages(String unused) throws Exception
    {
        start_alice_and_bob();
        Random random = new Random(1);
        for (int i = 0; i < 400; i++)
        {
            // HINT: every length is used, also the longest one that is allowed
            int max_bytes = (i < 5) ? MAX_MESSAGE_BYTES : 1 + random.nextInt(MAX_MESSAGE_BYTES);
            String text = random_text(random, max_bytes);
            System.out.println("CALL tox_friend_send_message() number " + i + " with " + text.length() + " chars");
            wait_until("message " + i + " is sent", () -> MainActivity.tox_friend_send_message(0, 0, text) >= 0);
            HardTests.check(text.equals(wait_for(messages, "message " + i)), "message " + i + " came back different");
        }
        stop_alice_and_bob();
    }

    /**
     * This is how the app sends messages to all friends that also use TRIfA.
     */
    public static void run_messages_v2(String unused) throws Exception
    {
        start_alice_and_bob();
        Random random = new Random(1);
        for (int i = 0; i < 100; i++)
        {
            int max_bytes = (i < 5) ? HardTestTox.MAX_MESSAGE_V2_BYTES : 1 + random.nextInt(HardTestTox.MAX_MESSAGE_V2_BYTES);
            String text = random_text(random, max_bytes);
            byte[] message_id = new byte[HardTestTox.MESSAGE_ID_BYTES];
            System.out.println("CALL tox_util_friend_send_message_v2() number " + i + " with " + text.length() + " chars");
            // HINT: done by the Tox loop itself. The library starts to send first, and remembers the text a
            //       bit later. If the Tox loop asks for the text in between, then the message gets lost
            BlockingQueue<Boolean> is_sent = new LinkedBlockingQueue<>();
            work_for_tox_loop.add(() -> is_sent.add(HardTestTox.send_message_v2(0, text, message_id)));
            HardTests.check(wait_for(is_sent, "the result for MessageV2 " + i), "MessageV2 " + i + " could not be sent");
            HardTests.check(Arrays.equals(message_id, wait_for(receipts_v2, "receipt " + i)), "receipt " + i + " has a wrong message id");
            HardTests.check(text.equals(wait_for(messages_v2, "MessageV2 " + i)), "MessageV2 " + i + " came back different");
        }
        stop_alice_and_bob();
    }

    /**
     * This is how the app sends messages to all other friends.
     */
    public static void run_messages_v3(String unused) throws Exception
    {
        start_alice_and_bob();
        Random random = new Random(1);
        for (int i = 0; i < 400; i++)
        {
            int max_bytes = (i < 5) ? HardTestTox.MAX_MESSAGE_V3_BYTES : 1 + random.nextInt(HardTestTox.MAX_MESSAGE_V3_BYTES);
            String text = random_text(random, max_bytes);
            ByteBuffer id_buffer = ByteBuffer.allocateDirect(HardTestTox.MESSAGE_ID_BYTES);
            HardTests.check(MainActivity.tox_messagev3_get_new_message_id(id_buffer) == 0, "could not make a message id");
            byte[] message_id = new byte[HardTestTox.MESSAGE_ID_BYTES];
            id_buffer.get(message_id);
            long time_seconds = 1700000000L + i;

            System.out.println("CALL tox_messagev3_friend_send_message() number " + i + " with " + text.length() + " chars");
            wait_until("MessageV3 " + i + " is sent", () -> HardTestTox.send_message_v3(0, text, message_id, time_seconds));
            MessageV3 answer = wait_for(messages_v3, "MessageV3 " + i);
            HardTests.check(text.equals(answer.text), "MessageV3 " + i + " came back different");
            HardTests.check(Arrays.equals(message_id, answer.message_id), "MessageV3 " + i + " has a wrong message id");
            HardTests.check(time_seconds == answer.time_seconds, "MessageV3 " + i + " has a wrong time");
        }
        stop_alice_and_bob();
    }

    public static void run_packets(String unused) throws Exception
    {
        start_alice_and_bob();
        Random random = new Random(1);
        for (int i = 0; i < 1000; i++)
        {
            byte[] packet = random_bytes(random, 1 + random.nextInt(1373));
            packet[0] = HardTestEchoClient.TEST_PACKET_TYPE;
            System.out.println("CALL tox_friend_send_lossless_packet() number " + i + " with " + packet.length + " bytes");
            wait_until("packet " + i + " is sent",
                    () -> MainActivity.tox_friend_send_lossless_packet(0, packet, packet.length) >= 0);
            HardTests.check(Arrays.equals(packet, wait_for(packets, "packet " + i)), "packet " + i + " came back different");
        }
        stop_alice_and_bob();
    }

    public static void run_files(String unused) throws Exception
    {
        start_alice_and_bob();
        Random random = new Random(1);
        for (int size : new int[]{1, 1370, 1371, 1372, 65536, 1000003, 5000000})
        {
            byte[] content = random_bytes(random, size);
            send_file(content, "file with " + size + " bytes \u00E4\u20AC.bin");
            MessageDigest checksum = HardTestEchoClient.new_checksum();
            checksum.update(content);
            String answer = wait_for(messages, "the checksum of the file with " + size + " bytes");
            HardTests.check(answer.equals(HardTestEchoClient.to_hex(checksum)), "file with " + size + " bytes arrived different");
        }

        // stop many files in the middle, at different times
        for (int i = 0; i < 20; i++)
        {
            long file_number = send_file(random_bytes(random, 3000000), "stopped file " + i);
            Thread.sleep(random.nextInt(150));
            int cancel = 2;
            System.out.println("CALL tox_file_control() cancel file " + i);
            MainActivity.tox_file_control(0, file_number, cancel);
        }
        check_that_bob_still_answers();
        stop_alice_and_bob();
    }

    public static void run_group(String unused) throws Exception
    {
        start_alice_and_bob();
        Random random = new Random(1);
        // HINT: an invite right after the friend came online often gets lost, and he never
        //       gets into the group (7 of 12 times in our tests, 0 of 12 with this wait)
        Thread.sleep(WAIT_BEFORE_INVITE_MS);
        int private_group = 1;
        System.out.println("CALL tox_group_new() and invite Bob");
        long group = MainActivity.tox_group_new(private_group, "two clients", "Alice");
        int invite_result = MainActivity.tox_group_invite_friend(group, 0);
        HardTests.check(invite_result == 1, "could not invite Bob: " + invite_result);
        wait_until("Bob is in the group", () -> group_peer_id >= 0);

        for (int i = 0; i < 100; i++)
        {
            String text = random_text(random, 1 + random.nextInt(MAX_MESSAGE_BYTES));
            System.out.println("CALL tox_group_send_message() number " + i);
            wait_until("group message " + i + " is sent", () -> MainActivity.tox_group_send_message(group, 0, text) >= 0);
            HardTests.check(text.equals(wait_for(group_messages, "group message " + i)), "group message " + i + " came back different");

            System.out.println("CALL tox_group_send_private_message() number " + i);
            wait_until("private message " + i + " is sent",
                    () -> MainActivity.tox_group_send_private_message(group, group_peer_id, 0, text) >= 0);
            HardTests.check(text.equals(wait_for(private_messages, "private message " + i)), "private message " + i + " came back different");

            byte[] packet = random_bytes(random, 20 + random.nextInt(36000));
            packet[0] = HardTestEchoClient.TEST_PACKET_TYPE;
            System.out.println("CALL tox_group_send_custom_packet() number " + i + " with " + packet.length + " bytes");
            wait_until("group packet " + i + " is sent",
                    () -> MainActivity.tox_group_send_custom_packet(group, 1, packet, packet.length) >= 0);
            HardTests.check(Arrays.equals(packet, wait_for(group_packets, "group packet " + i)), "group packet " + i + " came back different");
        }
        System.out.println("CALL tox_group_leave()");
        MainActivity.tox_group_leave(group, "bye");
        check_that_bob_still_answers();
        stop_alice_and_bob();
    }

    /**
     * A video call. The size of the video changes all the time, and at the
     * end Tox is stopped in the middle of the call.
     */
    public static void run_call(String unused) throws Exception
    {
        start_alice_and_bob();
        ByteBuffer video_buffer = ByteBuffer.allocateDirect(1920 * 1080 * 3 / 2);
        ByteBuffer audio_buffer = ByteBuffer.allocateDirect(48000 * 2);
        MainActivity.set_JNI_video_buffer2(video_buffer, 640, 480);
        MainActivity.set_JNI_audio_buffer(audio_buffer);

        System.out.println("CALL toxav_call()");
        HardTests.check(MainActivity.toxav_call(0, 64, 1000) >= 0, "could not start the call");
        wait_until("Bob takes the call", () -> call_state > 2);

        int[][] video_sizes = {{640, 480}, {320, 240}, {1280, 720}, {160, 120}, {1920, 1080}};
        for (int i = 0; i < 300; i++)
        {
            int[] size = video_sizes[(i / 60) % video_sizes.length];
            System.out.println("CALL toxav_video_send_frame() number " + i + " with " + size[0] + "x" + size[1]);
            MainActivity.toxav_video_send_frame(0, size[0], size[1]);
            MainActivity.toxav_audio_send_frame(0, 1920, 1, 48000);
            Thread.sleep(40);
        }
        messages.clear();
        MainActivity.tox_friend_send_message(0, 0, "how many frames?");
        String answer = wait_for(messages, "the number of frames");
        System.out.println("Bob got: " + answer);
        HardTests.check(!answer.contains("video 0 "), "no video arrived: " + answer);
        HardTests.check(!answer.contains("audio 0"), "no audio arrived: " + answer);

        System.out.println("CALL tox_kill() in the middle of the call");
        stop_alice_and_bob();
    }

    private static void start_alice_and_bob() throws Exception
    {
        File id_file = new File(HardTestTox.new_data_dir(), "bob_tox_id.txt");
        bob = new ProcessBuilder(System.getProperty("java.home") + "/bin/java",
                "-Djava.library.path=" + System.getProperty("java.library.path"),
                "-Djava.io.tmpdir=" + System.getProperty("java.io.tmpdir"),
                "-cp", System.getProperty("java.class.path"),
                "HardTests", "HardTestEchoClient", "run", id_file.getPath())
                .redirectErrorStream(true)
                .redirectOutput(new File(id_file.getPath() + ".log"))
                .start();
        System.out.println("the output of Bob is in " + id_file.getPath() + ".log");
        wait_until("Bob has started", id_file::exists);

        MainActivity.test_callbacks = new AliceCallbacks();
        HardTestTox.start(HardTestTox.new_data_dir(), true);
        String bobs_tox_id = new String(Files.readAllBytes(id_file.toPath()), "UTF-8");
        HardTests.check(MainActivity.tox_friend_add(bobs_tox_id, "hello") == 0, "could not add Bob");

        loop_thread = new Thread(TestHardTwoClients::run_tox_loop);
        loop_thread.start();
        wait_until("Bob is online", () -> friend_is_online);
    }

    private static void run_tox_loop()
    {
        while (!stop_loop)
        {
            MainActivity.tox_iterate();
            Runnable work = work_for_tox_loop.poll();
            if (work != null)
            {
                work.run();
            }
            try
            {
                Thread.sleep(2);
            }
            catch (InterruptedException e)
            {
                return;
            }
        }
    }

    private static void stop_alice_and_bob() throws Exception
    {
        HardTests.check(bob.isAlive(), "Bob has crashed");
        stop_loop = true;
        loop_thread.join();
        MainActivity.tox_kill();
        bob.destroyForcibly();
        bob.waitFor();
    }

    private static void check_that_bob_still_answers() throws Exception
    {
        messages.clear();
        wait_until("the last message is sent", () -> MainActivity.tox_friend_send_message(0, 0, "still there?") >= 0);
        String answer;
        do
        {
            // checksums of files that were ready before they were stopped can come first
            answer = wait_for(messages, "the last answer of Bob");
        }
        while (!answer.equals("still there?"));
    }

    private static long send_file(byte[] content, String name) throws Exception
    {
        System.out.println("CALL tox_file_send() " + name.length() + " chars name, " + content.length + " bytes");
        ByteBuffer file_id = ByteBuffer.allocateDirect(32);
        file_id.put(random_bytes(new Random(), 32));
        long name_bytes = name.getBytes("UTF-8").length;
        BlockingQueue<Long> result = new LinkedBlockingQueue<>();
        // HINT: done by the Tox loop itself. So Tox can not ask for the first
        //       part of the file before the content is in the list
        work_for_tox_loop.add(() ->
        {
            long new_file_number = MainActivity.tox_file_send(0, 0, content.length, file_id, name, name_bytes);
            files_to_send.put(new_file_number, content);
            result.add(new_file_number);
        });
        long file_number = wait_for(result, "the file number");
        HardTests.check(file_number >= 0, "could not send the file: " + file_number);
        return file_number;
    }

    private static <T> T wait_for(BlockingQueue<T> queue, String what) throws Exception
    {
        T result = queue.poll(MAX_WAIT_SECONDS, TimeUnit.SECONDS);
        HardTests.check(result != null, "waited too long for " + what + (bob.isAlive() ? "" : ", Bob has crashed"));
        return result;
    }

    private static void wait_until(String what, Condition condition) throws Exception
    {
        long end_time = System.currentTimeMillis() + (MAX_WAIT_SECONDS * 1000L);
        while (!condition.is_true())
        {
            HardTests.check(System.currentTimeMillis() < end_time, "waited too long: " + what + (bob.isAlive() ? "" : ", Bob has crashed"));
            Thread.sleep(5);
        }
    }

    private static byte[] random_bytes(Random random, int size)
    {
        byte[] bytes = new byte[size];
        random.nextBytes(bytes);
        return bytes;
    }

    /**
     * A text with letters, umlauts, Chinese signs and emojis, as long as possible for max_bytes.
     */
    private static String random_text(Random random, int max_bytes)
    {
        String[] signs = {"a", "Z", " ", "\u00E4", "\u6211", "\uD83D\uDE00"};
        int[] sign_bytes = {1, 1, 1, 2, 3, 4};
        StringBuilder text = new StringBuilder();
        int used_bytes = 0;
        while (used_bytes < max_bytes)
        {
            int choice = random.nextInt(signs.length);
            if ((used_bytes + sign_bytes[choice]) > max_bytes)
            {
                choice = 0;
            }
            text.append(signs[choice]);
            used_bytes += sign_bytes[choice];
        }
        return text.toString();
    }
}
