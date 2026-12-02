# Anbernic RG Cube

## Especificacoes (coletadas em 01/12/2026 08:14 WET)
- **ADB:** `192.168.1.184:5555`
- **Modelo / Device:** `RGCUBE` / `ums9620_2h10`
- **SoC:** Unisoc T820 (`ums9620`)
- **GPU:** ARM Mali-G57 MC4 (`OpenGL ES 3.2 v1.r40p0`)
- **RAM:** 8 GB (`8.079.736 kB` total, `6,0 GB` livre)
- **Android:** Android 13 (SDK 33, `arm64-v8a`)
- **Tela:** **`720×720` (quadrada 1:1, `540×540 dp`; viewport 16:9 = `720×405 px`)**
- **Armazenamento livre:** `13 GB` interno
- **Versoes testadas:** `v0.2-beta` (`4fef8fde`, baseline) e `v0.3-dev` (`54d79339` Dia 1 -> `fabeb6df` Dia 2, branch `run/2026-12-01`)
- **Drivers instalados e testados:**
  - Driver nativo Mali (`r40p0`) — **RECOMENDADO para desempenho** (+57% vs PanVK em combate 3D)
  - `PanVK-FristOneRR-V.3.7.0` (Mesa 27.0.0-devel) — funciona com visual limpo, porem `-36,3%` FPS em *Injustice*; em teste para compatibilidade visual (*Wind Waker HD*)
  - `malisx2 0.4.0` (`v1.r44p1-malisx2`) — trava (`0 FPS`) ao carregar gameplay 3D
  - `Mesa-PanVK-26.3.0-devel-795ca7ff` — falha na swapchain (`-1000072003` / `u_gralloc` `rc=-95`)

---

## Launcher em Tela Quadrada 1:1 (`720×720`)
- **Corrigido no commit `2394fa9a`** (detalhes e screenshots antes/depois em `relatorios/launcher-vertical.md`):
  - Modo Carrossel anteriormente cortava os botoes `Jogar` / `Configurar jogo` / `Mais` fora da borda inferior em telas quadradas (`maxHeight < 580 dp`); capa e espacamento agora se ajustam dinamicamente com todos os controles totalmente visiveis.
  - Navegacao lateral (`RAIL`) do estilo Material You adapta automaticamente para barra superior em telas `< 600 dp` (incluindo `540×540 dp` do RG Cube).
  - Folha de acoes (`ActionSheet`) fixa cabecalho e separador sem sobreposicao.

---

## Comparacao Direta `v0.2-beta` vs `v0.3-dev` (Gameplay Real Identica, Mali System `r40p0`)

| Jogo | Cena / Janela (identicas) | `v0.2-beta` FPS | `v0.3` Dia 1 (`54d79339`) | `v0.3` Dia 2 (`a755e579`..`fabeb6df`) | Delta vs `v0.2` | `1% low` (Dia 2) |
|---|---|---:|---:|---:|---:|---:|
| **Darksiders II** | Vale inicial (`285–355s` gameplay real) | 10,36 | 12,89 | **14,8–15,1** *(CPU min **`167%`**, `PPCRecompiler 35%->23%`, `0` jitfail, picos `17 FPS`)* | **+42,9% a +45,8%** | **12,4–13,4** |
| **Darksiders II** | Save recarregado no desfiladeiro (`95–155s`, `KEEP_SAVE=1`) | 11,56 | **12,52** | — | **+8,3%** | 10,92 (+10,0%) |
| **The Amazing Spider-Man 2** | Rua noturna controlada (`450–590s`, sem pausa) | 14,61 | 16,26 | **16,47** *(em `05e3c98b`, `-77 MB` RAM)* | **+12,7%** | **14,84** |
| **Injustice: Gods Among Us** | Combate Batman vs Joker (`150–205s`, `inj_fight_gp` / `t42`) | 36,33 | 35,67 | **37,8–41,0** *(`0` >50 ms, pior `47 ms`, pico `42 FPS` em `f1fe8d03`, `rpe_buf -79,4%`)* | **+4,0% a +12,9%** | **23,9–31,4** |

---

## Todos os Jogos Testados em `v0.3-dev` (Gameplay Real Verificada)

| Jogo | Driver / Config | Cena / Janela | FPS medio | 1% low | Max FPS | RSS max | Status / Observacoes |
|---|---|---|---:|---:|---:|---:|---|
| **Yoshi's Woolly World** | System Mali + **Pack `640x360`** | World 1-1 controlada (`200–290s`) | **60,02** | **58,63** | **60,68** | 2.181 MB | **PERFEITO — 60 FPS travados**, GPU cai de 99,3% para 61,4%, SoC cai de 70°C para 65°C, **+44,0%** vs 720p (`screenshots/graphic_packs/rgcube_yww_360p_60fps.png`) |
| **Super Mario 3D World** | System Mali + **Pack `640x360`** | World 1-1 controlada (`170–230s`) | **59,88** | **57,90** | **60,89** | 2.170 MB | **PERFEITO — 60 FPS travados**, GPU cai de 77,9% para 50,4%, **+44,6%** vs 720p (`screenshots/graphic_packs/rgcube_sm3dw_360p_60fps.png`) |
| **Captain Toad: Treasure Tracker** | System Mali + **Pack `640x360`** | Fase 1 controlada (`200–290s`) | **59,73** | **56,90** | **60,89** | 1.524 MB | **PERFEITO — 60 FPS travados**, 62°C SoC, quase 1:1 no viewport 720x405! |
| **Kirby and the Rainbow Curse** | System Mali + **Pack `640x360`** | Green Valley desenhando corda (`150–290s`) | **59,33** | **57,62** | **60,85** | 2.080 MB | **PERFEITO — 60 FPS travados**, **+36,8%** vs 720p (`43,37 FPS`), `-84 MB` RAM (`screenshots/graphic_packs/rgcube_kirby_360p_59fps.png`) |
| **Mario Kart 8** | System Mali + **Pack `640x360` + Shadows Low + AA Off** | Mario Kart Stadium (corrida real `145–215s`, cache quente) | **53,29** | **38,69** | **60,63** | 2.751 MB | **MUITO JOGAVEL — +80,5% vs 720p**, corre a 51–60 FPS fluidos (`screenshots/graphic_packs/rgcube_mk8_360p_55fps.png`) |
| **New Super Mario Bros. U** | System Mali + **Pack `640x360`** | World 1-1 Acorn Plains (fase / mapa) | **50,32** (fase) / **30,00** (mapa) | 35,78 | **59,62** | 2.160 MB | **MUITO JOGAVEL — +24,8%** na fase vs 720p (`40,32 FPS`), crava 30 FPS no mapa, `-111 MB` RAM |
| **Kirby and the Rainbow Curse** | System Mali (720p nativo) | Green Valley desenhando corda (`150–290s`) | **43,37** | 16,27 | 60,85 | 2.164 MB | Jogavel nativo; pack `640x360` elimina quedas e trava em 60 FPS |
| **Captain Toad: Treasure Tracker** | System Mali (720p nativo) | Fase 1 controlada (`200–290s`) | **41,60** | **39,71** | 45,89 | 1.565 MB | Muito jogavel mesmo nativo; pack `640x360` entrega **+43,6%** |
| **Super Mario 3D World** | System Mali (720p nativo) | World 1-1 controlada (`170–230s`) | **41,42** | **36,80** | 59,66 | 2.183 MB | Jogavel nativo; pack `640x360` crava 60 FPS |
| **New Super Mario Bros. U** | System Mali (720p nativo) | World 1-1 Acorn Plains (fase / mapa) | **40,32** (fase) / 25,3 (mapa) | 38,92 | 42,92 | 2.271 MB | Jogavel nativo; pack `640x360` sobe para 50–59 FPS na fase |
| **Mario Party 10** | System Mali (nativo) | Tabuleiro Bowser Party (`110–200s`) | **39,13** | **33,82** | **48,58** | 2.118 MB | **Jogavel**, visual limpo, zero crash (valida commit `1e48403a` de PPCRec) |
| **Injustice: Gods Among Us** | System Mali (nativo) | Combate real (`150–205s`) | **35,67** | **29,85** | **39,92** | 1.980 MB | **Jogavel**, visual perfeito, 30.076 draws/s |
| **Mario Kart 8** | System Mali (720p nativo) | Mario Kart Stadium (corrida real `145–215s`) | 29,53 | 25,63 | 32,81 | 2.753 MB | GPU-bound (94,6%); usar pack `640x360` + Shadows Low para +80,5% |
| **Injustice: Gods Among Us** | PanVK FristOneRR v3.7.0 | Combate real (`150–205s`) | 22,73 | 20,86 | 29,81 | 1.829 MB | Visual perfeito, mas **-36,3%** vs Mali nativo |
| **The Amazing Spider-Man 2** | System Mali (nativo) | Rua noturna controlada (`450–590s`) | 16,26 | 11,92 | 20,87 | 2.418 MB | Visual limpo, +11,3% sobre `v0.2-beta`; GPU-bound a 74°C |
| **The Amazing Spider-Man 1** | System Mali (nativo) | Oscorp Lab 1a pessoa (`480–610s`) | 13,77 | 8,90 | 17,90 | 2.012 MB | Visual limpo (vidro, reflexos, biodomo OK); 97,9% GPU-bound |
| **Darksiders II** | System Mali (nativo) | Save recarregado (`95–155s`) | 12,52 | 10,92 | 14,91 | 2.462 MB | Save/reload (`dssave0.sav`) validado; +8,3% a +24,4% sobre `v0.2-beta` |
| **The Legend of Zelda: The Wind Waker HD** | PanVK FristOneRR v3.7.0 + **Pack `640x360`** | Outset Island (`200–290s`, Link correndo/rolando) | **21,58** | 6,96 | **30,95** | 2.032 MB | **VISUAL CORRIGIDO + +80% vs Mali nativo!** 64°C SoC, oceano cel-shaded limpo (`screenshots/drivers_mali/wwhd_panvk_fristone_360p.png`) |
| **The Legend of Zelda: The Wind Waker HD** | PanVK FristOneRR v3.7.0 (1080p nativo) | Outset Island (`200–290s`, Link nadando) | **15,08** | 8,95 | 19,90 | 2.152 MB | Visual 100% corrigido e **+25,8%** mais rapido que Mali `r40p0` nativo |
| **The Legend of Zelda: The Wind Waker HD** | System Mali `r40p0` (1080p nativo) | Outset Island (`200–290s`) | 11,99 | 8,94 | 14,97 | 1.992 MB | **BUG VISUAL do Mali `r40p0`**: viewport 3D inteiro fica **vermelho solido** (`screenshots/drivers_mali/wwhd_mali_system_red.png`) |
| **Injustice: Gods Among Us** | malisx2 0.4.0 | Loading -> Combate | 0,00 | — | — | 1.484 MB | Trava ao entrar em combate 3D |
| **Injustice: Gods Among Us** | Mesa-PanVK-26.3.0-devel | Boot | — | — | — | — | Falha swapchain (`-1000072003`) |

---

## Recomendacao de Uso no Anbernic RG Cube
1. **Driver padrao**: **System Mali (`r40p0`)** — entrega o maior FPS em todos os jogos que renderizam corretamente.
2. **Driver alternativo de compatibilidade**: **`PanVK-FristOneRR-V.3.7.0`** — usar especificamente em jogos com bug visual no Mali `r40p0` (ex.: *The Legend of Zelda: The Wind Waker HD*, onde corrige 100% a tela vermelha solida e ainda roda +25,8% a +80% mais rapido).
3. **Graphic Packs**: ativar **`640x360`** sempre que disponivel (no RG Cube, o viewport 16:9 tem apenas `720x405 px`, entao `640x360` tem nitidez quase nativa e libera **60 FPS travados** em *Super Mario 3D World* e *Captain Toad*, alem de **53–60 FPS** em *Mario Kart 8*).
4. **Jogos recomendados no RG Cube**: *Super Mario 3D World* (60 FPS em 360p), *Captain Toad: Treasure Tracker* (60 FPS em 360p), *Mario Kart 8* (53–60 FPS em 360p + Shadows Low + AA Off), *Mario Party 10* (39–48 FPS), *Injustice: Gods Among Us* (35–40 FPS).
