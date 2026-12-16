#!/usr/bin/env bash
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
python3 "$root/workspace.py" >/dev/null
stock_jar="${SAGETV_JAR:-$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/deps/stock/Sage.jar}"
if [[ ! -f "$stock_jar" ]]; then
  echo 'An unmodified stock Sage.jar is required in .deps/stock or SAGETV_JAR.' >&2
  exit 2
fi
mkdir -p "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/classes" "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/output/dist/dev"
find "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/classes" -type f -name '*.class' -delete
mapfile -d '' sources < <(find "$root/src/main/java" -type f -name '*.java' -print0)
javac --release 8 -cp "$stock_jar" -d "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/classes" "${sources[@]}"
python3 "$root/scripts/build_jar.py"
if jar tf "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/output/dist/dev/VibeClientExtensionPlugin.jar" | grep -q '^sage/'; then
  echo 'SageTV Core classes leaked into plugin JAR.' >&2
  exit 3
fi
echo "PASS: built $root/../../workspace/opensagetv-vibe-client-extension-Plugin/output/dist/dev/VibeClientExtensionPlugin.jar"
