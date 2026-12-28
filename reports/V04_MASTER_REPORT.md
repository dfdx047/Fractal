# Relatório Mestre Final — Fractal `v0.4-beta` (Fechamento Completo)

- **Versão:** `0.4-beta` (`FRACTAL_VERSION_CODE=54` — mantida sem incremento)
- **Base Git:** `fe6cb383` (`v0.3-beta`) → Sprint de 7 Fases (`0b1d6c55`) → Fechamento Final Etapas 0–7 (commits locais limpos, sem `git push` no repo Fractal)
- **APK Release Oficial Assinado:** [fractal-v0.4-beta.apk](file:///home/dfdx047/AndroidStudioProjects/Fractal/APK/versao-jogavel/fractal-v0.4-beta.apk) (`39 MB`, assinatura APK Signature Scheme v3, instalado nos **5/5 aparelhos**)
- **SHA-256 do APK Final:** `a385b57537607046ba1715406b9b1e5ea14cf3754d8ac81ace7866e3e6097030`
- **Guarda Anti-Regressão (`tools/regression_guard.sh 192.168.1.203:5555`):** **100% VERDE** após o último edit (`FST.cpp`): 64/64 testes unitários Gradle sem falhas (0 novas violações ArchUnit), 8/8 testes nativos ARMv8/NEON no Snapdragon 8 Elite (incluindo `smart_pacer: OK`), `pt/fractal.po` e `es/fractal.po` 100% válidos em `msgfmt --check`, `jitfail.txt == 0 bytes`.

---

## 1. Resumo Executivo das Entregas do Fechamento (`v0.4-beta`)

| Etapa | Entregáveis Principais | Prova Real em Hardware |
|---|---|---|
| **Etapa 0 — Bancada 5/5** | **AYN Odin 3** migrado para ADB Wi-Fi (`192.168.1.203:5555`), todos os **5 aparelhos autorizados** online e atualizados com `v0.4-beta` (`v54`). | `adb devices` 5/5 online; bateria Odin 3 a **100%** |
| **Etapa 1 — `keys.txt` & Importador** | `keys.txt` (`449.507` B, **1.846 chaves válidas**) instalado nos 5 aparelhos; `KeyCache_Reload()`/`KeyCache_GetCount()` + `DiscKeysManager.kt` + botão **Importar `keys.txt`**, link **Obter `keys.txt` (GitHub)** e **Tentar novamente** em `NoDiscKeysError` e em **Configurações gerais → Chaves de Disco** (PT-BR & ES). | UI PT-BR validada no RP5 (`1.846 chaves instaladas`); `.wux` descriptografados e jogados a **60 FPS** (*Axiom Verge*, *Game & Wario*, *Nintendo Land*, *Wii Sports Club*) |
| **Etapa 2 — Áudio SM3DW + Pós-`LoadState` + Smart Auto** | Fix do stride `AIInitDRCDMA` (2ch vs 4ch), alinhamento TV/DRC em 0 amostras (`AXOut_SubmitDRCFrame` antes de `AXOut_SubmitTVFrame`), modo 3 estados `mix_pad_audio_to_tv` (`0=Desligado`, `1=Auto (Inteligente)` [padrão], `2=Forçar`) com projeção ortogonal + histerese + limitador *soft-knee*, guarda ADPCM `yn1`/`yn2`, flush DMA/Cubeb pós-`LoadState` (`snd_core::SaveState_OnPostLoad()`) e re-ancoragem periódica de `OSAlarm`. | **SM3DW** (POCO/RP5/Mi A3): `rms=1148–1438`, `clipped=0`, `severe_jumps=0`, `cb_hz=333.3`; **Post-`LoadState`** RP5 5 ciclos + Cold Restart: `0 underruns`, `rms=1170.7`, `clipped=0`; **Star Fox Zero (`#36`)** RP5 Turnip T30: `mode=1` ativou `smart_gain=1.00` automaticamente com rádio do Peppy limpo a 60 FPS |
| **Etapa 3 — `SmartFramePacer` 1:2 (Jogos 60 FPS)** | Render-skip de GPU 1:2 seguro para jogos `SwapInterval==1` (`SmartFramePacer_ShouldSkipRenderFrame()` em `VulkanRenderer::draw_execute_first` com exclusões de streamout, queries, readback e FBOs pequenos/quadrados), guarda DRS e guarda VSync catch-up. | **Xiaomi Mi A3 (Adreno 610)** em *SM3DW*: **`27,92 → 42,89 FPS` (+54% velocidade / +61% no `1% low`: `18,85 → 30,30`)**, `jitfail=0`, áudio `clipped=0`; `smart_pacer_test: OK` |
| **Etapa 4 — `ZeroFG v1.3` Multi-Aparelho** | Seletor de backend `Auto`/`Compat`/`Lite` (Vulkan 1.1), detecção real do refresh rate via `EmulationActivity` → `NativeFrameGen.setDisplayRefreshRate`, trava anti-loop `FIFO` em 60 Hz (`expectedBase` 60/30 Hz) e telemetria contínua. | **Odin 3 (120 Hz):** *SM3DW* `59,95 → 121,8 FPS`, *BotW* `29,97 → 122,0 FPS` (`Smart30` + `4×` + `DRS`); **RP5 (60 Hz):** clamp `2× → 1×` salvou *SM3DW* de `38,8 → 59,81 FPS` e `4× → 2×` (`40,62 FPS`); **POCO** (teto compositor HyperOS 60 Hz documentado), **RG Cube** e **Mi A3** validados ([ZEROFG_MULTI_DEVICE_MATRIX.md](file:///home/dfdx047/AndroidStudioProjects/Fractal/reports/ZEROFG_MULTI_DEVICE_MATRIX.md)) |
| **Etapa 5 — `dfdx047/Fractal_Shaders` 100% Automático** | Workflow `.github/workflows/validate.yml` (`on: pull_request`, `tools/auto_merge_pr.py`) + `merge.yml` publicados (HEAD `28af5b0`), permissões de escrita ativadas, `CommunityShaders.kt` com cache-bust em ms + `Cache-Control: no-cache`. **64 PRs de backlog mesclados** (`0` abertos, `2 → 32` títulos). | **Prova E2E real (zero ação manual):** RP5 subiu *Darksiders II* (`000500001010ad00`) via Worker → PR `#67` auto-validado, mesclado e publicado na release `caches` em **26 s** (**33 títulos no `index.json`**) → RG Cube baixou e pré-carregou (`29,94 FPS`, 0 erros) |
| **Etapa 6 — Validação de Issues & Novos `.wux` + Fix `FST.cpp`** | Validados **Batman: Arkham City (`#43`)** no Odin 3 (Stock & Turnip V39 — zero rostos estourados!), *ASM2 (`#34`)*, *Game & Wario (`#33`)*, *Axiom Verge*, *Nintendo Land*, *Wii Sports Club*, *Shovel Knight*, *DuckTales*, *NSMBU*; causas raiz de *Minecraft* (`FFLRes*.dat`/pack `v688`) e *NBA 2K13 (`#48`)* (upstream Cemu em Interpreter/Recompiler) isoladas; **6 overflows de 32 bits em `FST.cpp` corrigidos** para discos `.wud`/`.wux` > 4 GB. | Evidências visuais e logs completos em [MATRIZ_JOGOS_V04.md](file:///home/dfdx047/AndroidStudioProjects/Fractal/reports/MATRIZ_JOGOS_V04.md) e [DOWNLOADS_PENDENTES.md](file:///home/dfdx047/AndroidStudioProjects/Fractal/reports/DOWNLOADS_PENDENTES.md) |
| **Etapa 7 — Build Final, Estoque 5/5 & Limpeza** | `touch CMakeLists.txt` → Release `v54` assinado v3 → `regression_guard.sh` VERDE → instalado nos 5 aparelhos → **todos os 5 aparelhos estocados com jogos + saves + `keys.txt`** (nada esvaziado!) → 47 GB de `tmp/wux_extracted/` limpos no host (`151 GB` livres). | Auditoria completa dos 5 aparelhos abaixo |

---

## 2. Inventário Final dos 5 Aparelhos Autorizados (Prontos para Uso)

| Aparelho | SoC / GPU / Painel | ADB Wi-Fi | APK | `keys.txt` | Saves (`00050000`) | Jogos em `/sdcard/WII U/` | Espaço Livre | Bateria |
|---|---|---|---|---|---|---|---|---|
| **AYN Odin 3** | SD8 Elite / Adreno 830 / 120 Hz | `192.168.1.203:5555` | `0.4-beta` (`v54`) | `449.507 B` (1.846 chaves) | 21 títulos | **19 jogos** (*BotW*, *Wind Waker HD*, *SM3DW*, *Star Fox Zero*, *Batman AC*, *Watch Dogs*, *CoD: BO2*, *AC IV*, *NFS MW U*, *Ninja Gaiden 3*, *Paper Mario CS*, *Pokkén*, *Sonic Racing*, *ASM2*, *FIFA 13*, *LEGO Batman 3*, *Game & Wario*, *Nintendo Land*, *Wii Sports Club*) | **73 GB** | 100% |
| **POCO X6 Pro** | Dimensity 8300-Ultra / Mali-G615 / 120 Hz* | `192.168.1.213:5555` | `0.4-beta` (`v54`) | `449.507 B` (1.846 chaves) | 21 títulos | **12 jogos** (*SM3DW*, *MK8*, *Wind Waker HD*, *Star Fox Zero*, *Pokkén*, *Rayman Legends*, *Watch Dogs*, *Axiom Verge*, *Game & Wario*, *Nintendo Land*, *Wii Sports Club*, *Minecraft*) | **334 GB** | 100% |
| **Retroid Pocket 5** | SD865 / Adreno 650 (**Turnip T30**) / 60 Hz | `192.168.1.89:5555` | `0.4-beta` (`v54`) | `449.507 B` (1.846 chaves) | 80 títulos | **7 jogos** (*SM3DW*, *MK8*, *Wind Waker HD*, *Star Fox Zero*, *Pokkén*, *Rayman Legends*, *Watch Dogs*) | **56 GB** | 95% |
| **Anbernic RG Cube** | Unisoc T820 / Mali-G57 `r40p0` / 60 Hz (720×720) | `192.168.1.184:5555` | `0.4-beta` (`v54`) | `449.507 B` (1.846 chaves) | 23 títulos | **10 jogos** (*SM3DW*, *MK8*, *Wind Waker HD*, *Star Fox Zero*, *Rayman Legends*, *Captain Toad*, *Darksiders II*, *Injustice*, *ASM1*, *ASM2*) | **28 GB** | 76% |
| **Xiaomi Mi A3** | SD665 / Adreno 610 (Vk 1.1) / 60 Hz | `192.168.1.136:5555` | `0.4-beta` (`v54`) | `449.507 B` (1.846 chaves) | 3 títulos | **5 jogos leves** (*SM3DW*, *NSMBU*, *DuckTales Remastered*, *Shovel Knight*, *The Binding of Isaac: Rebirth*) — `<GamePaths>` configurado para `/storage/emulated/0/WII U` | **2,3 GB** | 100% |

---

## 3. Mapa de Status das Issues (`#28`–`#49`)

| Issue | Descrição | Status Final na `v0.4-beta` |
|---|---|---|
| **`#29`** | Opcodes JIT OE-bit & *Pokkén Tournament* Mali | **Corrigido e validado** (*Pokkén* **59,88 FPS**, `0 jitfail` no RG Cube) |
| **`#31`** | *Ninja Gaiden 3: Razor's Edge* freeze RP5 | **Diagnosticado A/B** (bug Mesa 27-R3; **59,93 FPS** no Turnip T30 — RP5 configurado em Turnip T30) |
| **`#32`** | *Sonic & All-Stars Racing Transformed* Mali | **Validado limpo** (POCO Mali-G615: corrida 3D a 30 FPS travados) |
| **`#33`** | *Game & Wario* | **Validado em hardware** (POCO Mali-G615: `.wux` via `keys.txt`, **60 FPS**, cinemática/elenco limpos, `0 jitfail`) |
| **`#34`** | *The Amazing Spider-Man 2* | **Validado limpo** (**Odin 3:** `59,95 FPS`, `cb_hz=333.3`; **RG Cube:** `30 FPS`, `0 jitfail`) |
| **`#35`** | *Paper Mario: Color Splash* + sleep/wake `ZeroFG` | **Corrigido e validado** (`ZeroFG` sobreviveu sleep/wake no Odin 3 e 5/5 no RP5; *Color Splash* **29,97 FPS** no Turnip T30) |
| **`#36`** | Áudio do GamePad na TV (*Star Fox Zero* vs *SM3DW*) | **Corrigido na raiz e validado** (`0=Off / 1=Auto (Inteligente) / 2=Force` + alinhamento TV/DRC 0 amostras: *SM3DW* `clipped=0`, *Star Fox Zero* `smart_gain=1.00` com rádio do Peppy a 60 FPS) |
| **`#38`** | Estabilidade geral / pós-`LoadState` áudio | **Corrigido e validado** (5 ciclos Save/Load + Cold Restart no RP5 com `0 underruns`, `clipped=0`) |
| **`#39`** | `.wux` > 4 GB via SAF `content://` + `FST.cpp` | **Corrigido e validado** (`FileStreamSAF` `pread64`/`fstat64` + **6 overflows 32-bit corrigidos em `FST.cpp`**) |
| **`#40`** | `snd_core` ADPCM `yn1`/`yn2` + `PCM8_NoSrc` (*CoD: BO2*) | **Corrigido na raiz** (`ax_ist.cpp` guarda `yn1`/`yn2` + `PCM8_NoSrc`) |
| **`#41`** | Tela preta Mali / *Star Fox Zero* / *Pokkén* | **Validado limpo** (*Pokkén* 60 FPS Mali-G57; *Star Fox Zero* 60 FPS RP5 Turnip T30) |
| **`#42`** | *BotW* PowerVR passes descartados | **Corrigido** (`m_isPowerVR` guarda `store_op_none` e `feedback_loop`) |
| **`#43`** | *Batman: Arkham City* AYN Odin 3 Adreno 830 | **Validado em ambos os drivers no Odin 3** (Stock `59,95 FPS` & Turnip V39 `60,0 FPS`: rostos e iluminação em combate 100% limpos, zero brilho estourado) |
| **`#44`** | Orçamento RAM/VRAM *BotW* | **Corrigido e validado** (LRU `/proc/meminfo`: RP5 `1.305 MB` RSS, Odin 3 `122 FPS` com ZeroFG 4× + DRS) |
| **`#46`** | Giroscópio simulado | **Implementado e validado** (`SimulatedGyroOverlay.kt` 60 Hz) |
| **`#47`** | Prioridade de segunda tela interna | **Corrigido** (`PadPresentation.kt`) |
| **`#48`** | *NBA 2K13* Mali boot crash | **Diagnosticado em hardware** (RG Cube Mali-G57: crash `0x50000000` idêntico em Multi-core, Single-core e Interpreter — regressão upstream Cemu em `1010da00`; auditoria rendeu o fix 64-bit de `FST.cpp`) |
| **`#49`** | Overlay toque preso + *Watch Dogs* `0xfc6d1ab8` & stalls Mali | **Corrigido e validado** (`0 jitfail`, stalls `7 → 0`, RSS `3.030 → 1.885 MB`) |

---

## 4. Relatórios Complementares

- [ZEROFG_MULTI_DEVICE_MATRIX.md](file:///home/dfdx047/AndroidStudioProjects/Fractal/reports/ZEROFG_MULTI_DEVICE_MATRIX.md) — Matriz completa de `ZeroFG v1.3` + `SmartFramePacer` + `DRS` nos 5 aparelhos.
- [MATRIZ_JOGOS_V04.md](file:///home/dfdx047/AndroidStudioProjects/Fractal/reports/MATRIZ_JOGOS_V04.md) — Matriz completa de jogos validados em hardware real.
- [DOWNLOADS_PENDENTES.md](file:///home/dfdx047/AndroidStudioProjects/Fractal/reports/DOWNLOADS_PENDENTES.md) — Status atualizado dos downloads em `/mnt/jogos` e Telegram.
- [DLC_UPDATE_INSTALLER_VALIDATION.md](file:///home/dfdx047/AndroidStudioProjects/Fractal/reports/DLC_UPDATE_INSTALLER_VALIDATION.md) — Prova Antes × Depois do instalador externo de Updates e DLCs.
- [BUGS_DIAGNOSTICADOS.md](file:///home/dfdx047/AndroidStudioProjects/Fractal/reports/BUGS_DIAGNOSTICADOS.md) — Diagnósticos técnicos de drivers Vulkan e correções da Fase 6.
