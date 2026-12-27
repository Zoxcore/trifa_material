import com.zoffcc.applications.trifa.MainActivity;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * HARD TEST: many threads use the library at the same time. While some
 * threads read lists, other threads make them longer and shorter.
 */
public class TestHardThreads
{
    private static final int TEST_SECONDS = 20;

    // the first error of any thread
    private static volatile Throwable thread_error = null;

    private interface Work
    {
        void run(Random random) throws Exception;
    }

    public static void run_group_list(String unused) throws Exception
    {
        start_tox();
        Work change = random ->
        {
            long group = MainActivity.tox_group_new(1, "group", "me");
            MainActivity.tox_group_leave(group, "bye");
        };
        Work read = random ->
        {
            MainActivity.tox_group_get_grouplist();
            MainActivity.tox_group_get_peerlist(random.nextInt(4));
            MainActivity.tox_group_get_name(random.nextInt(4));
        };
        run_at_the_same_time("tox_group_get_grouplist() while groups are added", change, change, read, read, read);
    }

    public static void run_conference_list(String unused) throws Exception
    {
        start_tox();
        Work change = random ->
        {
            int conference = MainActivity.tox_conference_new();
            MainActivity.tox_conference_set_title(conference, "title");
            MainActivity.tox_conference_delete(conference);
        };
        Work read = random ->
        {
            MainActivity.tox_conference_get_chatlist();
            MainActivity.tox_conference_get_title(random.nextInt(4));
            MainActivity.tox_conference_peer_get_name(random.nextInt(4), 0);
        };
        run_at_the_same_time("tox_conference_get_chatlist() while conferences are added", change, change, read, read, read);
    }

    public static void run_friend_list(String unused) throws Exception
    {
        start_tox();
        Work change = random ->
        {
            long friend = MainActivity.tox_friend_add_norequest(random_public_key(random));
            MainActivity.tox_friend_delete(friend);
        };
        Work read = random ->
        {
            MainActivity.tox_self_get_friend_list();
            MainActivity.tox_friend_get_name(random.nextInt(4));
            MainActivity.tox_friend_get_public_key(random.nextInt(4));
        };
        run_at_the_same_time("tox_self_get_friend_list() while friends are added", change, change, read, read, read);
    }

    /**
     * Name and status are changed with different lengths while they are read.
     */
    public static void run_own_name(String unused) throws Exception
    {
        start_tox();
        Work change = random ->
        {
            MainActivity.tox_self_set_name("n".repeat(random.nextInt(128)));
            MainActivity.tox_self_set_status_message("s".repeat(random.nextInt(1007)));
        };
        Work read = random ->
        {
            check_same_letters(MainActivity.tox_self_get_name(), 'n');
            check_same_letters(MainActivity.tox_self_get_status_message(), 's');
        };
        run_at_the_same_time("tox_self_get_name() while the name changes", change, change, read, read, read);
    }

    /**
     * The app sets new video and audio buffers in a call while frames are sent.
     */
    public static void run_change_buffers(String unused) throws Exception
    {
        start_tox();
        ByteBuffer small_buffer = ByteBuffer.allocateDirect(320 * 240 * 3 / 2);
        ByteBuffer big_buffer = ByteBuffer.allocateDirect(1920 * 1080 * 3 / 2);
        Work change = random ->
        {
            boolean use_big = random.nextBoolean();
            ByteBuffer buffer = use_big ? big_buffer : small_buffer;
            MainActivity.set_JNI_video_buffer2(buffer, use_big ? 1920 : 320, use_big ? 1080 : 240);
            MainActivity.set_JNI_audio_buffer(buffer);
            MainActivity.set_JNI_audio_buffer2(buffer);
            MainActivity.set_call_slot(0, random.nextInt(4) - 1);
        };
        Work use = random ->
        {
            MainActivity.toxav_video_send_frame(0, 320, 240);
            MainActivity.toxav_audio_send_frame(0, 960, 1, 48000);
            MainActivity.jni_iterate_videocall_audio(20, 20, 1, 48000, 1);
            MainActivity.jni_iterate_group_audio(20, 20);
        };
        run_at_the_same_time("sending frames while the buffers change", change, change, use, use);
    }

    private static void start_tox() throws Exception
    {
        HardTestTox.start(HardTestTox.new_data_dir(), false);
        MainActivity.tox_friend_add_norequest(random_public_key(new Random(5)));
    }

    /**
     * Runs every work in its own thread, again and again, and the Tox loop together with them.
     */
    private static void run_at_the_same_time(String description, Work... works) throws Exception
    {
        System.out.println("CALL " + description);
        long end_time = System.currentTimeMillis() + (TEST_SECONDS * 1000L);
        List<Thread> threads = new ArrayList<>();
        for (int i = 0; i < works.length; i++)
        {
            Work work = works[i];
            Random random = new Random(i);
            threads.add(new Thread(() -> repeat_work(work, random, end_time)));
        }
        threads.add(new Thread(() -> repeat_work(random -> MainActivity.tox_iterate(), new Random(), end_time)));

        for (Thread thread : threads)
        {
            thread.start();
        }
        for (Thread thread : threads)
        {
            thread.join();
        }
        if (thread_error != null)
        {
            throw new IllegalStateException(thread_error);
        }
        MainActivity.tox_kill();
    }

    private static void repeat_work(Work work, Random random, long end_time)
    {
        try
        {
            while ((System.currentTimeMillis() < end_time) && (thread_error == null))
            {
                work.run(random);
            }
        }
        catch (Throwable t)
        {
            thread_error = t;
        }
    }

    private static void check_same_letters(String text, char letter)
    {
        for (int i = 0; i < text.length(); i++)
        {
            HardTests.check(text.charAt(i) == letter, "wrong letter in the text at position " + i + ": " + (int) text.charAt(i));
        }
    }

    private static String random_public_key(Random random)
    {
        StringBuilder key = new StringBuilder();
        for (int i = 0; i < 64; i++)
        {
            key.append("0123456789ABCDEF".charAt(random.nextInt(16)));
        }
        // HINT: the last byte of a valid key is always smaller than 0x80
        key.setCharAt(62, '1');
        return key.toString();
    }
}
