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

- [x] **Fase 1** — Auditoria de base, guarda anti-regressão, scanner de downloads & saves reais (`22d79f91`)
- [x] **Fase 2** — `SmartFramePacer` + `ZeroFG v1.3` (Vulkan 1.3 + Lite Vulkan 1.1 graphics fallback) + `Resolução Dinâmica (DRS)` (`75c17108` + `c44f0143`)
  - **POCO X6 Pro (Mali-G615 MC6):** SM3DW Smart30 + ZeroFG v1.3.0 `compat` (1% low 28.83 FPS, potência 3.4W → 2.8W = -18%, GPU 58% → 46%); DRS 85% ↔ 100% (9 RTs em 7 ms, 60 FPS estáveis).
  - **Retroid Pocket 5 (SD865 / Adreno 650 Turnip):** SM3DW Smart30 + ZeroFG v1.3.0 `auto` (`subgroup 128`, 55.9 FPS apresentados, CPU 29% → 17%, 44°C → 41°C) + **5/5 ciclos sleep/wake (#35) sem crash**.
  - **Anbernic RG Cube (Mali-G57 `r40p0`, 720×720):** *Darksiders II* com ZeroFG v1.3.0 `compat` (2× frames gerados) + DRS 100% → 50% (9 RTs incluindo G-buffer e blitScaledSlice), cena 3D completa + partículas + HUD 2D intactos.
  - **Xiaomi Mi A3 (SD665 / Adreno 610, Vulkan 1.1):** SM3DW com **ZeroFG v1.3 Lite (fallback gráfico Vulkan 1.1)** a 1560×720 (44.0 FPS apresentados, `lite true`) + DRS 100% → 50% (17 RTs), cena 3D limpa sem crash.
- [x] **Fase 3** — Extrator `.wua` (`tools/wua_dlc_tool.cpp` + `tools/extract_wua_dlc_update.py`) + Instalador externo de Updates e DLCs (`ExternalTitleInstaller.kt` + JNI NUS + UI PT-BR/ES + badges Carrossel/Lista) + prova real Antes × Depois em jogo (*NSMBU* `v0` → `v64` + *New Super Luigi U* desbloqueado em tela; *MK8* `v1` → `v64` + DLC `v80` 1.71 GB em 4 s canonicamente em `0005000e`/`0005000c` + guarda de TitleId cruzado comprovada). Ver `reports/DLC_UPDATE_INSTALLER_VALIDATION.md`.
- [x] **Fase 4** — Save State estilo PPSSPP (`.fsst` v1 com `mincore()` páginas esparsas + `zstd` + CRC32 + `Undo Load` automático + `LockedCache`/GX2/TCL/Alarms/PPCTimer + top-level `LatteCP_ProcessRingbuffer` sync + UI visual de 5 slots com miniaturas 16:9 + hotkeys `QUICK_SAVE`/`QUICK_LOAD`/`SAVE_STATE_MENU` + PT-BR/ES)
  - **POCO X6 Pro (Mali-G615 MC6) — *Super Mario 3D World*:** Save Slot 1 (204.2 MB, 2.710 ms) → entrou na fase 1-1 → Load Slot 1 (4.991 ms, World 1 a 60 FPS) → **Undo Load** (1.507 ms, retornou à fase 1-1) → **Cold Restart (`am force-stop`)** → Load Slot 1 (4.504 ms, restaura World 1 a 60 FPS).
  - **Retroid Pocket 5 (SD865 / Adreno 650 Turnip) — *Super Mario 3D World*:** Save Slot 1 (203.5 MB) → **Cold Restart** → Load Slot 1 (4.151 ms, zero crash).
  - **Anbernic RG Cube (Mali-G57 `r40p0`, 720×720) — *Darksiders II*:** Save Slot 1 no desfiladeiro nevado 3D (180.5 MB, 2.784 ms) → **Cold Restart** (logo THQ) → Load Slot 1 (restaurou cena 3D completa + partículas + minimapa sem crash; UI de 5 slots 100% legível em 720×720).
  - **Anbernic RG Cube (Mali-G57 `r40p0`, 720×720) — *Injustice: Gods Among Us* (UE3):** Save Slot 1 (84.2 MB, 60 FPS) → **Cold Restart** (créditos WB) → Load Slot 1 (pulou direto de volta a 60 FPS sem crash).
  - **`tools/regression_guard.sh`:** VERDE (61 unit tests, 0 novas violações ArchUnit, 8/8 NEON tests OK).
- [x] **Fase 5** — Proteções de controles Wii U, Toque Preso (`#49`), Segunda Tela (`#47`), PiP Flutuante do GamePad, Giroscópio Simulado (`#46`) & Mixagem de Áudio do GamePad na TV (`#36`)
  - **`#49` Toque preso (`InputOverlayView.kt`):** reconciliação de ponteiros ativos a cada `ACTION_DOWN`/`ACTION_MOVE`/`ACTION_UP` + `releaseAllPlayInputs()` em `onWindowFocusChanged(false)`, `onVisibilityChanged`, `onDetachedFromWindow` e `rebuild()`.
  - **Requisitos de Controle Wii U (`ControllerRequirements.kt` + 3 testes unitários) + Troca Rápida ao Vivo:** aviso acionável no boot para jogos que exigem GamePad/Wiimote (*Star Fox Zero*, *Splatoon*, *Captain Toad*, *Game & Wario*, *Nintendo Land*, *Fatal Frame*, *ZombiU*, *Wii Sports Club*, *Just Dance 2019*) + seletor ao vivo `GamePad / Pro / Classic / Wiimote` no menu lateral.
  - **`#47` Segunda Tela (`PadPresentation.kt`):** priorização de telas secundárias internas/embutidas (portáteis dual-screen como AYN Thor) antes de monitores externos HDMI/TV.
  - **GamePad PiP Flutuante (`EmulationScreen.kt` + `EmulationMenu.kt`):** janela 16:9 arrastável sobre a TV em tela cheia com `setZOrderMediaOverlay(true)` e preservação da `MainSurface` (validado ao vivo em *The Wind Waker HD* no POCO X6 Pro sem recriar o swapchain da TV).
  - **`#46` Giroscópio Simulado (`SimulatedGyroOverlay.kt`):** pad flutuante arrastável a 60 Hz alimentando `NativeInput.onDeviceMotion` com botão `Centralizar` (validado ao vivo no POCO X6 Pro).
  - **`#36` Áudio do GamePad mixado na TV (`ax_out.cpp` + `CemuConfig::mix_pad_audio_to_tv` default `true` + `AudioSettingsScreen` + Menu Lateral):** mixa stereo DRC em TV (com clamp `sint16`) quando áudio separado do GamePad está desligado; persistência `<MixPadAudioToTV>true</MixPadAudioToTV>` confirmada em `settings.xml`.
  - **`tools/regression_guard.sh`:** VERDE (64 testes unitários, 0 novas violações ArchUnit, 8/8 NEON tests OK).
- [x] **Fase 6** — 20 Issues (`#28`–`#49`), Bateria Ubisoft & Zelda & Pipeline de Shaders
  - **JIT ARM64 (`#49` Watch Dogs & `#29` OE-bit):** `0xfc6d1ab8` (`fmsub` `frB == frD` via `fprTemp`) em `PPCRecompilerImlGenFPU.cpp` + `0x7c000400` (`mcrxr`), `0x7c0004d1` (`nego.`), `0x7c6325d7` (`mullwo.`) em `PPCRecompilerImlGen.cpp` — `jitfail.txt == 0 bytes` comprovado em todos os títulos testados.
  - **Pipeline Streamout (`#49` *Watch Dogs* Mali-G615):** canonização de hash, `VkPipelineLayout` (sem `m_pixelDSL`) e estados fixos sob `rasterizerDiscardEnable == VK_TRUE` + deduplicação pré-compilação em `VulkanPipelineStableCache` + serialização `s_discardCompileMutex` + `nice +10` em `compilePipeline_thread`. Prova Antes × Depois no POCO X6 Pro: RSS 3.030 MB OOM → **1.885 MB estáveis**, 7 stalls de 5,4–16,6 s → **0 `slow pipeline`** com cache quente (`7.363 KB`), `jitfail.txt == 0 bytes`.
  - **Áudio `snd_core` (`#40` *CoD: BO2*):** corrigida sincronização de `adpcm.yn1`/`yn2` em `AXSetVoiceAdpcm` e `AX_SYNCFLAG_ADPCMDATA` + implementado `AX_DecodeSamplesPCM8_NoSrc`.
  - **Orçamento de RAM (`#44` *BotW*):** monitor de pressão `/proc/meminfo` em `LatteTextureCache.cpp` (evicção LRU acelerada em `< 1536 MB` e `< 900 MB`).
  - **SAF `.wux` 64-bit (`#39`):** reescrita de `FileStreamSAF` com `pread64`/`fstat64` (validado com *Minecraft.wux* 2,2 GB no RG Cube e *Watch Dogs.wua* 13,1 GB via `content://` no POCO X6 Pro).
  - **PowerVR (`#42`):** desabilitados `load_store_op_none` e `attachment_feedback_loop_layout` quando `m_isPowerVR`.
  - **Hardware validado na Fase 6:** *Watch Dogs* (POCO), *Rayman Legends* (RP5 60 FPS), *ZombiU* (RG Cube 30 FPS), *BotW* (RP5 30 FPS, 3.840 pipelines, RSS 1.305 MB), *Wind Waker HD* (POCO PiP + RG Cube Mali `r40p0` 30 FPS sem cena vermelha), *Twilight Princess HD* (RG Cube 30 FPS), *Pokkén Tournament* (`#29` RG Cube 60 FPS), *Sonic Racing Transformed* (`#32` POCO 30 FPS sem tela preta), *The Amazing Spider-Man 1 & 2* (`#34` RG Cube 60 FPS / Manhattan 3D), *Star Fox Zero* (`#36`/`#41` RP5 Turnip T30 60 FPS), *Ninja Gaiden 3* (`#31` RP5 Turnip T30 60 FPS), *Paper Mario: Color Splash* (`#35` RP5 Turnip T30 30 FPS), *The Binding of Isaac: Rebirth* (RG Cube 60 FPS). Ver `reports/BUGS_DIAGNOSTICADOS.md`.
  - **Qualidade:** `pt/fractal.po` e `es/fractal.po` 100% válidos em `msgfmt --check`, aviso Kotlin removido em `EmulationScreen.kt`, `tools/regression_guard.sh` **VERDE** (64 testes unitários, 0 novas violações ArchUnit, 8/8 NEON tests OK).
- [x] **Fase 7** — Novos motores baixados, auditoria Zero-Trust final, APK Release & relatórios finais
  - **Downloads (`/mnt/jogos`):** *Minecraft* (`ZIP_OK`), *Nintendo Land* (`ZIP_OK`), *Wii Sports Club* (`ZIP_OK`) e *The Binding of Isaac: Rebirth* (60 FPS no RG Cube) validados; 13 downloads ainda em andamento mapeados em `reports/DOWNLOADS_PENDENTES.md`.
  - **APK Release Oficial:** `touch CMakeLists.txt` + `FRACTAL_VERSION_CODE=54 FRACTAL_VERSION_NAME=0.4-beta ./gradlew assembleRelease` + assinatura v3 → `APK/versao-jogavel/fractal-v0.4-beta.apk` (39 MB, SHA-256 `2d540fb6cf32c145f53b6be290175d891714d20015530d178a4f67edadbc7e5a`), instalado e validado ao vivo nos 4 aparelhos online (POCO X6 Pro, RP5, RG Cube, Mi A3).
  - **Relatórios finais entregues:** `reports/V04_MASTER_REPORT.md`, `reports/MATRIZ_JOGOS_V04.md`, `reports/DLC_UPDATE_INSTALLER_VALIDATION.md`, `reports/BUGS_DIAGNOSTICADOS.md`, `reports/DOWNLOADS_PENDENTES.md`.
