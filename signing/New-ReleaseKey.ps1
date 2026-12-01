$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$keyFile = Join-Path $PSScriptRoot 'kakei-upload.p12'
$props = Join-Path $root 'keystore.properties'
if ((Test-Path $keyFile) -or (Test-Path $props)) { throw 'Signing material already exists.' }
$keytool = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/keytool.exe' } else { (Get-Command keytool).Source }
$bytes = New-Object byte[] 32
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
try { $rng.GetBytes($bytes) } finally { $rng.Dispose() }
$env:KAKEI_KEY_PASSWORD = [Convert]::ToBase64String($bytes)
try {
  & $keytool -genkeypair -keystore $keyFile -storetype PKCS12 -alias kakei-upload -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=Kakei Upload' -storepass:env KAKEI_KEY_PASSWORD
  if ($LASTEXITCODE -ne 0) { throw 'Key generation failed.' }
  @("storeFile=signing/kakei-upload.p12","keyAlias=kakei-upload","storePassword=$env:KAKEI_KEY_PASSWORD","keyPassword=$env:KAKEI_KEY_PASSWORD") | Set-Content -Encoding ascii $props
} finally { Remove-Item Env:KAKEI_KEY_PASSWORD }

