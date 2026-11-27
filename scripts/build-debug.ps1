$ErrorActionPreference = 'Stop'
$Root = Split-Path -Parent $PSScriptRoot
if (-not (Test-Path (Join-Path $Root 'gradle/wrapper/gradle-wrapper.jar')) -or -not (Test-Path (Join-Path $Root 'gradlew.bat'))) {
    throw 'Gradle Wrapper is not generated. Run: .\scripts\setup-gradle-wrapper.ps1'
}
Push-Location $Root
try {
    & .\gradlew.bat --no-daemon assembleDebug
    if ($LASTEXITCODE -ne 0) { throw 'Debug APK build failed.' }
    Write-Host "Debug APK: $(Join-Path $Root 'app/build/outputs/apk/debug/app-debug.apk')"
}
finally { Pop-Location }
