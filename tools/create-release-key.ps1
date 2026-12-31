# Makes the Lagna Atelier release signing key, once, on this machine.
#
#   powershell -ExecutionPolicy Bypass -File tools\create-release-key.ps1
#
# The keystore goes outside the repo, in %USERPROFILE%\.lagna-keys. The four
# lagna.release.* properties app/build.gradle.kts reads go in
# %USERPROFILE%\.gradle\gradle.properties. The password is typed here and
# never shown. It ends up in that properties file, which stays on this
# machine and is never committed.
#
# Keep a copy of the .jks file and its password somewhere safe. Every update
# of the app must be signed with this same key, so a lost key means phones
# that installed it cannot update to a new build.

$ErrorActionPreference = "Stop"

$keyDir = Join-Path $env:USERPROFILE ".lagna-keys"
$store = Join-Path $keyDir "lagna-release.jks"
$alias = "lagna-release"
$gradleProps = Join-Path $env:USERPROFILE ".gradle\gradle.properties"

$keytool = "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe"
if (-not (Test-Path $keytool)) {
    $found = Get-Command keytool -ErrorAction SilentlyContinue
    if ($null -eq $found) { throw "keytool not found: install Android Studio or a JDK." }
    $keytool = $found.Source
}

if (Test-Path $store) {
    Write-Host "A release key already exists at $store. It was left as it is." -ForegroundColor Yellow
    Write-Host "Delete it yourself first if you really mean to replace it: a new key cannot update apps signed with the old one."
    exit 1
}

function Read-Password([string]$prompt) {
    $secure = Read-Host -AsSecureString $prompt
    $pointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    try { return [Runtime.InteropServices.Marshal]::PtrToStringBSTR($pointer) }
    finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($pointer) }
}

Write-Host "Choose a password for the Lagna Atelier release key (at least 8 characters, plain keyboard letters, digits and symbols)."
$password = Read-Password "Password"
$again = Read-Password "Type it again"
if ($password -ne $again) { throw "The two passwords differ. Nothing was made." }
if ($password.Length -lt 8) { throw "The password needs at least 8 characters. Nothing was made." }
if ($password -notmatch '^[\x21-\x7E]+$') { throw "Use plain keyboard characters, without spaces. Nothing was made." }

New-Item -ItemType Directory -Force $keyDir | Out-Null
$env:LAGNA_RELEASE_KEY_PASSWORD = $password
try {
    & $keytool -genkeypair -noprompt -keystore $store -storetype PKCS12 -alias $alias `
        -keyalg RSA -keysize 4096 -validity 10000 `
        -dname "CN=Lagna Atelier, O=Lagna Atelier" `
        -storepass:env LAGNA_RELEASE_KEY_PASSWORD -keypass:env LAGNA_RELEASE_KEY_PASSWORD
    if ($LASTEXITCODE -ne 0) { throw "keytool could not make the key." }

    # Java properties files read a backslash as an escape, so double it.
    $escaped = $password.Replace('\', '\\')
    $storeForGradle = $store.Replace('\', '/')
    $kept = @()
    if (Test-Path $gradleProps) {
        $kept = @(Get-Content $gradleProps | Where-Object { $_ -notmatch '^\s*lagna\.release\.' })
    } else {
        New-Item -ItemType Directory -Force (Split-Path $gradleProps) | Out-Null
    }
    $lines = $kept + @(
        "# The Lagna Atelier release signing key (tools/create-release-key.ps1 in the app repo).",
        "lagna.release.storeFile=$storeForGradle",
        "lagna.release.storePassword=$escaped",
        "lagna.release.keyAlias=$alias",
        "lagna.release.keyPassword=$escaped"
    )
    [IO.File]::WriteAllLines($gradleProps, [string[]]$lines, (New-Object Text.UTF8Encoding($false)))

    Write-Host ""
    Write-Host "Made $store" -ForegroundColor Green
    Write-Host "Signing settings written to $gradleProps"
    Write-Host "The key's fingerprints (the SHA-1 is what Google Cloud asks for):"
    & $keytool -list -v -keystore $store -alias $alias -storepass:env LAGNA_RELEASE_KEY_PASSWORD |
        Select-String -Pattern 'SHA1:|SHA256:'
    Write-Host ""
    Write-Host "Back up $store and its password somewhere safe now." -ForegroundColor Yellow
}
finally {
    Remove-Item Env:\LAGNA_RELEASE_KEY_PASSWORD -ErrorAction SilentlyContinue
    $password = $null
    $again = $null
}
