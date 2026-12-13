. "$PSScriptRoot/Ortak.ps1"
Test-Araclar
Set-Veritabani
Set-Smtp -Demo
Write-Host 'Yalnizca yerel gelistirme veritabaninda calistirin.'
Invoke-Maven -Komut @('-f','server/pom.xml','clean','test')
Invoke-Maven -Komut @('-f','client/pom.xml','clean','compile')
