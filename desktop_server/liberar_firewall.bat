@echo off
chcp 65001 >nul
title Liberar Porta 8080 - AutoGest Server

net session >nul 2>&1
if errorlevel 1 (
    echo [AVISO] Execute este arquivo como Administrador:
    echo Clique com o botao direito em "liberar_firewall.bat" e escolha "Executar como administrador".
    echo.
    pause
    exit /b 1
)

echo Removendo regra antiga (se existir)...
netsh advfirewall firewall delete rule name="AutoGest Server 8080" >nul 2>&1

echo Liberando porta TCP 8080 apenas para redes Privada e Dominio...
netsh advfirewall firewall add rule name="AutoGest Server 8080" dir=in action=allow protocol=TCP localport=8080 profile=private,domain

if errorlevel 1 (
    echo [ERRO] Nao foi possivel adicionar a regra no Firewall do Windows.
    pause
    exit /b 1
)

echo.
echo [OK] Porta 8080 liberada na rede local!
echo Certifique-se de que o Wi-Fi do Windows esta marcado como rede "Privada".
echo.
pause
