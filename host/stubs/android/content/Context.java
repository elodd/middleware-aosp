package android.content;

/**
 * Host stub with only the members the middleware code uses.
 * The real Context is abstract and large, so it is not used on the host.
 */
public class Context {
    public ContentResolver getContentResolver() {
        return null;
    }

    public void enforceCallingOrSelfPermission(String permission, String message) {
    }
}
