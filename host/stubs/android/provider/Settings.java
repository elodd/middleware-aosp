package android.provider;

import android.content.ContentResolver;

/**
 * Host stub. Settings.Secure needs a running device, so reads return null here.
 * The on-device read path must be covered by an on-device test.
 */
public final class Settings {
    private Settings() {
    }

    public static final class Secure {
        private Secure() {
        }

        public static String getString(ContentResolver resolver, String name) {
            return null;
        }
    }
}
