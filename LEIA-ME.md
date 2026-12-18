# AutoGest — Guia Simples de Instalação (Windows + Celulares + GitHub)

Guia rápido para baixar os programas, gerar/abrir o servidor local **`AutoGestServer.exe`** (banco SQLite `autogest_producao.db`) e conectar todos os computadores e celulares da oficina na mesma rede Wi-Fi.

---

## 1. Programas e Links Oficiais (Windows)

> **Dica:** se você baixar o `.exe` pronto pelo **GitHub Actions** (Passo 2, Opção A), **não precisa instalar Python**. Só instale os programas abaixo se quiser compilar localmente no PC ou usar as ferramentas extras.

| Programa | Para que serve | Link oficial | Configuração ao instalar |
| :--- | :--- | :--- | :--- |
| **Python 3** | Compilar o `.exe` no PC (opcional se usar GitHub Actions) | https://www.python.org/downloads/windows/ | **OBRIGATÓRIO:** marque a caixa **`Add python.exe to PATH`** na primeira tela |
| **Google Chrome** ou **Edge** | Abrir o sistema nos computadores locais | https://www.google.com/chrome/ ou https://www.microsoft.com/edge | Instalação padrão |
| **GitHub Desktop** *(opcional)* | Baixar/atualizar o repositório sem digitar comandos | https://desktop.github.com/ | Entrar com a mesma conta GitHub conectada aqui |
| **Git para Windows** *(opcional)* | Usar comandos `git` no terminal | https://git-scm.com/download/win | Instalação padrão (clicar *Next*) |
| **DB Browser for SQLite** *(opcional)* | Visualizar ou conferir o arquivo `autogest_producao.db` | https://sqlitebrowser.org/dl/ | Baixe *Standard installer for 64-bit Windows* |
| **7-Zip** *(opcional)* | Extrair arquivos `.zip` rapidamente | https://www.7-zip.org/download.html | Baixe *64-bit Windows x64* |
| **Android Studio** *(opcional)* | Apenas se quiser compilar o app Android no PC | https://developer.android.com/studio | Instalação padrão |

---

## 2. Como Gerar ou Baixar o `AutoGestServer.exe`

### Opção A — Mais Fácil (Direto no GitHub, sem instalar Python)
1. Envie este projeto para sua conta usando o botão **GitHub** do AI Studio.
2. Abra seu repositório no GitHub → aba **Actions**.
3. Clique em **Build AutoGestServer.exe (Windows)**.
4. Clique em **Run workflow** → **Run workflow** *(aguarde ~1–2 minutos até ficar verde)*.
5. Abra a execução concluída, baixe **`AutoGestServer-Windows`** (em **Artifacts**) e extraia o arquivo **`AutoGestServer-Windows-x64.zip`**.

### Opção B — Gerar no seu próprio PC Windows
1. Instale o **Python 3** (marcando **`Add python.exe to PATH`**).
2. Abra a pasta **`desktop_server\`**.
3. Dê duplo clique em **`build_exe.bat`**.
4. O arquivo pronto estará em **`desktop_server\dist\AutoGestServer.exe`**.

---

## 3. Instalar e Ligar o Servidor no PC Principal (Windows)

1. Crie a pasta **`C:\AutoGestServer\`** e copie para dentro dela:
   - `AutoGestServer.exe`
   - `liberar_firewall.bat`
   - `backup_banco.bat`
   - `criar_atalho_inicializacao.bat`
2. Defina o Wi-Fi/cabo do Windows como **Rede Privada**:
   - *Configurações → Rede e Internet → Propriedades da rede → Perfil: **Privado***.
3. Clique com o botão direito em **`liberar_firewall.bat`** → **Executar como administrador**.
4. Dê duplo clique em **`AutoGestServer.exe`**.
   - Se aparecer aviso do Windows SmartScreen: clique em **Mais informações** → **Executar assim mesmo**.
   - Ele cria automaticamente o banco **`autogest_producao.db`** na mesma pasta (nunca apaga dados existentes).
5. Anote o endereço que aparece na janela preta, por exemplo:
   ```text
   http://192.168.1.50:8080
   ```
6. Abra esse endereço no navegador do próprio PC e crie o **Administrador inicial**. *(Depois de criado, essa tela de cadastro inicial trava automaticamente.)*

---

## 4. Abrir nos Outros Computadores e nos Celulares

### Em outros computadores da oficina (sem instalar nada)
1. Conecte na **mesma rede Wi-Fi ou cabo**.
2. Abra o **Chrome** ou **Edge**.
3. Digite o endereço exibido pelo servidor (ex.: `http://192.168.1.50:8080`) e faça login.

### Nos celulares Android (App AutoGest)
1. Conecte o celular na **mesma rede Wi-Fi** *(não use rede Visitante/Guest)*.
2. Abra o app **AutoGest** → toque no **ícone de computador** no topo.
3. Entre na aba **"Servidor PC (.exe)"**.
4. Digite o endereço (ex.: `http://192.168.1.50:8080`) → toque em **Testar**.
5. Faça login com o usuário do servidor e toque em **Sincronizar Agora**.
   *(A sincronização é aditiva: nenhum dado existente é apagado ou resetado.)*

---

## 5. Comandos Rápidos para Windows (Prompt / PowerShell)

**Conferir se o Python está instalado:**
```cmd
python --version
```

**Ver o IP do computador servidor:**
```cmd
ipconfig
```
*(Procure a linha **Endereço IPv4**.)*

**Liberar a porta 8080 manualmente (executar como Administrador):**
```cmd
netsh advfirewall firewall add rule name="AutoGest Server 8080" dir=in action=allow protocol=TCP localport=8080 profile=private,domain
```

**Testar se o servidor está respondendo no próprio PC:**
```cmd
curl http://localhost:8080/api/health
```

**Instalar o Python via winget (opcional, se preferir por comando):**
```cmd
winget install --id Python.Python.3.12 -e --source winget
```

---

## 6. Facilitadores Incluídos na Pasta `desktop_server\`

- **`liberar_firewall.bat`** — libera a porta `8080` apenas em rede Privada/Domínio (executar como Administrador).
- **`backup_banco.bat`** — cria uma cópia segura com data/hora de `autogest_producao.db` dentro de `backups\`.
- **`criar_atalho_inicializacao.bat`** — faz o `AutoGestServer.exe` iniciar automaticamente toda vez que o Windows ligar.
- **`start_server.bat`** — inicia o servidor direto pelo Python sem precisar gerar `.exe`.
- **`build_exe.bat`** — gera o `AutoGestServer.exe` localmente usando PyInstaller.

---

## 7. Dicas Importantes de Produção

- **IP Fixo:** no roteador Wi-Fi, reserve um IP fixo (*DHCP Reservation*) para o PC servidor para o endereço não mudar após reiniciar o roteador.
- **Backup:** execute `backup_banco.bat` todo fim de expediente e copie a pasta `backups\` para pen drive, HD externo ou nuvem.
- **Segurança:** use a porta `8080` apenas na rede interna da oficina (não abra essa porta direto para a internet sem VPN ou HTTPS).
