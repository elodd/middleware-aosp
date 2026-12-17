# Build and test

Two ways to test:

- **Host (fast, no AOSP needed):** `bash host/run-host-tests.sh` compiles the code against small Android stubs and runs the unit tests on a plain JDK. It takes seconds. See the README.
- **AOSP (full):** the steps below build the code into an AOSP image and run the same tests on the framework.

The AOSP steps assume a Linux build host with about 300 GB of free disk space and 32 GB or more of RAM.

## 1. Get AOSP

```
mkdir aosp && cd aosp
repo init -u https://android.googlesource.com/platform/manifest -b android-15.0.0_r<n>
repo sync -j8
```

Replace `<n>` with the release tag you target, and pin it for the life of the work.

## 2. Add the middleware code

Copy the contents of `src/` into the root of the AOSP tree. Do not copy `host/` or `integration/`. Paths in `src/` already match the tree layout.

Then apply the three integration changes by hand. The snippets are in `integration/`:

1. **Permission.** Add `AndroidManifest.snippet.xml` inside `<manifest>` in `frameworks/base/core/res/AndroidManifest.xml`.
2. **Registration.** Add the `ServiceManager.addService` line from `SystemServer.snippet.java` in `frameworks/base/services/core/java/com/android/server/SystemServer.java`, in `startOtherServices()`.
3. **SELinux.** Add the line in `integration/service_contexts.snippet` to `system/sepolicy/private/service_contexts`.

Before you build, check the tree:

```
bash host/check-aosp-tree.sh /path/to/aosp
```

Confirm that `frameworks/base/core/java` globs `*.aidl` files, as recent releases do. If it does not, add `IMiddlewareService.aidl` to its source list.

## 3. Run the unit tests

```
source build/envsetup.sh
lunch aosp_cf_x86_64_phone-userdebug
atest FrameworksServicesTests:com.example.middleware.MiddlewareServiceTest \
      FrameworksServicesTests:com.example.middleware.MiddlewareServiceInteractionTest \
      FrameworksServicesTests:com.example.middleware.MiddlewareManagerTest \
      FrameworksServicesTests:com.example.middleware.MiddlewareKeyPatternBlackBoxTest
```

`atest` builds the module and runs only the named test classes.

## 4. Build the image

```
m -j
```

The first build takes several hours.

## 5. Run in the emulator

```
launch_cvd
```

Then check the service:

```
adb shell service list | grep middleware
adb shell service check middleware
```

## Troubleshooting

- **`SecurityException` in a test that should pass.** Check the permission setup in that test.
- **App cannot find the service.** Check the `service_contexts` entry and the `find` rule in `middleware.te`. Look for `avc: denied` in `adb logcat`.
- **Build error in `SystemServer`.** Check the import and the placement of the `addService` call against your release's version of the file.
- **Host build fails with a missing Android class.** Add a stub under `host/stubs` that matches the framework signature. Do not change the production code to avoid the class.
