# Relatorio de Graphic Packs — Fractal v0.3-dev

**Ultima atualizacao**: 2026-12-01 18:42 WET (run autonomo, branch `run/2026-12-01`, build `ac179ef1`)  
**Objetivo**: auditar o funcionamento, impacto real de FPS/RAM e qualidade visual dos Graphic Packs nos **4 aparelhos reais** (AYN Odin 3, POCO X6 Pro, Anbernic RG Cube e Xiaomi Mi A3), corrigindo incompatibilidades encontradas no emulador.

---

## 1. Resumo dos Packs Testados (Numeros Reais Medidos)

| Jogo | Graphic Pack / Preset | Aparelho / Driver | Nativo (FPS) | Com Pack (FPS) | Ganho | RSS Max (Nativo -> Pack) | Qualidade Visual / Status |
|---|---|---|---:|---:|---:|---:|---|
| **Super Mario 3D World** | `SuperMario3DWorld_Resolution` (`640x360`) | RG Cube / Mali-G57 System | 41,42 (1% low 36,80) | **59,88** (1% low **57,90**) | **+44,6%** | 2.183 MB -> **2.170 MB** | **Perfeito** — 60 FPS travados, uso de GPU cai de 77,9% para 50,4%, visual nitido (`screenshots/graphic_packs/rgcube_sm3dw_360p_60fps.png`) |
| **Captain Toad: Treasure Tracker** | `CaptainToad_Resolution` (`640x360`) | RG Cube / Mali-G57 System | 41,60 (1% low 39,71) | **59,73** (1% low **56,90**) | **+43,6%** | 1.565 MB -> **1.524 MB** | **Perfeito** — crava 60 FPS, baixa temperatura (65°C -> 62°C), quase 1:1 na tela 720x720 (viewport 720x405) |
| **Kirby and the Rainbow Curse** | `KirbyRainbow_Resolution` (`640x360`) | RG Cube / Mali-G57 System | 43,37 (1% low 16,27) | **59,33** (1% low **57,62**) | **+36,8%** | 2.164 MB -> **2.080 MB (-84 MB)** | **Perfeito** — crava 60 FPS com linha de frametime verde e toque na tela 100% funcional (`screenshots/graphic_packs/rgcube_kirby_360p_59fps.png`) |
| **Mario Kart 8** | `MarioKart8_Graphics` (`640x360`, Shadows Low 50%, AA Off, Motion Blur Low) | RG Cube / Mali-G57 System | 29,53 (1% low 25,63) | **53,29** (max **60,63**, cache quente) | **+80,5%** | 2.753 MB -> 2.751 MB | **Perfeito** — transforma corrida travada em 29 FPS em 53–60 FPS fluidos, GPU cai de 94,6% para 74,4% (`screenshots/graphic_packs/rgcube_mk8_360p_55fps.png`) |
| **The Legend of Zelda: The Wind Waker HD** | `WindWakerHD_Resolution` (`640x360`) | RG Cube / Mali-G57 PanVK FristOneRR | 15,08 (1080p PanVK) | **21,58** (max **30,95**) | **+43,1%** (+80% vs Mali nativo) | 2.152 MB -> **2.032 MB (-120 MB)** | **Perfeito** — combinado com PanVK corrige tela vermelha do Mali `r40p0` e entrega ate 30 FPS em Outset Island |
| **Shovel Knight: Treasure Trove** | `ShovelKnight_Resolution` (`320x180` / `640x360`) | Xiaomi Mi A3 / Adreno 610 Turnip T30 | 22,09 (1080p nativo) | **60,00** (`320x180`) / **48,96** (`640x360`) | **+171,6%** / **+121,6%** | 579 MB -> **542 MB** | **EXTRAORDINARIO** — transforma jogo em camera lenta em **60 FPS cravados (`16,7 ms`)** no Snapdragon 665 (`640x360` preserva nitidez do pixel art a 49 FPS; `screenshots/graphic_packs/mia3_shovel_180p_60fps.png`) |
| **New Super Mario Bros. U** | `NewSuperMarioBrosU/Graphics` (`640x360` TV + GamePad) | RG Cube / Mali-G57 System | 40,32 (fase 1-1) / 25,3 (mapa) | **50,32** (max **59,62**) / **30,00** (mapa) | **+24,8%** (fase) / **+18,6%** (mapa) | 2.271 MB -> **2.160 MB (-111 MB)** | **Perfeito** — crava 30 FPS no mapa e sobe para 50–59 FPS na fase |
| **New Super Mario Bros. U** | `NewSuperMarioBrosU/Graphics` (`640x360` TV + GamePad) | Xiaomi Mi A3 / Adreno 610 Turnip T30 | 7,48 (World 1-1) | **14,69** (World 1-1) | **+96,4% (2,0x)** | 1.440 MB -> 1.445 MB | **Perfeito** — sem glitches visuais; comprova que Adreno 610 e 100% limitado por fillrate |
| **Super Mario Maker** | `SuperMarioMaker_Resolution` (`640x360`) | Xiaomi Mi A3 / Adreno 610 Turnip T30 | 10,59 (720p nativo) | **13,86** (1% low 12,96) | **+30,9%** | 1.010 MB -> 1.009 MB | **Perfeito** — visual limpo, sem OOM |
| **Super Mario 3D World** | `SuperMario3DWorld_Resolution` (`640x360`) | Xiaomi Mi A3 / Adreno 610 Turnip T30 | *(fillrate-bound em 720p)* | **17,03** (World 1-1) | — | 1.322 MB | **Perfeito** — visual limpo, sem artefatos, sem OOM (pico 85% dos 4 GB) |
| **Captain Toad: Treasure Tracker** | `CaptainToad_Resolution` (`640x360`) | Xiaomi Mi A3 / Adreno 610 Turnip T30 vs System | — | **16,10** (T30) / 14,59 (System) | +10,3% (T30 vs Sys) | **877 MB** (T30) / 900 MB (Sys) | **Perfeito** — visual limpo e baixo consumo de RAM (~877 MB RSS) |
| **DuckTales Remastered** | `DucktalesRemastered_Resolution` (`320x180` / `640x360`) | Xiaomi Mi A3 / Adreno 610 Turnip T30 | 11,78 (1080p nativo) | **50,66** (`180p`) / **36,99** (`360p`) | **+330,1% (4,3×)** / **+214,0%** | 777 -> **757–766 MB** | **EXTRAORDINARIO** — transforma jogo em camera lenta em 37–51 FPS jogaveis no SD665 (`screenshots/graphic_packs/mia3_ducktales_180p_51fps.png`) |
| **Breath of the Wild** | `Graphics` (`720p` / `1080p` / `1440p`) + `FPS++` (`60 FPS`) | AYN Odin 3 / Adreno 830 Turnip Gen8 V39-patched | **59,95** (`720p`) | **58,15** (`1080p`) / **38,33** (`1440p 2K`) | 60 FPS em 720p/1080p | 2.327–2.389 MB | **Perfeito** — `1080p` e o sweet spot no Odin 3 (`58,15 FPS`, `+6,6%` vs `v0.2-beta` e `+17,1%` vs Qualcomm System) |
| **Breath of the Wild** | `Graphics` (`960x540` vs `1280x720`, Shadows Low 50%) + `FPS++` | POCO X6 Pro / Mali-G615 System `r44p1` | 21,8 (`720p`) | **27,0** (`540p`) | **+23,9%** (`+84,9%` vs `v0.2-beta`!) | — | **Perfeito** — `960x540` desbloqueia ~27–28 FPS limpos no Mali-G615 (`screenshots/drivers_mali/pocox6_botw_sysmali_clean.png`) |
| **Need for Speed Most Wanted U (`v0` e `v32`)** | `NeedforSpeedMostWantedU_BloomFix` + `Resolution` (`1600x900`) | Odin 3 (`v0`, Turnip Gen8) & POCO X6 Pro (`v32`, Mali `r44p1`) | Bloom branco estourado em `v0` | **30,00 FPS** (`v0` Odin 3) / **28,9 FPS** (`v32` POCO) | **Corrigido em `v0` e `v32` (`17858057`)** | 2.843 MB (`v32`) | **CORRIGIDO** — fallback `legacyAuxHash` restaurou a aplicacao do shader customizado em ambas as versoes (`screenshots/nfs/`) |

---

## 2. Observacoes Tecnicas e Descobertas

### 2.1. Anbernic RG Cube (`720x720`, tela 1:1 — viewport 16:9 = `720x405`)
- Em jogos 16:9 no RG Cube, a area util da tela tem apenas **720x405 pixels**. Renderizar internamente em `1280x720` ou `1920x1080` desperdiça de **3,1x a 7,1x** mais pixels do que a tela fisica consegue exibir.
- Ao ativar o pack `CaptainToad_Resolution` em **`640x360`** (0,89x da resolucao fisica do viewport), o *Captain Toad* saltou de `41,60 FPS` para **`59,73 FPS` travados** (`+43,6%`), reduziu o uso de GPU de `75,9%` para `59,6%`, baixou a temperatura do SoC de `65°C` para `62°C` e manteve qualidade visual praticamente indistinguivel na tela de 3,95".
- **Recomendacao para telas compactas / 1:1 (RG Cube)**: ativar packs de `640x360` ou `960x540` sempre que disponiveis — ganho expressivo de FPS, menos aquecimento e sem perda visual perceptivel.

### 2.2. Xiaomi Mi A3 (Adreno 610, 4 GB RAM)
- O Adreno 610 tem largura de banda e taxa de preenchimento (fillrate) muito limitadas. Em *New Super Mario Bros. U* (World 1-1), reduzir de `1280x720` para `640x360` **dobrou o FPS** (`7,48 -> 14,69 FPS`, `+96,4%`).
- Todos os packs de resolucao testados (`SuperMario3DWorld_Resolution`, `NewSuperMarioBrosU/Graphics`, `CaptainToad_Resolution`, `ShovelKnight_Resolution`, `DucktalesRemastered_Resolution`, `WindWakerHD_Resolution`, `SuperMarioMaker_Resolution`) aplicaram corretamente no Fractal `v0.3-dev`.

### 2.3. Bug Encontrado e Corrigido em Graphic Packs com Custom Shaders (`17858057`)
- **Sintoma:** Ao incluir novos registradores (`SQ_VTX_SEMANTIC`, `SPI_PS_IN_CONTROL_1`, tipos de textura) no `auxHash` do compilador Latte (`0dd9c5ba`, para corrigir colisoes em *Watch Dogs*), Graphic Packs comunitarios do Cemu que substituem shaders por par `(baseHash, auxHash)` — como `NeedforSpeedMostWantedU_BloomFix` — deixaram de encontrar seus shaders customizados, fazendo o bloom branco estourado voltar em arvores noturnas na versao base `v0` (e potencialmente em qualquer pack com custom shader GLSL).
- **Correcao (`17858057`):** Preservado o `legacyAuxHash` (hash auxiliar no formato classico do Cemu) em `LatteDecompilerShader` e usado como fallback automatico em `GraphicPack2::FindCustomShaderSource` em `LatteShader.cpp`.
- **Validacao:**
  - **NFS Most Wanted U `v0` (AYN Odin 3, Turnip Gen8):** folhagem noturna 100% limpa a 30,0 FPS cravados (`screenshots/nfs/nfs_v0_antes_bloom_branco.png` -> `screenshots/nfs/nfs_v0_depois_legacyAuxHash_ok.png` e `nfs_v0_depois_ponte_174s.png`).
  - **NFS Most Wanted U `v32` (POCO X6 Pro, System Mali `r44p1`):** folhagem noturna 100% limpa a 28,9 FPS (`screenshots/nfs/pocox6_nfs_v32_bloomfix_ok.png`), preservando integralmente as correcoes de *Watch Dogs*.
