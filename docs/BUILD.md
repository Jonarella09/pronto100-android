# Building and packaging

The Python scripts invoke SDK/NDK/JDK tools directly. There is no Gradle project, Maven dependency resolution or download during the build.

## Prerequisites

- Python 3.9 or later.
- Android SDK platform **android-35** and build-tools **36.0.0**.
- Android NDK **r28c** (SDK package ndk;28.2.13676358).
- JDK 21, or a compatible newer JDK. The review build used Android Studio's bundled JBR.
- macOS or Linux with the corresponding NDK host tools. On Windows, use Linux tooling under WSL2; native Windows support is not implemented.

Install SDK/NDK packages using Android Studio's SDK Manager or the official command-line tools. Google supplies these tools under their own terms; they are not included here. A Linux path was added to the script but has not yet been exercised in this local review.

## APK

From the repository root, with the prerequisites installed:

```sh
export JAVA_HOME=/path/to/jdk
export ANDROID_HOME=/path/to/android-sdk
python3 tools/build.py \
  --ndk /path/to/android-ndk-r28c \
  --build-dir /path/to/private-build \
  --output-dir /path/to/distribution
```

The default is all four ABIs; use e.g. --abis arm64-v8a for a smaller targeted build. The default platform is android-35. --platform and --build-tools override installed tool versions; --sdk and --jdk override discovery. ANDROID_NDK_HOME can supply the NDK path.

The review machine had platform android-37.0 installed, so local compilation used **--platform android-37.0**, while minSdk remains 26 and targetSdk remains 35. API 35 compilation is configured but not yet verified locally. These are different claims from runtime compatibility on old Android versions.

The result is Pronto-Direct-0.3.1-universal.apk. Native libraries use a 16 KB ELF segment alignment and APK zipalign -P 16; source path prefixes are removed from native diagnostics. No bit-for-bit reproducible-build guarantee is made: signing, ZIP metadata and compiler/tool versions can affect bytes.

## Signing and updates

Without --keystore the script creates a development key under the private build directory. Preserve that key to install later updates over its APK. A fresh key produces a distinct signing identity. **Do not commit keys, passwords, build directories or real card data.**

To use an existing key, set PRONTO_KEYSTORE_PASSWORD (and PRONTO_KEY_PASSWORD if different), then pass --keystore /private/path/key and optionally --key-alias. Environment-variable names are configurable; passwords are passed to tools through the environment rather than command-line literals.

The review APK reuses the previous development certificate so it can update earlier copies. It remains a development build. A future public release should use a backed-up maintainer-controlled key and a documented update policy.

## Native reference comparison on macOS

```sh
python3 tools/build.py --host --build-dir /path/to/host-build
python3 tools/validate.py \
  --library /path/to/host-build/libpronto.dylib \
  --work /path/to/reference-tests
```

The reference test requires the installed Magicard 1.5.0 Mac filter at /usr/libexec/cups/filter/rastertoultra and CUPS headers/libraries. It compares nine generated fixtures and never submits a printer job.

By default both encoders use the bundled Linux PPD. To use the installed Mac queue's PPD for the Mac reference, add --mac-ppd /etc/cups/ppd/Magicard_Pronto_100.ppd (substitute the actual queue filename). The checker validates each stream's length/dimensions/CRC, then compares bytes excluding the time value and checksum. This tests the conversion filters directly, rather than the full Mac or Android print pipeline. See [DEVELOPMENT.md](DEVELOPMENT.md).

## Android instrumentation

```sh
python3 tools/build_smoke.py \
  --app-build-dir /path/to/private-build \
  --build-dir /path/to/smoke-build
adb install -r /path/to/distribution/Pronto-Direct-0.3.1-universal.apk
adb install -r /path/to/smoke-build/smoke.apk
adb shell am instrument -w dev.pronto.tests/dev.pronto.tests.SmokeInstrumentation
adb uninstall dev.pronto.tests
```

The smoke script uses the same toolchain overrides and assumes the app's development.keystore with its development password. Instrumentation tests image/PDF import, native conversion and print-service metadata/capabilities without sending a physical card. A separate PrintPreviewActivity fixture opens Android preview; submitting a job there can print cards.

## Source provenance and distribution

```sh
python3 tools/verify_upstream.py --archive /path/to/magicard_ltd-linux_driver-1.5.0.tar.gz
python3 tools/package_review.py --output /path/to/Pronto-Direct-0.3.1-source-review.zip
python3 tools/inspect_apk.py --apk /path/to/distribution/Pronto-Direct-0.3.1-universal.apk \
  --ndk /path/to/android-ndk-r28c
```

Provide the exact matching source ZIP, APK, NOTICE and checksums together. The packaging script excludes Git metadata, local keys, binaries, private fixtures and generated caches. Verify that the notice's source filename matches the distributed archive. No repository, release or package is uploaded by these scripts.

The GitHub workflow is manual (workflow_dispatch), has not been run during this review, and produces a temporary review APK plus source. Its runner-generated signing key is not retained; those CI artifacts are not a stable update channel. It does not create a GitHub Release.
