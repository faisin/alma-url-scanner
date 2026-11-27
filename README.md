# ALMA URL Scanner — Android standalone app

A native Android client based on the routes and request fields used by the supplied `urlquery-cli-main.zip` source.

## Included features
- Native Android UI (no WebView)
- API key entry, encrypted local storage using Android Keystore + AES-GCM, and explicit delete action
- Submit URL (`POST /public/v1/submit/url`)
- Configurable User-Agent, tags, and access (`public`, `restricted`, `private`) for submissions
- Reputation check (`GET /public/v1/reputation/check/`)
- Search reports (`GET /public/v1/search/reports/`)
- Queue status (`GET /public/v1/submit/status/{queue_id}`)
- Fetch report JSON (`GET /public/v1/report/{report_id}`)
- Automatically fills Queue ID / Report ID when those fields are present in an API response
- Opens the report page using the Android browser intent
- Prevents concurrent requests, closes HTTP connections in `finally`, limits response bodies to 2 MiB, and displays HTTP status/errors
- Selectable JSON/text output and launcher icon

## Build requirements
- JDK 17
- Android SDK Platform 35 and Build Tools 35.0.0
- Gradle 8.9 (used to generate the Gradle Wrapper once)
- Android Gradle Plugin 8.7.3 and Kotlin Android plugin 2.0.21 are declared by the project

## Generate the Gradle Wrapper (one-time setup)

The repository contains a pinned `gradle/wrapper/gradle-wrapper.properties`, but does not include a generated Wrapper JAR or launcher scripts yet. This is deliberate: the Wrapper JAR is executable bootstrap code and must be generated from a trusted Gradle 8.9 installation, then checksum-verified.

Linux / macOS:

```bash
bash scripts/setup-gradle-wrapper.sh
./gradlew --version
```

Windows PowerShell:

```powershell
.\scripts\setup-gradle-wrapper.ps1
.\gradlew.bat --version
```

The setup scripts require the installed `gradle` command to report exactly Gradle 8.9. They generate the wrapper and verify its JAR against the official SHA-256 before it should be used. The Gradle 8.9 binary distribution checksum is pinned in `gradle-wrapper.properties`.

## Build a debug APK

After generating the Wrapper:

Linux / macOS:

```bash
bash scripts/build-debug.sh
```

Windows PowerShell:

```powershell
.\scripts\build-debug.ps1
```

Expected output after a successful build:

`app/build/outputs/apk/debug/app-debug.apk`

## Automated GitHub build

The workflow `.github/workflows/android-debug.yml` can build a debug APK on GitHub Actions. It installs JDK 17 and Android SDK Platform 35, provisions Gradle 8.9, runs `assembleDebug`, and uploads the APK as the `alma-url-scanner-debug-apk` artifact. It can also be started manually using the workflow's **Run workflow** action.

The GitHub workflow uses the installed Gradle distribution directly, so it does not depend on a generated Wrapper JAR being committed first.

## Important
- Requires an active URLQuery API key. The app does not include or generate an API key.
- Network requests go directly from the phone to `https://api.urlquery.net` with the `x-apikey` header.
- API usage, quotas, and account permissions are controlled by URLQuery.
- No scan/report API calls are made until the user taps an action.
- Submit URL accepts only complete `http://` or `https://` URLs. Tags accept letters, numbers, and underscore, matching the source CLI validation.
- Screenshot, domain graph, and resource downloads are not implemented in this stage.
- Search and report responses are shown as formatted JSON/text.
- The supplied CLI source calls `client.Submit(job)` twice in its submit command; this Android client intentionally sends one request per tap.
- This is an independent client project and does not modify the AYAH ALMA VPN project.

## Verification

Run offline structural checks from the project root:

```bash
python3 scripts/verify-project.py
```

Static checks do not replace Gradle compilation or testing on an Android emulator / physical device.
