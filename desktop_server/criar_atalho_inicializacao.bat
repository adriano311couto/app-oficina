@echo off
chcp 65001 >nul
title Iniciar AutoGest Server junto com o Windows

set "EXE_PATH=%~dp0AutoGestServer.exe"
if not exist "%EXE_PATH%" (
    echo [AVISO] "AutoGestServer.exe" nao encontrado nesta pasta.
    echo Coloque este script na mesma pasta do executavel e execute novamente.
    echo.
    pause
    exit /b 1
)

set "WORK_DIR=%~dp0"
set "STARTUP_DIR=%APPDATA%\Microsoft\Windows\Start Menu\Programs\Startup"
set "SHORTCUT=%STARTUP_DIR%\AutoGestServer.lnk"

powershell -NoProfile -Command "$ws = New-Object -ComObject WScript.Shell; $s = $ws.CreateShortcut($env:SHORTCUT); $s.TargetPath = $env:EXE_PATH; $s.WorkingDirectory = $env:WORK_DIR; $s.Description = 'AutoGest Server Local'; $s.Save()"

if errorlevel 1 (
    echo [ERRO] Nao foi possivel criar o atalho na Inicializacao do Windows.
    pause
    exit /b 1
)

echo [OK] Atalho criado com sucesso!
echo O AutoGestServer.exe agora vai abrir automaticamente ao ligar o Windows.
echo Local do atalho: %SHORTCUT%
echo.
pause
