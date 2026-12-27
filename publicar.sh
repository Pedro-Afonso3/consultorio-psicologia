#!/bin/bash
set -e
cd "$(dirname "$0")"
if ! gh auth status >/dev/null 2>&1; then
  echo "Faz login primeiro: gh auth login"
  exit 1
fi
APK="$HOME/workspace/your_files/consultorio.apk"
if [ ! -f "$APK" ]; then
  echo "APK não encontrado em $APK — roda ./build.sh antes."
  exit 1
fi
if ! gh repo view Pedro-Afonso3/consultorio-psicologia >/dev/null 2>&1; then
  gh repo create consultorio-psicologia --public --source=. --remote=origin --push
else
  git push -u origin main || git push -u origin master
fi
gh release create v1.0 "$APK" --title "Consultório v1.0" \
  --notes "Primeira versão: Hoje, Agenda, Pacientes com prontuário/evolução e Financeiro."
echo "Publicado! Release: https://github.com/Pedro-Afonso3/consultorio-psicologia/releases/tag/v1.0"
