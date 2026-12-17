package com.example.middleware;

import android.os.Binder;
import android.os.IBinder;
import android.os.IInterface;
import android.os.RemoteException;

/**
 * Host equivalent of the class the AIDL compiler generates from IMiddlewareService.aidl.
 * On a device build, the generated class is used and this file is not compiled.
 * Keep the methods in step with the .aidl file.
 */
public interface IMiddlewareService extends IInterface {
    int getVersion() throws RemoteException;

    String getValue(String key) throws RemoteException;

    /** Base class for local implementations, as the AIDL compiler generates it. */
    abstract class Stub extends Binder implements IMiddlewareService {
        public static IMiddlewareService asInterface(IBinder obj) {
            if (obj == null) {
                return null;
            }
            return (IMiddlewareService) obj;
        }

        @Override
        public IBinder asBinder() {
            return this;
        }
    }
}
