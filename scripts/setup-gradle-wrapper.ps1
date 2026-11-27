$ErrorActionPreference = 'Stop'
$Root = Split-Path -Parent $PSScriptRoot
$ExpectedGradle = '8.9'
$ExpectedWrapperSha256 = '498495120a03b9a6ab5d155f5de3c8f0d986a449153702fb80fc80e134484f17'

$GradleCommand = Get-Command gradle -ErrorAction SilentlyContinue
if (-not $GradleCommand) {
    throw "Gradle $ExpectedGradle is required. Install it, then rerun this script."
}
$VersionOutput = & gradle --version | Out-String
if ($VersionOutput -notmatch '(?m)^Gradle\s+([0-9.]+)') {
    throw 'Could not determine installed Gradle version.'
}
if ($Matches[1] -ne $ExpectedGradle) {
    throw "Found Gradle $($Matches[1]); expected $ExpectedGradle."
}

Push-Location $Root
try {
    & gradle wrapper --gradle-version $ExpectedGradle --distribution-type bin
    if ($LASTEXITCODE -ne 0) { throw 'Gradle wrapper task failed.' }
    $PropertiesPath = Join-Path $Root 'gradle/wrapper/gradle-wrapper.properties'
    $ExpectedDistributionSha256 = 'd725d707bfabd4dfdc958c624003b3c80accc03f7037b5122c4b1d0ef15cecab'
    $Properties = Get-Content $PropertiesPath -Raw
    if ($Properties -notmatch "(?m)^distributionSha256Sum=$ExpectedDistributionSha256$") {
        if ($Properties -match '(?m)^distributionSha256Sum=') { throw 'Gradle Wrapper task changed the pinned distribution checksum.' }
        Add-Content -Path $PropertiesPath -Value "distributionSha256Sum=$ExpectedDistributionSha256"
    }
    $JarPath = Join-Path $Root 'gradle/wrapper/gradle-wrapper.jar' 
    if (-not (Test-Path $JarPath)) { throw 'Gradle did not generate gradle-wrapper.jar.' }
    $Actual = (Get-FileHash $JarPath -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($Actual -ne $ExpectedWrapperSha256) {
        throw "Wrapper JAR checksum mismatch. Expected $ExpectedWrapperSha256; actual $Actual. Do not execute this wrapper until verified."
    }
    Write-Host 'PASS: Gradle Wrapper generated and official JAR SHA-256 verified.'
    Write-Host 'Next: .\gradlew.bat --version; .\gradlew.bat assembleDebug'
}
finally { Pop-Location }
