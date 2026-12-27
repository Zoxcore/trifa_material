import com.zoffcc.applications.trifa.MainActivity;
import java.io.File;
import java.nio.file.Files;

/**
 * Starts and stops Tox for the hard tests.
 */
public class HardTestTox
{
    public static final String PASSWORD_HASH = "!00100000002200000000000000003300000000000000000aa000000xff0000$";

    // the app uses mono for the sound in groups
    public static final int AUDIO_CHANNELS = 1;

    /**
     * Makes a new directory for the save file of Tox.
     */
    public static String new_data_dir() throws Exception
    {
        File data_dir = Files.createTempDirectory("trifa_hard_test_").toFile();
        // HINT: HardTests sets the temp directory to hard_test_output/tmp, "make clean" deletes it
        return data_dir.getAbsolutePath();
    }

    /**
     * Starts Tox with the same values as the app (MainActivity.main_init). Only
     * IPv6 is off, so this also works on a computer without IPv6.
     */
    public static void start(String data_dir, boolean find_others_on_this_computer)
    {
        int local_discovery = find_others_on_this_computer ? 1 : 0;
        MainActivity.ngcmidenable(1);
        new MainActivity().init(data_dir, 1, local_discovery, 0, "127.0.0.1", 9050L,
                PASSWORD_HASH, 0, 0, 2500, 30, 64, 48000, AUDIO_CHANNELS);
        MainActivity.init_tox_callbacks();
    }
}
