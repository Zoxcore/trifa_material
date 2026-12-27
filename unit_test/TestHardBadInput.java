import com.zoffcc.applications.trifa.MainActivity;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.TreeMap;

/**
 * HARD TEST: calls every native function with bad values.
 *
 * null, empty and too small buffers, buffers that are not direct, negative and
 * huge numbers, numbers of friends and groups that do not exist, strange texts.
 * The library may return any error code, but it must never crash and never
 * use memory outside of the buffers.
 */
public class TestHardBadInput
{
    // how many calls with random bad values, after each value was used once
    private static final int RANDOM_CALLS = 300;

    // these end the program or need a normal start and stop, see TestHardLifecycle
    private static final List<String> NOT_TESTED_HERE = Arrays.asList("exit", "init", "tox_kill");

    private static final String LONG_HEX = "0123456789ABCDEF".repeat(4);
    private static final Object[] BAD_NUMBERS = {0L, 1L, -1L, 2L, 7L, 65535L, 65536L, 999999L,
            (long) Integer.MAX_VALUE, (long) Integer.MIN_VALUE, 0xFFFFFFFFL, Long.MAX_VALUE, Long.MIN_VALUE};
    private static final Object[] BAD_TEXTS = {null, "", "x", "-1", LONG_HEX, LONG_HEX + "0123456789AB",
            "g".repeat(64), "A".repeat(5000), "\uD83D\uDE00".repeat(700), "\uD83D", "a\u0000b", "%s%n%x"};
    private static final int[] BAD_SIZES = {0, 1, 31, 32, 33, 1372, 1373, 9000};

    // HINT: the library keeps the addresses of some buffers, so Java must not free them while we test
    private static final List<ByteBuffer> buffers_in_use = new ArrayList<>();

    /**
     * The names of all native functions that are tested.
     */
    public static List<String> functions_to_test()
    {
        return new ArrayList<>(native_functions().keySet());
    }

    private static TreeMap<String, Method> native_functions()
    {
        TreeMap<String, Method> functions = new TreeMap<>();
        for (Method function : MainActivity.class.getDeclaredMethods())
        {
            if (Modifier.isNative(function.getModifiers()) && !NOT_TESTED_HERE.contains(function.getName()))
            {
                functions.put(function.getName(), function);
            }
        }
        return functions;
    }

    /**
     * Tox is not started yet, so there is nothing that the function could use.
     */
    public static void run_before_init(String function_name) throws Exception
    {
        call_with_bad_values(function_name);
    }

    /**
     * Tox runs, and friend 0, group 0 and conference 0 exist.
     */
    public static void run_after_init(String function_name) throws Exception
    {
        HardTestTox.start(HardTestTox.new_data_dir(), false);
        MainActivity.tox_friend_add_norequest("1B0C4D11B0F0C9E6BB1D7B5C2B9F0E5D8A3C6F1E2D3B4A5968778695A4B3C2D1");
        MainActivity.tox_group_new(1, "hard test group", "me");
        MainActivity.tox_conference_new();

        call_with_bad_values(function_name);

        // memory that was destroyed before often makes problems only now
        System.out.println("CALL tox_iterate() after all bad calls of " + function_name);
        for (int i = 0; i < 5; i++)
        {
            MainActivity.tox_iterate();
            Thread.sleep(20);
        }
        System.out.println("CALL tox_kill() after all bad calls of " + function_name);
        MainActivity.tox_kill();
    }

    private static void call_with_bad_values(String function_name) throws Exception
    {
        Method function = native_functions().get(function_name);
        Class<?>[] types = function.getParameterTypes();
        // HINT: always the same random values for the same function, so an error can be repeated
        Random random = new Random(function_name.hashCode());

        if (types.length == 0)
        {
            call(function, new Object[0]);
            return;
        }

        // first every bad value once, for one parameter after the other
        for (int parameter = 0; parameter < types.length; parameter++)
        {
            for (Object bad_value : bad_values(types[parameter]))
            {
                Object[] values = new Object[types.length];
                for (int i = 0; i < types.length; i++)
                {
                    values[i] = good_value(types[i]);
                }
                values[parameter] = bad_value;
                call(function, values);
            }
        }

        // then many random mixes
        for (int n = 0; n < RANDOM_CALLS; n++)
        {
            Object[] values = new Object[types.length];
            for (int i = 0; i < types.length; i++)
            {
                List<Object> choices = bad_values(types[i]);
                values[i] = choices.get(random.nextInt(choices.size()));
            }
            call(function, values);
        }
    }

    private static void call(Method function, Object[] values) throws Exception
    {
        StringBuilder text = new StringBuilder("CALL " + function.getName() + "(");
        for (int i = 0; i < values.length; i++)
        {
            text.append((i == 0) ? "" : ", ").append(describe(values[i]));
        }
        // HINT: printed before the call, so we know the bad call if the program crashes in it
        System.out.println(text + ")");
        System.out.flush();
        try
        {
            Object target = Modifier.isStatic(function.getModifiers()) ? null : new MainActivity();
            function.invoke(target, values);
        }
        catch (InvocationTargetException e)
        {
            // a missing function is an error, a Java exception is a good answer to a bad value
            if (e.getCause() instanceof UnsatisfiedLinkError)
            {
                throw new IllegalStateException("not in the library: " + function.getName());
            }
        }
    }

    private static Object good_value(Class<?> type)
    {
        if (type == int.class)
        {
            return 0;
        }
        if (type == long.class)
        {
            return 0L;
        }
        if (type == String.class)
        {
            return LONG_HEX;
        }
        if (type == byte[].class)
        {
            return new byte[9000];
        }
        return new_direct_buffer(9000);
    }

    private static List<Object> bad_values(Class<?> type)
    {
        List<Object> values = new ArrayList<>();
        if ((type == long.class) || (type == int.class))
        {
            for (Object number : BAD_NUMBERS)
            {
                values.add((type == int.class) ? (Object) (int) (long) number : number);
            }
        }
        else if (type == String.class)
        {
            values.addAll(Arrays.asList(BAD_TEXTS));
        }
        else
        {
            values.add(null);
            for (int size : BAD_SIZES)
            {
                values.add((type == byte[].class) ? new byte[size] : new_direct_buffer(size));
            }
            if (type == ByteBuffer.class)
            {
                // not a direct buffer, C can not get the address of it
                values.add(ByteBuffer.allocate(9000));
            }
        }
        return values;
    }

    private static ByteBuffer new_direct_buffer(int size)
    {
        ByteBuffer buffer = ByteBuffer.allocateDirect(size);
        buffers_in_use.add(buffer);
        return buffer;
    }

    private static String describe(Object value)
    {
        if (value instanceof String)
        {
            String text = (String) value;
            return "text with " + text.length() + " chars";
        }
        if (value instanceof byte[])
        {
            return "byte[" + ((byte[]) value).length + "]";
        }
        if (value instanceof ByteBuffer)
        {
            ByteBuffer buffer = (ByteBuffer) value;
            return (buffer.isDirect() ? "buffer[" : "not direct buffer[") + buffer.capacity() + "]";
        }
        return String.valueOf(value);
    }
}
