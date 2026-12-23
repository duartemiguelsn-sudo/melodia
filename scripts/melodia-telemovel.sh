#!/usr/bin/env bash
# Abre a interface do iPhone no PC. Uso: scripts/melodia-telemovel.sh [phone|headless]
set -euo pipefail
cd "$(dirname "$0")/.."
export JAVA_HOME="${MELODIA_JDK:-$HOME/.jdks/jdk-25.0.5.1+2}"
export MELODIA_PHONE="${1:-phone}"
base="$(cygpath -m "$PWD" 2>/dev/null || pwd)/build/melodia-dados"
export XDG_DATA_HOME="$base/data" XDG_CACHE_HOME="$base/cache" XDG_STATE_HOME="$base/state" XDG_CONFIG_HOME="$base/config"
# Mais memória do que o normal: sem isto a compilação demora várias vezes mais.
# A cache de configuração guardaria o modo (janela ou teste) da última vez.
exec ./gradlew :desktopApp:run --no-configuration-cache --console=plain "-Dorg.gradle.jvmargs=-Xmx9g -XX:MaxMetaspaceSize=1g -XX:+UseParallelGC -Dfile.encoding=UTF-8"
