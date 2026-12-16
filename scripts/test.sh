#!/usr/bin/env bash
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
python3 "$root/workspace.py" >/dev/null
bash "$root/scripts/build.sh"
stock_jar="${SAGETV_JAR:-$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/deps/stock/Sage.jar}"
SAGETV_JAR="$stock_jar" python3 -m unittest discover -s "$root/tests" -p test_stock_api_names.py
mkdir -p "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/test-classes"
mapfile -d '' test_sources < <(find "$root/src/test/java" -type f -name '*.java' -print0)
javac --release 8 -cp "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/classes:$stock_jar" -d "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/test-classes" "${test_sources[@]}"
java -cp "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/test-classes:$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/classes:$stock_jar" \
  org.opensagetv.vibe.clientextension.ConfigContractTest
java -cp "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/test-classes:$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/classes:$stock_jar" \
  org.opensagetv.vibe.clientextension.TsRestartContractTest
java -cp "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/test-classes:$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/classes:$stock_jar" \
  org.opensagetv.vibe.clientextension.PushAudioTrackOrderTest
java -cp "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/test-classes:$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/classes:$stock_jar" \
  org.opensagetv.vibe.clientextension.DiagnosticStoreTest
java -cp "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/test-classes:$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/classes:$stock_jar" \
  org.opensagetv.vibe.clientextension.ServerIncidentCaptureTest
java -cp "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/test-classes:$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/classes:$stock_jar" \
  org.opensagetv.vibe.clientextension.OwnedDvdContractTest
java -cp "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/test-classes:$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/classes:$stock_jar" \
  org.opensagetv.vibe.clientextension.DvdCapabilityTest
java -cp "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/test-classes:$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/classes:$stock_jar" \
  org.opensagetv.vibe.clientextension.PlaybackCaptionStateTest
java -cp "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/test-classes:$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/classes:$stock_jar" \
  org.opensagetv.vibe.clientextension.DvdStartupPolicyTest
java -cp "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/test-classes:$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/classes:$stock_jar" \
  org.opensagetv.vibe.clientextension.StockServiceTest
# Compile production only against stock Core above. Shadow the player boundary
# solely in this isolated JVM to deterministically inject seek/free races and
# the malformed-index exception; these are not physical disc acceptance gates.
mkdir -p "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/recovery-test-classes"
mapfile -d '' recovery_sources < <(find "$root/src/test/recovery-java" -type f -name '*.java' -print0)
javac --release 8 -cp "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/test-classes:$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/classes:$stock_jar" \
  -d "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/recovery-test-classes" "${recovery_sources[@]}"
java -cp "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/recovery-test-classes:$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/test-classes:$root/../../workspace/opensagetv-vibe-client-extension-Plugin/tmp/build/classes:$stock_jar" \
  org.opensagetv.vibe.clientextension.RecoverySafetyTest
jar tf "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/output/dist/dev/VibeClientExtensionPlugin.jar" |
  grep -Fxq 'org/opensagetv/vibe/clientextension/ClientExtensionDvdPlayer.class'
jar tf "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/output/dist/dev/VibeClientExtensionPlugin.jar" |
  grep -Fxq 'org/opensagetv/vibe/clientextension/ClientExtensionPlugin.class'
if jar tf "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/output/dist/dev/VibeClientExtensionPlugin.jar" | grep -Eq '^sage/'; then
  echo 'Plugin JAR must not bundle SageTV Core or test fakes.' >&2
  exit 3
fi
if grep -R -E 'ProcessBuilder|Runtime\.getRuntime\(\)\.exec|ffmpeg_MIM|ffmpeg\.real\.ini' \
    "$root/src/main/java"; then
  echo 'The companion must use the separate FFmpeg/MIM provider.' >&2
  exit 3
fi
echo 'PASS: stock player-hook and FFmpeg separation contracts'
if jar tf "$root/../../workspace/opensagetv-vibe-client-extension-Plugin/output/dist/dev/VibeClientExtensionPlugin.jar" | grep -q 'DiagnosticHttpServer'; then
  echo 'The Android diagnostic web server must not be bundled with Client Extension.' >&2
  exit 3
fi
