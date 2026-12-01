# Poco X6 Pro — Dimensity 8300-Ultra / Mali-G615 MC6

## Especificações (coletadas em 01/12/2026 08:14 WET)
- **ADB:** `192.168.1.212:5555`
- **Modelo / Device:** `2311DRK48G` / `duchamp`
- **SoC:** MediaTek Dimensity 8300-Ultra (`MT6897`)
- **GPU:** ARM Mali-G615 MC6 (`v1.r44p1-01eac0.999bbcba36b4ca04774e2b05d5802dc0`)
- **RAM:** 12 GB (`11.595.328 kB` total)
- **Android:** Android 16 (SDK 36, `arm64-v8a`)
- **Tela:** `1220×2712` (retrato alto — launcher vertical auditado em [launcher-vertical.md](../launcher-vertical.md))
- **Armazenamento livre:** **`2,4 GB`** interno *(nenhum jogo adicional copiado)*
- **Versões testadas:** `v0.2-beta` (`4fef8fde`, linha de base publicada) vs `v0.3-dev` (`17858057` / `ac179ef1`, branch `run/2026-12-01`)
- **Drivers disponíveis e testados:**
  - **System Mali nativo MediaTek (`r44p1`)** — **RECOMENDADO**
  - **`PanVK faux123 v1.1.7`** (`Mesa 26.3.0-devel`, `git-40b7561b34`)
  - **`PanVK JimVulkan`** (`Mesa 27.0.0-devel`, `git-58f2c55854`, Vulkan `1.3.363`)
  - **`PanVK Reborn dev`** (`Mesa 26.3.0-devel`, `git-9eb8d55506`)

---

## 1. Comparação Direta `v0.2-beta` (`4fef8fde`) vs `v0.3-dev` (`ac179ef1`) — Driver System Mali `r44p1`

Todas as medições abaixo usam cenas idênticas, mesmos Graphic Packs e driver nativo MediaTek Mali-G615 `r44p1`:

| Jogo | Cena / Config (Janela) | `v0.2-beta` FPS | `v0.3-dev` FPS | Ganho FPS | `v0.2` -> `v0.3` 1% low | Quadros > 50 ms | GPU Ocupada |
|---|---|---:|---:|---:|---:|---:|---:|
| **The Legend of Zelda: Breath of the Wild** | `botw` (`960x540`, Shadows Low 50%, FPS++ 60, `320–375s`) | 14,6 | **27,0** | **+84,9%** | 11,2 -> **17,1 (+52,7%)** | 789 -> **72 (-90,9%)** | 90% -> 96% |
| **Bayonetta 2** | `bayo2` (prólogo `720p` nativo, `190–250s`) | 40,8 | **53,8** | **+31,9%** | 16,4 -> **24,8 (+51,2%)** | 90 -> **11 (-87,8%)** | 72% -> 80% |
| **Need for Speed Most Wanted U (`v32`)** | `nfs_sky` (`1600x900` + BloomFix, `140–195s`, cache quente) | 25,9 *(25,8–26,0)* | **28,9** *(27,6 frio)* | **+11,6%** | 13,5 -> **16,9 (+25,2%)** | 236 -> **60 (-74,6%)** | 74% -> **57%** |

### Destaques críticos capturados e corrigidos no POCO X6 Pro
1. **Otimizações Mali CSF (`75fa8b8f` / `67f4643f` / `94b793eb`) validadas na prática:** em *Breath of the Wild* (`540p`), o FPS praticamente **dobrou (`+84,9%`, de `14,6` para `27,0 FPS`)** e os engasgos acima de 50 ms despencaram **-90,9% (`789 -> 72`)**. Mesmo subindo para **`1280x720` (`21,8 FPS`)**, o `v0.3-dev` ainda supera o `v0.2-beta` em `540p` por `+49,3%`.
2. **Crash fatal em *Bayonetta 2* corrigido (`ac179ef1`):** durante a bateria de regressão, *Bayonetta 2* fechou inesperadamente (`SIGTRAP` aos ~42s) em *System Mali* e *PanVK* devido a um `assert_dbg()` legado em `snd_core::AXSetVoiceDeviceMix(device == AX_DEV_RMT)` (removido no Cemu upstream PR #2050). Após `ac179ef1`, o jogo rodou **4/4 drivers sem nenhum crash**, atingindo **`53,8 FPS`** médios (picos de **`59 FPS`** limpos em `screenshots/drivers_mali/pocox6_bayo2_sysmali_54fps.png`).
3. **NFS Most Wanted U (`v32`) BloomFix validado (`17858057`):** além de melhorar FPS (`25,9 -> 28,9 FPS`) e cortar stutters em `-74,6%`, o fallback `legacyAuxHash` garantiu folhagem noturna 100% limpa sem árvores brancas estouradas (`screenshots/nfs/pocox6_nfs_v32_bloomfix_ok.png`), igual à versão base `v0` validada no Odin 3.

---

## 2. Matriz Completa de Drivers Vulkan no Mali-G615 MC6 (`v0.3-dev`)

### 2.1. Bayonetta 2 (`bayo2`, `720p`, `190–250s` — todos os 4 drivers)

| Driver | Versão | FPS médio | 1% low | Frametime (ms) | Quadros > 50 ms | GPU Ocupada | Veredito |
|---|---|---:|---:|---:|---:|---:|---|
| **System Mali nativo (MediaTek)** | `v1.r44p1` | **53,8** | **24,8** | **18,6** | **11** | **80%** | **RECOMENDADO** (+67,6% vs melhor PanVK) |
| **`PanVK faux123 v1.1.7`** | Mesa `26.3.0-devel` (`40b7561b`) | 32,1 | 11,4 | 31,2 | 142 | 90% | Melhor entre os PanVK, mas muito atrás do nativo |
| **`PanVK JimVulkan`** | Mesa `27.0.0-devel` (`58f2c558`) | 29,0 | 11,3 | 34,5 | 177 | 89% | Estável, porém -46,1% vs System Mali |
| **`PanVK Reborn dev`** | Mesa `26.3.0-devel` (`9eb8d555`) | 26,8 | 10,9 | 37,4 | 235 | 90% | Mais lento da matriz (metade do System Mali) |

### 2.2. System Mali `r44p1` vs Melhor PanVK (`faux123 v1.1.7`) em Outros Jogos

| Jogo / Config | System Mali `r44p1` | `PanVK faux123 v1.1.7` | Vantagem System Mali | Visual / Notas |
|---|---:|---:|---:|---|
| **BotW (`960x540`, `320–375s`)** | **27,0 FPS** (`1% low 17,1`, `72` >50ms) | 13,5 FPS (`1% low 9,4`, `730` >50ms) | **+100,0% (2,00×)** | System Mali **limpo** (`pocox6_botw_sysmali_clean.png`); PanVK exibe **cubos verdes brilhantes** no Santuário (`pocox6_botw_panvk_faux_glitches.png`) |
| **BotW (`1280x720`, `320–375s`)** | **21,8 FPS** (`1% low 14,9`, `290` >50ms) | 10,9 FPS (`1% low 8,3`, `600` >50ms) | **+100,0% (2,00×)** | Escala limpa em System Mali (`540p` é o ponto ideal para 27–30 FPS) |
| **Super Mario 3D World (`720p`, `75–105s`)** | **59,5 FPS** (`1% low 42,5`, `55%` GPU) | 57,3 FPS (`1% low 28,5`, `94%` GPU) | **+3,8% avg / +49,1% 1% low** | System Mali crava 60 FPS com quase metade da carga de GPU (`55%` vs `94%`) |
| **NFS Most Wanted U `v32` (`1600x900`, `140–195s`)** | **28,9 FPS** (`1% low 16,9`, `60` >50ms) | 22,5 FPS (`1% low 10,6`, `349` >50ms) | **+28,4% avg / +59,4% 1% low** | System Mali roda quase travado nos 30 FPS nativos do jogo com BloomFix limpo |

---

## 3. Jogos da Ubisoft e Títulos Adicionais Validados no POCO X6 Pro (`0d665ab9`)
- **Assassin's Creed III (`0005000010106b00`) — 100% CORRIGIDO (`01d39116` + `0d665ab9`):**
  - Correção de oclusão de terreno (`01d39116`) + correção definitiva do bug no alocador de registradores IML (`0d665ab9`, `IMLRA_TrimRangeToUse`) eliminaram completamente tanto as rochas azuis quanto a explosão de ragdoll + apagão `#060E17`.
  - Validado em gameplay prolongado de 4,5 min (`ac3_sunlit_play`, janela `155–255s`, System Mali `r44p1`): **`31,3 FPS`** médios (`1% low 16,3`, picos de **`33 FPS`**, `79%` GPU, **`0` apagões**, **`0` leituras de FPR não inicializado**; capturas em `screenshots/ac3/pocox6_ac3_ra_fix_175s.png` e `pocox6_ac3_sunlit_260s_van.png`).
- **The Legend of Zelda: Twilight Princess HD (`000500001019e500`):**
  - Gameplay em Ordon Village (`tphd`, `200–290s`, System Mali `r44p1`, `1080p` nativo): **`30,0 FPS` cravados** (`1% low 26,7`, apenas `3` quadros >50 ms mesmo compilando `804` shaders, `42%` GPU; `screenshots/drivers_mali/pocox6_tphd_30fps.png`).
- **Xenoblade Chronicles X (`00050000101c4d00`):**
  - Sequência de abertura in-engine (`xcx`, `255–325s`, System Mali `r44p1`): **`30,1 FPS`** (`1% low 29,2`, `0` quadros >50 ms, `25%` GPU, zero crashes). *(Nota: medição da cena de abertura in-engine, não exploração livre.)*

### 3.1. Varredura Multi-Engine AAA de Regressão na `0d665ab9` (System Mali `r44p1`)

| Jogo | Engine | Cena / Janela | FPS médio | 1% low | >50 ms | GPU | Status / Evidência |
|---|---|---|---:|---:|---:|---:|---|
| **Batman: Arkham City Armored Edition** | Unreal Engine 3 | `batman_ac_fl` (`150–290s`, combate Catwoman) | **56,5** | **27,7** | 12 | 41% *(81–93% em combate)* | **OK** — 60/46 FPS em combate com 6 inimigos, visual limpo (`screenshots/aaa_sweep/pocox6_batman_ac_60fps.png`) |
| **Call of Duty: Black Ops II** | Treyarch / IW | `bo2_fl` (`200–290s`, missão Angola) | **46,3** | **25,1** | 13 | 68% *(93–96% campo)* | **OK** — gameplay real 3D limpa, poeira/mira íntegras (`screenshots/aaa_sweep/pocox6_bo2_angola.png`) |
| **ZombiU** | Ubisoft LyN | `zombiu_fl` (`200–290s`, Safe House 3D) | **30,1** | **28,5** | **0** | 11% *(54% in-game)* | **OK** — 30 FPS cravados, zero stutter (`screenshots/aaa_sweep/pocox6_zombiu_30fps.png`) |
| **Resident Evil Revelations** | Capcom MT Framework | `rer_jogo` (`170–290s`, Jill no navio) | **29,9** | **25,5** | 7 | 26% *(63% in-game)* | **OK** — 30 FPS cravados, água/chuva/personagem limpos (`screenshots/aaa_sweep/pocox6_rer_30fps.png`) |
| **Deus Ex: Human Revolution DC** | Crystal Engine | `dxhr_fl` (`150–290s`, laboratório Sarif) | **29,9** | **25,5** | 7 | 76–79% | **OK** — 30 FPS cravados, iluminação volumétrica intacta (`screenshots/aaa_sweep/pocox6_dxhr_30fps.png`) |
| **Darksiders Warmastered Edition** | Vigil Engine | `dsw_fl` (`380–470s`, combate War na cidade) | **28,7** | **17,6** | 22 | 22% *(45–57% combate)* | **OK** — 30 FPS estáveis em combate 3D real (`screenshots/aaa_sweep/pocox6_dsw_30fps.png`) |
| **LEGO Batman 3: Beyond Gotham** | TT Games | `lego_b3_fl` (`260–350s`, esgotos de Gotham) | **29,6** | **20,8** | 15 | 56% | **OK** — 30 FPS cravados mesmo compilando `3.885` shaders, reflexos/água limpos (`screenshots/aaa_sweep/pocox6_legob3_30fps.png`) |
| **FIFA Soccer 13** | EA Impact | `fifa13_fl` (`200–290s`, arena de treino) | **45,3** *(60 FPS arena)* | **24,4** | 15 | 38% *(50% arena)* | **OK** — **60 FPS** estáveis em campo com **gramado verde íntegro** (`screenshots/aaa_sweep/pocox6_fifa13_60fps.png`) |
| **Call of Duty: Ghosts** | IW 6.0 | `codghosts_fl` (`200–290s`, menu/boot) | **60,1** | **48,8** | **0** | 16% | **OK** — boot e menus a 60 FPS sem crash (cena caiu em diálogo offline EULA) |
| **The Binding of Isaac: Rebirth** | Nicalis | `isaac_fl` (`200–290s`, masmorra) | **56,1** | **29,5** | **0** | 35% | **Parcial** — 56–60 FPS estáveis, paredes/HUD/Isaac perfeitos, mas 3–4 quadrantes do piso FBO `1024×468` faltam (bug de núcleo em Adreno e Mali; ver [bugs-pendentes.md](../bugs-pendentes.md)) |
| **Splinter Cell Blacklist** | Ubisoft LEAD | `scb_fl` (2 rodadas) | **29,5** | **19,8** | 19 | 24% *(52–60% in-game)* | **Intermitente** — rodada #1 deu `SIGSEGV` de heap do guest aos `126s` (`0x633d2769` `"c='i"`); rodada #2 completou todos os `301s` a `29,5 FPS` sem crash (ver [bugs-pendentes.md](../bugs-pendentes.md)) |

---

## 4. Configuração Recomendada para o POCO X6 Pro
1. **Driver Vulkan:** **Driver do sistema (nativo MediaTek Mali-G615 `r44p1`)** — supera todos os PanVK em **+28% a +100%**, com melhor 1% low, menos uso de RAM/GPU e sem artefatos verdes em *BotW*. *(Nota: verificar se nenhum perfil individual em `gameProfiles/` está forçando PanVK antigo.)*
2. **Async Shader Compile:** **ON** (`true`).
3. **VSync:** **OFF** (`0`) para jogos pesados (BotW/Bayonetta 2); opcional em títulos 60 FPS travados (*SM3DW*).
4. **ADPF (`adpf`):** **OFF** (regra para SoCs MediaTek Dimensity).
5. **Graphic Packs recomendados:**
   - **BotW:** `960x540` + `Shadows Low (50%)` + `FPS++ (60 FPS)` -> **~27–30 FPS fluidos e limpos**.
   - **NFS Most Wanted U (`v0` e `v32`):** `NeedforSpeedMostWantedU_BloomFix` + `1600x900` (ou `1280x720`) -> **~29–30 FPS limpos**.
   - **Super Mario 3D World / Bayonetta 2:** `1280x720` nativo -> **54–60 FPS**.
