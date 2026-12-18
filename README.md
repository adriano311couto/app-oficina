automação no GitHub Actions para compilar oAutoGestServer.exe diretamente em um ambiente Windows (sem você precisar instalar Python), o script de liberação do firewall e o guia completo de instalação.
Use o botão GitHub acima para exportar o projeto para sua conta e siga estes passos:
Gerar e baixar o .exe no GitHub:
Após exportar, abra o repositório no GitHub → aba Ações→Compile o AutoGestServer.exe (Windows).
Clique em Executar fluxo de trabalho (se ainda não tiver iniciado sozinho).
Quando ficar verde, baixe Servidor AutoGest-Windows em Artefatos e extraia o ZIP AutoGestServer-Windows-x64.zip. (Opcional: criar uma tag como v1.0.0 gera uma Release automática com o .exe.)
Instalar e iniciar no PC servidor (Windows):
CópiaAutoGestServer.exeeliberar_firewall.bat para uma pasta fixa (ex.: C:\AutoGestServer\).
Clique com o botão direito em liberar_firewall.bat→Executar como administrador (libera a porta 8080 apenas em rede privada/domínio).
ExecutarAutoGestServer.exe (se o SmartScreen avisar, clique em Mais informações→Executar assim mesmo). Ele cria o banco autogest_producao.db na mesma pasta e mostra o endereço local (ex.: http://192.168.1.50:8080).
Abra esse endereço no navegador do servidor e crie o Administrador inicial (após isso, a tela inicial de cadastro trava automaticamente).
Abrir em outros computadores locais:
Na mesma rede Wi-Fi/cabo, abra o navegador e acesse o mesmo endereço exibido pelo servidor (ex.: http://192.168.1.50:8080).
Abrir e sincronizar nos celulares (Android):
Conecte os celulares na mesma rede Wi-Fi do PC (fora da rede visitante).
Sem aplicativo, sem toqueícone de computadorsem pinta → aba"Servidor PC (.exe)".
Informe o endereço (ex.: http://192.168.1.50:8080), toque em Testar, faça login e toque em Sincronizar Agora. Todos os dados existentes são preservados.
(O passo a passo completo, incluindo como iniciar junto com o Windows e fazer backup do banco, também está salvo em desktop_server/README_WINDOWS.md dentro do pacote baixado.)
