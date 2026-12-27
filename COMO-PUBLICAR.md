# Como publicar no GitHub (primeira vez)

O repositório local já está pronto (código, version.json e este roteiro).
Falta só o login do Pedro no GitHub — uma vez só, no computador dele ou aqui:

1. Instalar o GitHub CLI se precisar: https://cli.github.com
2. Fazer login: `gh auth login` (escolher GitHub.com → HTTPS → login pelo navegador)
3. Na pasta do projeto, rodar: `./publicar.sh`

O script cria o repositório público `consultorio-psicologia` na conta
Pedro-Afonso3, envia o código e cria a release v1.0 com o `consultorio.apk`.
Depois disso, a atualização automática do app passa a funcionar: é só publicar
releases novas e atualizar o `version.json` (ver README).
