# Resumo da Run Autônoma do Fractal

- **Início da run:** Terça-feira, 01/12/2026, 08:14 WET (Lisboa / UTC+0)
- **Última atualização:** Quarta-feira, 02/12/2026, 03:45 WET
- **Prazo final:** Sexta-feira, 04/12/2026, 19:00 WET (Lisboa / UTC+0)
- **Branch de trabalho:** `run/2026-12-01` — **HEAD atual:** `65355f1f` (31 commits à frente de `origin/main` `37c0fd8d`)
- **Linha de base publicada:** `v0.2-beta` (`4fef8fde`, `versionCode=4`), salva em `APK/baseline/Fractal-v0.2-beta-4fef8fde.apk`
- **Cemu oficial de referência:** clonado em `/home/dfdx047/AndroidStudioProjects/Fractal-trabalho/referencia/cemu-upstream`

## Aparelhos Testados (ADB via Wi-Fi)

| Aparelho | IP ADB | SoC | GPU | RAM | Android | Tela | Driver Recomendado |
|---|---|---|---|---|---|---|---|
| **AYN Odin 3** | `192.168.1.203:5555` | Snapdragon 8 Elite (`CQ8725S`) | Adreno 830 (`V@0891.7.5`) | 16 GB | Android 15 (SDK 35) | `1920×1080` | **`Turnip Gen8 V39-patched`** (StevenMXZ) |
| **Poco X6 Pro** | `192.168.1.212:5555` | MediaTek Dimensity 8300-Ultra (`MT6897`) | Mali-G615 MC6 (`r44p1`) | 12 GB | Android 16 (SDK 36) | `1220×2712` | **System Mali nativo (`r44p1`)** |
| **Anbernic RG Cube** | `192.168.1.184:5555` | Unisoc T820 (`ums9620`) | Mali-G57 MC4 (`r40p0`) | 8 GB | Android 13 (SDK 33) | **`720×720` (1:1)** | **System Mali (`r40p0`)** *(exceto WWHD -> `PanVK-FristOneRR v3.7.0`)* |
| **Xiaomi Mi A3** | `192.168.1.136:5555` | Snapdragon 665 (`SM6125`) | Adreno 610 (`V@0502.0`) | **4 GB** | Android 17 (SDK 37) | `720×1560` | **`Turnip Purple T30`** *(ou `Steven 27.0.0-r2`)* |

---

## Principais Conquistas Validadas em Hardware Real

### 1. Jogos da Ubisoft (Prioridade Máxima)
- **Assassin's Creed IV: Black Flag** ([assassins-creed-black-flag.md](assassins-creed-black-flag.md)) — **CORRIGIDO E VALIDADO no Odin 3**: **`59,58–59,80 FPS`** com **0/4 apagões** na travessia da ponte (3× Turnip Gen8 + 1× Qualcomm System), graças à correção de oclusão `GX2_QUERY_TYPE_OCCLUSION_CPU` (`01d39116`) + portes `MFTB`/`STWCX` (`85c0b8c5`).
- **Watch Dogs** ([watch-dogs.md](watch-dogs.md)) — **CORRIGIDO E VALIDADO no Odin 3**: **`52,39 FPS`** (`1% low 40,96`, `48,2%` GPU, `2.158 MB` RSS, `54°C`) com superexposição e colisões de vertex shader corrigidas (`0dd9c5ba`, `38ad1151`, `6f0aaa8d`). Resta apenas brilho verde localizado em piso molhado do estádio (documentado em [bugs-pendentes.md](bugs-pendentes.md)).
- **Assassin's Creed III** ([assassins-creed-3.md](assassins-creed-3.md)) — **100% CORRIGIDO (`01d39116` + `0d665ab9`)**:
  - Terreno/rochas azuis corrigidos via oclusão GX2 (`01d39116`).
  - Explosão de ragdoll + apagão `#060E17` resolvidos na causa raiz por um bug real no alocador de registradores IML herdado do Cemu (`0d665ab9`, `IMLRA_TrimRangeToUse` em `IMLRegisterAllocatorRanges.cpp`), que descartava cargas `R_NAME` antes de `CJUMP`/`JUMP` e deixava funções de descompressão de animações do Havok (`042b6f04`, `042b8420`, `042b64f8`) lendo registradores `v11`/`v12` não inicializados.
  - **Validado no AYN Odin 3 (`60,1 FPS` Qualcomm System Gen8 / `56,4 FPS` Turnip Gen8 em cache frio, `0` quadros >50 ms, `44–54%` GPU)** e no **POCO X6 Pro (`31,3 FPS` em 4,5 min contínuos, `0` leituras não inicializadas, `0` apagões)**.

### 2. Correções Críticas de Compatibilidade e Estabilidade
- **Crash fatal em *Bayonetta 2* corrigido (`ac179ef1`)**: removido `assert_dbg()` legado em `snd_core::AXSetVoiceDeviceMix(device == AX_DEV_RMT)` que derrubava builds Release com `SIGTRAP` aos ~42s (alinhado ao Cemu upstream PR #2050). Validado com **0 crashes nos 4 drivers** do POCO X6 Pro.
- **Graphic Packs com Custom Shaders corrigidos (`17858057`)**: fallback `legacyAuxHash` em `LatteShader.cpp` restaurou o `NeedforSpeedMostWantedU_BloomFix` tanto na versão base **`v0`** (validado no Odin 3 a `30,0 FPS`) quanto na **`v32`** (validado no POCO X6 Pro a `28,9 FPS`), sem regredir *Watch Dogs*.
- **Use-After-Free em `LatteTextureViewVk::CreateView` e Descriptor Sets ativos corrigido (`9497407f`)**: `~LatteTextureViewVk()` e `descriptorSets_untrack()` limpam referências em `m_state.boundTexture[128]`, `dsViewSubst` e `active*DS` (causa raiz do `SIGSEGV` intermitente em *Batman: Arkham Origins*).
- **Portes upstream Cemu do Dia 2 (`14a1e5f9`, `c818bc72`, `f3b3756c`)**: `snd_core` DRC null-check + `AX_DEV_RMT` aux callbacks (`87f57ff`), readback Vulkan `BC1` + loop linear genérico por `bpp` (`0874f32`), e workarounds de *Tekken Tag Tournament 2* (`3dc87ed`).
- **Launcher vertical e 1:1** ([launcher-vertical.md](launcher-vertical.md)) — **100% VALIDADO NOS 4 FORMATOS DE TELA** (`2394fa9a`): Mi A3 (`720×1560`), RG Cube (`720×720` 1:1), POCO X6 Pro (`1220×2712`) e AYN Odin 3 (`1920×1080`).

### 3. Ganhos Reais de Desempenho (`v0.2-beta` -> `v0.3-dev` `65355f1f`)
- **POCO X6 Pro (Mali-G615 MC6, System `r44p1`):**
  - *Breath of the Wild* (`540p`): `14,6 -> 27,0 -> 27,8 FPS` (**+90,4%** avg com `cc877c66`, GPU `95,6% -> 90,1%`, `rpe_buffer_upload -48,9%`, **-90,9%** stutters >50 ms `789 -> 72`). *(Reteste com a pilha completa até `65355f1f` — incluindo `copy_via_buffer=0` Mali, `a3d54fca`, `515328ab` e `a0530309` — aguardando o usuário sair do `xenolith` no POCO.)*
  - *Bayonetta 2* (`720p`): `40,8 -> 53,8 FPS` (**+31,9%** avg, **+51,2%** 1% low, **-87,8%** stutters >50 ms `90 -> 11`).
  - *NFS Most Wanted U v32* (`1600x900` + BloomFix): `25,9 -> 28,9 FPS` (**+11,6%** avg, **-74,6%** stutters >50 ms `236 -> 60`).
  - **Varredura multi-engine AAA na `0d665ab9` (System Mali `r44p1`, 10 jogos / 9 engines):** *Batman: Arkham City* (**`56,5 FPS`**), *Call of Duty: Black Ops II* (**`46,3 FPS`**), *FIFA Soccer 13* (**`45,3 FPS`** / `60 FPS` em campo, gramado verde íntegro), *ZombiU* (**`30,1 FPS`**, `0` >50 ms), *Resident Evil Revelations* (**`29,9 FPS`**), *Deus Ex: Human Revolution DC* (**`29,9 FPS`**), *LEGO Batman 3* (**`29,6 FPS`**, `3.885` shaders), *Darksiders Warmastered* (**`28,7 FPS`** / `30 FPS` em combate) e *CoD: Ghosts* (boot **`60,1 FPS`**, `0` >50 ms) validados sem regressões visuais ou crashes. (*Splinter Cell Blacklist* completou `301s` a `29,5 FPS` na rodada #2 após crash intermitente de heap do guest na #1; *Binding of Isaac* rodou a `56,1 FPS` com piso FBO parcial em ambos Adreno e Mali — ambos documentados em [bugs-pendentes.md](bugs-pendentes.md).)
- **AYN Odin 3 (Adreno 830, `Turnip Gen8 V39-patched`) — zero regressão em não-Mali + grande economia energética:**
  - *Breath of the Wild* (`1080p` + `FPS++`): `54,56` (`v0.2-beta`) -> `58,15` (Dia 1) -> **`60,0 FPS` cravados** (`65355f1f`, **+10,0%** vs `v0.2-beta`, pior quadro `38 -> 26–33 ms`, `0` quadros >50 ms; `rpe_buffer_upload` reduzido **`-71,0%`** `309 -> 90/s` via `a3d54fca`; `copies_via_buffer` reduzido **`-33,4%`** `180 -> 120/s` e `gpu_busy_ms -5,9 ms/s` via `515328ab`; **132.352 instruções ARM64 / -529 KB** removidas do JIT em 53.653 funções via `a0530309`).
  - **Modo `Save battery` em SoCs all-big (`2fca1f61`):** mantém threads do emulador fora dos núcleos prime (`0x3f`, 6× 3,53 GHz no Snapdragon 8 Elite) quando `Save battery` está ativo — em *BotW* `1080p`, **reduz consumo total de `13,98 W -> 11,05–11,78 W` (`-15,7%` a `-21,0%` / `-2,2 a -2,9 W`)**, **sobe o `1% low` de `48,0 -> 54,1–54,2 FPS` (`+12,9%`)**, **mantém `60,0 FPS` cravados** e **reduz a temperatura da carcaça de `51,2 °C (pico 53 °C)` para `48,8 °C (pico 50 °C)`**!
- **Anbernic RG Cube (Mali-G57 MC4, System `r40p0`):**
  - *Darksiders II* (vale inicial): `10,36` (`v0.2`) -> `12,89` (Dia 1) -> **`14,8 FPS`** (`d4f67a6b` + `7edd9b16`, `1% low 13,4`, **+42,9%** vs `v0.2-beta`); em `a0530309`, maior vazão (`12.936` vs `12.719 draws/s`) e menor CPU (`180%` vs `188%`).
  - *Injustice: Gods Among Us* (combate real Batman vs Coringa, `inj_fight_gp`): `36,33` (`v0.2`) -> `35,67` (Dia 1) -> `38,0` (`cc877c66`) -> **`41,0 FPS`** (`7edd9b16`, **+12,9%** vs `v0.2-beta`); com `a3d54fca` + `a0530309` + `65355f1f`, `rs_buffer_upload -30,3%`, `1% low 23,9 -> 26,7 FPS` e `LatteThread 34% -> 31%`.
  - *The Amazing Spider-Man 2* (rua noturna controlada `asm2_v03_fixed`): `14,61 -> 16,00–16,47 FPS` (**+12,7%** vs `v0.2-beta`, `-77 MB` RAM, visual 100% limpo em `7edd9b16`).
  - *The Amazing Spider-Man* (`2fca1f61`): completou todos os `618s` sem freeze (`20,7 FPS`, afinidade big.LITTLE preservada em `0xf0`).
  - Com Graphic Packs `640x360` no viewport 1:1 (`720×405`): *Yoshi's Woolly World* (`60,02 FPS`), *SM3DW* (`59,88 FPS`), *Captain Toad* (`59,73 FPS`) e *Kirby* (`59,33 FPS`) cravam 60 FPS; *MK8* salta para `53,29 FPS` (`+80,5%`); *WWHD* corrige a tela vermelha do Mali `r40p0` usando `PanVK-FristOneRR v3.7.0` (`21,58 FPS`, `+80,0%` vs Mali nativo).
- **Xiaomi Mi A3 (Snapdragon 665 / Adreno 610 / 4 GB RAM):**
  - Sweet spot encontrado com **Turnip Purple T30** + Graphic Packs `320x180` / `640x360`: *Shovel Knight* crava **`60,00 FPS`** (`180p`, revalidado em `65355f1f` a `60,0 FPS` / `1% low 56,4`, pior quadro `23 ms`, `50%` GPU) / **`48,96 FPS`** (`360p`), *SUPER MARIO 3D WORLD* subiu `14,6 -> 15,4 FPS` (`1% low 11,9`), *DuckTales Remastered* salta **`4,3×`** (`11,78 -> 50,66 FPS` em `180p` / `36,99 FPS` em `360p`), e *Shakedown: Hawaii* roda nativo a **`48,48 FPS`** usando apenas `491 MB` de RAM.

---

## Índice de Relatórios
- [decisoes.md](decisoes.md)
- [assassins-creed-3.md](assassins-creed-3.md) · [assassins-creed-black-flag.md](assassins-creed-black-flag.md) · [watch-dogs.md](watch-dogs.md)
- [launcher-vertical.md](launcher-vertical.md)
- [graphic-packs.md](graphic-packs.md)
- [drivers.md](drivers.md)
- [bugs-pendentes.md](bugs-pendentes.md)
- [changelog.md](changelog.md)
- [comparacao-desempenho.md](comparacao-desempenho.md)
- [jogos-recomendados.md](jogos-recomendados.md)
- [roteiro-video.md](roteiro-video.md)
- Aparelhos: [odin-3.md](aparelhos/odin-3.md) · [poco-x6-pro.md](aparelhos/poco-x6-pro.md) · [rg-cube.md](aparelhos/rg-cube.md) · [xiaomi-mi-a3.md](aparelhos/xiaomi-mi-a3.md)
