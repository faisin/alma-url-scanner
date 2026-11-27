# Stage 2A — Foundation fixes

## Changes
- API key save now reports actual encryption/storage failures; encrypted preference writes use synchronous commit confirmation.
- Added explicit API-key deletion, including removal of the Android Keystore alias.
- Removed implicit API-key persistence on every API call; users choose when to save it.
- Prevented concurrent API requests by disabling action buttons while a request is active.
- Ensured HTTP connections are disconnected in `finally` and when the activity is destroyed.
- Limited API response bodies to 2 MiB to avoid unbounded memory use.
- Added configurable submit User-Agent, tags, and access level (`public`, `restricted`, `private`), following the supplied CLI source's field names and tag validation.
- Added HTTP/HTTPS URL validation for submissions and UUID validation for queue/report IDs.
- Automatically fills Queue ID and Report ID when those fields are present in an API response.
- The report-page action now launches an Android browser intent.
- Added JSON-array formatting, selectable output text, and an app launcher vector icon.
- Updated build documentation for AGP 8.7.3 / Gradle 8.9 / JDK 17 and newer Android Studio.

## Validation performed
- Parsed all project XML files successfully.
- Kotlin source passed the local Kotlin parser check; Android symbols could not be resolved because Android SDK/platform libraries are not installed in this environment.
- Compared submit fields and API paths against the supplied `urlquery-cli-main.zip` source.
- Confirmed the CLI's duplicate `client.Submit(job)` call remains a CLI-source issue; this Android client sends one request per tap.

## Not validated here
- No Gradle/Android SDK installation was available, so Gradle sync, APK compilation, emulator execution, and live URLQuery API calls were not performed.
- Screenshot, domain graph, and resource download remain outside Stage 2A scope.
