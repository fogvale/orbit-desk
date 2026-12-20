# The standard check before a hand-off or push: unit tests and the debug APK.
# Run: powershell -ExecutionPolicy Bypass -File scripts/check.ps1
$ErrorActionPreference = 'Continue'
Set-Location (Split-Path $PSScriptRoot -Parent)
if (-not $env:JAVA_HOME) {
  $jdk = Get-ChildItem "$HOME\.pico\primer-cli\jdk" -Directory -Filter 'jdk-*' -ErrorAction SilentlyContinue | Select-Object -First 1
  if ($jdk) { $env:JAVA_HOME = $jdk.FullName }
}
& .\gradlew.bat -q testDebugUnitTest assembleDebug
if ($LASTEXITCODE -ne 0) { Write-Host '[CHECK] FAIL unit tests or APK build'; exit 1 }
Write-Host '[CHECK] PASS unit tests and APK build'
