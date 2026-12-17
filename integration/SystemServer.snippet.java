// Add to frameworks/base/services/core/java/com/android/server/SystemServer.java,
// in startOtherServices(), next to the other ServiceManager.addService(...) calls.

import com.example.middleware.MiddlewareManager;
import com.example.middleware.MiddlewareService;

// ...

ServiceManager.addService(MiddlewareManager.SERVICE_NAME, MiddlewareService.create(context));
