#!/usr/bin/env python3
# SPDX-License-Identifier: MPL-2.0
# Copyright (c) 2026 DFD (dfdx047)

"""
Extrator de Updates (0005000e) e DLCs (0005000c) a partir de arquivos .wua (ZArchive).
- Modo 'scan [dir]': lista todos os .wua do acervo que possuem Update e/ou DLC embutidos.
- Modo 'extract <file.wua> <out_dir> [--make-base]': extrai Update e DLC em pastas Loadiine
  (meta/content/code) + pacotes .zip prontos para instalar no Fractal Android, e opcionalmente
  gera um .wua somente jogo base (00050000) para validação Antes x Depois.
"""
import argparse, os, shutil, subprocess, sys, zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
TOOL_SRC = os.path.join(ROOT, "tools", "wua_dlc_tool.cpp")
TOOL_BIN = os.path.join(ROOT, "build", "wua_dlc_tool")
ZA_INC = os.path.join(ROOT, "dependencies", "ZArchive", "include")
ZA_SRC = os.path.join(ROOT, "dependencies", "ZArchive", "src")


def ensure_tool():
    if os.path.isfile(TOOL_BIN) and os.path.getmtime(TOOL_BIN) >= os.path.getmtime(TOOL_SRC):
        return TOOL_BIN
    os.makedirs(os.path.dirname(TOOL_BIN), exist_ok=True)
    sha_obj = os.path.join(os.path.dirname(TOOL_BIN), "sha_256.o")
    subprocess.run(["gcc", "-O2", "-c", os.path.join(ZA_SRC, "sha_256.c"), "-o", sha_obj], check=True)
    cmd = [
        "g++", "-O2", "-std=c++20",
        f"-I{ZA_INC}", f"-I{ZA_SRC}",
        TOOL_SRC,
        os.path.join(ZA_SRC, "zarchivereader.cpp"),
        os.path.join(ZA_SRC, "zarchivewriter.cpp"),
        sha_obj,
        "-lzstd", "-o", TOOL_BIN,
    ]
    subprocess.run(cmd, check=True)
    return TOOL_BIN


def list_partitions(tool, wua_path):
    res = subprocess.run([tool, "list", wua_path], capture_output=True, text=True)
    if res.returncode != 0:
        return []
    parts = []
    for line in res.stdout.strip().splitlines():
        if "\t" in line:
            kind, name = line.split("\t", 1)
            parts.append((kind, name))
    return parts


def zip_dir(src_dir, zip_path):
    os.makedirs(os.path.dirname(zip_path), exist_ok=True)
    with zipfile.ZipFile(zip_path, "w", compression=zipfile.ZIP_STORED) as zf:
        for dirpath, _, filenames in os.walk(src_dir):
            for fn in sorted(filenames):
                full = os.path.join(dirpath, fn)
                rel = os.path.relpath(full, src_dir)
                zf.write(full, rel)


def main():
    ap = argparse.ArgumentParser()
    sub = ap.add_subparsers(dest="cmd", required=True)
    p_scan = sub.add_parser("scan")
    p_scan.add_argument("directory", nargs="?", default="/mnt/elements/Acervo de Emulacao/Nintendo/Wii U (WUA)")
    p_ext = sub.add_parser("extract")
    p_ext.add_argument("wua")
    p_ext.add_argument("out_dir")
    p_ext.add_argument("--make-base", action="store_true")
    args = ap.parse_args()

    tool = ensure_tool()

    if args.cmd == "scan":
        found = 0
        for fn in sorted(os.listdir(args.directory)):
            if not fn.lower().endswith(".wua"):
                continue
            full = os.path.join(args.directory, fn)
            parts = list_partitions(tool, full)
            kinds = {k for k, _ in parts}
            if "UPDATE" in kinds or "DLC" in kinds:
                found += 1
                desc = ", ".join(f"{k}:{n}" for k, n in parts)
                print(f"[{'U' if 'UPDATE' in kinds else '-'}{'D' if 'DLC' in kinds else '-'}] {fn}  ->  {desc}")
        print(f"\nTotal de .wua com Update ou DLC embutidos: {found}")
    elif args.cmd == "extract":
        parts = list_partitions(tool, args.wua)
        os.makedirs(args.out_dir, exist_ok=True)
        for kind, name in parts:
            if kind in ("UPDATE", "DLC"):
                sub_dir = os.path.join(args.out_dir, f"{kind.lower()}_{name}")
                if os.path.exists(sub_dir):
                    shutil.rmtree(sub_dir)
                subprocess.run([tool, "extract", args.wua, name, sub_dir], check=True)
                zip_path = os.path.join(args.out_dir, f"{kind.lower()}_{name}.zip")
                zip_dir(sub_dir, zip_path)
                print(f"ZIP pronto: {zip_path} ({os.path.getsize(zip_path)/1e6:.1f} MB)")
        if args.make_base:
            base_name = os.path.splitext(os.path.basename(args.wua))[0] + "_BASE_ONLY.wua"
            out_wua = os.path.join(args.out_dir, base_name)
            subprocess.run([tool, "make-base", args.wua, out_wua], check=True)


if __name__ == "__main__":
    main()
