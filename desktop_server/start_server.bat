@echo off
chcp 65001 >nul
title AutoGest Server Desktop
where python >nul 2>nul
if errorlevel 1 (
    echo [ERRO] Python 3 nao encontrado. Instale em https://www.python.org/downloads/
    pause
    exit /b 1
)
python server.py
pause
