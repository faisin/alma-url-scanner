# ALMA URL Scanner — Stage 2C Build Preparation

## Scope

This stage prepares reproducible Gradle wrapper generation and debug APK build paths. Existing Android application source and API behavior were not changed.

## Added

- `gradle/wrapper/gradle-wrapper.properties`: pins Gradle 8.9 binary distribution and its official SHA-256 checksum.
- `scripts/setup-gradle-wrapper.sh`: generates the Gradle Wrapper from installed Gradle 8.9 and verifies the generated Wrapper JAR checksum.
- `scripts/setup-gradle-wrapper.ps1`: Windows PowerShell equivalent.
- `scripts/build-debug.sh` and `scripts/build-debug.ps1`: build helpers for `assembleDebug` after Wrapper generation.
- `.github/workflows/android-debug.yml`: GitHub Actions workflow that installs JDK 17 and Android SDK Platform 35, builds with Gradle 8.9, and uploads the debug APK.

## Integrity pins

- Gradle distribution: `gradle-8.9-bin.zip`
- Official Gradle 8.9 binary distribution SHA-256: `d725d707bfabd4dfdc958c624003b3c80accc03f7037b5122c4b1d0ef15cecab`
- Official Gradle 8.9 Wrapper JAR SHA-256 expected after generation: `498495120a03b9a6ab5d155f5de3c8f0d986a449153702fb80fc80e134484f17`

The checksum values are sourced from Gradle's official release-checksum reference.

## Validation performed in this environment

- Existing Stage 2B offline project checks retained and extended.
- Shell scripts pass `bash -n` syntax validation.
- Wrapper properties were checked for pinned distribution URL, SHA-256, and URL validation.
- GitHub Actions workflow was checked for JDK 17, Android SDK 35, Gradle 8.9, and `assembleDebug`.

## Not performed / environment limitation

- A complete Gradle Wrapper could not be generated here because no Gradle executable is installed and network DNS access to `services.gradle.org` is unavailable. Therefore this ZIP intentionally does **not** claim to contain `gradle-wrapper.jar`, `gradlew`, or `gradlew.bat`.
- A local `assembleDebug` build was not run; Android SDK and Gradle are not installed in this environment.
- No APK has been produced or claimed.
- The GitHub Actions workflow has been added but has not been run from the user's repository, so its remote build result remains unverified.

## Next action

Generate and checksum-verify the Wrapper on a machine with trusted Gradle 8.9 installed, or run the GitHub Actions workflow to produce the debug APK artifact.
