package com.example.middleware;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Interaction tests for {@link MiddlewareService}. The permission check and the value source
 * are recording test doubles, so each test checks which collaborators were called, with what
 * arguments, and which were not called at all.
 */
public class MiddlewareServiceInteractionTest {
    private RecordingPermission mPermission;
    private RecordingSource mSource;
    private MiddlewareService mService;

    @Before
    public void setUp() {
        mPermission = new RecordingPermission();
        mSource = new RecordingSource();
        mService = new MiddlewareService(mPermission, mSource);
    }

    @Test
    public void getValue_checksPermissionOncePerCall() {
        mService.getValue("device.mode");

        assertEquals(1, mPermission.checks);
    }

    @Test
    public void getValue_passesKeyUnchangedToSourceExactlyOnce() {
        mSource.results.put("device.mode", "eco");

        assertEquals("eco", mService.getValue("device.mode"));
        assertEquals(List.of("device.mode"), mSource.keys);
    }

    @Test
    public void getValue_deniedPermission_neverReadsSource() {
        mPermission.denied = true;

        assertThrows(SecurityException.class, () -> mService.getValue("device.mode"));
        assertEquals(0, mSource.keys.size());
    }

    @Test
    public void getValue_invalidKey_neverReadsSourceEvenWhenPermitted() {
        assertThrows(IllegalArgumentException.class, () -> mService.getValue("bad key"));

        assertEquals(0, mSource.keys.size());
    }

    @Test
    public void getValue_returnsSourceValueWithoutChangingIt() {
        mSource.results.put("greeting", "  spaced  ");

        assertEquals("  spaced  ", mService.getValue("greeting"));
    }

    @Test
    public void getValue_returnsEmptyStringAsIs() {
        mSource.results.put("blank", "");

        assertEquals("", mService.getValue("blank"));
    }

    @Test
    public void getValue_propagatesSourceFailure() {
        mSource.failure = new IllegalStateException("store down");

        assertThrows(IllegalStateException.class, () -> mService.getValue("device.mode"));
    }

    @Test
    public void getVersion_doesNotRequirePermissionOrReadSource() {
        assertEquals(MiddlewareService.VERSION, mService.getVersion());

        assertEquals(0, mPermission.checks);
        assertEquals(0, mSource.keys.size());
    }

    /** Permission check that counts calls and can deny them. */
    private static final class RecordingPermission implements MiddlewareService.ReadPermission {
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

    /** Value source that records each key it is asked for and returns canned results. */
    private static final class RecordingSource implements MiddlewareService.ValueSource {
        final List<String> keys = new ArrayList<>();
        final Map<String, String> results = new HashMap<>();
        RuntimeException failure;

        @Override
        public String get(String key) {
            keys.add(key);
            if (failure != null) {
                throw failure;
            }
            return results.get(key);
        }
    }
}
