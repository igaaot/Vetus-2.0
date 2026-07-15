$ErrorActionPreference = "Stop"

$workspace = Split-Path -Parent $PSScriptRoot
$targetDir = Join-Path $workspace "target"
$surefireDir = Join-Path $targetDir "surefire-reports"
$reportFile = Get-ChildItem -Path $surefireDir -Filter "TEST-*.xml" | Sort-Object LastWriteTime -Descending | Select-Object -First 1

if (-not $reportFile) {
    throw "Nenhum relatorio do Surefire encontrado em '$surefireDir'. Rode 'mvn test' antes de empacotar."
}

[xml]$xml = Get-Content -Path $reportFile.FullName
$classPath = ($xml.testsuite.properties.property | Where-Object { $_.name -eq "surefire.test.class.path" }).value
if (-not $classPath) {
    throw "Nao foi possivel localizar o surefire.test.class.path em '$($reportFile.Name)'."
}

$runtimeJars = $classPath.Split(';') |
    Where-Object { $_ -like "*.jar" } |
    Where-Object { $_ -notmatch "\\junit\\" } |
    Where-Object { $_ -notmatch "\\mockito\\" } |
    Where-Object { $_ -notmatch "\\opentest4j\\" } |
    Where-Object { $_ -notmatch "\\apiguardian\\" } |
    Where-Object { $_ -notmatch "\\junit-platform\\" } |
    Where-Object { $_ -notmatch "\\objenesis\\" } |
    Where-Object { $_ -notmatch "byte-buddy-agent" } |
    Where-Object { $_ -notmatch "\\lombok\\" } |
    Select-Object -Unique

if (-not $runtimeJars) {
    throw "Nenhum jar de runtime foi encontrado a partir do classpath do Surefire."
}

$packageInput = Join-Path $targetDir "package-input"
$distDir = Join-Path $targetDir "dist"
$appImageDir = Join-Path $distDir "app-image"
$installerDir = Join-Path $distDir "installer"

Remove-Item -Recurse -Force $packageInput, $appImageDir, $installerDir -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force -Path $packageInput, $appImageDir, $installerDir | Out-Null

$mainJar = Join-Path $packageInput "vetus-app.jar"
& jar --create --file $mainJar --main-class br.com.vetus.main.PackagedMain -C (Join-Path $targetDir "classes") .

foreach ($jar in $runtimeJars) {
    Copy-Item -Path $jar -Destination (Join-Path $packageInput ([IO.Path]::GetFileName($jar)))
}

$iconPath = Join-Path $workspace "src\main\resources\br\com\vetus\view\assets\app-icon.ico"

& jpackage `
    --type app-image `
    --name Vetus `
    --dest $appImageDir `
    --input $packageInput `
    --main-jar "vetus-app.jar" `
    --main-class "br.com.vetus.main.PackagedMain" `
    --icon $iconPath `
    --vendor "Vetus" `
    --app-version "1.0.0" `
    --java-options "-Dfile.encoding=UTF-8"

try {
    & jpackage `
        --type exe `
        --name Vetus `
        --dest $installerDir `
        --input $packageInput `
        --main-jar "vetus-app.jar" `
        --main-class "br.com.vetus.main.PackagedMain" `
        --icon $iconPath `
        --vendor "Vetus" `
        --app-version "1.0.0" `
        --win-shortcut `
        --win-menu `
        --java-options "-Dfile.encoding=UTF-8"
} catch {
    Write-Warning "Nao foi possivel gerar o instalador .exe automaticamente. O app-image ja foi criado."
}

Write-Host ""
Write-Host "App-image gerado em: $appImageDir\Vetus"
Write-Host "Executavel principal: $appImageDir\Vetus\Vetus.exe"

$installer = Get-ChildItem -Path $installerDir -Filter "*.exe" -ErrorAction SilentlyContinue | Select-Object -First 1
if ($installer) {
    Write-Host "Instalador gerado em: $($installer.FullName)"
}
