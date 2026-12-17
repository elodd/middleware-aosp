package com.example.middleware;

/**
 * Binder contract for the middleware system service.
 * Keep it stable: add methods at the end, never change or reorder existing ones.
 */
interface IMiddlewareService {
    /** Returns the protocol version implemented by the service. */
    int getVersion();

    /**
     * Returns the value stored for key, or null if none is set.
     * Requires com.example.permission.READ_MIDDLEWARE.
     */
    String getValue(String key);
}
