$ErrorActionPreference = 'Stop'
if ($env:FOOTBALL_BOOTSTRAP_PASSWORD) { throw 'Clear existing FOOTBALL_BOOTSTRAP_PASSWORD first.' }
$secret = $null
$ptr = [IntPtr]::Zero
try {
    $env:FOOTBALL_BOOTSTRAP_USER = Read-Host 'Username (3-60 letters, digits, dot, underscore or hyphen)'
    $env:FOOTBALL_BOOTSTRAP_EMAIL = Read-Host 'Email'
    $env:FOOTBALL_BOOTSTRAP_NAME = Read-Host 'Full name'
    $secret = Read-Host 'Choose a password (at least 12 characters)' -AsSecureString
    $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secret)
    $env:FOOTBALL_BOOTSTRAP_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr)
    Push-Location $PSScriptRoot
    try {
        & .\mvnw.cmd -B compile 'org.codehaus.mojo:exec-maven-plugin:3.5.0:java' '-Dexec.mainClass=vn.goalazo.tools.BootstrapAdmin'
        if ($LASTEXITCODE -ne 0) { throw 'Admin creation failed. No existing account was overwritten.' }
    } finally { Pop-Location }
} finally {
    if ($ptr -ne [IntPtr]::Zero) { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
    if ($null -ne $secret) { $secret.Dispose() }
    foreach ($key in @('FOOTBALL_BOOTSTRAP_USER','FOOTBALL_BOOTSTRAP_EMAIL','FOOTBALL_BOOTSTRAP_NAME','FOOTBALL_BOOTSTRAP_PASSWORD')) {
        Remove-Item "Env:$key" -ErrorAction SilentlyContinue
    }
}
