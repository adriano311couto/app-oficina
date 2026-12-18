# AutoGest Server Desktop (`.exe` + Banco SQLite Local)

Este pacote transforma um computador Windows no **servidor central da oficina**, com banco de dados SQLite real (`autogest_producao.db`) salvo na mesma pasta do executável — permitindo que **todos os celulares com o app AutoGest e navegadores da mesma rede Wi-Fi/cabo** acessem e sincronizem os mesmos dados.

---

## Passo 1: Baixar o `AutoGestServer.exe` pronto pelo GitHub (Recomendado — sem instalar Python)

O repositório já inclui a automação `.github/workflows/build-windows-exe.yml`, que compila o `.exe` diretamente em um servidor Windows do GitHub:

1. Exporte este projeto para sua conta do GitHub usando o botão **GitHub** no chat do AI Studio.
2. Abra o repositório no GitHub e clique na aba **Actions**.
3. No menu esquerdo, clique em **Build AutoGestServer.exe (Windows)**.
4. Se ainda não tiver rodado, clique em **Run workflow** → **Run workflow** (leva cerca de 1 a 2 minutos).
5. Ao aparecer o ícone verde de sucesso, abra a execução e baixe o arquivo **`AutoGestServer-Windows`** (em **Artifacts**).
6. Extraia o ZIP `AutoGestServer-Windows-x64.zip` — dentro dele estará o **`AutoGestServer.exe`** pronto para usar junto com os scripts auxiliares.

*(Opcional: para criar uma versão fixa em **Releases**, basta criar uma tag como `v1.0.0` no GitHub.)*

### Alternativa: Compilar localmente no seu PC Windows (com Python)
1. Instale o **Python 3** marcando **"Add Python to PATH"**.
2. Abra `desktop_server\` e dê duplo clique em **`build_exe.bat`**.
3. O executável será gerado em `dist\AutoGestServer.exe`.
*(Ou rode sem compilar dando duplo clique em `start_server.bat`.)*

---

## Passo 2: Instalar e abrir o servidor no computador Windows

1. Crie uma pasta fixa, por exemplo: **`C:\AutoGestServer\`**.
2. Copie para dentro dela:
   - `AutoGestServer.exe`
   - `liberar_firewall.bat`
3. Dê um duplo clique em **`AutoGestServer.exe`**.
   - Se o Windows SmartScreen exibir aviso por ser um executável recém-gerado, clique em **Mais informações** → **Executar assim mesmo**.
4. Na primeira abertura, o servidor cria automaticamente o banco **`autogest_producao.db`** na mesma pasta (nenhum dado existente é apagado ou resetado).
5. Mantenha a janela do terminal aberta enquanto quiser que os celulares e outros computadores acessem o sistema. Ela exibirá o endereço da sua rede, por exemplo:
   ```text
   http://192.168.1.50:8080
   ```
6. Abra esse endereço no navegador do próprio computador (`http://localhost:8080` ou o IP mostrado) e crie a conta de **Administrador inicial**. Após criar esse primeiro administrador, a tela de configuração inicial é bloqueada permanentemente.

---

## Passo 3: Liberar a rede no Firewall do Windows

Para que celulares e outros computadores consigam acessar o servidor:

1. Certifique-se de que a rede Wi-Fi/cabo do Windows está definida como **Rede Privada** (Configurações → Rede e Internet → Propriedades).
2. Clique com o botão direito em **`liberar_firewall.bat`** e escolha **Executar como administrador**.

*(Ou execute manualmente no Prompt de Comando como Administrador:)*
```cmd
netsh advfirewall firewall add rule name="AutoGest Server 8080" dir=in action=allow protocol=TCP localport=8080 profile=private,domain
```

Se precisar conferir o IP do servidor manualmente a qualquer momento:
```cmd
ipconfig
```
Procure o campo **Endereço IPv4** (ex.: `192.168.1.50`).

---

## Passo 4: Abrir em outros computadores da oficina (sem instalar nada)

1. Conecte o outro computador (Windows, Mac ou Linux) na **mesma rede Wi-Fi ou cabo** do servidor.
2. Abra qualquer navegador (Chrome, Edge, Firefox).
3. Digite o endereço exibido na janela do `AutoGestServer.exe` (ex.: `http://192.168.1.50:8080`).
4. Entre com o usuário e senha criados no servidor.

---

## Passo 5: Abrir e conectar nos celulares (App Android)

1. Conecte os celulares na **mesma rede Wi-Fi** do computador servidor (evite rede "Visitante/Guest", pois ela isola os dispositivos).
2. Abra o app **AutoGest** no celular.
3. Toque no **ícone de computador** no topo do painel.
4. Na aba **"Servidor PC (.exe)"**:
   - Informe o endereço do servidor (ex.: `http://192.168.1.50:8080`).
   - Toque em **Testar** para confirmar a conexão.
   - Faça login com seu usuário e senha do servidor.
   - Toque em **Sincronizar Agora** (envio e recebimento aditivo — nenhum dado existente é apagado ou resetado).

*(Dica: você também pode acessar pelo navegador do celular usando o mesmo endereço `http://192.168.1.50:8080`.)*

---

## Passo 6: Operação diária, inicialização automática e backup

- **Iniciar junto com o Windows:** pressione `Win + R`, digite `shell:startup`, pressione Enter e crie dentro dessa pasta um **atalho** para `C:\AutoGestServer\AutoGestServer.exe`.
- **Evitar troca de IP:** no painel do seu roteador Wi-Fi, reserve um **IP fixo (DHCP Reservation)** para o computador servidor.
- **Backup dos dados:** todo o banco fica em **`autogest_producao.db`** dentro de `C:\AutoGestServer\`. Feche o servidor (ou copie em intervalo calmo) e faça backup diário para pen drive, HD externo ou nuvem.
- **Segurança:** a porta `8080` é destinada à **rede local** da oficina. Não exponha essa porta diretamente na internet sem VPN ou proxy HTTPS.
