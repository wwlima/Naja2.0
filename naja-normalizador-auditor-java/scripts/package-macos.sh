#!/usr/bin/env bash
set -Eeuo pipefail
ROOT="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

: "${JAVA_HOME:?Defina JAVA_HOME apontando para um JDK 25.}"
[[ -x "$JAVA_HOME/bin/jpackage" ]] || { echo "Erro: jpackage não encontrado em $JAVA_HOME/bin" >&2; exit 2; }
command -v mvn >/dev/null || { echo "Erro: Maven não encontrado no PATH." >&2; exit 2; }
command -v sips >/dev/null || { echo "O macOS sips não foi encontrado." >&2; exit 2; }
command -v iconutil >/dev/null || { echo "iconutil não encontrado. Instale as ferramentas de linha de comando do Xcode." >&2; exit 2; }

PACKAGE_TYPE="${1:-dmg}"
case "$PACKAGE_TYPE" in dmg|pkg) ;;
  *) echo "Uso: $0 [dmg|pkg]" >&2; exit 2 ;;
esac

mvn -B clean package org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy-dependencies \
  -DincludeScope=runtime -DoutputDirectory=target/jpackage-input/lib
mkdir -p target/jpackage-input target/dist/macos target/naja.iconset
cp target/naja-normalizador-auditor-java-2.0.0.jar target/jpackage-input/
rm -rf target/dist/macos/* target/naja.iconset
mkdir -p target/naja.iconset
SOURCE_ICON="$ROOT/src/main/resources/images/naja-icon.png"
for size in 16 32 128 256 512; do
  sips -z "$size" "$size" "$SOURCE_ICON" --out "target/naja.iconset/icon_${size}x${size}.png" >/dev/null
  double=$((size * 2))
  if (( double <= 1024 )); then
    sips -z "$double" "$double" "$SOURCE_ICON" --out "target/naja.iconset/icon_${size}x${size}@2x.png" >/dev/null
  fi
done
iconutil -c icns target/naja.iconset -o target/naja.icns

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
  --dest target/dist/macos \
  --icon target/naja.icns \
  --mac-package-identifier br.com.wwlima.naja \
  --mac-package-name "NAJA - Normalizador e auditor Java"

echo "Empacotamento concluído. Saída: target/dist/macos"
