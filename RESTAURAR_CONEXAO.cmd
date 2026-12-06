@echo off
setlocal
set "DEST=C:\Users\Pichau\Downloads\souse\app\src\main\jniLibs\armeabi-v7a"
if not exist "%DEST%\libSAMP.so" goto error
if not exist "%~dp0libSAMP.so" goto error
if not exist "%DEST%\libSAMP.gps.bak" (
    copy /Y "%DEST%\libSAMP.so" "%DEST%\libSAMP.gps.bak" >nul
    if errorlevel 1 goto error
)
copy /Y "%~dp0libSAMP.so" "%DEST%\libSAMP.so" >nul
if errorlevel 1 goto error
fc /B "%~dp0libSAMP.so" "%DEST%\libSAMP.so" >nul
if errorlevel 1 goto error
echo Biblioteca anterior restaurada.
echo Agora gere e instale novamente o APK pelo Android Studio.
echo O GPS novo fica temporariamente sem posicao enquanto a conexao e investigada.
pause
exit /b 0
:error
echo FALHOU: confira a pasta do projeto e se extraiu TODO o ZIP.
pause
exit /b 1
