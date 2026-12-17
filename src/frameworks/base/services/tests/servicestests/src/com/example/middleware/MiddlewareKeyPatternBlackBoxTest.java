package com.example.middleware;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;
import org.junit.runners.Parameterized.Parameters;

import java.util.Arrays;
import java.util.Collection;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Black-box test of the key rules, exercised only through the public surface:
 * the public constructor and {@link MiddlewareService#getValue(String)}.
 *
 * <p>The test does not read the private pattern or call the package-private validator.
 * Each row states an input and whether the service must accept it. Accepted keys must reach
 * the value source. Rejected keys must throw before the source is read.
 *
 * <p>The permission check always passes, so these cases exercise key validation only.
 * Permission behaviour is covered in {@link MiddlewareServiceTest}.
 */
@RunWith(Parameterized.class)
public class MiddlewareKeyPatternBlackBoxTest {

    @Parameters(name = "{index}: key=[{0}] accepted={1}")
    public static Collection<Object[]> cases() {
        return Arrays.asList(new Object[][] {
            // Accepted: each allowed character class, alone and in combination.
            {"a", true},
            {"Z", true},
            {"0", true},
            {"_", true},
            {".", true},
            {"device.mode", true},
            {"DEVICE_MODE_2", true},
            {"a.b_C.9", true},
            // Accepted: length boundary. 64 is the maximum.
            {"a".repeat(64), true},

            // Rejected: empty, null and length boundary.
            {"", false},
            {null, false},
            {"a".repeat(65), false},

            // Rejected: characters outside [A-Za-z0-9_.].
            {" ", false},
            {"bad key", false},
            {"dash-key", false},
            {"slash/key", false},
            {"../secrets", false},
            {"tab\tkey", false},
            {"new\nline", false},
            {"caf\u00e9", false},
            {"key;drop", false},
            {"key$", false},
            {"key*", false},
            {"key%20", false},
        });
    }

    private final String mKey;
    private final boolean mAccepted;

    public MiddlewareKeyPatternBlackBoxTest(String key, boolean accepted) {
        mKey = key;
        mAccepted = accepted;
    }

    @Test
    public void getValue_acceptsOrRejectsKeyAsSpecified() {
        AtomicInteger sourceReads = new AtomicInteger();
        MiddlewareService service = new MiddlewareService(() -> { }, key -> {
            sourceReads.incrementAndGet();
            return "value";
        });

        if (mAccepted) {
            assertEquals("value", service.getValue(mKey));
            assertEquals(1, sourceReads.get());
        } else {
            assertThrows(IllegalArgumentException.class, () -> service.getValue(mKey));
            assertEquals(0, sourceReads.get());
        }
    }
}
