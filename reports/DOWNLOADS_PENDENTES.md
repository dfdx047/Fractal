# Downloads Pendentes & Concluídos — `/mnt/jogos` e Telegram (Fractal `v0.4-beta`)

Snapshot coletado em **2026-12-28 04:00** via `VERIFY_ZIP=1 bash tools/check_new_downloads.sh`.

---

## 1. Downloads Concluídos e Validados (100%)

| Título | Origem | Tamanho | Integridade | Status de Teste na `v0.4-beta` |
|---|---|---|---|---|
| **The Binding of Isaac: Rebirth (US).wua** | `~/Downloads/Telegram Desktop/` | 0,28 GB | OK | **Validado no RG Cube (Mali-G57):** 60 FPS travados, GPU 27%, 4,3 W, `jitfail.txt == 0`. |
| **Minecraft - Wii U Edition (Europe) (Rev 1).zip** | `/mnt/jogos/.../Nintendo - Wii U - WUX/` | 2,20 GB | `ZIP_OK` | **Validado no RG Cube (`#39` SAF `pread64`):** extração `.wux` (2,2 GB) lida com sucesso via `FileStreamSAF`, cabeçalho `WUX0` e tabela de setores íntegros (aguarda `keys.txt` do usuário para decriptação de disco). |
| **Nintendo Land (Europe).zip** | `/mnt/jogos/.../Nintendo - Wii U - WUX/` | 3,24 GB | `ZIP_OK` | Integridade do `.wux` validada (`unzip -t` OK); protegido por `ControllerRequirements` (GamePad obrigatório); aguarda `keys.txt` para boot `.wux`. |
| **Wii Sports Club (Europe) (Rev 1).zip** | `/mnt/jogos/.../Nintendo - Wii U - WUX/` | 1,84 GB | `ZIP_OK` | Concluído durante a Fase 6/7 e validado (`unzip -t` OK); protegido por `ControllerRequirements` (Wiimote obrigatório); aguarda `keys.txt` para boot `.wux`. |

> **Nota sobre arquivos `.wux`:** O leitor SAF 64-bit (`FileStreamSAF` com `pread64`/`fstat64`) foi validado em hardware real (`#39`). Como imagens Redump `.wux` são criptografadas por título, é necessário que o usuário coloque seu arquivo `keys.txt` em `/sdcard/Android/data/dev.dfd.fractal/files/keys.txt` para descriptografar e jogar esses discos `.wux`.

---

## 2. Downloads Ainda em Andamento no Disco (Pendentes)

| Título | Progresso | Baixado / Total | Destino |
|---|---|---|---|
| **LEGO City Undercover (Europe) (Rev 1).zip** | 73,0% | 15,55 / 21,29 GB | `/mnt/jogos/Minerva_Myrient/Redump/Nintendo - Wii U - WUX/` |
| **Axiom Verge (USA).zip** | 64,2% | 0,96 / 1,50 GB | `/mnt/jogos/Minerva_Myrient/Redump/Nintendo - Wii U - WUX/` |
| **Tokyo Mirage Sessions #FE (USA).zip** | 56,2% | 8,42 / 14,98 GB | `/mnt/jogos/Minerva_Myrient/Redump/Nintendo - Wii U - WUX/` |
| **Game & Wario (Europe).zip** (`#33`) | 40,5% | 1,90 / 4,68 GB | `/mnt/jogos/Minerva_Myrient/Redump/Nintendo - Wii U - WUX/` |
| **LEGO City Undercover (Europe).zip** | 34,4% | 7,34 / 21,32 GB | `/mnt/jogos/Minerva_Myrient/Redump/Nintendo - Wii U - WUX/` |
| **Skylanders: Imaginators (USA).zip** | 31,0% | 6,85 / 22,10 GB | `/mnt/jogos/Minerva_Myrient/Redump/Nintendo - Wii U - WUX/` |
| **Mass Effect 3 - Special Edition (Europe).zip** | 18,4% | 4,00 / 21,70 GB | `/mnt/jogos/Minerva_Myrient/Redump/Nintendo - Wii U - WUX/` |
| **Just Dance 2019 (USA).zip** | 18,3% | 3,19 / 17,40 GB | `/mnt/jogos/Minerva_Myrient/Redump/Nintendo - Wii U - WUX/` |
| **NBA 2K13 (USA).zip** (`#48`) | 6,9% | 1,47 / 21,22 GB | `/mnt/jogos/Minerva_Myrient/Redump/Nintendo - Wii U - WUX/` |
| **NBA 2K13 (USA) (v32).part1..5.rar** (`#48`) | Incompleto (`part1..3 (2)` = 12,6 GB de 19,36 GB; faltam `part4/part5` completos) | — | `~/Downloads/Telegram Desktop/` |
| **Minecraft: Story Mode (USA).zip** | 2,9% | 0,18 / 6,41 GB | `/mnt/jogos/Minerva_Myrient/Redump/Nintendo - Wii U - WUX/` |
| **Rabbids Land (USA).zip** | 0,4% | 0,03 / 7,82 GB | `/mnt/jogos/Minerva_Myrient/Redump/Nintendo - Wii U - WUX/` |
| **LEGO Jurassic World (USA).zip** | 0,2% | 0,02 / 8,41 GB | `/mnt/jogos/Minerva_Myrient/Redump/Nintendo - Wii U - WUX/` |

---

## 3. Comandos Prontos para Testar Assim que Concluírem

```bash
# 1. Verificar novos downloads concluídos e integridade ZIP
cd /home/dfdx047/AndroidStudioProjects/Fractal
VERIFY_ZIP=1 bash tools/check_new_downloads.sh

# 2. Extrair um .zip concluído para área de trabalho organizada (dentro de AndroidStudioProjects)
mkdir -p /home/dfdx047/AndroidStudioProjects/Fractal-trabalho/tmp/novos_testes
unzip -o "/mnt/jogos/Minerva_Myrient/Redump/Nintendo - Wii U - WUX/<NOME>.zip" \
  -d /home/dfdx047/AndroidStudioProjects/Fractal-trabalho/tmp/novos_testes/

# 3. Enviar sequencialmente para o aparelho (1 arquivo por vez para velocidade máxima)
adb -s 192.168.1.89:5555 push \
  "/home/dfdx047/AndroidStudioProjects/Fractal-trabalho/tmp/novos_testes/<NOME>.wux" \
  "/sdcard/WII U/<NOME>.wux"

# 4. Extrair NBA 2K13 (.wua) assim que part4/part5 completarem no Telegram
unrar x "/home/dfdx047/Downloads/Telegram Desktop/NBA 2K13 (USA) (v32).part1 (2).rar" \
  /home/dfdx047/AndroidStudioProjects/Fractal-trabalho/tmp/novos_testes/
```
