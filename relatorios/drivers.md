# Relatorio de Drivers Vulkan — Fractal v0.3-dev

**Ultima atualizacao**: 2026-12-01 18:41 WET (run autonomo, branch `run/2026-12-01`, build `ac179ef1`)  
**Regra de validacao**: todos os numeros abaixo foram medidos em **gameplay real controlada** (com confirmacao por screenshots de movimentacao do personagem/combate), nunca em menus ou telas de titulo.

---

## 1. Anbernic RG Cube — Mali-G57 MC4 (Unisoc T820 / Android 13)

**Jogo de referencia**: *Injustice: Gods Among Us* (`0005000010111700`), cena `inj_fight_gp` (Single Fight Batman vs The Joker, combate real 3D, janela `150–205s`, tela unica TV, Async Compile ON).

| Driver | Versao / Identificador | FPS medio (combate) | 1% low | Max FPS | RSS max | Visual / Estabilidade | Veredito |
|---|---|---:|---:|---:|---:|---|---|
| **System Mali (nativo)** | Mali-G57 MC4 `r40p0` (sem custom driver) | **35,67** | **29,85** | **39,92** | 1.980 MB | Limpo, sem artefatos, 30.076 draws/s | **RECOMENDADO** |
| **PanVK-FristOneRR-V.3.7.0** | Mesa `27.0.0-devel` (`driver-9563fe83`) | 22,73 | 20,86 | 29,81 | 1.829 MB | Limpo, sem artefatos, transicao de arena OK, porem **-36,3%** mais lento | Alternativa valida para compatibilidade, nao para FPS |
| **malisx2 0.4.0** | `v1.r44p1-malisx2.0.4.0` (`driver-60003ace`) | 0,00 (travado) | — | — | 1.484 MB | 60 FPS no menu, mas **trava (hang 0 FPS / 0 draws)** na tela de loading ao entrar em combate 3D | **NAO RECOMENDADO** (quebrado em 3D no T820) |
| **Mesa-PanVK-26.3.0-devel** | `795ca7ff` (`driver-fe82151a`) | — | — | — | — | Falha antes de abrir o jogo: `vkCreateSwapchainKHR failed: -1000072003` | **INCOMPATIVEL** com Unisoc T820 |

### Diagnostico tecnico dos problemas em Mali (Unisoc T820)
- **Mesa-PanVK-26.3.0-devel (`795ca7ff`)**: falha na criacao da swapchain com:
  ```
  W MESA : [P0A-V19-FULLPLANE] mapper load failed (1 candidate names, first=mediatek); PANVK_MAPPER_NAMES=<suffix> overrides
  W MESA : [P0A-V19-FULLPLANE] complete metadata unavailable rc=-95; refusing guessed layout
  E MESA : u_gralloc_get_buffer_basic_info failed
  ```
  Mesmo injetando `PANVK_MAPPER_NAMES=arm` (o RG Cube usa `/vendor/lib64/hw/android.hardware.graphics.mapper@4.0-impl-arm.so`), o namespace do linker Android impede o `dlopen` do mapper do vendor e esse build recusa layout estimado (`rc=-95`). Ja o **PanVK-FristOneRR-V.3.7.0 (Mesa 27)** resolve o `mali_gralloc` corretamente e renderiza combate 3D completo sem artefatos.
- **malisx2 0.4.0**: em menus 2D/UI roda a 60 FPS (`gpu_ms=382`), mas ao carregar o combate 3D congela definitivamente na tela de loading (detector de hang do Fractal dispara dump de threads PPC).
- **Conclusao Mali-G57 (RG Cube)**:
  - **Driver padrao recomendado**: **System Mali nativo (`r40p0`)** — e 57% mais rapido que PanVK em *Injustice* (`35,67` vs `22,73 FPS`) e entrega **59,73 FPS** travados em *Captain Toad* (`640x360`), alem de +8,3% a +24,4% em *Darksiders II* e +11,3% em *ASM2* sobre a `v0.2-beta`.
  - **Quando trocar para `PanVK-FristOneRR-V.3.7.0` (Mesa 27)**: em jogos afetados por bugs de shader/formato do Mali proprietario `r40p0` — descoberta critica em ***The Legend of Zelda: The Wind Waker HD***:
    - **Mali System `r40p0` (1080p nativo)**: `11,99 FPS`, **tela 3D completamente vermelha solida** (apenas caixas de dialogo 2D aparecem por cima; screenshot em `relatorios/screenshots/drivers_mali/wwhd_mali_system_red.png`).
    - **PanVK-FristOneRR-V.3.7.0 (1080p nativo)**: **`15,08 FPS` (`+25,8%`)**, **visual 100% corrigido** (oceano azul cel-shaded, Outset Island e Link limpos).
    - **PanVK-FristOneRR-V.3.7.0 + Graphic Pack `640x360`**: **`21,58 FPS` medio / `30,95 FPS` max (`+80,0%` sobre Mali nativo 1080p)**, visual perfeito, `64°C` SoC, `-120 MB` RAM (`relatorios/screenshots/drivers_mali/wwhd_panvk_fristone_360p.png`).

---

## 2. Xiaomi Mi A3 — Adreno 610 (Snapdragon 665 / Android 17 / 4 GB RAM)

**Jogo de referencia**: *Shovel Knight: Treasure Trove* (`000500001016e100`), cena `shovel_reload` (save recarregado -> Plains Stage 1, gameplay real andando/cavando/coletando ouro, janela `90–145s`, `turnipSysmem=true`, Async Compile ON).

| Driver | Versao / Identificador | FPS medio (Plains) | 1% low | Max FPS | RSS max | GPU busy | Veredito |
|---|---|---:|---:|---:|---:|---:|---|
| **Turnip Purple T30** | `PurpleVK 26.3.0-devel` (`driver-purple-t30`) | **22,09** | **21,83** | 22,94 | **579 MB** | 62,4% | **RECOMENDADO** (melhor FPS e menor RAM/GPU) |
| **Turnip Steven 27.0.0-r2** | `Mesa 27.0.0-devel` (`driver-steven-27.0.0-r2`) | **22,07** | 21,82 | 22,94 | 596 MB | 98,0% | Excelente alternativa (empate de FPS) |
| **System Qualcomm (nativo)** | Adreno 610 (`d4cfdf3`) | 21,17 | 20,86 | 21,95 | 593 MB | 99,5% | Bom fallback (-4,2% de FPS, visual limpo) |
| **Turnip Purple T19** | `PurpleVK 25.1.0-devel` (`driver-purple-t19`) | 16,83 | 15,96 | 16,96 | 572 MB | 62,7% | **NAO RECOMENDADO** (-23,8% mais lento; causa **hard reboot** em *Mario Kart 8*) |
| **Turnip Purple EOL 24.3.4** | `driver-purple-eol-24.3.4` | — | — | — | — | — | **INCOMPATIVEL** no Android 17 (`No physical GPU could be found...`) |

### Observacoes tecnicas no Adreno 610 (Mi A3)
- **Turnip `sysmem` vs `GMEM`**: testado em *Shovel Knight* com Turnip T30: `turnipSysmem = true` entregou `21,98–22,09 FPS` vs `20,92 FPS` com `turnipSysmem = false` (`-1,06 FPS`). O padrao `turnipSysmem = true` do Fractal continua melhor tambem no Adreno 610.
- **Upscale Bilinear vs Bicubic e `vkAccurateBarriers`**: desativar Bicubic (`UpscaleFilter=0`), `vkAccurateBarriers=false` e `GX2DrawdoneSync=false` em *Shovel Knight* nao alterou o teto de `22,06 FPS` (limitado pela largura de banda/preenchimento do Adreno 610 em 1080p nativo sem graphic pack de resolucao).
- **Turnip Purple EOL 24.3.4**: carrega via `adrenotools` e cria `VkInstance 1.4`, mas falha em `vkEnumeratePhysicalDevices` (`No physical GPU could be found with the required extensions and swap chain support`) na ROM Android 17 (API 37) do Mi A3.
- **Proximos testes no Mi A3**: comparacao de drivers e graphic packs (`640x360` vs `960x540` vs `1280x720`) em jogos 3D leves e 2D (*Super Mario 3D World*, *New Super Mario Bros. U*, *Captain Toad*, *Wind Waker HD*, *DuckTales Remastered*, *Shakedown Hawaii*).

---

## 3. AYN Odin 3 — Adreno 830 / Gen8 (Snapdragon 8 Elite / Android 15)

*(Nota: builds Mr. Purple nao suportam Adreno Gen8; os drivers disponiveis no aparelho sao o Qualcomm System Gen8 e o Turnip Gen8 de StevenMXZ.)*

### 3.1. The Legend of Zelda: Breath of the Wild (`1080p` + `FPS++` 60FPS, gameplay `110–200s`, `v0.3-dev`)

| Driver | Versao / Identificador | FPS medio | 1% low | GPU ocupada | RSS max | Veredito |
|---|---|---:|---:|---:|---:|---|
| **`Turnip Gen8 V39-patched` (StevenMXZ)** | Mesa Turnip A8xx `Vulkan 1.4.367` | **58,15** | **47,93** | **88,7%** | **2.327 MB** | **RECOMENDADO** (**+17,1%** sobre System, -278 MB RAM) |
| **Qualcomm System Gen8 (nativo)** | Adreno 830 `V@0891.7.5` | 49,64 | 42,84 | 99,7% | 2.605 MB | Fallback estavel, mas satura GPU em 99,7% |

### 3.2. Jogos da Ubisoft e Regressao no Odin 3 (`v0.3-dev`)
- **Assassin's Creed III (`ac3_sunlit_play`, `0d665ab9`):** **60,1 FPS** (`1% low 53,1`, pior `25 ms`, `0` >50 ms, `44%` GPU) no **Qualcomm System Gen8** e **56,4 FPS** (`1% low 40,0`, picos `60 FPS`, `0` >50 ms, `54%` GPU, cache frio `698` shaders) no **`Turnip Gen8 V39-patched`** — 0 apagões e 0 explosões de ragdoll.
- **Assassin's Creed IV: Black Flag (`ac4_odin3_bridge`):** **59,4–59,80 FPS** com **0/5 apagões** na ponte — validado em **3× `Turnip Gen8 V39-patched`** (`59,58–59,80 FPS`) e **2× Qualcomm System Gen8** (`59,4–59,75 FPS`).
- **Watch Dogs (`Turnip Gen8 V39-patched`):** **52,39 FPS** (`1% low 40,96`, `48,2%` GPU, `2.158 MB` RSS, `54°C`), superexposicao e colisoes de VS corrigidas (`0dd9c5ba`).
- **NFS Most Wanted U (`v0`, `Turnip Gen8 V39-patched`):** **30,0 FPS cravados** (`31–33%` GPU, `47–50°C`), folhagem noturna 100% corrigida (`17858057`).

---

## 4. POCO X6 Pro — Mali-G615 MC6 (MediaTek Dimensity 8300-Ultra / Android 16)

### 4.1. Matriz Completa de 4 Drivers em *Bayonetta 2* (`bayo2`, `720p`, janela `190–250s`, `v0.3-dev ac179ef1`)

| Driver | Versao / Identificador | FPS medio | 1% low | Quadros > 50 ms | GPU ocupada | Veredito |
|---|---|---:|---:|---:|---:|---|
| **System Mali (nativo MediaTek)** | `v1.r44p1` | **53,8** | **24,8** | **11** | **80%** | **RECOMENDADO** (+67,6% a +100,7% sobre PanVK) |
| **`PanVK faux123 v1.1.7`** | Mesa `26.3.0-devel` (`40b7561b`) | 32,1 | 11,4 | 142 | 90% | Melhor entre os PanVK, mas muito abaixo do nativo |
| **`PanVK JimVulkan`** | Mesa `27.0.0-devel` (`58f2c558`) | 29,0 | 11,3 | 177 | 89% | Estavel, porem -46,1% vs System Mali |
| **`PanVK Reborn dev`** | Mesa `26.3.0-devel` (`9eb8d555`) | 26,8 | 10,9 | 235 | 90% | Mais lento da matriz |

### 4.2. System Mali `r44p1` vs Melhor PanVK (`faux123 v1.1.7`) em Outros Jogos (`v0.3-dev`)

| Jogo / Config | System Mali `r44p1` | `PanVK faux123 v1.1.7` | Vantagem System Mali | Observacoes Visuais |
|---|---:|---:|---:|---|
| **BotW (`960x540`, `320–375s`)** | **27,0 FPS** (`1% low 17,1`, `72` >50ms) | 13,5 FPS (`1% low 9,4`, `730` >50ms) | **+100,0% (2,00×)** | System Mali **limpo**; PanVK exibe **cubos verdes brilhantes** (`screenshots/drivers_mali/pocox6_botw_panvk_faux_glitches.png`) |
| **BotW (`1280x720`, `320–375s`)** | **21,8 FPS** (`1% low 14,9`, `290` >50ms) | 10,9 FPS (`1% low 8,3`, `600` >50ms) | **+100,0% (2,00×)** | System Mali dobra o desempenho tambem em 720p |
| **Super Mario 3D World (`720p`)** | **59,5 FPS** (`1% low 42,5`, `55%` GPU) | 57,3 FPS (`1% low 28,5`, `94%` GPU) | **+3,8% avg / +49,1% 1% low** | System Mali usa quase metade da GPU (`55%` vs `94%`) |
| **NFS Most Wanted U `v32` (`1600x900`)** | **28,9 FPS** (`1% low 16,9`, `60` >50ms) | 22,5 FPS (`1% low 10,6`, `349` >50ms) | **+28,4% avg / +59,4% 1% low** | System Mali praticamente crava os 30 FPS com BloomFix limpo |

**Conclusao Geral Mali (`v0.3-dev`):**
- Com as otimizacoes Mali CSF da `v0.3-dev` (`frag_only_barriers`, `no sem_chain`, `depth_store_none`), o **driver nativo do sistema** vence com folga em **ambas as GPUs Mali** (G615 no POCO X6 Pro e G57 no RG Cube).
- A unica excecao recomendada para **PanVK** (`PanVK-FristOneRR-V.3.7.0`) e ***The Legend of Zelda: The Wind Waker HD* no RG Cube (`r40p0`)**, onde o driver nativo do T820 tem bug de tela vermelha solida.
