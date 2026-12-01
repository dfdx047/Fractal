# Jogos Recomendados por Aparelho — Fractal v0.3-dev

**Ultima atualizacao:** 2026-12-01 (baseado exclusivamente em testes reais de gameplay controlada)

---

## 1. Anbernic RG Cube (Mali-G57 MC4 / Tela `720×720` 1:1)
**Configuracao base recomendada:** Driver **System Mali (`r40p0`)** + `AsyncCompile = ON` + **Graphic Packs em `640x360`** (no viewport 16:9 de `720×405 px`, `640x360` tem nitidez quase nativa e desbloqueia 60 FPS).

| Jogo | Driver & Graphic Pack | FPS Medido (Gameplay Real) | Veredito |
|---|---|---:|---|
| **Yoshi's Woolly World** | System Mali + `YoshisWoollyWorld_Resolution` (`640x360`) | **60,02 FPS** (1% low `58,63`) | **Ouro (60 FPS travados)** — GPU cai de 99,3% para 61,4%, 65°C SoC, visual impecavel |
| **Super Mario 3D World** | System Mali + `SuperMario3DWorld_Resolution` (`640x360`) | **59,88 FPS** (1% low `57,90`) | **Ouro (60 FPS travados)** — GPU em apenas 50%, visual excelente |
| **Captain Toad: Treasure Tracker** | System Mali + `CaptainToad_Resolution` (`640x360`) | **59,73 FPS** (1% low `56,90`) | **Ouro (60 FPS travados)** — SoC frio (`62°C`), 1,52 GB RAM |
| **Kirby and the Rainbow Curse** | System Mali + `KirbyRainbow_Resolution` (`640x360`) | **59,33 FPS** (1% low `57,62`) | **Ouro (60 FPS travados)** — claymation limpo, toque para desenhar corda 100% funcional |
| **Mario Kart 8** | System Mali + `MarioKart8_Graphics` (`640x360`, Shadows Low, AA Off, Motion Blur Low) | **53,29 FPS** (max `60,63`, cache quente) | **Muito Jogavel** — salto de +80,5% vs 720p (`29,53 FPS`), corridas fluidas |
| **New Super Mario Bros. U** | System Mali + `NewSuperMarioBrosU/Graphics` (`640x360`) | **50,32 FPS** (max `59,62`, mapa 30 FPS travados) | **Muito Jogavel** — visual nitido na tela 1:1, `-111 MB` RAM |
| **Mario Party 10** | System Mali (nativo) | **39,13 FPS** (max `48,58`) | **Jogavel** — tabuleiro Bowser Party limpo e estavel, zero crash |
| **Injustice: Gods Among Us** | System Mali (nativo) | **35,67 FPS** (max `39,92`) | **Jogavel** — combate fluido e visual impecavel |
| **The Legend of Zelda: The Wind Waker HD** | **`PanVK-FristOneRR-V.3.7.0`** + `WindWakerHD_Resolution` (`640x360`) | **21,58 FPS** (max `30,95`, alvo 30 FPS) | **Jogavel com PanVK** — **obrigatorio usar PanVK** para corrigir a tela vermelha do Mali `r40p0` |

*Nao recomendados no RG Cube (GPU-bound < 20 FPS)*: *The Amazing Spider-Man 2* (`16,26 FPS`), *The Amazing Spider-Man 1* (`13,77 FPS`), *Darksiders II* (`12,52–12,89 FPS`).

---

## 2. Xiaomi Mi A3 (Snapdragon 665 / Adreno 610 / 4 GB RAM)
**Configuracao base recomendada:** Driver **Turnip Purple T30** (ou **Turnip Steven 27.0.0-r2**) + `turnipSysmem = true` + `AsyncCompile = ON` + **fechar apps em segundo plano** + **Graphic Packs em `640x360`** sempre que disponivel.

| Jogo | Driver & Graphic Pack | FPS Medido | RSS Max (4 GB) | Veredito |
|---|---|---:|---:|---|
| **Shovel Knight: Treasure Trove** | Turnip Purple T30 + **`ShovelKnight_Resolution` (`320x180` ou `640x360`)** | **60,00 FPS** (`180p`) / **48,96 FPS** (`360p`) | **542–544 MB** (59% RAM) | **Ouro — 60 FPS cravados!** Pack obrigatorio (salta de `22,09` para `60,00 FPS`, `+171,6%`). Use `640x360` para pixel art mais nitido (~49 FPS) ou `320x180` para 60 FPS travados! |
| **DuckTales Remastered** | Turnip Purple T30 + **`DucktalesRemastered_Resolution` (`320x180` ou `640x360`)** | **50,66 FPS** (`180p`) / **36,99 FPS** (`360p`) | **757–766 MB** (68% RAM) | **Ouro — salto de +330,1% (4,3x)!** Sai de `11,78 FPS` (1080p) para `50,66 FPS` em `320x180` ou `36,99 FPS` com maior nitidez em `640x360` |
| **Shakedown: Hawaii** | Turnip Purple T30 (nativo) | **48,48 FPS** (max `49,88`) | **491 MB** (62% RAM) | **Ouro — Totalmente Jogavel!** Quase 50 FPS cravados sem precisar de pack, visual perfeito e levissimo em RAM |

*Abaixo do ideal no Adreno 610 (< 20 FPS, mesmo em `640x360`)*: *The Wind Waker HD* (`19,97 FPS` em `320x180`, `1.228 MB`), *Super Mario 3D World* (`17,03 FPS`, `1.322 MB`), *Captain Toad* (`16,10 FPS`, `877 MB`), *New Super Mario Bros. U* (`14,69 FPS`, `1.445 MB`), *Super Mario Maker* (`13,86 FPS`, `1.009 MB`), *The Binding of Isaac: Rebirth* (`12,14 FPS`), *NES Remix Pack* (`9,12 FPS`), *Terraria* (`6,25 FPS`), *Teslagrad* (`4,81 FPS`).

---

## 3. POCO X6 Pro (MediaTek Dimensity 8300-Ultra / Mali-G615 MC6 / 12 GB RAM)
**Configuracao base recomendada:** Driver **System Mali nativo (`r44p1`)** (evitar PanVK — o nativo e de +28% a +100% mais rapido e sem artefatos verdes em BotW!) + `AsyncCompile = ON` + `ADPF = OFF`.

| Jogo | Driver & Graphic Pack | FPS Medido | Veredito |
|---|---|---:|---|
| **Super Mario 3D World** | System Mali `r44p1` (`720p` nativo) | **59,5 FPS** (`1% low 42,5`, `55%` GPU) | **Ouro (60 FPS travados)** — enorme folga de GPU, visual impecavel |
| **Batman: Arkham City Armored Edition** | System Mali `r44p1` (`720p` nativo) | **56,5 FPS** (`1% low 27,7`, `46–60 FPS` combate) | **Ouro (Unreal Engine 3)** — combate com 6 inimigos fluido e visual impecavel |
| **Bayonetta 2** | System Mali `r44p1` (`720p` nativo) | **53,8 FPS** (`1% low 24,8`, picos `59 FPS`) | **Ouro (+31,9% vs `v0.2-beta`)** — crash `AX_DEV_RMT` corrigido (`ac179ef1`), stutters reduzidos em `-87,8%` |
| **Call of Duty: Black Ops II** | System Mali `r44p1` (`720p` nativo) | **46,3 FPS** (`1% low 25,1`, `68%` GPU) | **Ouro (FPS 3D)** — campanha Angola fluida e sem artefatos visuais |
| **FIFA Soccer 13** | System Mali `r44p1` (`720p` nativo) | **45,3 FPS** *(60 FPS em campo)* | **Ouro (60 FPS em campo)** — gramado verde íntegro, `50%` GPU |
| **Assassin's Creed III** | System Mali `r44p1` (nativo) | **31,3 FPS** (`1% low 16,3`, picos `33 FPS`) | **Ouro — 100% corrigido (`01d39116` + `0d665ab9`)** — terreno intacto, zero explosão de ragdoll e zero apagão |
| **ZombiU** | System Mali `r44p1` (`720p` nativo) | **30,1 FPS** (`1% low 28,5`, `0` >50 ms) | **Ouro (30 FPS cravados)** — Safe House 3D com zero stutters |
| **The Legend of Zelda: Twilight Princess HD** | System Mali `r44p1` (`1080p` nativo) | **30,0 FPS** (`1% low 26,7`, `42%` GPU) | **Ouro (30 FPS cravados)** — Ordon Village impecável, apenas 3 quadros >50 ms |
| **Resident Evil Revelations** | System Mali `r44p1` (`720p` nativo) | **29,9 FPS** (`1% low 25,5`, `63%` GPU in-game) | **Ouro (30 FPS cravados)** — navio 3D fluido, chuva e iluminação perfeitas |
| **Deus Ex: Human Revolution DC** | System Mali `r44p1` (`720p` nativo) | **29,9 FPS** (`1% low 25,5`, `76%` GPU) | **Ouro (30 FPS cravados)** — laboratório Sarif limpo e estável |
| **LEGO Batman 3: Beyond Gotham** | System Mali `r44p1` (`720p` nativo) | **29,6 FPS** (`1% low 20,8`, `56%` GPU) | **Ouro (30 FPS cravados)** — esgotos de Gotham limpos mesmo compilando `3.885` shaders |
| **Need for Speed Most Wanted U (`v32`)** | System Mali `r44p1` + `BloomFix` + `1600x900` | **28,9 FPS** (`1% low 16,9`, alvo 30 FPS) | **Ouro (+11,6% vs `v0.2-beta`, `-74,6%` stutters)** — folhagem noturna 100% limpa (`17858057`), `57%` GPU |
| **Darksiders Warmastered Edition** | System Mali `r44p1` (`1080p` nativo) | **28,7 FPS** *(30 FPS estáveis em combate)* | **Ouro (30 FPS)** — combate 3D fluido (`45–57%` GPU), zero glitches |
| **The Legend of Zelda: Breath of the Wild** | System Mali `r44p1` + **`960x540`** + `Shadows Low (50%)` + `FPS++` | **27,0 FPS** (`1% low 17,1`, `72` >50ms) | **Muito Jogavel (+84,9% vs `v0.2-beta`!)** — praticamente dobra o FPS da `v0.2-beta` (`14,6 FPS`), 2× mais rapido e mais limpo que PanVK (`13,5 FPS`) |
| **The Legend of Zelda: Breath of the Wild** | System Mali `r44p1` + `1280x720` + `Shadows Low (50%)` + `FPS++` | **21,8 FPS** (`1% low 14,9`) | Jogavel em 720p, mas `960x540` oferece fluidez muito superior |

---

## 4. AYN Odin 3 (Snapdragon 8 Elite / Adreno 830 / 16 GB RAM)
**Configuracao base recomendada:** Driver **`Turnip Gen8 V39-patched` (StevenMXZ)** + `AsyncCompile = ON` + Graphic Packs em **`1080p`** (sweet spot de 60 FPS).

| Jogo | Driver & Graphic Pack | FPS Medido | Veredito |
|---|---|---:|---|
| **The Legend of Zelda: Breath of the Wild** | `Turnip Gen8 V39-patched` + **`1080p`** + `FPS++` (`60 FPS`) | **58,15 FPS** (`1% low 47,93`) | **Ouro (+6,6% vs `v0.2-beta`, +17,1% vs Qualcomm System)** — `720p` crava **`59,95 FPS`** e `1440p (2K)` roda a **`38,33 FPS`** |
| **Assassin's Creed III** | Qualcomm System Gen8 ou `Turnip Gen8 V39-patched` | **60,1 FPS** (Sys) / **56,4 FPS** (Turnip) | **Ouro — 100% corrigido (`01d39116` + `0d665ab9`)** — `0` quadros >50 ms, terreno/ragdoll perfeitos, `44–54%` GPU |
| **Assassin's Creed IV: Black Flag** | `Turnip Gen8 V39-patched` ou Qualcomm System | **59,4–59,80 FPS** (`~50%` GPU) | **Ouro — 0/5 apagoes na ponte** (`01d39116` + `0d665ab9`), gameplay fluida a 60 FPS |
| **Watch Dogs** | `Turnip Gen8 V39-patched` | **52,39 FPS** (`1% low 40,96`, `48%` GPU, `54°C`) | **Ouro — superexposicao e colisoes VS corrigidas (`0dd9c5ba`)**; apenas brilho verde localizado em piso molhado |
| **Need for Speed Most Wanted U (`v0`)** | `Turnip Gen8 V39-patched` + `BloomFix` | **30,00 FPS** (`31–33%` GPU, `47–50°C`) | **Ouro — 30 FPS cravados**, folhagem noturna 100% limpa tambem na versao base `v0` (`17858057`) |
