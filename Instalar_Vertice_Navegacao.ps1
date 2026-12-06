param([string]$Projeto = 'C:\Users\Pichau\Downloads\souse')
$ErrorActionPreference = 'Stop'
$Projeto = (Resolve-Path -LiteralPath $Projeto).Path
if (!(Test-Path -LiteralPath (Join-Path $Projeto 'app\build.gradle'))) { throw 'Pasta do projeto Android incorreta.' }
$ndk = $null
$candidates = @($env:ANDROID_NDK_HOME, $env:ANDROID_NDK_ROOT)
$sdkNdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk\ndk'
if (Test-Path -LiteralPath $sdkNdk) { $candidates += Get-ChildItem -LiteralPath $sdkNdk -Directory | Sort-Object Name -Descending | ForEach-Object FullName }
foreach ($candidate in $candidates) {
    if ($candidate -and (Test-Path -LiteralPath (Join-Path $candidate 'ndk-build.cmd'))) { $ndk = Join-Path $candidate 'ndk-build.cmd'; break }
}
if (!$ndk) { throw 'Instale NDK (Side by side) no Android Studio > SDK Manager > SDK Tools. Depois execute este script novamente. Nenhum arquivo foi alterado.' }
$backup = Join-Path $Projeto ('Vertice_Backups\Navegacao_' + (Get-Date -Format 'yyyyMMdd_HHmmss'))
$nativeFiles = @('jni\jni\main.cpp','jni\jni\game\game.h')
$appRoot = Join-Path $PSScriptRoot 'app'
$appFiles = @(Get-ChildItem -LiteralPath $appRoot -Recurse -File | ForEach-Object { $_.FullName.Substring($PSScriptRoot.Length + 1) })
$binary = 'app\src\main\jniLibs\armeabi-v7a\libSAMP.so'
foreach ($relative in @($nativeFiles + $appFiles + $binary)) {
    $target = Join-Path $Projeto $relative
    if (Test-Path -LiteralPath $target) {
        $saved = Join-Path $backup $relative
        New-Item -ItemType Directory -Path (Split-Path -Parent $saved) -Force | Out-Null
        Copy-Item -LiteralPath $target -Destination $saved
    }
}
foreach ($relative in $nativeFiles) { Copy-Item -LiteralPath (Join-Path $PSScriptRoot $relative) -Destination (Join-Path $Projeto $relative) -Force }
Write-Host 'Compilando a libSAMP com a captura de posição/checkpoint...'
$log = Join-Path $PSScriptRoot 'Resultado_Compilacao.txt'
$ErrorActionPreference = 'Continue'
& $ndk -C (Join-Path $Projeto 'jni') -j4 2>&1 | Tee-Object -FilePath $log
$buildExit = $LASTEXITCODE
$ErrorActionPreference = 'Stop'
if ($buildExit -ne 0) {
    foreach ($relative in $nativeFiles) { Copy-Item -LiteralPath (Join-Path $backup $relative) -Destination (Join-Path $Projeto $relative) -Force }
    throw 'A compilação nativa falhou. Os dois fontes nativos foram restaurados e a atualização do app não foi instalada.'
}
$built = Join-Path $Projeto 'jni\libs\armeabi-v7a\libSAMP.so'
if (!(Test-Path -LiteralPath $built)) { throw 'O NDK terminou sem gerar jni\libs\armeabi-v7a\libSAMP.so. Atualização do app não instalada.' }
$symbols = [System.Text.Encoding]::ASCII.GetString([System.IO.File]::ReadAllBytes($built))
foreach ($symbol in @('Java_com_xyron_game_main_SAMP_getVerticeNavigationSnapshot','Java_com_xyron_game_main_SAMP_setVerticeMiniMapReady')) {
    if (!$symbols.Contains($symbol)) { throw 'Biblioteca sem as funções do GPS. Atualização do app não instalada.' }
}
foreach ($relative in $appFiles) {
    $target=Join-Path $Projeto $relative
    New-Item -ItemType Directory -Path (Split-Path -Parent $target) -Force | Out-Null
    Copy-Item -LiteralPath (Join-Path $PSScriptRoot $relative) -Destination $target -Force
}
Copy-Item -LiteralPath $built -Destination (Join-Path $Projeto $binary) -Force
Write-Host "Atualização aplicada. Backup: $backup"
Write-Host 'Gere e instale o APK pelo Android Studio. Não substitua a pasta main inteira.'
