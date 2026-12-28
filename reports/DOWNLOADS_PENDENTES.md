# Downloads Pendentes & Concluídos — `/mnt/jogos` e Telegram (Fractal `v0.4-beta`)

Snapshot coletado em **2026-12-28 10:23** via `bash tools/check_new_downloads.sh`.

> **Etapa 1 concluída nos 5 aparelhos:** `keys.txt` (`449.507` bytes, **1.846 chaves válidas**) foi instalado em `/sdcard/Android/data/dev.dfd.fractal/files/keys.txt` em todos os 5 dispositivos da bancada (AYN Odin 3, POCO X6 Pro, Retroid Pocket 5, Anbernic RG Cube e Xiaomi Mi A3), além do novo importador no app (**Configurações gerais → Chaves de Disco**) e do diálogo `NoDiscKeysError` com link direto ao GitHub Gist e recarregamento instantâneo (`KeyCache_Reload()`).

---

## 1. Downloads Concluídos (100%) e Status Real de Validação na `v0.4-beta`

| Título | Origem | Tamanho | Status de Teste na `v0.4-beta` |
|---|---|---|---|
| **Axiom Verge (USA).zip** | `/mnt/jogos/.../WUX/` | 1,50 GB | **VALIDADO no POCO X6 Pro (Mali-G615):** descriptografado via `keys.txt` (`00050000-101f7900`), **60 FPS (`16,6 ms`, GPU 16%)**, tela título nítida, `0 jitfail`. |
| **Game & Wario (Europe).zip** (`#33`) | `/mnt/jogos/.../WUX/` | 4,68 GB | **VALIDADO no POCO X6 Pro (Mali-G615):** descriptografado via `keys.txt` (`00050000-10128900`, `slate`), **60 FPS (`16,6 ms`, GPU 22–24%, `29°C`)**, cinemática completa e elenco sem artefatos, `0 jitfail`. Também estocado no AYN Odin 3. |
| **Nintendo Land (Europe).zip** | `/mnt/jogos/.../WUX/` | 3,24 GB | **VALIDADO no POCO X6 Pro (Mali-G615):** descriptografado via `keys.txt` (`00050000-10102100`, `lunch`), **60 FPS (`16,6 ms`, GPU 24%, `31°C`)**, tela inicial limpa, `0 jitfail`. Também estocado no AYN Odin 3. |
| **Wii Sports Club (Europe) (Rev 1).zip** | `/mnt/jogos/.../WUX/` | 1,84 GB | **VALIDADO no POCO X6 Pro (Mali-G615):** descriptografado via `keys.txt` (`00050000-10144e00`, `s_plus1`), **60 FPS (`16,6 ms`, GPU 15%, `31°C`)**, aviso de Wii Remote Plus nítido (`ControllerRequirements` ativo), `0 jitfail`. Também estocado no AYN Odin 3. |
| **Minecraft - Wii U Edition (Europe) (Rev 1).zip** | `/mnt/jogos/.../WUX/` | 2,20 GB | **DIAGNOSTICADO no POCO X6 Pro:** `keys.txt` descriptografa e carrega o RPX (`00050000-101d7500`, `0xd7c9ddd6`) normalmente, mas o disco base `v1` sofre SIGSEGV em `0x0315312c` logo após `Shutdown__12FFLiFsClientFUi` por ausência dos arquivos proprietários de Mii do Wii U (`mlc01/sys/title/0005001b/10056000/content/FFLRes*.dat`). Requer dump desses arquivos do console ou atualização `v688` + graphic pack `Minecraft: Wii U Edition/Workarounds/Mii Crash Fix`. |
| **NBA 2K13 (USA).zip** (`#48`) | `/mnt/jogos/.../WUX/` | 21,22 GB | **DIAGNOSTICADO no RG Cube (Mali-G57):** descriptografa e carrega `nba_clean_opt` (`00050000-1010da00`), exibe tela verde de vídeo (`Unsupported color texture format 0028`) e falha em `IP 0x02fc43a4` / `fault 0x50000000` identicamente em Multi-core, Single-core Recompiler e **Single-core Interpreter** (regressão de boot upstream do Cemu em `1010da00`, não relacionada a Mali/JIT). A auditoria durante o diagnóstico resultou na **correção de 6 overflows de 32 bits em `FST.cpp`** para imagens `.wud`/`.wux` > 4 GB. |
| **The Binding of Isaac: Rebirth (US).wua** | `~/Downloads/Telegram Desktop/` | 0,28 GB | **VALIDADO no RG Cube (Mali-G57):** **60,0 FPS** (GPU 27%, 4,3 W), `0 jitfail`. Também estocado no Xiaomi Mi A3. |
| **Tokyo Mirage Sessions #FE (USA).zip** | `/mnt/jogos/.../WUX/` | 14,98 GB | Concluído 100% em `/mnt/jogos`; chave USA (`03924472...`) já presente em `keys.txt`, pronto para extração sob demanda. |
| **LEGO City Undercover (Europe) (Rev 1).zip** | `/mnt/jogos/.../WUX/` | 21,29 GB | Concluído 100% em `/mnt/jogos`; beneficiado pelo fix de 64 bits em `FST.cpp` (>4 GB `.wux`). |
| **LEGO City Undercover (Europe).zip** | `/mnt/jogos/.../WUX/` | 21,32 GB | Concluído 100% em `/mnt/jogos` (duplicata sem Rev 1; preferir `Rev 1`). |
| **Mass Effect 3 - Special Edition (Europe).zip** | `/mnt/jogos/.../WUX/` | 21,70 GB | Concluído 100% em `/mnt/jogos`; beneficiado pelo fix de 64 bits em `FST.cpp` (>4 GB `.wux`). |
| **Skylanders: Imaginators (USA).zip** | `/mnt/jogos/.../WUX/` | 22,10 GB | Concluído 100% em `/mnt/jogos`; requer Portal Skylanders (emulado via Dispositivos USB Emulados no Fractal). |

---

## 2. Downloads Ainda em Andamento no Disco (Pendentes)

| Título | Progresso | Baixado / Total | Destino |
|---|---|---|---|
| **Rabbids Land (USA).zip** | 97,5% | 7,63 / 7,82 GB | `/mnt/jogos/Minerva_Myrient/Redump/Nintendo - Wii U - WUX/` |
| **Minecraft: Story Mode (USA).zip** | 55,2% | 3,54 / 6,41 GB | `/mnt/jogos/Minerva_Myrient/Redump/Nintendo - Wii U - WUX/` |
| **Just Dance 2019 (USA).zip** | 40,2% | 7,00 / 17,40 GB | `/mnt/jogos/Minerva_Myrient/Redump/Nintendo - Wii U - WUX/` |
| **LEGO Jurassic World (USA).zip** | 29,1% | 2,45 / 8,41 GB | `/mnt/jogos/Minerva_Myrient/Redump/Nintendo - Wii U - WUX/` |
| **NBA 2K13 (USA) (v32).part1..5.rar** | Incompleto (`part1` travado em 99% / 0,46 GB; `part4/part5` truncados) | — | `~/Downloads/Telegram Desktop/` |

> **Nota sobre `/mnt/elements`:** Durante a auditoria de integridade (`ZArchive` footer `169f52d6`), foi detectado que `FAST Racing NEO (USA).wua` em `/mnt/elements` estava truncado/corrompido e foi removido do Mi A3; os demais 15 títulos `.wua` estocados nos 5 aparelhos tiveram o footer `ZARC` verificado como 100% íntegro.
