# Changelog — Fractal v0.2-beta -> v0.3-dev (branch `run/2026-12-01`)

**Base de comparação:** `v0.2-beta` (`4fef8fde`, `APK/baseline/Fractal-v0.2-beta-4fef8fde.apk`)  
**HEAD atual da branch `run/2026-12-01`:** `65355f1f` (31 commits além de `origin/main` `37c0fd8d`)  
**Última atualização:** 2026-12-02 03:45 WET (documento vivo — atualizado ao longo da run)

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
- **Otimizações Vulkan TBDR / Prólogo / BufferCache / Barreiras — Dia 2 (`cc877c66`, `3be21c9d`, `05e3c98b`, `44747bd7`, `d4f67a6b`, `7edd9b16`):**
  - `buf_upload_prologue` (`cc877c66`) e `copy_prologue` (`3be21c9d`): uploads de `bufferCache_upload` apenas em voo em command buffers anteriores e cópias `texture_copyImageSubData` não usadas no command buffer atual passam a gravar em `m_prologueCommandBuffers` com barreira agrupada no fim do prólogo, evitando quebrar render passes ativos em GPUs tile-based.
  - Pré-carregamento de `vkpipeline.bin` (`05e3c98b`): threads de compilação no boot limitadas a `1` (< 6 GB RAM) ou `2` (≥ 6 GB RAM) no Android (alinhado ao pool de runtime, evitando picos de RSS de `3,2 GB`) + correção de 4 vazamentos de memória em retornos antecipados de `LoadPipelineFromCache()`.
  - `LatteBufferCache` (`44747bd7`): contagem exata de páginas com streamout (`m_numStreamoutPages`, substituindo flag `m_hasStreamoutData` que permanecia presa em `true` para sempre após sobrescrita pela CPU) + fila `g_deferredFreeQueue` que só devolve offsets renomeados ao heap após o término na GPU (`rename_skip_busy: 13,5 -> 0,0/s`, `rpe_buffer_upload: -34,5%` no Odin 3 e `-79,4%` em *Injustice* no RG Cube).
  - Loteamento de barreiras de cópia (`d4f67a6b`, `barrier_image2`): reduz de 4 para 2 chamadas `vkCmdPipelineBarrier` por cópia em `texture_copyImageSubData` e `surfaceCopy_viaDrawcall`, usa máscaras exatas `TRANSFER_READ`/`TRANSFER_WRITE` e elimina flush de L2 em origens somente leitura sem troca de layout.
  - `copy_via_buffer` automático em Mali (`7edd9b16`): desativa por padrão em ARM Mali (`-1 = auto`, preservado ativo em Adreno/outras GPUs) o desvio via staging buffer em cópias entre formatos não-mutáveis de mesmo tamanho de texel, eliminando cópias extras e liberando `copy_prologue`.
  - **Economia de energia em SoCs all-big (`2fca1f61`):** quando `Save battery` está ativado em SoCs sem núcleos LITTLE (ex.: Snapdragon 8 Elite — 6× 3,53 GHz + 2× 4,32 GHz), `GetSaveBatteryCoreMask()` fixa `OSSched[0..2]`, `LatteThread` e `PPCRecompiler` nos núcleos de desempenho não-prime (`0x3f`), deixando big.LITTLE (`0xf0`) inalterado. No AYN Odin 3 (*BotW* `1080p`), reduz o consumo total de **`13,98 W -> 11,05–11,78 W` (`-15,7%` a `-21,0%`)**, eleva o **`1% low` de `48,0 -> 54,1–54,2 FPS` (`+12,9%`)**, mantém **`60,0 FPS` cravados** e reduz a carcaça de `53 °C` para `50 °C` pico.
  - **Prólogo de buffer cache sem autoconflito e fim de double-hash (`a3d54fca`):** separa em 1 bit de `m_bufferCacheLastUse` o uso apenas em prólogo vs uso no command buffer principal (evitando que chunks consecutivos no mesmo bloco de 1 KB quebrem o render pass, com barreira WAW em sobreposição), limpa `m_hasInvalidation` após `tryMoveForUpload()` e elimina double-hash quando o intervalo reservado coincide com toda a invalidação. Medido no Odin 3 (*BotW* `1080p`): `rpe_buffer_upload -52,4%` (`309,2 -> 147,3/s`; `-71,0%` acumulado com `sb=1`), `rs_buffer_upload -56,7%`, `buffer_rename_kb -53,0%`; no RG Cube (*Injustice*): `rs_buffer_upload -30,3%`, `1% low 23,9 -> 26,5 FPS`.
  - **Sync dinâmico de texturas sem sobrescritas desperdiçadas e batch de slices (`515328ab`):** `LatteTexture_UpdateTextureFromDynamicChanges` pula cópias antigas que seriam 100% sobrescritas por uma relação mais recente de cobertura total (`tex_sync_skip_superseded=1`) e agrupa slices contíguos não-3D em um único `texture_copyImageSubData(..., layerCount=runLen)` (`tex_sync_batch_slices=1`). Medido no Odin 3 (*BotW* `1080p`): `copies_via_buffer -33,4%` (`180,2 -> 120,0/s`), `barriers -116/s`, `gpu_busy_ms -5,9 ms/s`.
  - **Otimizações do JIT ARM64 (`a0530309`, `BackendAArch64.cpp`):** usa imediatos lógicos de 1 instrução (`and_imm`/`orr_imm`/`eor_imm`) + caminhos rápidos para `0/-1/potência de 2` (`jit_bit_imm=1`), `rev16` em loads/stores 16-bit big-endian (`lhz`/`sth`), deduplicação de `fcmp` + branch direto `b.cond` em `fpr_compare` (`jit_fpr_cmp_reuse=1`) e eliminação de self-moves. Em 53.653 funções PPC de *BotW*: **132.352 instruções ARM64 removidas (`-529 KB` de I-cache, 24,3% das funções menores, 0 falhas de backend)**; CPU total `273% -> 268%`, pior quadro `35 -> 26 ms` (`sb=0`), `1% low` em *Injustice* RG Cube `26,7 FPS` e maior vazão em *Darksiders II* (`12.936` vs `12.719 draws/s`).
  - **Deduplicação de estado dinâmico Vulkan e batch de vertex buffers (`65355f1f`):** pula `vkCmdSetScissor` e `vkCmdSetBlendConstants` redundantes (restaurando scissor após `renderTarget_copyToDisplay`) e agrupa slots contíguos alterados em uma única chamada `vkCmdBindVertexBuffers` (`LatteThread` em *Injustice* RG Cube `34% -> 31%`, visual limpo em Odin 3, RG Cube e Mi A3).
- **Ganhos medidos em hardware real (`v0.2-beta` -> `v0.3-dev`):**
  - **AYN Odin 3 (Adreno 830, `Turnip Gen8 V39-patched`) — zero regressão em não-Mali:**
    - *Breath of the Wild* (`1080p` + `FPS++`): `54,56 -> 58,15 FPS` (**+6,6%**), com `720p` cravado em `59,95 FPS`; em `d4f67a6b`, `60,0 FPS` estáveis com `gpu_busy_ms` reduzido para `830,1 ms/s`, `rpe_buffer_upload` `-53,1%` (`720 -> 338/s`), `rename_skip_busy` `0,0/s`.
  - **POCO X6 Pro (Dimensity 8300-Ultra / Mali-G615 MC6, System `r44p1`):**
    - *The Legend of Zelda: Breath of the Wild* (`960x540`, Shadows Low, FPS++): `14,6 -> 27,0 -> 27,8 FPS` (**+90,4%** vs `v0.2-beta` já com `cc877c66`; GPU `95,6% -> 90,1%`, `rpe_buffer_upload -48,9%`, **-90,9%** quadros >50 ms).
    - *Bayonetta 2* (prólogo `720p`): `40,8 -> 53,8 FPS` (**+31,9%** avg / **+51,2%** 1% low `16,4 -> 24,8` / **-87,8%** quadros >50 ms `90 -> 11`).
    - *Need for Speed Most Wanted U v32* (`1600x900` + BloomFix): `25,9 -> 28,9 FPS` (**+11,6%** avg / **+25,2%** 1% low / **-74,6%** quadros >50 ms `236 -> 60` / GPU `74% -> 57%`).
    - **Varredura de regressão multi-engine (`0d665ab9`):** *Batman: Arkham City* (`56,5 FPS`), *CoD: Black Ops II* (`46,3 FPS`), *FIFA 13* (`60 FPS` em campo, gramado verde), *ZombiU* (`30,1 FPS`, `0` >50 ms), *Twilight Princess HD* (`30,0 FPS`), *RE Revelations* (`29,9 FPS`), *Deus Ex HR DC* (`29,9 FPS`), *LEGO Batman 3* (`29,6 FPS`), *Darksiders Warmastered* (`28,7 FPS` / `30 FPS` combate).
  - **Anbernic RG Cube (Mali-G57 MC4, System `r40p0`):**
    - *Darksiders II* (vale inicial): `10,36` (`v0.2`) -> `12,89` (Dia 1) -> `13,8` (`f3b3756c`) -> `14,1` (`44747bd7`) -> `14,5` (`cvb=0`) -> **`14,8 FPS`** (`d4f67a6b` + `cvb=0`, `1% low 13,4`, **+42,9%** vs `v0.2-beta`).
    - *Injustice: Gods Among Us* (combate real Batman vs Coringa, `inj_fight_gp`): `36,33` (`v0.2`) -> `35,67` (Dia 1) -> `38,0` (`cc877c66`) -> **`41,0 FPS`** (`d4f67a6b` + `cvb=0`, `1% low 31,4`, **+12,9%** vs `v0.2-beta`, `rpe_buffer_upload -79,4%`).
    - *The Amazing Spider-Man 2* (rua noturna controlada): `14,61 -> 16,26 -> 16,47 FPS` (**+12,7%** vs `v0.2-beta` / **-77 MB** RAM).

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
- **Correção de Use-After-Free em `LatteTextureViewVk::CreateView` e Descriptor Sets ativos (`9497407f`) — VALIDADO:**
  - `LatteTextureViewVk::~LatteTextureViewVk()` e `VulkanRenderer::descriptorSets_untrack()` passam a limpar ponteiros pendentes em `m_state.boundTexture[128]`, `m_state.dsViewSubstFrom/To` e `m_state.active*DS`, além de zerar o slot quando `LatteTexture_CreateMapping()` retorna `nullptr` e repreparar descriptor sets invalidados em `draw_execute_continued()` (corrige causa raiz do `SIGSEGV` intermitente em `CreateView` registrado em *Batman: Arkham Origins*).
- **Portes do Cemu upstream e correções de crash (`85c0b8c5`, `1e48403a`, `54d79339`, `ac179ef1`, `14a1e5f9`, `c818bc72`, `f3b3756c`) — VALIDADO:**
  - `snd_core` (`ac179ef1`, `14a1e5f9` / upstream `87f57ff`): removido `assert_dbg()` legado em `AXSetVoiceDeviceMix(device == AX_DEV_RMT)` (0 crashes em *Bayonetta 2*), corrigida checagem de ponteiro nulo na matriz de remix DRC (`deviceEntry[1].matrix`) e implementados callbacks auxiliares para `AX_DEV_RMT`.
  - `Latte` (`c818bc72` / upstream `0874f32`): suporte a readback Vulkan de texturas `BC1`, loop linear de readback genérico por `bpp` (`8/16/32/64/128`) e correção de `m_rowPitch` via `GetReadbackRowPitch()`.
  - `HLE / Tekken Tag Tournament 2` (`f3b3756c` / upstream `3dc87ed`): readback `64×64` RGBA8 de luminância, viés `-1e-7` em alpha-test `GEQUAL` e bloqueio de async pipeline em quads sem Z com depth anexado (isolado por Title ID).
  - `PPCRec`: rastreamento completo de faixas na invalidação de código recompilado (upstream `922f617`) — validado sem crashes em *Mario Party 10* no RG Cube (`39,13 FPS`).
  - `CPU`: correção de `MFTB` no interpretador (`d361d6e`, antes 20× rápido) e `STWCX XER.SO` (`04eaa92`).
  - `Vulkan / snd_core`: identity attachment views (`2f49c07`) e correção de ponteiros na mixagem `AX_DEV_RMT`.
