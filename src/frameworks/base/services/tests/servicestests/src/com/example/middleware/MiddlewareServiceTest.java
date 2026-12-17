package com.example.middleware;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

/** Unit tests for the service rules, using a fake permission check and a fake value source. */
public class MiddlewareServiceTest {
    private final Map<String, String> mValues = new HashMap<>();
    private final FakePermission mPermission = new FakePermission();
    private int mSourceReads;
    private MiddlewareService mService;

    @Before
    public void setUp() {
        mValues.put("device.mode", "eco");
        mService = new MiddlewareService(mPermission, key -> {
            mSourceReads++;
            return mValues.get(key);
        });
    }

    @Test
    public void getVersion_returnsProtocolVersion() {
        assertEquals(MiddlewareService.VERSION, mService.getVersion());
    }

    @Test
    public void getValue_returnsStoredValue() {
        assertEquals("eco", mService.getValue("device.mode"));
    }

    @Test
    public void getValue_unknownKey_returnsNull() {
        assertNull(mService.getValue("missing"));
    }

    @Test
    public void getValue_withoutPermission_throwsAndNeverReadsSource() {
        mPermission.denied = true;

        assertThrows(SecurityException.class, () -> mService.getValue("device.mode"));
        assertEquals(0, mSourceReads);
    }

    @Test
    public void getValue_withoutPermission_checksPermissionBeforeValidatingKey() {
        mPermission.denied = true;

        assertThrows(SecurityException.class, () -> mService.getValue(null));
    }

    @Test
    public void getValue_rejectsNullAndEmptyKeys() {
        assertThrows(IllegalArgumentException.class, () -> mService.getValue(null));
        assertThrows(IllegalArgumentException.class, () -> mService.getValue(""));
        assertEquals(0, mSourceReads);
    }

    @Test
    public void getValue_rejectsKeysLongerThanMaximum() {
        String tooLong = "a".repeat(MiddlewareService.MAX_KEY_LENGTH + 1);

        assertThrows(IllegalArgumentException.class, () -> mService.getValue(tooLong));
        assertEquals(0, mSourceReads);
    }

    @Test
    public void getValue_acceptsKeyAtMaximumLength() {
        String maxLength = "a".repeat(MiddlewareService.MAX_KEY_LENGTH);

        assertNull(mService.getValue(maxLength));
        assertEquals(1, mSourceReads);
    }

    @Test
    public void getValue_rejectsKeysWithInvalidCharacters() {
        assertThrows(IllegalArgumentException.class, () -> mService.getValue("bad key"));
        assertThrows(IllegalArgumentException.class, () -> mService.getValue("../secrets"));
        assertThrows(IllegalArgumentException.class, () -> mService.getValue("a/b"));
        assertEquals(0, mSourceReads);
    }

    /** Permission check that counts calls and can deny them. */
    private static final class FakePermission implements MiddlewareService.ReadPermission {
        boolean denied;
        int checks;

        @Override
        public void enforce() {
            checks++;
            if (denied) {
                throw new SecurityException("denied");
            }
        }
    }
}
