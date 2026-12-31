import java.io.BufferedReader;
import java.io.File;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Tests that try to break the JNI library.
 *
 * Every test runs in its own Java process. If the library crashes, then only
 * this process ends. It is one [FAIL] line here, and all other tests still run.
 *
 *     make hard                          run all, with the normal library
 *     make hard_asan                     run all, with the library that checks every memory access
 *     make hard HARD_FILTER=BadInput     run only the tests with this text in the name
 *
 * How to add a test: write a "public static void run_something()" in one of
 * the TestHard*.java files, and add it to the list in make_test_list().
 */
public class HardTests
{
    private static final int TEST_TIMEOUT_SECONDS = 180;
    // a test ends with this exit code if it has found an error by itself
    private static final int EXIT_CODE_TEST_FAILED = 3;

    private static final String GREEN = "\u001B[32m";
    private static final String RED = "\u001B[31m";
    private static final String NO_COLOR = "\u001B[0m";

    private static int passed = 0;
    private static final List<String> failed_tests = new ArrayList<>();

    /**
     * One test: the function "function_name" in the class "class_name".
     * The parameter can be empty.
     */
    private static class HardTest
    {
        final String class_name;
        final String function_name;
        final String parameter;

        HardTest(String class_name, String function_name, String parameter)
        {
            this.class_name = class_name;
            this.function_name = function_name;
            this.parameter = parameter;
        }

        String name()
        {
            return (class_name + "." + function_name + " " + parameter).trim();
        }
    }

    public static void main(String[] args) throws Exception
    {
        if (args.length == 3)
        {
            run_one_test_in_this_process(args[0], args[1], args[2]);
        }
        else
        {
            run_all_tests(args.length == 1 ? args[0] : "");
        }
    }

    private static List<HardTest> make_test_list()
    {
        List<HardTest> tests = new ArrayList<>();
        for (String native_function : TestHardBadInput.functions_to_test())
        {
            tests.add(new HardTest("TestHardBadInput", "run_before_init", native_function));
            tests.add(new HardTest("TestHardBadInput", "run_after_init", native_function));
        }

        for (String function : new String[]{"run_start_and_stop_often", "run_stop_without_start", "run_stop_two_times",
                "run_stop_while_other_threads_ask", "run_start_with_ipv6", "run_start_with_missing_directory",
                "run_start_with_very_long_directory"})
        {
            tests.add(new HardTest("TestHardLifecycle", function, ""));
        }
        for (String kind : new String[]{"empty", "cut", "random_bytes", "one_wrong_bit"})
        {
            tests.add(new HardTest("TestHardLifecycle", "run_broken_save_file", kind));
        }

        for (String function : new String[]{"run_group_list", "run_conference_list", "run_friend_list",
                "run_own_name", "run_change_buffers"})
        {
            tests.add(new HardTest("TestHardThreads", function, ""));
        }

        tests.add(new HardTest("TestHardCodecs", "run_audio", ""));
        tests.add(new HardTest("TestHardCodecs", "run_video", ""));
        for (String color_format : new String[]{"yuv420p", "yuv422p", "yuv444p"})
        {
            tests.add(new HardTest("TestHardCodecs", "run_video_color_format", color_format));
        }
        for (String kind : new String[]{"video_decode", "video_encode", "audio_decode", "audio_encode"})
        {
            tests.add(new HardTest("TestHardCodecs", "run_memory", kind));
        }

        for (String function : new String[]{"run_messages", "run_messages_v2", "run_messages_v3", "run_packets", "run_files", "run_group", "run_call"})
        {
            tests.add(new HardTest("TestHardTwoClients", function, ""));
        }
        return tests;
    }

    private static void run_all_tests(String filter) throws Exception
    {
        File output_dir = new File("hard_test_output");
        File temp_dir = new File(output_dir, "tmp");
        temp_dir.mkdirs();

        List<HardTest> normal_tests = new ArrayList<>();
        List<HardTest> two_clients_tests = new ArrayList<>();
        for (HardTest test : make_test_list())
        {
            if (!test.name().contains(filter))
            {
                continue;
            }
            if (test.class_name.equals("TestHardTwoClients"))
            {
                two_clients_tests.add(test);
            }
            else
            {
                normal_tests.add(test);
            }
        }
        run_tests(normal_tests, Runtime.getRuntime().availableProcessors(), output_dir);
        // HINT: one after the other. At the same time the clients of different tests would find each
        //       other, and lose their connection when the other test ends
        run_tests(two_clients_tests, 1, output_dir);

        System.out.println("\n========================================");
        System.out.println(" HARD TEST SUMMARY");
        System.out.println("========================================");
        for (String failed_test : failed_tests)
        {
            System.out.println(RED + "[FAIL] " + NO_COLOR + failed_test);
        }
        System.out.println("Passed: " + passed);
        System.out.println("Failed: " + failed_tests.size());
        System.out.println("The full output of every test is in " + output_dir.getPath() + "/");
        if ((passed == 0) || (!failed_tests.isEmpty()))
        {
            System.exit(1);
        }
    }

    /**
     * Runs all these tests, "how_many_at_once" at the same time, and waits until they are done.
     */
    private static void run_tests(List<HardTest> tests, int how_many_at_once, File output_dir) throws Exception
    {
        ExecutorService workers = Executors.newFixedThreadPool(how_many_at_once);
        for (HardTest test : tests)
        {
            workers.execute(() -> run_in_new_process(test, output_dir));
        }
        workers.shutdown();
        workers.awaitTermination(2, TimeUnit.HOURS);
    }

    private static void run_in_new_process(HardTest test, File output_dir)
    {
        File output_file = new File(output_dir, test.name().replace(' ', '_') + ".txt");
        String problem;
        try
        {
            List<String> command = new ArrayList<>();
            command.add(System.getProperty("java.home") + "/bin/java");
            command.add("-Djava.library.path=" + System.getProperty("java.library.path"));
            command.add("-Djava.io.tmpdir=" + new File(output_dir, "tmp").getAbsolutePath());
            command.add("-Xmx256m");
            // more checks of what the library does with Java objects
            command.add("-Xcheck:jni");
            command.add("-XX:ErrorFile=" + output_dir.getPath() + "/hs_err_%p.log");
            command.add("-cp");
            command.add(System.getProperty("java.class.path"));
            command.add("HardTests");
            command.add(test.class_name);
            command.add(test.function_name);
            command.add(test.parameter);

            Process process = new ProcessBuilder(command)
                    .redirectErrorStream(true)
                    .redirectOutput(output_file)
                    .start();
            boolean has_ended = process.waitFor(TEST_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!has_ended)
            {
                process.destroyForcibly();
                process.waitFor();
            }
            problem = find_problem(has_ended, has_ended ? process.exitValue() : -1, output_file);
        }
        catch (Exception e)
        {
            problem = "could not run the test: " + e;
        }
        print_result(test, problem);
    }

    /**
     * Returns null if the test was good.
     */
    private static String find_problem(boolean has_ended, int exit_code, File output_file) throws Exception
    {
        String last_call = "";
        String memory_error = null;
        String test_error = null;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                Files.newInputStream(output_file.toPath()), StandardCharsets.UTF_8)))
        {
            String line;
            while ((line = reader.readLine()) != null)
            {
                if (line.startsWith("CALL "))
                {
                    last_call = line;
                }
                else if (line.startsWith("TEST_ERROR ") && (test_error == null))
                {
                    test_error = line;
                }
                else if (line.contains("ERROR: AddressSanitizer") && (memory_error == null))
                {
                    memory_error = line.replaceAll("^=+[0-9]+=+", "") + " at " + last_call;
                }
            }
        }

        if (memory_error != null)
        {
            return memory_error;
        }
        if (!has_ended)
        {
            return "hangs at " + last_call;
        }
        if (exit_code == EXIT_CODE_TEST_FAILED)
        {
            return test_error;
        }
        if (exit_code != 0)
        {
            return "crash (exit code " + exit_code + ") at " + last_call;
        }
        return null;
    }

    private static synchronized void print_result(HardTest test, String problem)
    {
        if (problem == null)
        {
            passed++;
            System.out.println(GREEN + "[PASS] " + NO_COLOR + test.name());
        }
        else
        {
            failed_tests.add(test.name() + ": " + problem);
            System.out.println(RED + "[FAIL] " + NO_COLOR + test.name() + ": " + problem);
        }
    }

    private static void run_one_test_in_this_process(String class_name, String function_name, String parameter)
    {
        try
        {
            // write every line at once, so the last line is not lost in a crash
            System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, "UTF-8"));
            System.loadLibrary("jni-c-toxcore");
            Method function = Class.forName(class_name).getMethod(function_name, String.class);
            function.invoke(null, parameter);
        }
        catch (Throwable t)
        {
            Throwable cause = (t.getCause() != null) ? t.getCause() : t;
            System.out.println("TEST_ERROR " + cause);
            cause.printStackTrace();
            System.out.flush();
            // HINT: halt() and not exit(), so threads of the library can not hang the end
            Runtime.getRuntime().halt(EXIT_CODE_TEST_FAILED);
        }
        System.out.flush();
        Runtime.getRuntime().halt(0);
    }

    /**
     * The hard tests call this to check a result.
     */
    public static void check(boolean is_good, String what)
    {
        if (!is_good)
        {
            throw new IllegalStateException(what);
        }
    }
}
