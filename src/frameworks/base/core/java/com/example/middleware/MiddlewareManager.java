package com.example.middleware;

import android.os.IBinder;
import android.os.RemoteException;
import android.os.ServiceManager;

/**
 * Client wrapper for the middleware service. Callers use this instead of raw Binder.
 *
 * @hide ServiceManager is a hidden API, so this class is only usable from platform
 * or privileged code.
 */
public final class MiddlewareManager {
    /** Name under which the service is registered with ServiceManager. */
    public static final String SERVICE_NAME = "middleware";

    /** Permission required to read values. */
    public static final String PERMISSION_READ = "com.example.permission.READ_MIDDLEWARE";

    private final IMiddlewareService mService;

    public MiddlewareManager() {
        this(getServiceOrThrow());
    }

    /** Wraps an existing service proxy. Used by tests and by callers that already hold one. */
    MiddlewareManager(IMiddlewareService service) {
        mService = service;
    }

    private static IMiddlewareService getServiceOrThrow() {
        IBinder binder = ServiceManager.getService(SERVICE_NAME);
        if (binder == null) {
            throw new IllegalStateException("middleware service not available");
        }
        return IMiddlewareService.Stub.asInterface(binder);
    }

    /** Returns the protocol version the service implements. */
    public int getVersion() {
        try {
            return mService.getVersion();
        } catch (RemoteException e) {
            throw e.rethrowFromSystemServer();
        }
    }

    /**
     * Returns the value for key, or null if none is set.
     *
     * @throws SecurityException if the caller does not hold READ_MIDDLEWARE.
     * @throws IllegalArgumentException if key is empty, too long, or contains invalid characters.
     */
    public String getValue(String key) {
        try {
            return mService.getValue(key);
        } catch (RemoteException e) {
            throw e.rethrowFromSystemServer();
        }
    }
}
