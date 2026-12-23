$ErrorActionPreference = 'Stop'
$Proje = Split-Path -Parent $PSScriptRoot
function Test-Araclar {
    Get-Command java, mvn -ErrorAction Stop | Out-Null
}
function Set-Veritabani {
    if (-not $env:DB_PASSWORD) {
        $secure = Read-Host 'kampus_user MySQL sifresi' -AsSecureString
        $env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', $secure).Password
    }
    if (-not $env:DB_PASSWORD) { throw 'MySQL sifresi bos olamaz.' }
    $env:SPRING_DATASOURCE_USERNAME = 'kampus_user'
    $env:SPRING_DATASOURCE_PASSWORD = $env:DB_PASSWORD
}
function Set-Smtp {
    param([switch]$Demo)
    if ($Demo) {
        $env:SMTP_HOST = '127.0.0.1'
        $env:SMTP_PORT = '1'
        $env:SMTP_USERNAME = 'demo@example.invalid'
        $env:SMTP_PASSWORD = 'local-test-only'
        $env:SMTP_FROM = $env:SMTP_USERNAME
        Write-Warning 'Yerel demo: Gercek e-posta ve admin OTP teslimati calismaz.'
    } else {
        $env:SMTP_HOST = Read-Host 'SMTP sunucusu (Gmail: smtp.gmail.com)'
        $env:SMTP_PORT = Read-Host 'SMTP portu (Gmail: 587)'
        $env:SMTP_USERNAME = Read-Host 'SMTP kullanicisi / gonderici e-posta'
        $secure = Read-Host 'SMTP sifresi (Gmail: uygulama sifresi)' -AsSecureString
        $env:SMTP_PASSWORD = [System.Net.NetworkCredential]::new('', $secure).Password
        $env:SMTP_FROM = $env:SMTP_USERNAME
        if (-not $env:SMTP_HOST -or -not $env:SMTP_USERNAME -or -not $env:SMTP_PASSWORD -or $env:SMTP_PORT -notmatch '^[0-9]+$') {
            throw 'SMTP bilgileri eksik veya gecersiz.'
        }
    }
    $env:SPRING_MAIL_HOST = $env:SMTP_HOST
    $env:SPRING_MAIL_PORT = $env:SMTP_PORT
    $env:SPRING_MAIL_USERNAME = $env:SMTP_USERNAME
    $env:SPRING_MAIL_PASSWORD = $env:SMTP_PASSWORD
    $env:APP_MAIL_FROM = $env:SMTP_FROM
}
function Invoke-Maven {
    param([string[]]$Komut)
    Push-Location $Proje
    try {
        & mvn @Komut
        if ($LASTEXITCODE -ne 0) { throw "Maven basarisiz. Cikis kodu: $LASTEXITCODE" }
    } finally { Pop-Location }
}
