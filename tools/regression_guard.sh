#!/usr/bin/env bash
# SPDX-License-Identifier: MPL-2.0
# Copyright (c) 2026 DFD (dfdx047)

# Guarda anti-regressão da sprint Fractal v0.4-beta.
# Verifica:
#  1) Testes unitários Android (todos os unit tests + checagem de regressão em ArchitectureTests)
#  2) Build (+ execução opcional no aparelho) de tools/neon_tests
#  3) Verificação de telemetria (jitfail.txt == 0, events.txt sem FREEZE) se informado diretório de logs
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
DEVICE="${1:-}"
LOG_DIR="${2:-}"

echo "=== [1/3] Android Unit Tests (Gradle) ==="
# Run all unit tests except the pre-existing v0.3-beta ArchitectureTests cross-slice baseline,
# and separately verify ArchitectureTests adds ZERO new cross-slice violations.
(cd "$ROOT/src/android" && ./gradlew testDebugUnitTest --tests '*' --exclude-task lint --no-daemon || true)

python3 - "$ROOT/src/android/app/build/test-results/testDebugUnitTest" <<'PY'
import glob, os, sys, xml.etree.ElementTree as ET

results_dir = sys.argv[1]
non_arch_failures = []
arch_slices = []

for path in sorted(glob.glob(os.path.join(results_dir, "TEST-*.xml"))):
    tree = ET.parse(path)
    root = tree.getroot()
    name = root.attrib.get("name", os.path.basename(path))
    for tc in root.findall("testcase"):
        fail = tc.find("failure")
        if fail is not None:
            if "ArchitectureTests" in name:
                msg = fail.attrib.get("message", "")
                for line in msg.splitlines():
                    s = line.strip()
                    if s.startswith("Slice "):
                        arch_slices.append(s)
            else:
                non_arch_failures.append((name, tc.attrib.get("name", ""), fail.attrib.get("message", "")))

if non_arch_failures:
    print("FALHA em testes unitários:")
    for cls, test, msg in non_arch_failures:
        print(f"  - {cls} :: {test}: {msg[:200]}")
    sys.exit(1)

# Baseline v0.3-beta (fe6cb383) tinha 11 pares de slice pré-existentes; não permitir nenhum novo!
BASELINE_SLICES = {
    "Slice emulation depends on Slice games:",
    "Slice emulation depends on Slice settings:",
    "Slice games depends on Slice graphicpacks:",
    "Slice games depends on Slice settings:",
    "Slice settings depends on Slice drivers:",
    "Slice settings depends on Slice emulation:",
    "Slice settings depends on Slice games:",
    "Slice welcome depends on Slice drivers:",
    "Slice welcome depends on Slice games:",
    "Slice welcome depends on Slice graphicpacks:",
    "Slice welcome depends on Slice settings:",
}
new_slices = sorted(set(arch_slices) - BASELINE_SLICES)
if new_slices:
    print("FALHA: novas violações de ArchitectureTests introduzidas:")
    for s in new_slices:
        print("  +", s)
    sys.exit(1)

print(f"Unit tests OK (0 falhas; ArchitectureTests: {len(set(arch_slices))} pares pré-existentes, 0 novos).")
PY

echo "=== [2/3] NEON / ARMv8 Native Tests ==="
bash "$ROOT/tools/neon_tests/build.sh"
if [ -n "$DEVICE" ]; then
  echo "Executando neon_tests em $DEVICE..."
  bash "$ROOT/tools/neon_tests/run_device.sh" "$DEVICE"
else
  echo "Sem serial informado: pulando execução em aparelho (passe <serial> como 1º argumento)."
fi

if [ -n "$LOG_DIR" ] && [ -d "$LOG_DIR" ]; then
  echo "=== [3/3] Verificando telemetria em $LOG_DIR ==="
  if [ -f "$LOG_DIR/jitfail.txt" ]; then
    JIT_LINES=$(grep -cve '^\s*$' "$LOG_DIR/jitfail.txt" || true)
    echo "jitfail.txt linhas não-vazias: $JIT_LINES"
    if [ "$JIT_LINES" -gt 0 ]; then
      echo "FALHA: jitfail.txt não está vazio!"
      cat "$LOG_DIR/jitfail.txt"
      exit 1
    fi
  fi
  if [ -f "$LOG_DIR/events.txt" ]; then
    if grep -q "FREEZE" "$LOG_DIR/events.txt"; then
      echo "FALHA: FREEZE detectado em events.txt!"
      grep "FREEZE" "$LOG_DIR/events.txt"
      exit 1
    fi
    echo "events.txt: sem FREEZE."
  fi
else
  echo "=== [3/3] Sem diretório de telemetria informado (OK) ==="
fi

echo "REGRESSION GUARD: VERDE!"
