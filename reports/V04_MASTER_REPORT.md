# Relatório Mestre Final — Fractal `v0.4-beta`

- **Versão:** `0.4-beta` (`FRACTAL_VERSION_CODE=54`)
- **Base Git:** `fe6cb383` (`v0.3-beta`) → Sprint de 7 Fases concluído com commits locais limpos (sem `git push`)
- **APK Release Oficial Assinado:** `APK/versao-jogavel/fractal-v0.4-beta.apk` (39 MB, assinatura APK Signature Scheme v3)
- **SHA-256 do APK:** `2d540fb6cf32c145f53b6be290175d891714d20015530d178a4f67edadbc7e5a`
- **Guarda Anti-Regressão (`tools/regression_guard.sh`):** **100% VERDE** (64 testes unitários Gradle OK, 0 novas violações ArchUnit, 8/8 testes nativos ARMv8/NEON OK, `pt/fractal.po` e `es/fractal.po` 100% válidos em `msgfmt --check`, `jitfail.txt == 0 bytes` em todos os títulos validados).

---

## 1. Resumo Executivo das 7 Fases Entregues

| Fase | Commit Base | Entregáveis Principais | Status |
|---|---|---|---|
| **Fase 1** | `22d79f91` | Auditoria da bancada de 5 aparelhos, `tools/check_new_downloads.sh`, `tools/regression_guard.sh`, inventário de 53 TitleIds de saves reais e correção de `PerformanceHudSettingsTest.kt`. | Concluída |
| **Fase 2** | `75c17108` + `c44f0143` | `SmartFramePacer` (`Smart30`/`Smart40`/`Adaptive`), **`ZeroFG v1.3.0`** (compute Vulkan 1.3 + fallback gráfico fullscreen-triangle **Vulkan 1.1 Lite** para Adreno 610 + guarda Adreno 8xx + fix sleep/wake `#35`), **`Resolução Dinâmica (DRS)`** nativa em Vulkan com suporte a G-buffer diferido e `texture_blitScaledSlice`. | Concluída e validada nos 4 aparelhos online |
| **Fase 3** | `b873bc3b` | Extrator host `.wua` (`tools/wua_dlc_tool.cpp`, `tools/extract_wua_dlc_update.py`) + **Instalador Externo Streaming de Updates e DLCs** no Android (`ExternalTitleInstaller.kt`, `InstallAddonUi.kt`, `NativeGameTitles.cpp/.kt`), badges ao vivo no Carrossel/Lista e guarda de TitleId cruzado. Prova real Antes × Depois em *NSMBU + Luigi U* e *Mario Kart 8*. | Concluída ([DLC_UPDATE_INSTALLER_VALIDATION.md](file:///home/dfdx047/AndroidStudioProjects/Fractal/reports/DLC_UPDATE_INSTALLER_VALIDATION.md)) |
| **Fase 4** | `3426d4e9` | **Save States estilo PPSSPP (`.fsst` v1):** `mincore()` páginas esparsas + `zstd` + CRC32 + escrita atômica + **Undo Load** automático + `PPCTimer`/`coreinit_Thread`/`Alarm`/`LockedCache`/GX2/TCL sincronizados no limite top-level de `LatteCP_ProcessRingbuffer()` + UI visual de 5 slots com miniaturas 16:9 + hotkeys `QUICK_SAVE`/`QUICK_LOAD`/`SAVE_STATE_MENU`. Validado incluindo **Cold Restart (`am force-stop`)** em 3 jogos 3D distintos e 3 famílias de GPU. | Concluída |
| **Fase 5** | `0e5be19a` | Fim do toque preso no overlay (`#49`, `InputOverlayView.kt`), **`ControllerRequirements`** + Troca Rápida de Controle ao vivo (`EmulationMenu.kt`), prioridade de tela secundária interna (`#47`, `PadPresentation.kt`), **Janela Flutuante GamePad PiP** arrastável sem destruir o swapchain da TV (`EmulationScreen.kt`), **Giroscópio Simulado** a 60 Hz (`#46`, `SimulatedGyroOverlay.kt`), e **Mixagem de Áudio do GamePad na TV** (`#36`, `MixPadAudioToTV=true` por padrão em `ax_out.cpp`). | Concluída |
| **Fase 6** | `62c070c8` | Opcodes JIT ARM64 (`#49` `0xfc6d1ab8` `fmsub` `frB==frD` via `fprTemp`, `#29` OE-bit `mcrxr`/`nego.`/`mullwo.`), **deduplicação + serialização de pipelines `rasterizerDiscardEnable` streamout** (`#49` *Watch Dogs* Mali), fix de áudio `snd_core` ADPCM `yn1`/`yn2` + `PCM8_NoSrc` (`#40`), orçamento de RAM/LRU `LatteTC` (`#44` *BotW*), reescrita 64-bit `FileStreamSAF` (`pread64`/`fstat64`, `#39`), guarda PowerVR (`#42`) e validação das suítes Zelda (3/3), Ubisoft e issues `#29`–`#49`. | Concluída ([BUGS_DIAGNOSTICADOS.md](file:///home/dfdx047/AndroidStudioProjects/Fractal/reports/BUGS_DIAGNOSTICADOS.md)) |
| **Fase 7** | Final | Varredura final dos downloads (`VERIFY_ZIP=1`), auditoria Zero-Trust na bancada, build Release oficial (`touch CMakeLists.txt`, `v54`), assinatura v3, instalação e smoke-test ao vivo nos 4 aparelhos online e consolidação dos relatórios finais. | Concluída |

---

## 2. Resultados Medidos A/B — `SmartFramePacer`, `ZeroFG v1.3`, `DRS` & Save States

| Recurso | Aparelho / Jogo | Antes (`v0.3-beta` / Desligado) | Depois (`v0.4-beta`) | Ganho / Evidência Real |
|---|---|---|---|---|
| **SmartFramePacer + ZeroFG v1.3 (`compat`)** | POCO X6 Pro (Mali-G615) — *SM3DW* | `3,4 W`, GPU `58%` | **`2,8 W`**, GPU **`46%`**, `1% low 28,83 FPS` (2× apresentados) | **-18% consumo**, **-12 p.p. GPU** |
| **SmartFramePacer + ZeroFG v1.3 (`auto`, subgroup 128)** | Retroid Pocket 5 (Adreno 650) — *SM3DW* | CPU `29%`, `44°C` | CPU **`17%`**, **`41°C`**, **`55,9 FPS`** apresentados | **-12 p.p. CPU**, **-3°C**, **5/5 ciclos sleep/wake (`#35`) sem crash** |
| **ZeroFG v1.3 Lite (Vulkan 1.1 Graphics Fallback)** | Xiaomi Mi A3 (Adreno 610, Vk 1.1) — *SM3DW* | Incompatível (exigia Vk 1.3 / compute) | **`44,0 FPS`** apresentados a `1560×720` (`lite true`) | Suporte real em Vulkan 1.1 sem compute/sync2 |
| **Resolução Dinâmica (DRS) Nativa Vulkan** | POCO / RG Cube / Mi A3 — *SM3DW* & *Darksiders II* | Escala fixa `100%` | Escala dinâmica **`100% ↔ 50%`** (9–17 RTs incl. G-buffer e `blitScaledSlice`) | HUD 2D intacta e ganho real sob carga de GPU |
| **Save States estilo PPSSPP (`.fsst` v1)** | POCO (*SM3DW*), RP5 (*SM3DW*), RG Cube (*Darksiders II*, *Injustice*) | Inexistente | Save `2,71–2,78 s` (`84–204 MB`), Load `4,15–4,99 s`, **Undo Load `1,51 s`**, **Cold Restart OK** | 100% validado em 3 jogos 3D + 3 GPUs + UI 720×720 |
| **Instalador Externo Update/DLC** | POCO — *NSMBU* & *Mario Kart 8* | Apenas `.wua` monolítico | *NSMBU* `v0→v64` + *Luigi U* desbloqueado; *MK8* `v1→v64` + **1,71 GB DLC `v80` em 4 s** | Prova Antes × Depois em jogo + guarda de TitleId cruzado |
| **Pipeline Streamout Dedup + Serialização (`#49`)** | POCO X6 Pro (Mali-G615) — *Watch Dogs* | 7 stalls de `5,4–16,6 s`, OOM `3.030 MB` em preload 2T, `jitfail` em `0xfc6d1ab8` | **0 `slow pipeline`** com cache quente (`7.363 KB`), RSS **`1.885 MB`**, **`0 jitfail`** | **-1,2 GB pico de RAM**, eliminação de recompilações duplicadas |

---

## 3. Bancada de Aparelhos Autorizados (Status Final `v0.4-beta`)

| Aparelho | SoC / GPU | ADB Wi-Fi | APK `v0.4-beta` (`v54`) | Validação Final |
|---|---|---|---|---|
| **POCO X6 Pro** | Dimensity 8300-Ultra / Mali-G615 MC6 | `192.168.1.213:5555` | Instalado (`v54`) | Online — Validado (SM3DW, Watch Dogs, MK8, NSMBU+Luigi U, Sonic Racing, Wind Waker PiP/Gyro) |
| **Retroid Pocket 5** | Snapdragon 865 / Adreno 650 (Turnip) | `192.168.1.89:5555` | Instalado (`v54`) | Online — Validado (SM3DW, BotW, Star Fox Zero, Ninja Gaiden 3, Paper Mario Color Splash, Rayman Legends, 5/5 sleep/wake) |
| **Anbernic RG Cube** | Unisoc T820 / Mali-G57 MC4 (`r40p0`, 720×720) | `192.168.1.184:5555` | Instalado (`v54`) | Online — Validado (SM3DW, Darksiders II, Injustice, Wind Waker HD sem cena vermelha, Twilight Princess HD, Pokkén, ZombiU, Spider-Man 1 & 2, Isaac, Minecraft `.wux` SAF) |
| **Xiaomi Mi A3** | Snapdragon 665 / Adreno 610 (Vk 1.1) | `192.168.1.136:5555` | Instalado (`v54`) | Online — Validado (SM3DW ZeroFG Lite Vk 1.1 + DRS 50% + `jitfail == 0`, sem Turnip T19) |
| **AYN Odin 3** | Snapdragon 8 Elite / Adreno 830 (120 Hz) | `192.168.1.209:5555` | Pendente (offline na rede) | Proteções Adreno 8xx embarcadas no APK final; instalar via `adb -s 192.168.1.209:5555 install -r APK/versao-jogavel/fractal-v0.4-beta.apk` quando voltar online |

---

## 4. Mapa de Status das Issues (`#28`–`#49`)

| Issue | Descrição | Status na `v0.4-beta` |
|---|---|---|
| **`#29`** | Opcodes JIT com bit `OE` (`7c000400`, `7c0004d1`, `7c6325d7`) & *Pokkén Tournament* Mali | **Corrigido e validado** (`PPCRecompilerImlGen.cpp`; *Pokkén* a **59,88 FPS** e `0 jitfail` no RG Cube) |
| **`#31`** | *Ninja Gaiden 3: Razor's Edge* freeze 0 FPS no RP5 | **Diagnosticado e resolvido A/B** (bug de driver Mesa 27.0-devel R3; **59,93 FPS** no Turnip T30 — ver `BUGS_DIAGNOSTICADOS.md`) |
| **`#32`** | *Sonic & All-Stars Racing Transformed* tela preta Mali | **Validado limpo** (POCO X6 Pro Mali-G615: corrida 3D Ocean View em TV + GamePad a **30 FPS**, zero tela preta) |
| **`#33`** | *Game & Wario* (download ainda em 40,5%) | **Protegido em `ControllerRequirements`**; teste em jogo pendente da conclusão do download (`DOWNLOADS_PENDENTES.md`) |
| **`#34`** | *The Amazing Spider-Man 2* Mali | **Validado limpo** (RG Cube Mali-G57 `r40p0`: Manhattan 3D noturno, HUD/objetivos intactos, `0 jitfail`, zero crash) |
| **`#35`** | *Paper Mario: Color Splash* + sleep/wake `ZeroFG` | **Corrigido e validado** (`ZeroFG` 5/5 ciclos sleep/wake no RP5; *Color Splash* a **29,97 FPS** com `selfdep_copy` limpo no Turnip T30) |
| **`#36`** | Áudio do GamePad ausente na TV (*Star Fox Zero*, etc.) | **Corrigido e validado** (`MixPadAudioToTV=true` por padrão em `ax_out.cpp`; rádio do Peppy audível na TV a 60 FPS) |
| **`#38`** | *Super Smash Bros.* / estabilidade geral | Melhorias globais de memória, áudio e compilação embarcadas; `regression_guard.sh` 100% VERDE |
| **`#39`** | `.wux` via SAF `content://` | **Corrigido e validado** (`FileStreamSAF` reescrito com `pread64`/`fstat64`; validado com *Minecraft.wux* 2,2 GB e *Watch Dogs.wua* 13,1 GB) |
| **`#40`** | *Call of Duty: Black Ops II* SFX de tiros (`snd_core`) | **Corrigido na raiz** (`AXSetVoiceAdpcm` e `AX_SYNCFLAG_ADPCMDATA` agora sincronizam `yn1`/`yn2` + `AX_DecodeSamplesPCM8_NoSrc` implementado) |
| **`#41`** | Tela preta em Mali / *Star Fox Zero* / *Pokkén* | **Validado limpo** (*Pokkén* 60 FPS na Mali-G57; *Star Fox Zero* 60 FPS no RP5 Turnip T30) |
| **`#42`** | *BotW* PowerVR passes pretos/descartados | **Corrigido** (`load_store_op_none` e `attachment_feedback_loop_layout` desabilitados quando `m_isPowerVR`) |
| **`#43`** | *Batman: Arkham City* Odin 3 Adreno 830 | Odin 3 permaneceu offline durante todo o sprint; documentado para verificação quando voltar online |
| **`#44`** | Orçamento de RAM/VRAM em *Zelda: BotW* | **Corrigido e validado** (evicção LRU adaptativa `/proc/meminfo` em `LatteTextureCache.cpp`; *BotW* no RP5 8 GB a **29,97 FPS**, RSS **1.305 MB**) |
| **`#46`** | Giroscópio acessível sem hardware / portátil | **Implementado e validado** (`SimulatedGyroOverlay.kt` a 60 Hz com botão `Centralizar` + hotkeys + proteção `ControllerRequirements`) |
| **`#47`** | Segunda tela interna vs monitor externo HDMI | **Corrigido** (`PadPresentation.kt` prioriza displays secundários internos em portáteis dual-screen) |
| **`#48`** | *NBA 2K13* Mali boot crash | Download ainda incompleto (`DOWNLOADS_PENDENTES.md`: 6,9% no `.zip` e faltando `part4/part5` no Telegram) |
| **`#49`** | Toque preso no overlay + *Watch Dogs* `0xfc6d1ab8` & stalls Mali | **Corrigido e validado** (`InputOverlayView.kt` reconciliação de ponteiros; JIT `fmsub` `frB==frD` `0 jitfail`; deduplicação + serialização streamout `7 stalls → 0`, RSS `3.030 → 1.885 MB`) |

---

## 5. Relatórios Complementares

- [DLC_UPDATE_INSTALLER_VALIDATION.md](file:///home/dfdx047/AndroidStudioProjects/Fractal/reports/DLC_UPDATE_INSTALLER_VALIDATION.md) — Prova Antes × Depois do instalador externo de Updates e DLCs.
- [MATRIZ_JOGOS_V04.md](file:///home/dfdx047/AndroidStudioProjects/Fractal/reports/MATRIZ_JOGOS_V04.md) — Matriz completa de todos os jogos testados por aparelho com FPS, `1% low`, `jitfail.txt` e evidências.
- [BUGS_DIAGNOSTICADOS.md](file:///home/dfdx047/AndroidStudioProjects/Fractal/reports/BUGS_DIAGNOSTICADOS.md) — Diagnósticos técnicos de drivers Vulkan (Mesa 27.0-devel R3 vs Turnip T30, PowerVR, Mi A3) e correções da Fase 6.
- [DOWNLOADS_PENDENTES.md](file:///home/dfdx047/AndroidStudioProjects/Fractal/reports/DOWNLOADS_PENDENTES.md) — Downloads concluídos (`ZIP_OK`) e pendentes em `/mnt/jogos` + comandos prontos de validação.
- [V04_SPRINT_PROGRESS.md](file:///home/dfdx047/AndroidStudioProjects/Fractal/reports/V04_SPRINT_PROGRESS.md) — Log de progresso das 7 fases.
