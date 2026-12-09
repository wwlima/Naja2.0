#!/usr/bin/env bash
set -Eeuo pipefail
ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

: "${JAVA_HOME:?Defina JAVA_HOME apontando para um JDK 25.}"
[[ -x "$JAVA_HOME/bin/jpackage" ]] || { echo "Erro: jpackage não encontrado em $JAVA_HOME/bin" >&2; exit 2; }
command -v mvn >/dev/null || { echo "Erro: Maven não encontrado no PATH." >&2; exit 2; }

PACKAGE_TYPE="${1:-}"
if [[ -z "$PACKAGE_TYPE" ]]; then
  if [[ -f /etc/debian_version ]]; then
    PACKAGE_TYPE=deb
    command -v fakeroot >/dev/null || { echo "Instale fakeroot para gerar o pacote .deb (ex.: sudo apt install fakeroot)." >&2; exit 2; }
    command -v dpkg-deb >/dev/null || { echo "Instale dpkg-deb antes de empacotar." >&2; exit 2; }
  elif command -v rpmbuild >/dev/null; then
    PACKAGE_TYPE=rpm
  else
    echo "Não identifiquei um construtor .deb/.rpm. Instale rpm-build ou fakeroot/dpkg-deb conforme sua distribuição." >&2
    exit 2
  fi
fi
case "$PACKAGE_TYPE" in
  deb) command -v fakeroot >/dev/null && command -v dpkg-deb >/dev/null || { echo "Para .deb, instale fakeroot e dpkg-deb." >&2; exit 2; } ;;
  rpm) command -v rpmbuild >/dev/null || { echo "Para .rpm, instale rpm-build (comando rpmbuild)." >&2; exit 2; } ;;
  *) echo "Uso: $0 [deb|rpm]" >&2; exit 2 ;;
esac

mvn -B clean package org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy-dependencies \
  -DincludeScope=runtime -DoutputDirectory=target/jpackage-input/lib
mkdir -p target/jpackage-input target/dist/linux
cp target/naja-normalizador-auditor-java-2.0.0.jar target/jpackage-input/
rm -rf target/dist/linux/*

"$JAVA_HOME/bin/jpackage" \
  --type "$PACKAGE_TYPE" \
  --name "NAJA - Normalizador e auditor Java" \
  --app-version 2.0.0 \
  --vendor "William Lima" \
  --description "Normalizador e auditor de projetos Java" \
  --input target/jpackage-input \
  --main-jar naja-normalizador-auditor-java-2.0.0.jar \
  --main-class br.com.wwlima.naja.app.NormalizadorApplication \
  --class-path 'lib/*' \
  --module-path "$JAVA_HOME/jmods:target/jpackage-input/lib" \
  --add-modules javafx.controls,jdk.compiler \
  --java-options '--add-modules=javafx.controls,jdk.compiler' \
  --jlink-options --bind-services \
  --dest target/dist/linux \
  --icon assets/naja.png \
  --linux-package-name naja \
  --linux-app-category Utility \
  --linux-shortcut

echo "Empacotamento concluído. Saída: target/dist/linux"
