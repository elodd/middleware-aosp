package android.os;

/** Host stub. Mirrors the framework's RemoteException and its rethrow helper. */
public class RemoteException extends Exception {
    private static final long serialVersionUID = 1L;

    public RemoteException() {
        super();
    }

    public RemoteException(String message) {
        super(message);
    }

    /** Same contract as the framework: converts the failure into an unchecked exception. */
    public final RuntimeException rethrowFromSystemServer() {
        return new RuntimeException(this);
    }
}
