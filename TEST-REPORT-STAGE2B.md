# ALMA URL Scanner — Stage 2B Build & Stability Verification

## Scope

This stage verifies the Stage 2A Android project without changing its application features or API behavior. It adds a repeatable offline structural verification script and records the build-environment limitation.

## Automated checks

Run from the project root:

```bash
python3 scripts/verify-project.py
```

Result in the preparation environment: **26/26 static checks passed**.

The checks cover required project files, XML parsing, INTERNET permission, disabled cleartext traffic, disabled Android backup, HTTPS API base, API-key header, request concurrency guard, connection cleanup, 2 MiB response cap, Android Keystore/AES-GCM markers, URL and UUID validation, single submit dispatch path, and SDK configuration.

## Build verification status

A full Android Gradle build could not be run in the preparation environment:

- Java 21 is present.
- Gradle executable is not installed.
- Android SDK / `android.jar` is not installed or configured.
- Gradle distribution download was unavailable because DNS/network access could not resolve `services.gradle.org`.
- The project does not contain a Gradle Wrapper JAR, so `./gradlew assembleDebug` is not available yet.

A direct `kotlinc` attempt is not a valid Android compilation test because Android SDK and Android JSON classes are absent; it reports unresolved Android/JSON references. This is an environment limitation, not evidence of a successful Kotlin/Android build.

## Required build environment

Use Android Studio Ladybug (2024.2.1) or newer, JDK 17, Android SDK Platform 35, and Gradle 8.9 for Android Gradle Plugin 8.7.3. Open the project root and run Gradle sync, then build the debug APK.

Expected debug APK path after a successful build:

`app/build/outputs/apk/debug/app-debug.apk`

## Outcome

- Offline project structure and safety-oriented configuration checks: **PASS (26/26)**.
- Gradle sync / Android compilation: **NOT RUN** (required toolchain unavailable).
- Emulator or physical-device testing: **NOT RUN**.
- APK release readiness: **NOT YET VERIFIED**.

No APK is claimed to have been produced. No Stage 2A application features were intentionally removed or changed in this verification stage.
