param([switch]$Demo, [int]$UniversiteId = 0)
. "$PSScriptRoot/Ortak.ps1"
Test-Araclar
Set-Veritabani
if ($UniversiteId -le 0) {
    if ($env:APP_UNIVERSITY_ID -match '^[1-9][0-9]*$') {
        $UniversiteId = [int]$env:APP_UNIVERSITY_ID
    } else {
        $UniversiteId = [int](Read-Host 'universiteler tablosundaki BAIBU id degeri')
    }
}
if ($UniversiteId -le 0) { throw 'Gecerli universite ID girilmeli.' }
$env:APP_UNIVERSITY_ID = [string]$UniversiteId
Set-Smtp -Demo:$Demo
Write-Host 'Sunucu: http://127.0.0.1:8080'
Invoke-Maven -Komut @('-f','server/pom.xml','spring-boot:run')
