# AutoGest Server Desktop (`.exe` + Banco SQLite Local)

Este pacote transforma um computador Windows no **servidor central da oficina**, com banco de dados SQLite real (`autogest_producao.db`) salvo na mesma pasta do executável — permitindo que **todos os celulares com o app AutoGest e navegadores da mesma rede Wi-Fi** acessem e sincronizem os mesmos dados em tempo real.

> **Importante:** como o ambiente de nuvem onde o app Android é compilado não gera executáveis Windows (`.exe`) diretamente, basta rodar o script **`build_exe.bat`** no seu PC Windows para gerar o **`AutoGestServer.exe`** oficial em poucos segundos.

## 1. Gerar o `AutoGestServer.exe` no Windows
1. Exporte o projeto em ZIP e abra a pasta **`desktop_server/`** no computador Windows.
2. Instale o **Python 3** (marque a opção **"Add Python to PATH"**).
3. Dê um duplo clique em **`build_exe.bat`**.
4. Ao terminar, copie o arquivo **`dist\AutoGestServer.exe`** para a pasta fixa desejada (ex.: `C:\AutoGestServer\`).

*(Opcional: você também pode rodar sem compilar dando duplo clique em `start_server.bat`.)*

## 2. Primeira execução e criação do Administrador
1. Execute **`AutoGestServer.exe`**.
2. Ele criará automaticamente o arquivo **`autogest_producao.db`** na mesma pasta (nenhum dado existente é apagado ou resetado).
3. No terminal aparecerá o endereço da rede, ex.:
   `http://192.168.1.50:8080`
4. Abra esse endereço no navegador do computador e crie o **Administrador inicial** (login e senha).

## 3. Liberar no Firewall do Windows (se os celulares não conectarem)
No **Prompt de Comando como Administrador**, rode:
```cmd
netsh advfirewall firewall add rule name="AutoGest Server 8080" dir=in action=allow protocol=TCP localport=8080
```

## 4. Conectar os celulares ao Servidor `.exe`
1. Conecte os celulares e o PC na **mesma rede Wi-Fi**.
2. No app Android, toque no **ícone de computador** no topo do painel.
3. Na aba **"Servidor PC (.exe)"**, informe o endereço exibido no computador (ex.: `http://192.168.1.50:8080`).
4. Toque em **Testar**, faça login com a conta criada no servidor do PC e toque em **Sincronizar Agora**.

## 5. Backup do banco de dados
Todos os dados ficam dentro do arquivo **`autogest_producao.db`** na mesma pasta do `AutoGestServer.exe`. Faça cópias periódicas dele para HD externo ou nuvem.
