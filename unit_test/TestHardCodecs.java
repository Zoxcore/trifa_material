import com.zoffcc.applications.trifa.MainActivity;
import java.io.File;
import java.nio.file.Files;
import java.util.Random;

/**
 * HARD TEST: the audio and video codecs for groups. The decoders get their
 * data from other people in the group, so they must survive everything.
 *
 * The buffers have the same sizes as in the app (HelperGeneric.kt).
 */
public class TestHardCodecs
{
    private static final int WIDTH = 480;
    private static final int HEIGHT = 640;
    // the decoder needs some more bytes in every line
    private static final int DECODER_WIDTH = WIDTH + 32;
    private static final int MAX_PACKET_BYTES = 37000;
    private static final int AUDIO_DECODE_BUFFER_BYTES = 20000;

    private static final int MEMORY_TEST_FRAMES = 1500;
    private static final int MAX_MEMORY_GROWTH_MB = 40;

    private static final byte[] decoded_y = new byte[DECODER_WIDTH * HEIGHT];
    private static final byte[] decoded_u = new byte[DECODER_WIDTH * HEIGHT / 4];
    private static final byte[] decoded_v = new byte[DECODER_WIDTH * HEIGHT / 4];
    private static final byte[] decoded_audio = new byte[AUDIO_DECODE_BUFFER_BYTES];

    public static void run_audio(String unused) throws Exception
    {
        HardTestTox.start(HardTestTox.new_data_dir(), false);
        Random random = new Random(1);
        byte[] packet = new byte[MAX_PACKET_BYTES];

        // all lengths that opus allows, in samples for each channel
        for (int samples : new int[]{120, 240, 480, 960, 1920, 2880})
        {
            byte[] sound = new byte[samples * 2 * HardTestTox.AUDIO_CHANNELS];
            random.nextBytes(sound);
            System.out.println("CALL toxav_ngc_audio_encode() with " + samples + " samples");
            int packet_bytes = MainActivity.toxav_ngc_audio_encode(sound, samples, packet);
            HardTests.check(packet_bytes > 0, "could not encode " + samples + " samples");
            System.out.println("CALL toxav_ngc_audio_decode() with " + samples + " samples");
            int decoded_samples = MainActivity.toxav_ngc_audio_decode(packet, packet_bytes, decoded_audio);
            HardTests.check(decoded_samples == samples, "sent " + samples + " samples but got " + decoded_samples);
        }

        for (int i = 0; i < 20000; i++)
        {
            byte[] bad_packet = new byte[1 + random.nextInt(1400)];
            random.nextBytes(bad_packet);
            System.out.println("CALL toxav_ngc_audio_decode() random packet " + i + " with " + bad_packet.length + " bytes");
            MainActivity.toxav_ngc_audio_decode(bad_packet, bad_packet.length, decoded_audio);
        }
        MainActivity.tox_kill();
    }

    public static void run_video(String unused) throws Exception
    {
        HardTestTox.start(HardTestTox.new_data_dir(), false);
        Random random = new Random(1);
        int good_frames = 0;

        for (int i = 0; i < 60; i++)
        {
            byte[] packet = encode_gray_frame(100 + i);
            if (packet == null)
            {
                continue;
            }
            System.out.println("CALL toxav_ngc_video_decode() good frame " + i);
            int line_bytes = decode(packet, packet.length);
            if (line_bytes > 0)
            {
                good_frames++;
                int gray = decoded_y[(HEIGHT / 2) * line_bytes + WIDTH / 2] & 0xFF;
                HardTests.check((gray > 80) && (gray < 180), "frame " + i + " has the wrong brightness " + gray);
            }
        }
        HardTests.check(good_frames > 30, "only " + good_frames + " of 60 frames came back");

        for (int i = 0; i < 1000; i++)
        {
            byte[] packet = encode_gray_frame(random.nextInt(256));
            if (packet == null)
            {
                continue;
            }
            // some wrong bytes, and sometimes only a part of the packet
            for (int n = 0; n < 5; n++)
            {
                packet[random.nextInt(packet.length)] = (byte) random.nextInt(256);
            }
            int used_bytes = random.nextBoolean() ? packet.length : 1 + random.nextInt(packet.length);
            System.out.println("CALL toxav_ngc_video_decode() damaged frame " + i + " with " + used_bytes + " bytes");
            decode(packet, used_bytes);
        }
        MainActivity.tox_kill();
    }

    /**
     * A normal frame has the color format 4:2:0. In the other formats the color
     * part is bigger, and it must not be written behind the end of our buffers.
     *
     * The files were made with:
     * ffmpeg -f lavfi -i testsrc=size=480x640:rate=10 -frames:v 1 -pix_fmt yuv444p
     *        -c:v libx264 -preset veryslow -crf 51 frame_yuv444p.h264
     */
    public static void run_video_color_format(String color_format) throws Exception
    {
        HardTestTox.start(HardTestTox.new_data_dir(), false);
        byte[] packet = Files.readAllBytes(new File("test_data/frame_" + color_format + ".h264").toPath());
        for (int i = 0; i < 20; i++)
        {
            System.out.println("CALL toxav_ngc_video_decode() with the color format " + color_format);
            int line_bytes = decode(packet, packet.length);
            System.out.println("result: " + line_bytes);
        }
        // memory that was destroyed before often makes problems only now
        System.out.println("CALL System.gc() after frames with the color format " + color_format);
        System.gc();
        System.out.println("CALL tox_kill() after frames with the color format " + color_format);
        MainActivity.tox_kill();
    }

    /**
     * Decodes and encodes many frames. The memory of the process must not grow all the time.
     *
     * kind: "video_decode", "video_encode", "audio_decode" or "audio_encode"
     */
    public static void run_memory(String kind) throws Exception
    {
        HardTestTox.start(HardTestTox.new_data_dir(), false);
        byte[] video_packet = Files.readAllBytes(new File("test_data/frame_yuv420p.h264").toPath());
        byte[] sound = new byte[1920 * 2 * HardTestTox.AUDIO_CHANNELS];
        byte[] audio_packet = new byte[MAX_PACKET_BYTES];
        int audio_packet_bytes = MainActivity.toxav_ngc_audio_encode(sound, 1920, audio_packet);

        long memory_at_start_mb = 0;
        for (int i = 0; i < MEMORY_TEST_FRAMES; i++)
        {
            if (kind.equals("video_decode"))
            {
                decode(video_packet, video_packet.length);
            }
            else if (kind.equals("video_encode"))
            {
                encode_gray_frame(i % 256);
            }
            else if (kind.equals("audio_decode"))
            {
                MainActivity.toxav_ngc_audio_decode(audio_packet, audio_packet_bytes, decoded_audio);
            }
            else
            {
                MainActivity.toxav_ngc_audio_encode(sound, 1920, audio_packet);
            }

            if (i == 100)
            {
                // everything that is only needed once is in memory now
                memory_at_start_mb = used_memory_mb();
            }
        }
        long grown_mb = used_memory_mb() - memory_at_start_mb;
        System.out.println(kind + ": the memory has grown by " + grown_mb + " MB");
        HardTests.check(grown_mb < MAX_MEMORY_GROWTH_MB,
                "memory leak: " + grown_mb + " MB more after " + MEMORY_TEST_FRAMES + " frames");
        MainActivity.tox_kill();
    }

    /**
     * The memory of the whole process, with the memory that the library uses. Only for Linux.
     */
    private static long used_memory_mb() throws Exception
    {
        System.gc();
        for (String line : Files.readAllLines(new File("/proc/self/status").toPath()))
        {
            if (line.startsWith("VmRSS:"))
            {
                return Long.parseLong(line.replaceAll("[^0-9]", "")) / 1024;
            }
        }
        throw new IllegalStateException("could not read the used memory");
    }

    private static byte[] encode_gray_frame(int gray)
    {
        byte[] y = new byte[WIDTH * HEIGHT];
        byte[] color = new byte[WIDTH * HEIGHT / 4];
        java.util.Arrays.fill(y, (byte) gray);
        java.util.Arrays.fill(color, (byte) 128);
        byte[] packet = new byte[MAX_PACKET_BYTES];
        System.out.println("CALL toxav_ngc_video_encode()");
        int packet_bytes = MainActivity.toxav_ngc_video_encode(500, 40, WIDTH, HEIGHT,
                y, y.length, color, color.length, color, color.length, packet);
        return (packet_bytes > 0) ? java.util.Arrays.copyOf(packet, packet_bytes) : null;
    }

    private static int decode(byte[] packet, int used_bytes)
    {
        return MainActivity.toxav_ngc_video_decode(packet, used_bytes, DECODER_WIDTH, HEIGHT,
                decoded_y, decoded_u, decoded_v, 0);
    }
}
