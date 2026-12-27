# Makes a Windows app that runs without Java installed: release\POS\POS.exe and a zip of it.
# Needs JDK 17. Build dist\POS.jar first (NetBeans "Clean and Build", or "ant clean jar").
param([string]$Version = "2.0.0", [string]$Jdk = "C:\Program Files\Java\jdk-17")
$ErrorActionPreference = "Stop"
$root = Split-Path $PSScriptRoot
$out = Join-Path $root "release"
$parts = Join-Path $out "parts"
if (Test-Path $out) { Remove-Item $out -Recurse -Force }
New-Item -ItemType Directory $parts | Out-Null
Copy-Item "$root\dist\POS.jar" $parts
Copy-Item "$root\lib\*.jar" $parts
& "$Jdk\bin\jpackage.exe" --type app-image --name POS --app-version $Version --vendor "Chethiya Rathnasekara" `
    --description "POS & Inventory" --icon "$PSScriptRoot\POS.ico" --input $parts --dest $out `
    --main-jar POS.jar --main-class JIAT.Main --java-options "-Xmx512m" `
    --add-modules "java.base,java.desktop,java.sql,java.naming,java.management,java.logging,java.xml,java.security.sasl,jdk.crypto.ec,jdk.unsupported,jdk.charsets,jdk.accessibility" `
    --jlink-options "--strip-debug --no-header-files --no-man-pages --compress=1"
if ($LASTEXITCODE -ne 0) { throw "jpackage failed" }
Remove-Item $parts -Recurse -Force
# A settings file holds a password, so it must never be inside a release.
if (Get-ChildItem "$out\POS" -Recurse -Filter "db.properties") { throw "db.properties is in the package" }
Compress-Archive "$out\POS" "$out\POS-Windows-v$Version.zip"
Get-Item "$out\POS-Windows-v$Version.zip" | Select-Object Name, Length
