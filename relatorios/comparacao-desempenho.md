# Comparacao de Desempenho — Fractal v0.2-beta vs v0.3-dev

**Ultima atualizacao:** 2026-12-02 08:03 WET (run autonomo, branch `run/2026-12-01`, HEAD `fabeb6df`)  
**Regra metodologica (Secao 5):** todos os numeros abaixo foram medidos em **gameplay real controlada** com inspeccao obrigatoria de screenshots confirmando cena identica, movimentacao/combate ativo e ausencia de telas de loading/pausa.

---

## 1. Anbernic RG Cube (Mali-G57 MC4 / Unisoc T820 / Tela `720×720`)

### 1.1. `v0.2-beta` (`4fef8fde`) vs `v0.3-dev` (`54d79339` Dia 1 -> `fabeb6df` Dia 2) — Driver System Mali `r40p0`, Cenas Identicas

| Jogo | Cena Real Verificada (Janela) | `v0.2-beta` FPS | `v0.3` Dia 1 | `v0.3` Dia 2 (`a755e579`..`fabeb6df`) | Variacao vs `v0.2` | `1% low` (Dia 2) |
|---|---|---:|---:|---:|---:|---:|
| **Darksiders II** | Vale inicial cavalgando (`285–355s`) | 10,36 | 12,89 | **14,8–15,1** *(CPU min **`167%`**, `PPCRecompiler 35%->23%`, picos `17 FPS`)* | **+42,9% a +45,8%** | **12,4–13,4** |
| **Darksiders II** | Save recarregado no desfiladeiro (`95–155s`, `KEEP_SAVE=1`) | 11,56 | **12,52** | — | **+8,3%** | 10,92 (+10,0%) |
| **Injustice: Gods Among Us** | Combate Batman vs Coringa (`inj_fight_gp` / `t42`, `150–205s`) | 36,33 | 35,67 | **37,8–41,0** *(`0` >50 ms, pior `47 ms`, pico `42 FPS` em `f1fe8d03`)* | **+4,0% a +12,9%** | **23,9–31,4** (`rpe_buf -79,4%`) |
| **The Amazing Spider-Man 2** | Rua noturna controlada (`450–590s`, sem pausa) | 14,61 | 16,26 | **16,47** *(em `05e3c98b`)* | **+12,7%** | **14,84** (`-77 MB` RAM) |

### 1.2. Impacto dos Graphic Packs (`640x360`) no RG Cube (Viewport 16:9 fisico = `720×405 px`)

| Jogo | Driver | Nativo (FPS) | Com Pack `640x360` (FPS) | Ganho | Uso GPU (Nativo -> Pack) | RSS Max |
|---|---|---:|---:|---:|---:|---:|
| **Super Mario 3D World** | System Mali `r40p0` | 41,42 (1% low 36,80) | **59,88** (1% low **57,90**) | **+44,6%** | 77,9% -> **50,4%** | 2.183 -> 2.170 MB |
| **Captain Toad: Treasure Tracker** | System Mali `r40p0` | 41,60 (1% low 39,71) | **59,73** (1% low **56,90**) | **+43,6%** | 75,9% -> **59,6%** | 1.565 -> 1.524 MB |
| **Kirby and the Rainbow Curse** | System Mali `r40p0` | 43,37 (1% low 16,27) | **59,33** (1% low **57,62**) | **+36,8%** | 70,0% -> 77,5% *(60 FPS)* | 2.164 -> **2.080 MB (-84 MB)** |
| **Mario Kart 8** *(+Shadows Low, AA Off)* | System Mali `r40p0` | 29,53 (1% low 25,63) | **53,29** (max **60,63**) | **+80,5%** | 94,6% -> **74,4%** | 2.753 -> 2.751 MB |
| **New Super Mario Bros. U** | System Mali `r40p0` | 40,32 (fase) / 25,3 (mapa) | **50,32** (fase) / **30,00** (mapa) | **+24,8%** | 76,3% -> **63,9%** | 2.271 -> **2.160 MB (-111 MB)** |
| **The Wind Waker HD** | PanVK FristOneRR v3.7.0 | 15,08 *(Mali sys: 11,99 tela vermelha)* | **21,58** (max **30,95**) | **+43,1%** *(+80,0% vs Mali sys)* | — | 2.152 -> **2.032 MB (-120 MB)** |

---

## 2. Xiaomi Mi A3 (Snapdragon 665 / Adreno 610 / 4 GB RAM)

### 2.1. Impacto dos Drivers no Adreno 610 (`v0.3-dev`)

| Jogo / Cena | Turnip Purple T30 | Turnip Steven 27.0-r2 | Qualcomm System | Turnip Purple T19 |
|---|---:|---:|---:|---:|
| **Shovel Knight** (Plains Stage 1, save recarregado `90–145s`) | **22,09 FPS** (`579 MB`) | **22,07 FPS** (`596 MB`) | 21,17 FPS (`593 MB`) | 16,83 FPS (`572 MB`) |
| **Captain Toad** (`640x360`, Fase 1 `200–290s`) | **16,10 FPS** (`877 MB`) | — | 14,59 FPS (`900 MB`) | — |

### 2.2. Impacto dos Graphic Packs de Resolucao no Adreno 610 (Turnip Purple T30)

| Jogo / Cena | Nativo | Com Graphic Pack | Ganho | RSS Max |
|---|---:|---:|---:|---:|
| **Shovel Knight: Treasure Trove** (Plains Stage 1 `128–150s`) | 22,09 FPS (`1080p`) | **60,00 FPS** (`320x180`) / **48,96 FPS** (`640x360`) | **+171,6%** / **+121,6%** | 579 -> **542 MB** |
| **New Super Mario Bros. U** (World 1-1 `168–198s`) | 7,48 FPS (`720p`) | **14,69 FPS** (`640x360`) | **+96,4% (2,0x)** | 1.440 -> 1.445 MB |
| **Super Mario Maker** (Fase SMB `130–220s`) | 10,59 FPS (`720p`) | **13,86 FPS** (`640x360`) | **+30,9%** | 1.010 -> 1.009 MB |

### 2.3. Comparacao `v0.2-beta` vs `v0.3-dev` no Xiaomi Mi A3
- *Nao medida diretamente lado a lado em `v0.2-beta` no Mi A3 nesta rodada* porque o aparelho roda Android 17 (API 37), que recusa downgrade de APK sem desinstalacao completa; para preservar integralmente os dados/saves preexistentes do usuario, toda a bateria do Mi A3 foi medida em `v0.3-dev` com foco na matriz de 5 drivers e Graphic Packs.

---

## 3. POCO X6 Pro (MediaTek Dimensity 8300-Ultra / Mali-G615 MC6 / 12 GB RAM)

### 3.1. `v0.2-beta` (`4fef8fde`) vs `v0.3-dev` (`ac179ef1`) — Driver System Mali `r44p1`, Cenas Identicas

| Jogo | Cena / Config (Janela) | `v0.2-beta` FPS | `v0.3-dev` FPS | Variacao | `v0.2` -> `v0.3` 1% low | Quadros > 50 ms | GPU Ocupada |
|---|---|---:|---:|---:|---:|---:|---:|
| **Breath of the Wild** | `botw` (`960x540`, Shadows Low 50%, FPS++ 60, `320–375s`) | 14,6 | **27,0** | **+84,9%** | 11,2 -> **17,1 (+52,7%)** | 789 -> **72 (-90,9%)** | 90% -> 96% |
| **Bayonetta 2** | `bayo2` (`720p` nativo, `190–250s`) | 40,8 | **53,8** | **+31,9%** | 16,4 -> **24,8 (+51,2%)** | 90 -> **11 (-87,8%)** | 72% -> 80% |
| **Need for Speed Most Wanted U (`v32`)** | `nfs_sky` (`1600x900` + BloomFix, `140–195s`, cache quente) | 25,9 *(25,8–26,0)* | **28,9** *(27,6 frio)* | **+11,6%** | 13,5 -> **16,9 (+25,2%)** | 236 -> **60 (-74,6%)** | 74% -> **57%** |

### 3.2. Escala de Resolucao e Driver System Mali `r44p1` vs PanVK (`v0.3-dev`) no POCO X6 Pro

| Jogo / Config | System Mali `r44p1` | `PanVK faux123 v1.1.7` | `PanVK JimVulkan` | `PanVK Reborn` | Vantagem System Mali |
|---|---:|---:|---:|---:|---:|
| **Bayonetta 2 (`720p`)** | **53,8 FPS** | 32,1 FPS | 29,0 FPS | 26,8 FPS | **+67,6% a +100,7%** |
| **BotW (`960x540`)** | **27,0 FPS** *(limpo)* | 13,5 FPS *(cubos verdes)* | — | — | **+100,0% (2,00×)** |
| **BotW (`1280x720`)** | **21,8 FPS** *(limpo)* | 10,9 FPS | — | — | **+100,0% (2,00×)** |
| **Super Mario 3D World (`720p`)** | **59,5 FPS** (`55%` GPU) | 57,3 FPS (`94%` GPU) | — | — | **+3,8% avg / +49,1% 1% low** |
| **NFS Most Wanted U `v32` (`1600x900`)** | **28,9 FPS** (`57%` GPU) | 22,5 FPS (`64%` GPU) | — | — | **+28,4% avg / +59,4% 1% low** |

---

## 4. AYN Odin 3 (Snapdragon 8 Elite / Adreno 830 / 16 GB RAM)

### 4.1. `v0.2-beta` (`4fef8fde`) vs `v0.3-dev` (`17858057` Dia 1 -> `fabeb6df` Dia 2) — Zero Regressao em Nao-Mali + Ganho Real + Economia de Energia

| Jogo | Cena / Config / Driver | `v0.2-beta` FPS | `v0.3` Dia 1 | `v0.3` Dia 2 (`fabeb6df`) | Variacao vs `v0.2` | `1% low` / Pior Quadro | Consumo / Carcaca |
|---|---|---:|---:|---:|---:|---|---|
| **Breath of the Wild** | `1080p`, `FPS++` 60, `Turnip Gen8 V39-patched` (`sb=0`) | 54,56 | 58,15 | **60,0** *(`LatteThread 57,06%` a `202,5k` draws/s, `-372,5k` insns JIT)* | **+10,0%** | **48,5–49,4** / **26–34 ms** | 13,98 W / 51,2 °C (pico 53 °C) |
| **Breath of the Wild** | `1080p`, `FPS++` 60, `Turnip Gen8` + **`Save battery` (`2fca1f61`+`a0530309`)** | — | — | **60,0** | **-15,7% a -21,0% W** | **54,1–54,2 (+12,9%)** / **31 ms** | **11,05–11,78 W** / **48,8–49,1 °C (pico 50 °C)** |

### 4.2. Escala de Resolucao, Drivers e Jogos Ubisoft no AYN Odin 3 (`v0.3-dev`)

| Jogo | Driver & Config | FPS medio | 1% low | GPU ocupada | RSS max | Status |
|---|---|---:|---:|---:|---:|---|
| **Breath of the Wild** | `Turnip Gen8 V39-patched` — `720p` (`FPS++` 60) | **59,95** | **49,93** | 79,6% | 2.360 MB | **60 FPS cravados** |
| **Breath of the Wild** | `Turnip Gen8 V39-patched` — `1080p` (`FPS++` 60) | **58,15** | **47,93** | 88,7% | 2.327 MB | **Sweet Spot (+17,1% vs Qualcomm System)** |
| **Breath of the Wild** | Qualcomm System Gen8 — `1080p` (`FPS++` 60) | 49,64 | 42,84 | 99,7% | 2.605 MB | GPU saturada em 99,7% |
| **Breath of the Wild** | `Turnip Gen8 V39-patched` — `1440p (2K)` (`FPS++` 60) | **38,33** | 33,66 | 94,8% | 2.389 MB | 2K jogavel (`max 45,96 FPS`) |
| **Assassin's Creed III** | Qualcomm System Gen8 / `Turnip Gen8 V39-patched` (`0d665ab9`, `155–255s`) | **60,1** / **56,4** | **53,1** / **40,0** | 44% / 54% | — | **100% corrigido (`01d39116` + `0d665ab9`)**, `0` quadros >50 ms, `0` apagoes |
| **Assassin's Creed IV: Black Flag** | `Turnip Gen8 V39-patched` (3×) / Qualcomm System (2×) | **59,4–59,80** | **50,7–55,95** | ~50% | ~1.763 MB | **0/5 apagoes** na ponte (revalidado em `0d665ab9`) |
| **Watch Dogs** | `Turnip Gen8 V39-patched` (estadio + area externa) | **52,39** | **40,96** | 48,2% | 2.158 MB | Superexposicao e colisoes VS corrigidas (`0dd9c5ba`) |
| **NFS Most Wanted U (`v0`)** | `Turnip Gen8 V39-patched` + `BloomFix` (`166–195s`) | **30,00** | — | 31–33% | — | **30 FPS cravados**, folhagem noturna 100% limpa (`17858057`) |
