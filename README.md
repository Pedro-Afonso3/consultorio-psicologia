# Consultório — Sistema para Psicólogos

App Android (Java puro, sem AndroidX) para gestão de consultório de psicologia:
Hoje, Agenda, Pacientes (ficha, histórico e evolução por sessão) e Financeiro
(recebido no mês, a receber, gráfico dos últimos 6 meses).

- Dados salvos só no aparelho (SharedPreferences/JSON), com exportar/importar backup.
- Atualização automática pelo GitHub: o app lê `version.json` na raiz da branch
  `main` (via API, sem cache) e baixa o APK da release para a pasta Downloads.
- Pacote: `com.pedro.consultorio` · minSdk 24 · targetSdk 34.

## Publicar uma versão nova

1. Suba `versionCode`/`versionName` no `AndroidManifest.xml`, em `VERSAO_ATUAL`/
   `VERSAO_NOME` no `MainActivity.java` e no `version.json` (com a URL da nova release).
2. Rode `./build.sh` (usa a keystore local `consultorio.keystore`, fora do Git —
   nunca troque a assinatura, senão o Android bloqueia atualizar por cima).
3. Commit + push, e crie a release com o APK:
   `gh release create vX.Y ~/workspace/your_files/consultorio.apk --title "Consultório vX.Y"`
