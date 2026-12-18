@echo off
chcp 65001 >nul
echo ==========================================================
echo   Compilador AutoGestServer.exe (Windows)
echo ==========================================================
echo.

where python >nul 2>nul
if errorlevel 1 (
    echo [ERRO] Python 3 nao encontrado no Windows.
    echo Instale em https://www.python.org/downloads/ marcando "Add Python to PATH".
    pause
    exit /b 1
)

echo [1/2] Verificando / instalando PyInstaller...
python -m pip install --upgrade pip pyinstaller
if errorlevel 1 (
    echo [ERRO] Falha ao instalar PyInstaller.
    pause
    exit /b 1
)

echo.
echo [2/2] Gerando AutoGestServer.exe (executavel unico)...
python -m PyInstaller --onefile --name AutoGestServer --console --clean server.py
if errorlevel 1 (
    echo [ERRO] Falha ao gerar o .exe.
    pause
    exit /b 1
)

echo.
echo ==========================================================
echo   CONCLUIDO!
echo   Executavel gerado em: dist\AutoGestServer.exe
echo   Ao executar, o banco "autogest_producao.db" sera criado
echo   na mesma pasta do .exe e nunca e apagado.
echo ==========================================================
pause
