#!/usr/bin/env bash
# SPDX-License-Identifier: MPL-2.0
# Copyright (c) 2026 DFD (dfdx047)

# Monitora novos jogos de Wii U baixando em /mnt/jogos/Minerva_Myrient e Downloads.
# Detecta arquivos sparse de torrent comparando blocos alocados (st_blocks*512) vs tamanho lógico,
# e verifica arquivos .part / .crdownload / .aria2 / .qb e integridade de .zip concluídos (VERIFY_ZIP=1).
set -euo pipefail

ROOT_DIRS=(
  "/mnt/jogos/Minerva_Myrient"
  "$HOME/Downloads/Telegram Desktop"
)
ARCHIVE_DIR="/mnt/elements/Acervo de Emulacao/Nintendo/Wii U (WUA)"
VERIFY_ZIP="${VERIFY_ZIP:-0}"

python3 - "$VERIFY_ZIP" "$ARCHIVE_DIR" "${ROOT_DIRS[@]}" <<'PY'
import os, sys, zipfile, time

verify_zip = sys.argv[1] == "1"
archive_dir = sys.argv[2]
roots = sys.argv[3:]

EXTS = (".wua", ".wux", ".wud", ".rpx", ".zip", ".rar", ".7z", ".part", ".parts", ".crdownload", ".aria2", ".qb")
WIIU_HINTS = ("wii u", "wux", "wua", "wud", "nba 2k13", "fatal frame", "game & wario", "child of light",
              "rabbids", "cloudberry", "just dance", "wonderful 101", "tokyo mirage", "lego city",
              "nintendo land", "minecraft", "wii sports", "mario tennis", "mass effect", "trine 2",
              "nano assault", "affordable space", "axiom verge", "skylanders", "binding of isaac")

seen = set()
completed = []
in_progress = []

for root in roots:
    if not os.path.isdir(root):
        continue
    is_myrient = "Minerva_Myrient" in root
    for dirpath, dirnames, filenames in os.walk(root):
        for fn in sorted(filenames):
            if fn.startswith("."):
                continue
            low = fn.lower()
            if not low.endswith(EXTS):
                continue
            if not is_myrient:
                if not (low.endswith((".wua", ".wux", ".wud")) or any(h in low for h in WIIU_HINTS)):
                    continue
                if "deluxe" in low or "odyssey" in low:
                    continue
            full = os.path.join(dirpath, fn)
            if full in seen:
                continue
            seen.add(full)
            try:
                st = os.stat(full)
            except OSError:
                continue
            alloc = st.st_blocks * 512
            size = st.st_size
            pct = (min(alloc, size) / size * 100.0) if size > 0 else 0.0
            age_s = max(0.0, time.time() - st.st_mtime)
            is_temp = low.endswith((".part", ".parts", ".crdownload", ".aria2", ".qb"))
            is_complete = (not is_temp) and size > 0 and alloc >= size
            status = "CONCLUIDO" if is_complete else "BAIXANDO"
            if is_complete and verify_zip and low.endswith(".zip"):
                try:
                    with zipfile.ZipFile(full, "r") as zf:
                        bad = zf.testzip()
                        status = "CONCLUIDO(ZIP_OK)" if bad is None else f"CORROMPIDO({bad})"
                except Exception as e:
                    status = f"ZIP_ERRO({type(e).__name__})"
            row = (pct, alloc, size, age_s, status, full)
            if is_complete:
                completed.append(row)
            else:
                in_progress.append(row)

print(f"=== SCANNER DE DOWNLOADS FRACTAL v0.4 ({time.strftime('%Y-%m-%d %H:%M:%S')}) ===")
if os.path.isdir(archive_dir):
    wua_count = sum(1 for f in os.listdir(archive_dir) if f.lower().endswith(".wua"))
    print(f"Acervo .wua local pronto: {wua_count} jogos em {archive_dir}")

print(f"\n[CONCLUIDOS: {len(completed)}]")
for pct, alloc, size, age_s, status, full in completed:
    print(f"  100.0%  {size/1e9:6.2f} GB  [{status}]  {os.path.basename(full)}")
    print(f"          -> {full}")

print(f"\n[EM ANDAMENTO: {len(in_progress)}]")
for pct, alloc, size, age_s, status, full in sorted(in_progress, key=lambda r: -r[0]):
    print(f"  {pct:5.1f}%  {alloc/1e9:5.2f}/{size/1e9:5.2f} GB  (mod {int(age_s)}s atras)  {os.path.basename(full)}")
PY
