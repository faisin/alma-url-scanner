#!/usr/bin/env python3
"""Offline structural checks for the ALMA URL Scanner Android project."""
from pathlib import Path
import re
import sys
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]
ANDROID = '{http://schemas.android.com/apk/res/android}'
errors = []
checks = []

def check(name, condition, detail=''):
    checks.append((name, bool(condition), detail))
    if not condition:
        errors.append(name)

required = [
    'settings.gradle.kts', 'build.gradle.kts', 'app/build.gradle.kts',
    'app/src/main/AndroidManifest.xml',
    'app/src/main/java/com/alma/urlscanner/MainActivity.kt',
    'app/src/main/res/values/styles.xml',
    'app/src/main/res/drawable/ic_launcher.xml',
    'gradle/wrapper/gradle-wrapper.properties',
    'scripts/setup-gradle-wrapper.sh',
    'scripts/setup-gradle-wrapper.ps1',
    'scripts/build-debug.sh',
    'scripts/build-debug.ps1',
    '.github/workflows/android-debug.yml',
]
for item in required:
    check(f'required file: {item}', (ROOT / item).is_file())

for path in ROOT.rglob('*.xml'):
    try:
        ET.parse(path)
        check(f'XML parse: {path.relative_to(ROOT)}', True)
    except ET.ParseError as exc:
        check(f'XML parse: {path.relative_to(ROOT)}', False, str(exc))

manifest_path = ROOT / 'app/src/main/AndroidManifest.xml'
if manifest_path.exists():
    root = ET.parse(manifest_path).getroot()
    perms = {node.attrib.get(ANDROID + 'name') for node in root.findall('uses-permission')}
    app = root.find('application')
    check('INTERNET permission', 'android.permission.INTERNET' in perms)
    check('cleartext traffic disabled', app is not None and app.attrib.get(ANDROID + 'usesCleartextTraffic') == 'false')
    check('backup disabled', app is not None and app.attrib.get(ANDROID + 'allowBackup') == 'false')

main_path = ROOT / 'app/src/main/java/com/alma/urlscanner/MainActivity.kt'
if main_path.exists():
    src = main_path.read_text(encoding='utf-8')
    for name, pattern in [
        ('API uses HTTPS', r'https://api\.urlquery\.net'),
        ('API key header', r'setRequestProperty\("x-apikey"'),
        ('single-thread request executor', r'Executors\.newSingleThreadExecutor\(\)'),
        ('concurrent request guard', r'busy\.compareAndSet\(false, true\)'),
        ('connection disconnect in finally', r'finally\s*\{[\s\S]{0,500}?conn\?\.disconnect\(\)'),
        ('response size limit', r'MAX_RESPONSE_BYTES\s*=\s*2\s*\*\s*1024\s*\*\s*1024'),
        ('AES-GCM encryption', r'AES/GCM/NoPadding'),
        ('Android Keystore', r'AndroidKeyStore'),
        ('URL scheme validation', r'uri\.scheme\.equals\("http"'),
        ('UUID validation', r'0-9a-fA-F\]\{8\}'),
    ]:
        check(name, re.search(pattern, src) is not None)
    submit_calls = len(re.findall(r'runApi\("Submit URL"', src))
    check('one submit API dispatch path', submit_calls == 1, f'found {submit_calls}')

wrapper_props = ROOT / 'gradle/wrapper/gradle-wrapper.properties'
if wrapper_props.exists():
    props = wrapper_props.read_text(encoding='utf-8')
    check('Gradle Wrapper pinned to 8.9', 'gradle-8.9-bin.zip' in props)
    check('Gradle distribution SHA-256 pinned', 'distributionSha256Sum=d725d707bfabd4dfdc958c624003b3c80accc03f7037b5122c4b1d0ef15cecab' in props)
    check('Gradle distribution URL validation enabled', 'validateDistributionUrl=true' in props)

workflow = ROOT / '.github/workflows/android-debug.yml'
if workflow.exists():
    ci = workflow.read_text(encoding='utf-8')
    check('CI uses JDK 17', "java-version: '17'" in ci)
    check('CI installs Android SDK 35', 'platforms;android-35' in ci)
    check('CI uses Gradle 8.9', "gradle-version: '8.9'" in ci)
    check('CI builds debug APK', 'assembleDebug' in ci)

setup_script = ROOT / 'scripts/setup-gradle-wrapper.sh'
if setup_script.exists():
    setup = setup_script.read_text(encoding='utf-8')
    check('Wrapper setup verifies official JAR checksum', 'EXPECTED_WRAPPER_SHA256' in setup and 'sha256sum' in setup)

app_gradle = ROOT / 'app/build.gradle.kts'
if app_gradle.exists():
    gradle = app_gradle.read_text(encoding='utf-8')
    check('compile SDK 35', re.search(r'compileSdk\s*=\s*35', gradle) is not None)
    check('target SDK 35', re.search(r'targetSdk\s*=\s*35', gradle) is not None)

for name, ok, detail in checks:
    print(('PASS' if ok else 'FAIL') + '  ' + name + (f' — {detail}' if detail else ''))
print(f'\n{sum(ok for _, ok, _ in checks)}/{len(checks)} static checks passed.')
if errors:
    print('Failed checks:', ', '.join(errors), file=sys.stderr)
    sys.exit(1)
