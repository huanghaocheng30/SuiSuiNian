# Local Windows builds. Signing material stays outside the project.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$keys = Join-Path $HOME '.android/suisuinian'
$store = Join-Path $keys 'local.p12'
$secret = Join-Path $keys 'password.dpapi'
$tools = Join-Path $env:ANDROID_HOME 'build-tools/36.0.0'
$java = Join-Path $env:JAVA_HOME 'bin'
New-Item -ItemType Directory -Path $keys -Force | Out-Null
if (!(Test-Path $secret)) {
    if (Test-Path $store) {throw 'Missing password file for existing key'}
    $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
    $random = New-Object byte[] 32
    $rng.GetBytes($random)
    $rng.Dispose()
    ConvertTo-SecureString ([Convert]::ToBase64String($random)) -AsPlainText -Force |
        ConvertFrom-SecureString | Out-File -Encoding ascii -NoClobber -FilePath $secret
}
$secure = Get-Content $secret | ConvertTo-SecureString
try {
    $env:SSN_LOCAL_PASS = [Net.NetworkCredential]::new('', $secure).Password
    if (!(Test-Path $store)) {
        & "$java/keytool.exe" -genkeypair -keystore $store -storetype PKCS12 -storepass:env SSN_LOCAL_PASS -keypass:env SSN_LOCAL_PASS -alias suisuinian -keyalg RSA -keysize 3072 -validity 10950 -dname 'CN=SuiSuiNian Local'
        if ($LASTEXITCODE) {throw 'Signing key generation failed'}
    }
    $version = (Select-String -Path app/build.gradle -Pattern "versionName '([0-9.]+)'").Matches.Groups[1].Value
    if (!$version) {throw 'Missing versionName'}
    $output = Join-Path $PWD "SuiSuiNian-$version.apk"
    & "$tools/apksigner.bat" sign --ks $store --ks-pass env:SSN_LOCAL_PASS --out $output app/build/outputs/apk/release/app-release-unsigned.apk
    if ($LASTEXITCODE) {throw 'Signing failed'}
    & "$tools/apksigner.bat" verify --verbose $output
    if ($LASTEXITCODE) {throw 'Verification failed'}
} finally {
    Remove-Item Env:SSN_LOCAL_PASS -ErrorAction SilentlyContinue
}
