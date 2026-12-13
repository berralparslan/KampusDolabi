param([switch]$BerraPreview)
. "$PSScriptRoot/Ortak.ps1"
Test-Araclar
if ($BerraPreview) {
    $pom = 'client/berra-run.xml'
} else {
    $pom = 'client/pom.xml'
    $app = Join-Path $Proje 'client/src/main/java/com/kampusdolabi/App.java'
    if ((Get-Content -LiteralPath $app -Raw) -match 'loadFXML\("primary"\)') {
        throw 'Ortak App.java henuz entegre degil. -BerraPreview ile on izleme acin.'
    }
}
if (-not (Test-Path -LiteralPath (Join-Path $Proje $pom))) { throw "POM bulunamadi: $pom" }
Invoke-Maven -Komut @('-f',$pom,'compile','javafx:run')
