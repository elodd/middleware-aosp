package com.example.middleware;

import android.content.ContentResolver;
import android.content.Context;
import android.provider.Settings;

import java.util.regex.Pattern;

/**
 * System service that serves middleware values to permitted apps.
 *
 * <p>Runs inside system_server. Every call checks READ_MIDDLEWARE before it validates the key
 * or reads any value. The permission check and the backend are injected, so the rules can be
 * tested without an Android Context.
 */
public final class MiddlewareService extends IMiddlewareService.Stub {
    /** Protocol version implemented by this service. */
    public static final int VERSION = 1;

    /** Longest key the service accepts. */
    static final int MAX_KEY_LENGTH = 64;

    /** Prefix that keeps middleware keys apart from other Settings.Secure entries. */
    private static final String SETTINGS_PREFIX = "middleware_";

    private static final Pattern KEY_PATTERN = Pattern.compile("[A-Za-z0-9_.]+");

    /** Checks that the caller holds READ_MIDDLEWARE. Throws SecurityException if not. */
    public interface ReadPermission {
        void enforce();
    }

    /** Backend that holds the values. Kept behind one method so it can change. */
    public interface ValueSource {
        /** Returns the stored value for key, or null if none is set. */
        String get(String key);
    }

    private final ReadPermission mPermission;
    private final ValueSource mSource;

    public MiddlewareService(ReadPermission permission, ValueSource source) {
        mPermission = permission;
        mSource = source;
    }

    /** Creates the service for system_server, backed by Settings.Secure. */
    public static MiddlewareService create(Context context) {
        final ContentResolver resolver = context.getContentResolver();
        return new MiddlewareService(
                () -> context.enforceCallingOrSelfPermission(
                        MiddlewareManager.PERMISSION_READ,
                        "getValue requires " + MiddlewareManager.PERMISSION_READ),
                key -> Settings.Secure.getString(resolver, SETTINGS_PREFIX + key));
    }

    @Override
    public int getVersion() {
        return VERSION;
    }

    @Override
    public String getValue(String key) {
        mPermission.enforce();
        validateKey(key);
        return mSource.get(key);
    }

    static void validateKey(String key) {
        if (key == null || key.isEmpty()) {
            throw new IllegalArgumentException("key must be non-empty");
        }
        if (key.length() > MAX_KEY_LENGTH) {
            throw new IllegalArgumentException(
                    "key must be at most " + MAX_KEY_LENGTH + " characters");
        }
        if (!KEY_PATTERN.matcher(key).matches()) {
            throw new IllegalArgumentException(
                    "key may only contain letters, digits, '_' and '.'");
        }
    }
}
