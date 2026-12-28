# Progresso da Sprint — Fractal `v0.4-beta`

- **Base Git:** `fe6cb383` (`v0.3-beta`)
- **Início:** 2026-12-28

## 1. Bancada de Aparelhos (5 Autorizados)

| Aparelho | SoC / GPU | ADB Wi-Fi | Espaço livre (`/sdcard`) | Status |
|---|---|---|---|---|
| **POCO X6 Pro** | Dimensity 8300-Ultra / Mali-G615 MC6 | `192.168.1.213:5555` | 381 GB | Online (NEON tests validados) |
| **Retroid Pocket 5** | Snapdragon 865 / Adreno 650 | `192.168.1.89:5555` | 89 GB | Online |
| **Anbernic RG Cube** | Unisoc T820 / Mali-G57 MC4 (`r40p0`, 720×720) | `192.168.1.184:5555` | 47 GB | Online |
| **Xiaomi Mi A3** | Snapdragon 665 / Adreno 610 | `192.168.1.136:5555` | 7.1 GB | Online (lembrete: NUNCA Turnip T19 em MK8) |
| **AYN Odin 3** | Snapdragon 8 Elite / Adreno 830 (120 Hz) | `192.168.1.209:5555` | — | Offline no momento da auditoria inicial (verificar periodicamente) |

> Celular pessoal Honor (`PTP_N49` / `.218`) estritamente ignorado.

## 2. Scanner de Downloads (`/mnt/jogos/Minerva_Myrient`) & Acervo Local

- **Acervo `.wua` pronto:** 92 jogos em `/mnt/elements/Acervo de Emulacao/Nintendo/Wii U (WUA)/`.
- **Script criado:** `tools/check_new_downloads.sh` (monitora alocação sparse `st_blocks*512 >= st_size` e integridade ZIP).
- **Novos jogos detectados em `/mnt/jogos/Minerva_Myrient/Redump/Nintendo - Wii U - WUX/`:**
  - Concluídos: *Minecraft - Wii U Edition (Europe) (Rev 1).zip* (2.20 GB, 100%)
  - Também disponíveis em `~/Downloads/Telegram Desktop/`: *NBA 2K13 (USA) (v32)* (partes RAR), *The Binding of Isaac Rebirth (US).wua*
  - Em andamento: *Nintendo Land* (~84%), *LEGO City Undercover (Rev 1)* (~40%), *Tokyo Mirage Sessions #FE* (~11%), *Axiom Verge*, *Mass Effect 3*, *Skylanders: Imaginators*, *Game & Wario*, *Wii Sports Club*, *NBA 2K13*, *Minecraft Story Mode*, *Just Dance 2019*.

## 3. Saves Reais Auditados (`~/AndroidStudioProjects/Fractal-trabalho`)

- **53 TitleIds** com backups reais em `save_backups/` (incluindo *Watch Dogs*, *AC III*, *AC IV*, *Splinter Cell: Blacklist*, *ZombiU*, *Rayman Legends*, *BotW*, *Wind Waker HD*, *Twilight Princess HD*, *MK8*, *SM3DW*, *Bayonetta 2*, *Ninja Gaiden 3*, *Amazing Spider-Man 2*, *Batman: Arkham City/Origins*, *CoD: BO2*, *Pikmin 3*, *Sonic Racing Transformed*, *NFS MW U*, *Tekken Tag 2*) + 10 saves nomeados em `saves/` (incluindo *Pokkén* `101df400`).

## 4. Guarda Anti-Regressão (`tools/regression_guard.sh`)

- Criado `tools/regression_guard.sh` cobrindo `./gradlew testDebugUnitTest`, checagem estrita de zero novas violações em `ArchitectureTests`, build/execução de `tools/neon_tests` e validação de `jitfail.txt == 0` / ausência de `FREEZE` em `events.txt`.
- Corrigida asserção desatualizada em `PerformanceHudSettingsTest.kt` para refletir `HudItem.DEFAULT_MASK` (`v0.3-beta`).

## 5. Checklist das Fases

- [x] **Fase 1** — Auditoria de base, guarda anti-regressão, scanner de downloads & saves reais
- [ ] **Fase 2** — `SmartFramePacer` + `ZeroFG v1.3` + `Resolução Dinâmica (DRS)`
- [ ] **Fase 3** — Extrator `.wua` + Instalador externo de Updates e DLCs + prova em jogo
- [ ] **Fase 4** — Save State estilo PPSSPP (slots visuais + quick save/load + validação)
- [ ] **Fase 5** — Proteções de controles Wii U, Segunda Tela, PiP, Giroscópio & Áudio do GamePad
- [ ] **Fase 6** — 20 Issues (`#28`–`#49`), Bateria Ubisoft & Zelda & Pipeline de Shaders
- [ ] **Fase 7** — Novos motores baixados, auditoria Zero-Trust final, APK Release & relatórios finais
