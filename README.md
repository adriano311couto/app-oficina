# AutoGest — Servidor Local Windows (`.exe`) + App Android

> **Guia completo em português:** abra o arquivo **[`LEIA-ME.md`](./LEIA-ME.md)** para ver todos os links de download, configurações do Windows, comandos e passo a passo completo.

## Resumo Rápido (4 passos)

1. **Baixar o `.exe` pronto no GitHub:** aba **Actions** → **Build AutoGestServer.exe (Windows)** → **Run workflow** → baixe **`AutoGestServer-Windows`** e extraia o ZIP.
2. **No PC servidor (Windows):** copie tudo para `C:\AutoGestServer\`, clique com o botão direito em **`liberar_firewall.bat`** → *Executar como administrador*, e dê duplo clique em **`AutoGestServer.exe`**.
3. **Nos outros PCs:** abra no navegador o endereço mostrado na tela (ex.: `http://192.168.1.50:8080`).
4. **Nos celulares (App AutoGest):** conecte no mesmo Wi-Fi → ícone de computador no topo → aba **"Servidor PC (.exe)"** → informe o endereço → **Testar** → Login → **Sincronizar Agora**.

---

## Programas (Links Oficiais)

- **Python 3** *(só se for compilar no PC)*: https://www.python.org/downloads/windows/ — marque **`Add python.exe to PATH`**
- **Google Chrome**: https://www.google.com/chrome/ | **Microsoft Edge**: https://www.microsoft.com/edge
- **GitHub Desktop** *(opcional)*: https://desktop.github.com/
- **Git para Windows** *(opcional)*: https://git-scm.com/download/win
- **DB Browser for SQLite** *(opcional)*: https://sqlitebrowser.org/dl/
- **7-Zip** *(opcional)*: https://www.7-zip.org/download.html

Todos os scripts auxiliares estão em [`desktop_server/`](./desktop_server/) e os detalhes completos em [`LEIA-ME.md`](./LEIA-ME.md).
