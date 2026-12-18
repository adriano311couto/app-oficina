@echo off
chcp 65001 >nul
title Backup do Banco AutoGest

set "DB_FILE=%~dp0autogest_producao.db"
set "BACKUP_DIR=%~dp0backups"

if not exist "%DB_FILE%" (
    echo [AVISO] Banco "autogest_producao.db" ainda nao existe nesta pasta.
    echo Coloque este script na mesma pasta do AutoGestServer.exe.
    echo.
    pause
    exit /b 1
)

if not exist "%BACKUP_DIR%" mkdir "%BACKUP_DIR%"

for /f %%i in ('powershell -NoProfile -Command "Get-Date -Format yyyy-MM-dd_HH-mm-ss"') do set "STAMP=%%i"
set "DEST=%BACKUP_DIR%\autogest_producao_%STAMP%.db"

copy /Y "%DB_FILE%" "%DEST%" >nul
if errorlevel 1 (
    echo [ERRO] Falha ao copiar o banco. Feche o AutoGestServer.exe e tente novamente.
    pause
    exit /b 1
)

if exist "%DB_FILE%-wal" copy /Y "%DB_FILE%-wal" "%DEST%-wal" >nul
if exist "%DB_FILE%-shm" copy /Y "%DB_FILE%-shm" "%DEST%-shm" >nul

echo [OK] Backup criado com sucesso:
echo %DEST%
echo (Dica: para consistencia total, faca o backup com o AutoGestServer.exe fechado.)
echo.
pause
