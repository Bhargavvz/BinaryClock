# Builds the app; with -Install, also installs it on a connected phone.
#   .\build.ps1            -> app\build\outputs\apk\debug\app-debug.apk
#   .\build.ps1 -Install   -> builds, then installs over USB / wireless debugging
param([switch]$Install)

$env:JAVA_HOME = 'C:\Program Files\Java\jdk-21.0.12.1'
$env:GRADLE_OPTS = '-Djava.net.preferIPv4Stack=true'  # IPv6 downloads time out on this network
Set-Location $PSScriptRoot

& .\gradlew.bat assembleDebug
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

if ($Install) {
    & C:\Android\sdk\platform-tools\adb.exe install -r app\build\outputs\apk\debug\app-debug.apk
}
