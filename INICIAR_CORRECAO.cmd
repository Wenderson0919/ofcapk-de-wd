@echo off
setlocal
cd /d "%~dp0"
echo VERTICE - CORRECAO DO MINIMAPA E GPS
echo.
echo Aguarde a compilacao. Esta janela mostrara se deu certo.
echo.
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0Instalar_Vertice_Navegacao.ps1"
if errorlevel 1 (
    echo.
    echo NAO CONCLUIDO. Copie o erro desta janela ou envie Resultado_Compilacao.txt.
) else (
    echo.
    echo CONCLUIDO. Agora gere e instale o APK pelo Android Studio.
)
echo.
pause
