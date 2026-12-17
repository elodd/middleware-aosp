package com.example.middleware;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import android.os.IBinder;
import android.os.RemoteException;

import org.junit.Before;
import org.junit.Test;

/**
 * Unit tests for the client wrapper. The Binder proxy is a hand-written fake, so no
 * system_server is needed.
 */
public class MiddlewareManagerTest {
    private FakeService mService;
    private MiddlewareManager mManager;

    @Before
    public void setUp() {
        mService = new FakeService();
        mManager = new MiddlewareManager(mService);
    }

    @Test
    public void getVersion_returnsServiceVersion() throws RemoteException {
        mService.version = 7;

        assertEquals(7, mManager.getVersion());
    }

    @Test
    public void getValue_delegatesKeyAndReturnsValue() throws RemoteException {
        mService.value = "eco";

        assertEquals("eco", mManager.getValue("device.mode"));
        assertEquals("device.mode", mService.lastKey);
    }

    @Test
    public void getValue_returnsNullWhenServiceHasNoValue() throws RemoteException {
        mService.value = null;

        assertNull(mManager.getValue("missing"));
    }

    @Test
    public void getValue_propagatesSecurityException() {
        mService.runtimeFailure = new SecurityException("denied");

        assertThrows(SecurityException.class, () -> mManager.getValue("device.mode"));
    }

    @Test
    public void getValue_propagatesIllegalArgumentException() {
        mService.runtimeFailure = new IllegalArgumentException("bad key");

        assertThrows(IllegalArgumentException.class, () -> mManager.getValue("bad key"));
    }

    @Test
    public void getValue_wrapsRemoteExceptionAsRuntimeException() {
        mService.remoteFailure = new RemoteException("binder died");

        assertThrows(RuntimeException.class, () -> mManager.getValue("device.mode"));
    }

    @Test
    public void getVersion_wrapsRemoteExceptionAsRuntimeException() {
        mService.remoteFailure = new RemoteException("binder died");

        assertThrows(RuntimeException.class, () -> mManager.getVersion());
    }

    /** Stands in for the AIDL-generated proxy. Records calls and returns canned results. */
    private static final class FakeService implements IMiddlewareService {
        int version;
        String value;
        String lastKey;
        RemoteException remoteFailure;
        RuntimeException runtimeFailure;

        @Override
        public int getVersion() throws RemoteException {
            if (remoteFailure != null) {
                throw remoteFailure;
            }
            return version;
        }

        @Override
        public String getValue(String key) throws RemoteException {
            lastKey = key;
            if (remoteFailure != null) {
                throw remoteFailure;
            }
            if (runtimeFailure != null) {
                throw runtimeFailure;
            }
            return value;
        }

        @Override
        public IBinder asBinder() {
            return null;
        }
    }
}
