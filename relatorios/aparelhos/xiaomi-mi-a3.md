# Xiaomi Mi A3 — Sweet Spot em Hardware de Entrada (4 GB RAM)

## Especificacoes (coletadas em 01/12/2026 08:14 WET)
- **ADB:** `192.168.1.136:5555`
- **Modelo / Device:** `Mi A3` / `laurel_sprout`
- **SoC:** Qualcomm Snapdragon 665 (`SM6125` / `trinket`, 4× Kryo 260 Gold @ 2,0 GHz + 4× Silver @ 1,8 GHz)
- **GPU:** Qualcomm Adreno 610 (largura de banda LPDDR4X ~14,9 GB/s)
- **RAM:** **4 GB** (`3.601 MB` disponiveis ao kernel — teto critico de OOM acima de ~1,5–1,8 GB de RSS)
- **Android:** Android 17 (API 37, `arm64-v8a`, ROM custom)
- **Tela:** `720×1560` (retrato/vertical, override 224 dpi)
- **Armazenamento livre:** `17 GB` interno
- **Versoes testadas:** `v0.2-beta` (`4fef8fde`) e `v0.3-dev` (`54d79339`, branch `run/2026-12-01`)

---

## 1. Matriz Completa de 5 Drivers no Adreno 610 (*Shovel Knight* Plains Stage 1 — Save Recarregado)

**Cena identica** (`shovel_reload`, `KEEP_SAVE=1`, janela `90–145s`, gameplay real andando/cavando/coletando ouro):

| Driver | Versao | FPS medio | 1% low | Max FPS | RSS max | Status / Veredito |
|---|---|---:|---:|---:|---:|---|
| **Turnip Purple T30** | `PurpleVK 26.3.0-devel` | **22,09** | **21,83** | 22,94 | **579 MB** | **RECOMENDADO** (melhor FPS e menor RAM) |
| **Turnip Steven 27.0.0-r2** | `Mesa 27.0.0-devel` | **22,07** | 21,82 | 22,94 | 596 MB | Excelente alternativa (empate de FPS) |
| **System Qualcomm (nativo)** | Adreno 610 (`d4cfdf3`) | 21,17 | 20,86 | 21,95 | 593 MB | Fallback estavel (-4,2% vs T30) |
| **Turnip Purple T19** | `PurpleVK 25.1.0-devel` | 16,83 | 15,96 | 16,96 | 572 MB | **Evitar** (-23,8% mais lento; causa **hard reboot** em *Mario Kart 8*) |
| **Turnip Purple EOL 24.3.4** | `24.3.4` | — | — | — | — | **Incompativel** no Android 17 (`No physical GPU could be found...`) |

### Configuracao Otima Descoberta no Mi A3 (Sweet Spot)
1. **Driver**: **Turnip Purple T30** (ou **Turnip Steven 27.0.0-r2**).
2. **`turnipSysmem = true` (padrao do Fractal)**: confirmado mais rapido e com menor uso de RAM do que GMEM (`turnipSysmem = false`) tanto em 2D (*Shovel Knight*: `22,09` vs `20,92 FPS`) quanto em 2.5D/3D (*New Super Mario Bros. U*: `12,55–13,33 FPS` / `1.330 MB` vs `11,92 FPS` / `1.386 MB`).
3. **Graphic Packs de resolucao (`640x360`)**: **obrigatorio** em jogos 2.5D/3D — o Adreno 610 e fortemente limitado por fillrate. Em *New Super Mario Bros. U* (World 1-1), baixar de `1280x720` para `640x360` **dobrou o FPS (`7,48 -> 14,69 FPS`, `+96,4%`)** sem perda visual critica na tela 720p de 6".
4. **`AsyncCompile = true`**: evita travamentos de shader em 4 GB de RAM.
5. **Seguranca de RAM (4 GB)**: todos os jogos 2D/leves ficaram entre **490 MB e 800 MB RSS** (60–74% RAM total do sistema, folga confortavel). Jogos Nintendo 2.5D/3D (*SM3DW*, *NSMBU*) atingiram **1.322–1.446 MB RSS** (84–88% RAM total do sistema) — rodam sem crash OOM, mas exige fechar apps em segundo plano.

---

## 2. Jogos Testados no Xiaomi Mi A3 (Gameplay Real Verificada + Monitoramento RSS)

| Jogo | Config / Driver | Cena Real Verificada | FPS medio | 1% low | Max FPS | RSS max | RAM sist. | Status / Veredito |
|---|---|---|---:|---:|---:|---:|---:|---|
| **Shovel Knight: Treasure Trove** | Turnip T30 + **Pack `320x180`** | Plains Stage 1 (save recarregado `128–150s`) | **60,00** | **59,58** | **60,84** | **544 MB** | 59% | **OURO — 60 FPS CRAVADOS!** (`+171,6%` vs 1080p, `16,7 ms` flat, pixel art retrô suavizado; `screenshots/graphic_packs/mia3_shovel_180p_60fps.png`) |
| **DuckTales Remastered** | Turnip T30 + **Pack `320x180`** | Caixa-Forte (Money Bin, `200–290s`) | **50,66** | **49,86** | **52,86** | **766 MB** | 68% | **OURO — +330,1% (4,3x) vs 1080p!** Fluido a 50+ FPS (`19,8 ms`, `screenshots/graphic_packs/mia3_ducktales_180p_51fps.png`) |
| **Shovel Knight: Treasure Trove** | Turnip T30 + **Pack `640x360`** | Plains Stage 1 (save recarregado `128–150s`) | **48,96** | **47,58** | **49,88** | **542 MB** | 59% | **MUITO JOGAVEL — Sweet Spot visual!** (`+121,6%` vs 1080p, pixel art nitido e fluido; `screenshots/graphic_packs/mia3_shovel_360p_49fps.png`) |
| **Shakedown: Hawaii** | Turnip T30 (nativo) | Ruas abertas de Hawaii andando/explorando (`95–140s`) | **48,48** | **45,88** | **49,88** | **491 MB** | 62% | **OURO — TOTALMENTE JOGAVEL** — visual perfeito, ~50 FPS cravados, baixissimo uso de RAM! |
| **DuckTales Remastered** | Turnip T30 + **Pack `640x360`** | Caixa-Forte (Money Bin, `200–290s`) | **36,99** | **35,90** | **37,91** | **757 MB** | 68% | **JOGAVEL — +214,0% (3,1x) vs 1080p!** Melhor equilibrio visual/nitidez (`screenshots/graphic_packs/mia3_ducktales_360p_37fps.png`) |
| **Shovel Knight: Treasure Trove** | Turnip T30 (nativo 1080p) | Plains Stage 1 (save recarregado `90–145s`) | 22,09 | 21,83 | 22,94 | 579 MB | 64% | Sem pack de resolucao fica em camera lenta — prova o impacto brutal do pack `ShovelKnight_Resolution` |
| **The Legend of Zelda: The Wind Waker HD** | Turnip T30 + **Pack `320x180` + `No SSAO`** | Outset Island mirante (`200–290s`, alvo 30 FPS) | **19,97** | 13,96 | **22,93** | 1.228 MB | 83% | Visual limpo (borrado em 180p), sem OOM; atinge ~67–70% da velocidade real (20–21 de 30 FPS), mostrando o limite fisico do SD665 em 3D aberto |
| **Super Mario 3D World** | Turnip T30 + **Pack `640x360`** | World 1-1 andando/pulando (`390–470s`, Dia 2 `fabeb6df`) | **17,3–17,4** *(Dia 1: `17,03`)* | **12,0** | 19,95 | 1.322–1.500 MB | 84–85% | Visual limpo, sem OOM, `LatteThread` caiu `14% -> 13,38%`, CPU `127%`, **`0` fallbacks em `jitfail.txt`**, `-23.629` instruções JIT acumuladas (`7eb86634`) |
| **Captain Toad: Treasure Tracker** | Turnip T30 + **Pack `640x360`** | Fase 1 controlada (`200–290s`) | **16,10** | **15,94** | 16,96 | **877 MB** | 76% | Visual limpo, RAM folgada; **+10,3%** mais rapido que Qualcomm System (`14,59 FPS`, `900 MB`) |
| **Captain Toad: Treasure Tracker** | System Qualcomm + **Pack `640x360`** | Fase 1 controlada (`200–290s`) | 14,59 | 13,96 | 14,96 | 900 MB | 77% | Confirma superioridade do Turnip T30 tambem em 3D (`-9,4%` no System) |
| **New Super Mario Bros. U** | Turnip T30 + **Pack `640x360`** | World 1-1 Acorn Plains (`168–198s`) | **14,69** | 13,88 | 14,96 | 1.445 MB | 88% | **+96,4% vs 720p nativo (`7,48 FPS`)**; visual limpo, sem OOM, porem ainda pesado para Adreno 610 |
| **Super Mario Maker** | Turnip T30 + **Pack `640x360`** | Fase SMB correndo/pulando (`130–220s`) | **13,86** | 12,96 | 14,96 | 1.009 MB | 75% | **+30,9% vs 720p nativo (`10,59 FPS`)**; visual limpo, sem OOM, mas ainda GPU-bound no Adreno 610 |
| **Super Mario Maker** | Turnip T30 (`1280x720` nativo) | Fase SMB correndo/pulando (`130–220s`) | 10,59 | 9,94 | 10,97 | 1.010 MB | 76% | GPU saturada em 720p |
| **New Super Mario Bros. U** | Turnip T30 (`1280x720` nativo) | World 1-1 Acorn Plains (`168–198s`) | 7,48 | 5,98 | 13,96 | 1.440 MB | 88% | Inviavel em 720p nativo — prova o impacto do pack `640x360` |
| **The Binding of Isaac: Rebirth** | Turnip T30 (nativo) | Masmorra andando/atirando (`200–290s`) | 12,14 | 10,96 | 12,97 | 594 MB | 64% | Pesado em CPU (`204%`) + glitch de chao preto parcial no Turnip T30 |
| **DuckTales Remastered** | Turnip T30 (nativo 1080p) | Caixa-Forte (Money Bin, `200–290s`) | 11,78 | 10,97 | 11,97 | 777 MB | 74% | Visual limpo, mas 1080p nativo com cenarios 3D satura o Adreno 610 |
| **NES Remix Pack** | Turnip T30 (nativo) | Stage 1 Super Mario Bros. (`200–290s`) | 9,12 | 8,90 | 9,96 | 1.026 MB | 76% | **Descoberta contraintuitiva**: roda um emulador de NES por software dentro da CPU PowerPC (`203%` CPU), ficando mais pesado que *SM3DW* 3D! |
| **Terraria** | Turnip T30 (nativo) | Tela inicial / aviso (`50–290s`) | 6,25 | 3,99 | 8,98 | 830 MB | 74% | **Injogavel** — trava em ~6 FPS ja nos avisos iniciais |
| **Teslagrad** | Turnip T30 (nativo 1080p) | Cena inicial controlada (`200–290s`) | 4,81 | 3,99 | 4,99 | 950 MB | 77% | **Injogavel** — saturacao total do Adreno 610 em 1080p sem pack de resolucao |

### Conclusão do Ponto de Equilíbrio no Mi A3
- **Jogos 100% recomendados (37–60 FPS, < 770 MB RSS):** *Shovel Knight: Treasure Trove* (`60,00 FPS` em `320x180` / `48,96 FPS` em `640x360`), *DuckTales Remastered* (`50,66 FPS` em `320x180` / `36,99 FPS` em `640x360`) e *Shakedown: Hawaii* (`48,48 FPS` nativo).
- **Limite físico documentado:** títulos 2.5D/3D da Nintendo (*WWHD*, *SM3DW*, *Captain Toad*, *NSMBU*, *SMM*) rodam sem OOM em `640x360`/`320x180`, mas esbarram no fillrate do Adreno 610 (13–20 FPS). *(Nota: comparação direta com `v0.2-beta` não foi executada no Mi A3 porque o Android 17 recusa downgrade sem desinstalação e optou-se por preservar integralmente os dados do usuário.)*
