# Changelog — Fractal v0.2-beta -> v0.3-dev (branch `run/2026-12-01`)

**Base de comparação:** `v0.2-beta` (`4fef8fde`, `APK/baseline/Fractal-v0.2-beta-4fef8fde.apk`)  
**HEAD atual da branch `run/2026-12-01`:** `0d665ab9` (15 commits além de `origin/main` `37c0fd8d`)  
**Última atualização:** 2026-12-01 22:12 WET (documento vivo — atualizado ao longo da run)

---

## Interface e Launcher (UI)
- **Launcher em modo vertical (retrato) e quadrado 1:1 (`2394fa9a`)**:
  - Ajuste responsivo de proporção de capa e espaçamento no Carrossel para telas quadradas (`maxHeight < 580 dp`, como Anbernic RG Cube `720×720`) e verticais (`Xiaomi Mi A3`), mantendo `Jogar`, `Configurar jogo` e `Mais` sempre visíveis sem corte.
  - Navegação lateral (`RAIL`) do Material You adaptada automaticamente para barra superior em telas estreitas (`< 600 dp`), mantendo 100% da paisagem intacta.
  - Correção de contraste das barras do sistema (status bar / navigation bar), cabeçalho fixo no `ActionSheet`, padding de barra de gestos e layout dos cards de Driver e Gerenciador de títulos.
- **Reformulação visual e utilitários (`095541c7`)**:
  - Carrossel com vidro fosco (frosted glass), nova organização de configurações, ajuste de cores de destaque, auto-updater (`#19`) e melhoria de compatibilidade de drivers em OneUI (`#21`).

---

## Desempenho Vulkan & ARM Mali / Adreno
- **Otimizações Mali CSF e arquitetura de tile (`75fa8b8f`, `67f4643f`, `94b793eb`)**:
  - Barreiras de imagem restritas ao estágio de fragmento (`frag_only_barriers`) em GPUs ARM Mali (`vendorID == 0x13B5`).
  - Desativação da cadeia de semáforos de submissão (`no sem_chain`), `VK_ATTACHMENT_STORE_OP_NONE` para depth/stencil não escritos (`depth_store_none`) e preservação de render pass em self-dependencies de pixel shader em Mali sem `VK_EXT_attachment_feedback_loop_layout`.
  - `LOAD_OP_DONT_CARE` em cópias de superfície completa, isolamento de cache de pipelines Vulkan por família de GPU e perfil `GX2DrawdoneSync` ajustado para *Bayonetta 2*.
- **Ganhos medidos em hardware real (`v0.2-beta` -> `v0.3-dev`):**
  - **AYN Odin 3 (Adreno 830, `Turnip Gen8 V39-patched`) — zero regressão em não-Mali:**
    - *Breath of the Wild* (`1080p` + `FPS++`): `54,56 -> 58,15 FPS` (**+6,6%**), com `720p` cravado em `59,95 FPS`.
  - **POCO X6 Pro (Dimensity 8300-Ultra / Mali-G615 MC6, System `r44p1`):**
    - *The Legend of Zelda: Breath of the Wild* (`960x540`, Shadows Low, FPS++): `14,6 -> 27,0 FPS` (**+84,9%** avg / **+52,7%** 1% low `11,2 -> 17,1` / **-90,9%** quadros >50 ms `789 -> 72`).
    - *Bayonetta 2* (prólogo `720p`): `40,8 -> 53,8 FPS` (**+31,9%** avg / **+51,2%** 1% low `16,4 -> 24,8` / **-87,8%** quadros >50 ms `90 -> 11`).
    - *Need for Speed Most Wanted U v32* (`1600x900` + BloomFix): `25,9 -> 28,9 FPS` (**+11,6%** avg / **+25,2%** 1% low / **-74,6%** quadros >50 ms `236 -> 60` / GPU `74% -> 57%`).
    - **Varredura de regressão multi-engine (`0d665ab9`):** *Batman: Arkham City* (`56,5 FPS`), *CoD: Black Ops II* (`46,3 FPS`), *FIFA 13* (`60 FPS` em campo, gramado verde), *ZombiU* (`30,1 FPS`, `0` >50 ms), *Twilight Princess HD* (`30,0 FPS`), *RE Revelations* (`29,9 FPS`), *Deus Ex HR DC* (`29,9 FPS`), *LEGO Batman 3* (`29,6 FPS`), *Darksiders Warmastered* (`28,7 FPS` / `30 FPS` combate).
  - **Anbernic RG Cube (Mali-G57 MC4, System `r40p0`):**
    - *Darksiders II* (vale inicial): `10,36 -> 12,89 FPS` (**+24,4%**).
    - *Darksiders II* (save recarregado no desfiladeiro): `11,56 -> 12,52 FPS` (**+8,3%** avg / **+10,0%** 1% low).
    - *The Amazing Spider-Man 2* (rua noturna controlada): `14,61 -> 16,26 FPS` (**+11,3%** avg / **+9,2%** 1% low / **-77 MB** RAM).
    - *Injustice: Gods Among Us* (combate real): `36,33 -> 35,67 FPS` (paridade).

---

## Correções de Emulação (Ubisoft / Graphic Packs / Latte / GX2 / CPU / Áudio)
- **Compatibilidade de Graphic Packs com Custom Shaders (`17858057`) — VALIDADO:**
  - Adicionado fallback `legacyAuxHash` em `LatteDecompilerShader` / `LatteShader.cpp` para buscas de shaders customizados em Graphic Packs (`GraphicPack2::FindCustomShaderSource`).
  - Corrige o `NeedforSpeedMostWantedU_BloomFix` tanto na versão base **`v0`** (validado no AYN Odin 3 — folhagem noturna 100% corrigida) quanto na **`v32`**, preservando 100% das correções de *Watch Dogs*.
- **Watch Dogs — colisões de shader e OOM no Qualcomm Gen8 (`0dd9c5ba`, `38ad1151`, `6f0aaa8d`) — VALIDADO:**
  - Inclusão de `SQ_VTX_SEMANTIC`, `SPI_PS_IN_CONTROL_1`, dimensão/tipo inteiro de textura e `DX_RASTERIZATION_KILL` no hash/auxHash de shaders, `relread_select` desligado por padrão em shaders com streamout e `PSInputTable` local no geometry shader `RECTS`.
  - Validado em gameplay real no AYN Odin 3 (`Turnip Gen8 V39-patched`): **`52,39 FPS` médios** (`1% low 40,96`, `2.158 MB` RSS, superexposição e colisões de VS corrigidas).
- **Assassin's Creed III & IV: Black Flag — oclusão GX2 (`01d39116`) + bug do alocador de registradores IML (`0d665ab9`) — VALIDADO:**
  - **Oclusão GX2 (`01d39116`):** queries de oclusão CPU (`GX2_QUERY_TYPE_OCCLUSION_CPU`) pendentes passam a reportar resultado conservador não-zero (`reg[2] = 1` enquanto `'OCPU'` está pendente), evitando que o motor AnvilNext descarte terreno e geometria visível antes do readback da GPU.
  - **Alocador de registradores PowerPC (`0d665ab9`, `IMLRegisterAllocatorRanges.cpp`):** corrigido bug antigo do alocador IML herdado do Cemu em `IMLRA_TrimRangeToUse`, que descartava silenciosamente o carregamento `R_NAME` de live ranges divididos antes de instruções de sufixo (`CJUMP`/`JUMP`), deixando funções de física/ragdoll do Havok (`042b6f04`, `042b8420`, `042b64f8`) lendo registradores FPR host não inicializados (`v11`/`v12`).
  - **AC IV: Black Flag (AYN Odin 3):** **`59,4–59,80 FPS`** com **0/5 apagões** na travessia da ponte (Turnip Gen8 e Qualcomm System, `0` quadros >50 ms em `0d665ab9`).
  - **AC III (AYN Odin 3 & POCO X6 Pro):** **terreno/rochas azuis E explosão de ragdoll + apagão `#060E17` 100% CORRIGIDOS** — **`60,1 FPS`** no Qualcomm System Gen8 e **`56,4 FPS`** em cache frio no Turnip Gen8 no Odin 3 (`0` quadros >50 ms, `44–54%` GPU), e **`31,3 FPS`** no POCO X6 Pro (`0` leituras de FPR não inicializado em todo o jogo; ver [assassins-creed-3.md](assassins-creed-3.md)).
- **Portes do Cemu upstream e correções de crash (`85c0b8c5`, `1e48403a`, `54d79339`, `ac179ef1`) — VALIDADO:**
  - `snd_core` (`ac179ef1`, alinhado ao Cemu upstream PR #2050): removido `assert_dbg()` legado em `AXSetVoiceDeviceMix(device == AX_DEV_RMT)` que disparava `SIGTRAP` fatal em builds Release durante a inicialização de áudio (capturado e corrigido em *Bayonetta 2* no POCO X6 Pro — 0 crashes nos 4 drivers testados).
  - `PPCRec`: rastreamento completo de faixas na invalidação de código recompilado (upstream `922f617`) — validado sem crashes em *Mario Party 10* no RG Cube (`39,13 FPS`).
  - `CPU`: correção de `MFTB` no interpretador (`d361d6e`, antes 20× rápido) e `STWCX XER.SO` (`04eaa92`).
  - `Vulkan / snd_core`: identity attachment views (`2f49c07`) e correção de ponteiros na mixagem `AX_DEV_RMT`.
