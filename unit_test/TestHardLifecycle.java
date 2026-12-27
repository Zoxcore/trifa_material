import com.zoffcc.applications.trifa.MainActivity;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Random;

/**
 * HARD TEST: starting and stopping Tox, also with a broken save file.
 */
public class TestHardLifecycle
{
    /**
     * Starts and stops Tox again and again. It must always be the same user.
     */
    public static void run_start_and_stop_often(String unused) throws Exception
    {
        String data_dir = HardTestTox.new_data_dir();
        String first_tox_id = null;
        for (int i = 0; i < 20; i++)
        {
            System.out.println("CALL init() number " + i);
            HardTestTox.start(data_dir, false);
            String tox_id = MainActivity.get_my_toxid();
            if (first_tox_id == null)
            {
                first_tox_id = tox_id;
                MainActivity.update_savedata_file(HardTestTox.PASSWORD_HASH);
            }
            HardTests.check(first_tox_id.equals(tox_id), "the Tox ID is different after start number " + i);
            MainActivity.tox_iterate();
            System.out.println("CALL tox_kill() number " + i);
            MainActivity.tox_kill();
        }
    }

    public static void run_stop_without_start(String unused)
    {
        System.out.println("CALL tox_kill() without init()");
        MainActivity.tox_kill();
    }

    public static void run_stop_two_times(String unused) throws Exception
    {
        HardTestTox.start(HardTestTox.new_data_dir(), false);
        MainActivity.tox_kill();
        System.out.println("CALL tox_kill() the second time");
        MainActivity.tox_kill();
    }

    /**
     * In the app other threads can still ask for something while Tox is stopped.
     */
    public static void run_stop_while_other_threads_ask(String unused) throws Exception
    {
        for (int round = 0; round < 10; round++)
        {
            HardTestTox.start(HardTestTox.new_data_dir(), false);
            MainActivity.tox_group_new(1, "group", "me");
            boolean[] stop_threads = {false};
            Thread[] threads = new Thread[4];
            for (int i = 0; i < threads.length; i++)
            {
                threads[i] = new Thread(() ->
                {
                    while (!stop_threads[0])
                    {
                        MainActivity.tox_self_get_name();
                        MainActivity.tox_self_get_connection_status();
                        MainActivity.tox_friend_get_connection_status(0);
                        MainActivity.tox_group_is_connected(0);
                        MainActivity.tox_group_get_name(0);
                    }
                });
                threads[i].start();
            }
            Thread.sleep(100);
            System.out.println("CALL tox_kill() while 4 threads ask for names, round " + round);
            MainActivity.tox_kill();
            stop_threads[0] = true;
            for (Thread thread : threads)
            {
                thread.join();
            }
        }
    }

    /**
     * IPv6 is on in the app by default, but not every computer has it.
     */
    public static void run_start_with_ipv6(String unused) throws Exception
    {
        System.out.println("CALL init() with IPv6 on. Computer has IPv6: " + new File("/proc/net/if_inet6").exists());
        new MainActivity().init(HardTestTox.new_data_dir(), 1, 0, 0, "127.0.0.1", 9050L,
                HardTestTox.PASSWORD_HASH, 1, 0, 2500, 30, 64, 48000, 2);
        MainActivity.tox_kill();
    }

    public static void run_start_with_missing_directory(String unused)
    {
        System.out.println("CALL init() with a directory that does not exist");
        HardTestTox.start("/this/directory/does/not/exist", false);
        MainActivity.update_savedata_file(HardTestTox.PASSWORD_HASH);
        MainActivity.tox_kill();
    }

    public static void run_start_with_very_long_directory(String unused)
    {
        System.out.println("CALL init() with a directory name of 5000 chars");
        HardTestTox.start("/tmp/" + "a".repeat(5000), false);
        MainActivity.update_savedata_file(HardTestTox.PASSWORD_HASH);
        MainActivity.tox_kill();
    }

    /**
     * Starts with a broken save file. Tox may start as a new user then, but
     * the program must not crash.
     *
     * kind: "empty", "cut", "random_bytes" or "one_wrong_bit"
     */
    public static void run_broken_save_file(String kind) throws Exception
    {
        String data_dir = HardTestTox.new_data_dir();
        HardTestTox.start(data_dir, false);
        MainActivity.tox_self_set_name("broken save file test");
        MainActivity.tox_group_new(1, "group", "me");
        MainActivity.update_savedata_file(HardTestTox.PASSWORD_HASH);
        MainActivity.tox_kill();
        byte[] good_file = Files.readAllBytes(new File(data_dir, "savedata.tox").toPath());

        Random random = new Random(1);
        if (kind.equals("empty"))
        {
            start_with_save_file("empty", new byte[0]);
        }
        else if (kind.equals("cut"))
        {
            for (int size : new int[]{1, 7, 8, 79, 80, 81, 200, good_file.length / 2, good_file.length - 1})
            {
                start_with_save_file("cut after " + size + " bytes", Arrays.copyOf(good_file, size));
            }
        }
        else if (kind.equals("random_bytes"))
        {
            for (int size : new int[]{1, 80, 1000, 100000})
            {
                byte[] random_file = new byte[size];
                random.nextBytes(random_file);
                start_with_save_file(size + " random bytes", random_file);
            }
        }
        else
        {
            for (int i = 0; i < 4; i++)
            {
                byte[] changed_file = good_file.clone();
                int position = random.nextInt(changed_file.length);
                changed_file[position] ^= (byte) (1 << random.nextInt(8));
                start_with_save_file("one wrong bit in byte " + position, changed_file);
            }
        }
    }

    private static void start_with_save_file(String description, byte[] content) throws Exception
    {
        Path data_dir = new File(HardTestTox.new_data_dir()).toPath();
        Files.write(data_dir.resolve("savedata.tox"), content);
        System.out.println("CALL init() with a save file: " + description);
        HardTestTox.start(data_dir.toString(), false);
        MainActivity.get_my_toxid();
        MainActivity.tox_iterate();
        MainActivity.update_savedata_file(HardTestTox.PASSWORD_HASH);
        MainActivity.tox_kill();
    }
}
