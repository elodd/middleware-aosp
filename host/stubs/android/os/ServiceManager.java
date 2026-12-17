package android.os;

/**
 * Host stub. There is no service manager on a plain JDK, so lookups return null.
 * On a device the framework class is used instead.
 */
public final class ServiceManager {
    private ServiceManager() {
    }

    public static IBinder getService(String name) {
        return null;
    }

    public static void addService(String name, IBinder service) {
    }
}
