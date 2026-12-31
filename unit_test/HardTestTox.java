import com.zoffcc.applications.trifa.MainActivity;
import java.io.File;
import java.nio.ByteBuffer;
import java.nio.file.Files;

/**
 * Starts and stops Tox for the hard tests.
 */
public class HardTestTox
{
    public static final String PASSWORD_HASH = "!00100000002200000000000000003300000000000000000aa000000xff0000$";

    // the app uses mono for the sound in groups
    public static final int AUDIO_CHANNELS = 1;

    public static final int MESSAGE_ID_BYTES = 32;
    public static final int MAX_MESSAGE_V2_BYTES = 4096;
    public static final int MAX_MESSAGE_V3_BYTES = 1334;
    // HINT: this must be the same size as in the app (TOX_MAX_FILETRANSFER_SIZE_MSGV2 in ToxVars.java)
    private static final int RAW_MESSAGE_V2_BUFFER_BYTES = MAX_MESSAGE_V2_BYTES + 32 + 4 + 2 + 1;
    // tox_util_friend_send_message_v2() gives back this number if the message was sent
    private static final long MESSAGE_V2_SENT_OK = -9999;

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

    /**
     * Sends a MessageV2 with the same buffers as the app (HelperMessage.tox_friend_send_message_wrapper).
     * The new message id is written into "message_id". Returns false if it could not be sent.
     */
    public static boolean send_message_v2(long friend_number, String text, byte[] message_id)
    {
        ByteBuffer raw_message = ByteBuffer.allocateDirect(RAW_MESSAGE_V2_BUFFER_BYTES);
        ByteBuffer raw_message_length = ByteBuffer.allocateDirect(2);
        ByteBuffer message_id_buffer = ByteBuffer.allocateDirect(MESSAGE_ID_BYTES);
        long now_seconds = System.currentTimeMillis() / 1000;
        long result = MainActivity.tox_util_friend_send_message_v2(friend_number, 0, now_seconds, text,
                text.length(), raw_message, raw_message_length, message_id_buffer);
        message_id_buffer.get(message_id);
        return result == MESSAGE_V2_SENT_OK;
    }

    /**
     * Sends a MessageV3 with this message id. Returns false if it could not be sent.
     */
    public static boolean send_message_v3(long friend_number, String text, byte[] message_id, long time_seconds)
    {
        ByteBuffer message_id_buffer = ByteBuffer.allocateDirect(MESSAGE_ID_BYTES);
        message_id_buffer.put(message_id);
        return MainActivity.tox_messagev3_friend_send_message(friend_number, 0, text, message_id_buffer, time_seconds) >= 0;
    }
}
