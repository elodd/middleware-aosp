# MiddlewareService for AOSP

A privileged system service that gives permitted apps one versioned, permission-checked API to read a device value. It runs in `system_server`, and apps reach it through a client wrapper over Binder.

The design is in [docs/DESIGN.md](docs/DESIGN.md). The full AOSP build and test steps are in [docs/BUILD_AND_TEST.md](docs/BUILD_AND_TEST.md).

## Structure

```
middleware-aosp/
├── .gitignore
├── README.md
├── docs/
│   ├── DESIGN.md                  design: problem, architecture, security, testing
│   └── BUILD_AND_TEST.md          steps to fetch AOSP, build, test and run
├── host/
│   ├── run-host-tests.sh          builds and runs the unit tests on a plain JDK
│   ├── check-aosp-tree.sh         checks an AOSP checkout before you build
│   └── stubs/                     minimal Android classes for host builds only
├── integration/                   edits to apply by hand (not copied into the tree)
│   ├── AndroidManifest.snippet.xml      permission declaration
│   ├── SystemServer.snippet.java        service registration
│   └── service_contexts.snippet         line to add to service_contexts
└── src/                           files in the same layout as the AOSP tree
    ├── frameworks/base/
    │   ├── core/java/com/example/middleware/
    │   │   ├── IMiddlewareService.aidl   Binder contract
    │   │   └── MiddlewareManager.java    client wrapper, constants
    │   └── services/
    │       ├── core/java/com/example/middleware/
    │       │   ├── MiddlewareService.java   service, runs in system_server
    │       │   └── TEST_MAPPING             presubmit registration
    │       └── tests/servicestests/src/com/example/middleware/
    │           ├── MiddlewareServiceTest.java              service rules, fakes
    │           ├── MiddlewareServiceInteractionTest.java   collaborator calls, recording doubles
    │           ├── MiddlewareManagerTest.java              client wrapper, fake Binder proxy
    │           └── MiddlewareKeyPatternBlackBoxTest.java   key rules, black-box
    └── system/sepolicy/private/
        └── middleware.te                    service type and app access
```

## Run the unit tests on your machine

This needs only a JDK 17 or newer and JUnit 4 with Hamcrest. It does not need an AOSP checkout.

```
bash host/run-host-tests.sh
```

The script compiles the production code against the stubs in `host/stubs`, compiles the tests, and runs them with JUnit. The last line reads `OK (48 tests)` when everything passes.

If the script cannot find the JUnit jars, set them yourself:

```
JUNIT_JAR=/path/to/junit-4.13.2.jar HAMCREST_JAR=/path/to/hamcrest-core-1.3.jar bash host/run-host-tests.sh
```

The stubs cover only what this code uses. Settings reads, the real service manager, and real Binder behaviour are not tested on the host. Those are covered by the on-device steps below.

## Build and run in AOSP

AOSP (the Android Open Source Project) is Google's open-source Android codebase. Its code is hosted on Google's Git servers at `android.googlesource.com`. The entry point is the `platform/manifest` repository, which lists the other repositories and the release tags. The `repo` tool uses it to fetch them all. The paths in `src/` follow this tree: `frameworks/base` holds the framework code, and `system/sepolicy` holds the SELinux policy. Release tags are listed at source.android.com.

The target is the Cuttlefish virtual phone, so no physical device is needed.

### 1. Prepare the tree

1. Check out AOSP at a pinned tag, such as `android-15.0.0_r<n>`:

   ```
   mkdir aosp && cd aosp
   repo init -u https://android.googlesource.com/platform/manifest -b android-15.0.0_r<n>
   repo sync -j8
   ```

2. Copy the contents of `src/` into the root of the tree. The paths already match the layout. Do not copy `host/` or `integration/`.
3. Apply the integration changes by hand, using the files in `integration/`:
   - Add `AndroidManifest.snippet.xml` inside `<manifest>` in `frameworks/base/core/res/AndroidManifest.xml`.
   - Add the `addService` line from `SystemServer.snippet.java` in `startOtherServices()` in `frameworks/base/services/core/java/com/android/server/SystemServer.java`.
   - Add the line from `service_contexts.snippet` to `system/sepolicy/private/service_contexts`.
4. Run `bash host/check-aosp-tree.sh /path/to/aosp`. It checks the anchor lines and reports any files not yet copied.

### 2. Build

```
source build/envsetup.sh
lunch aosp_cf_x86_64_phone-userdebug
m -j
```

Run `lunch` with no arguments to list the targets. The first full build takes several hours and needs about 300 GB of disk.

### 3. Run the unit tests

```
atest FrameworksServicesTests:com.example.middleware.MiddlewareServiceTest \
      FrameworksServicesTests:com.example.middleware.MiddlewareServiceInteractionTest \
      FrameworksServicesTests:com.example.middleware.MiddlewareManagerTest \
      FrameworksServicesTests:com.example.middleware.MiddlewareKeyPatternBlackBoxTest
```

`atest` builds only what the tests need, so it is much faster than a full `m`.

### 4. Start the emulator

The emulator is Cuttlefish, Google's virtual Android device. It runs the image from step 2 on your Linux host, with no physical phone. The host needs KVM (`/dev/kvm`), and your user must be in the `kvm` group. Without KVM, the device starts very slowly or not at all.

```
launch_cvd
```

`launch_cvd` opens a window showing the device's screen.

In another terminal, check the service:

```
adb shell service list | grep middleware
adb shell service check middleware
```

To set a value for the service to return, use Settings. The service reads keys with the `middleware_` prefix:

```
adb shell settings put secure middleware_device.mode eco
```

Apps that hold `com.example.permission.READ_MIDDLEWARE` can then read `device.mode` through `MiddlewareManager`. The shell user does not hold the permission, so calls from `adb shell` are denied. Look for the `SecurityException` in `adb logcat`.

## Troubleshooting

- **`host/run-host-tests.sh` cannot find JUnit.** Set `JUNIT_JAR` and `HAMCREST_JAR` as shown above.
- **`service check` reports the service is missing.** The `addService` line in `SystemServer` did not run. Check its placement and rebuild.
- **App or test is denied by SELinux.** Look for `avc: denied` in `adb logcat`. Check the `service_contexts` entry and the `find` rule in `middleware.te`.
- **`SecurityException` in a test that should pass.** Check the permission setup in that test.
- **`launch_cvd` not found.** The Cuttlefish host tools are missing. Build them with `m -j` in the same shell after `lunch`, or install the Cuttlefish host packages as described in the AOSP docs.

## Notes

- The code uses the package `com.example` as a placeholder for your own namespace. Rename it before you ship. Use the same name in every file.
- The SELinux rules and the `SystemServer` placement follow the usual AOSP patterns. Check them against your release, because internal names change between versions.
- The tests use hand-written fakes instead of Mockito, so they run on a plain JDK. The AOSP build can use the same files unchanged.
- The host run has been checked: 48 tests pass, and a deliberately loosened key rule makes the black-box test fail. The AOSP build and the on-device steps have not been run in this project.
