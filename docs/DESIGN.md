# MiddlewareService design for AOSP

## Problem

Apps read the same device value through different, unchecked paths. Each team reimplements the logic, and nothing enforces who may read what.

## Goals

- One versioned Binder API that apps call.
- Access enforced by an Android permission and SELinux.
- Testable on the emulator with no changes to apps.

## Non-goals

- Replacing the HAL.
- Adding a public SDK API. This is a privileged, internal service.

## Architecture

```
Client app (unprivileged)
  calls MiddlewareManager, never Binder
        |
        | Binder call
        v
MiddlewareManager (client wrapper)
  thin wrapper that hides Binder details
        |
        | IPC into system_server
        v
system_server
  MiddlewareService: checks permission, validates input, reads the value
        |
        | reads the value
        v
Backend: Settings.Secure (key prefix "middleware_")
```

Apps never reach the backend directly.

## Interface

`IMiddlewareService.aidl` defines two methods:

- `int getVersion()` returns the protocol version. Clients check it before they call newer methods.
- `String getValue(String key)` returns the stored value, or null if none is set.

The contract is stable. New methods are added at the end. Existing methods never change.

## Service behaviour

For every `getValue` call, the service:

1. Checks that the caller holds `com.example.permission.READ_MIDDLEWARE`. It throws `SecurityException` if not.
2. Validates the key. A key must be non-empty, at most 64 characters, and contain only letters, digits, `_` and `.`. It throws `IllegalArgumentException` otherwise.
3. Reads the value from the backend.

The permission check runs first. A caller without permission learns nothing about key validity, and the backend is never read.

## Backend

The production backend is `Settings.Secure`, read with the key prefix `middleware_`. The prefix keeps middleware keys apart from other secure settings. The backend sits behind one interface, `MiddlewareService.ValueSource`, so it can be replaced without changing the service.

## Security

- **Permission.** `READ_MIDDLEWARE` has protection level `signature|privileged`. Only platform-signed apps and apps in `priv-app` can hold it.
- **SELinux.** The `middleware_service` type is registered in `service_contexts`. Apps may only `find` it through `service_manager`.
- **Input.** Keys are validated before use. The service returns only the value the key names.
- **Callers.** The permission is enforced on the service side with `enforceCallingOrSelfPermission`. The client wrapper's behaviour is never trusted.

## Testing

- **Unit tests.** `MiddlewareServiceTest` runs in the `FrameworksServicesTests` module. It covers the version, value lookup, unknown keys, the permission denial path, the order of checks, and key validation.
- **Presubmit.** A `TEST_MAPPING` file in the service directory runs these tests on changes to that code.
- **Device check.** After boot, `adb shell service check middleware` confirms the service is registered.
- **CTS.** Not needed, because this is an internal service with no public SDK API. Add CTS coverage if a public API is added later.

## Risks and open questions

- **Platform changes.** Each AOSP release can change `SystemServer` and `ServiceManager`. Pin a tag and budget time for upgrades.
- **SELinux.** Most early failures are denied policy. Check `adb logcat` for `avc` entries first.
- **Scope.** Decide who owns the key namespace, and how keys are added or removed.
- **Versioning.** Decide the rule for breaking changes before the first release.
