# Relatório Geral da Atualização — Fractal (`v0.2-beta` → `v0.3-dev`)

**Data de consolidação:** 2026-12-04  
**Branch:** `run/2026-12-01` (base `v0.2-beta` `4fef8fde` → `44640dad` + melhorias de interface de `2026-12-04`)  
**Objetivo:** Resumo completo e direto de todas as correções, otimizações, issues resolvidas, novidades de interface e números validados em hardware real para preparação do vídeo da atualização.

---

## Resumo Executivo (Principais Destaques)

- **Jogos da Ubisoft corrigidos de ponta a ponta:** *Assassin's Creed IV: Black Flag*, *Assassin's Creed III* (terreno + explosão de ragdoll + apagão) e *Watch Dogs* (superexposição + colisões de vertex shader + OOM em Adreno 830).
- **Salto expressivo de desempenho em GPUs ARM Mali e Turnip (Adreno):**
  - **POCO X6 Pro (Mali-G615):** *Breath of the Wild* (`540p`) foi de **`14,6 → 27,8 FPS` (+90,4%)** com **`-90,9%` de engasgos >50 ms**; *Bayonetta 2* (`720p`) foi de **`40,8 → 53,8 FPS` (+31,9%)** sem crash.
  - **AYN Odin 3 (Adreno 830 / Turnip Gen8):** *Breath of the Wild* (`1080p`) cravou **`60,0 FPS`** (antes `54,56 FPS`, **+10,0%**), e com **`Economizar bateria`** (`2fca1f61`) derrubou o consumo de **`13,98 W → 11,05–11,78 W` (-15,7% a -21,0%)**, subindo o `1% low` para **`54,1–54,2 FPS`** e baixando até `3 °C` na carcaça.
  - **Retroid Pocket 5 (Adreno 650 / PurpleVK 25.1):** ativação padrão de `sem_chain=0`, `depth_store_none=1` e `frag_only_barriers=1` no Mesa Turnip (`44640dad`) elevou *Breath of the Wild* (`720p`) em **`+11,1%` (`24,46 → 27,18 FPS`, `1% low 18,31 → 20,04`)** e reduziu stalls de `vkQueueSubmit` na CPU em **`-71%`** (`27,7 → 8,1 ms/s`).
  - **Anbernic RG Cube (Mali-G57):** *Darksiders II* saltou **`+45,8%`** (`10,36 → 15,1 FPS`, CPU mínima `167%`) e *Injustice: Gods Among Us* subiu até **`37,8–41,0 FPS`** (pico `42 FPS`, `0` quadros >50 ms).
- **8 issues da comunidade / GitHub fechadas na raiz:** `#12`, `#15/#25`, `#17`, `#18`, `#19`, `#21`, `#22` e `#23`.
- **Interface e personalização:** correções completas para telas verticais e quadradas 1:1 (`2394fa9a`), **todas as opções de visual das capas e vidro fosco do Carrossel selecionáveis em Configurações › Aparência**, e **nova aba "Sobre o Fractal"** enxuta com botões oficiais (YouTube, Discord, Ko-fi, GitHub) e página separada para bibliotecas/licenças.

---

## 1. Jogos da Ubisoft (Prioridade Máxima)

| Jogo | Problemas Anteriores | Correções Aplicadas (Commits) | Resultado Validado em Hardware Real |
|---|---|---|---|
| **Assassin's Creed IV: Black Flag** | Apagões frequentes na travessia da ponte e descarte de geometria | Queries de oclusão CPU `GX2_QUERY_TYPE_OCCLUSION_CPU` retornam valor conservador não-zero (`01d39116`) + portes `MFTB`/`STWCX` (`85c0b8c5`) | **AYN Odin 3:** **`59,4–59,80 FPS`** (`1% low 50,7–55,95`), **0/5 apagões** (3× Turnip Gen8 + 2× Qualcomm System), `0` quadros >50 ms |
| **Assassin's Creed III** | Terreno/rochas azuis + explosão de ragdoll e apagão `#060E17` | Oclusão GX2 (`01d39116`) + correção de bug histórico do alocador de registradores IML em `IMLRA_TrimRangeToUse` (`0d665ab9`), que descartava cargas `R_NAME` antes de `CJUMP`/`JUMP` deixando funções de animação Havok lendo FPR não inicializado (`v11`/`v12`) | **AYN Odin 3:** **`60,1 FPS`** (Qualcomm System) / **`56,4 FPS`** (Turnip Gen8 cache frio), `0` >50 ms, `0` leituras não inicializadas.<br>**POCO X6 Pro (Mali):** **`31,3 FPS`** contínuos em 4,5 min, `0` apagões |
| **Watch Dogs** | Colisões de vertex shader, imagem estourada e crash/OOM no Adreno 830 (`12,7s` de compilação / Scudo `bad_alloc`) | Hash de `SQ_VTX_SEMANTIC`, `SPI_PS_IN_CONTROL_1`, dimensão/tipo inteiro de textura (`0dd9c5ba`), `relread_select=0` em streamout (`38ad1151`), `PSInputTable` local no geometry shader `RECTS` (`6f0aaa8d`) | **AYN Odin 3 (`Turnip Gen8`):** **`52,39 FPS`** (`1% low 40,96`, GPU `48,2%`, `2.158 MB` RSS, `54 °C`). Superexposição e colisões VS corrigidas *(resta apenas brilho verde localizado no piso molhado do estádio)* |

---

## 2. Correções de Compatibilidade, Estabilidade e Issues

### 2.1. Correções Críticas no Núcleo do Emulador
- **Bayonetta 2 — fim do crash aos ~42s (`ac179ef1`):** removido `assert_dbg()` legado em `snd_core::AXSetVoiceDeviceMix(device == AX_DEV_RMT)` que derrubava builds Release com `SIGTRAP`. Validado com **0 crashes nos 4 drivers** testados no POCO X6 Pro.
- **Graphic Packs com Custom Shaders (`17858057`):** adicionado fallback `legacyAuxHash` em `LatteShader.cpp` para `GraphicPack2::FindCustomShaderSource`. Restaurou o `NeedforSpeedMostWantedU_BloomFix` tanto na versão base **`v0`** (Odin 3 a `30,0 FPS`, folhagem noturna limpa) quanto na **`v32`** (POCO X6 Pro a `28,9 FPS`), sem regredir *Watch Dogs*.
- **Precisão do `auxHash` e preservação de `vkpipeline.bin` (`b396d16e`):** passou a calcular `vsAuxHash` somente sobre atributos realmente usados pelo fetch shader e pelo VS, e `psAuxHash` apenas quando `FRONT_FACE_ENA` está ativo, deduplicando entradas repetidas ao carregar `shaders.bin`. Eliminou recompilações infinitas de VS duplicados e explosões de cache em *Breath of the Wild*.
- **Use-After-Free em `LatteTextureViewVk::CreateView` e Descriptor Sets (`9497407f`):** `~LatteTextureViewVk()` e `descriptorSets_untrack()` limpam ponteiros pendentes em `m_state.boundTexture[128]`, `dsViewSubst` e `active*DS` (causa raiz de `SIGSEGV` intermitente visto em *Batman: Arkham Origins*).
- **Portes do Cemu upstream:**
  - `85c0b8c5`: correção de `MFTB` no interpretador (antes 20× rápido) e `STWCX XER.SO`.
  - `1e48403a`: rastreamento completo de faixas na invalidação do `PPCRec` (*Mario Party 10* validado a `39,13 FPS` no RG Cube sem crashes).
  - `54d79339` & `14a1e5f9`: identity attachment views no Vulkan + checagem nula da matriz DRC e callbacks auxiliares `AX_DEV_RMT` no `snd_core`.
  - `c818bc72`: readback Vulkan de texturas `BC1` e loop linear genérico por `bpp` (`8/16/32/64/128`).
  - `f3b3756c`: workarounds de *Tekken Tag Tournament 2* isolados por Title ID (readback 64×64 RGBA8 de luminância, viés alpha-test e bloqueio de async pipeline em quads sem Z).

### 2.2. Issues do GitHub Resolvidas
- **#12 — Controles na tela (multitouch e deslize entre botões):** `InputOverlayView` passou a controlar o dono de cada ponteiro sem perder toques quando o primeiro dedo começa fora de um botão, com checagem de limites de `pointerId` e suporte real a `slideBetweenButtons` (`5e2c9e86`).
- **#15 / #25 — Crash na PowerVR BXM-8-256 em `vkCreateGraphicsPipelines`:** detecção de GPUs PowerVR (`vendorID == 0x1010`) aparando slots `VK_ATTACHMENT_UNUSED` à direita, passando `nullptr` para depth/stencil não utilizado, protegendo `depthClampEnable` e desativando compilação multithread/feedback problemáticos nesse driver (`859caea3`).
- **#17 — *The Amazing Spider-Man 1* e deadlock em `__ghsLock`:** adicionada proteção de limites em modo Release para escritas de registradores em `LatteCP_itSetRegistersGeneric/2` (previne `SIGSEGV`) e substituído `std::recursive_mutex` host por `OSMutex` do guest em `__ghsLock()`/`__ghsUnlock()` (evita deadlock entre threads PPC multi-core `Aff 111` no Android/Bionic) (`baa694c1`).
- **#18 — *Mario Kart 8* reiniciando Snapdragon 865 / Adreno 650 (RP5 / Galaxy S20 FE):** `turnipSysmem = false` no perfil padrão das três regiões de *Mario Kart 8* (`5179a4de`), validado com corridas completas limpas em Turnip 26.0.0 R8 e Turnip T30.
- **#19 — Auto-updater no aplicativo:** verificação silenciosa e manual de atualizações no app com download e instalação direta (`095541c7`).
- **#21 — Drivers Turnip em Samsung OneUI:** oferta de variantes OneUI mantida também quando a geração exata do Adreno é desconhecida (`095541c7`, `393e831c`).
- **#22 — Emulação travada na tela de carregamento com telas externas (USB-C / modo desktop):** substituída janela modal separada por overlay Compose dentro da própria `EmulationActivity`, montando `MainSurface` imediatamente e tratando `onNewIntent` / `configChanges` / `surfaceChanged` 0×0 (`c74edbfa`).
- **#23 — Race condition / UAF no `GameTitleLoader`:** acesso sincronizado a `m_gameInfos`, `m_titlesToLoad` e `m_gameTitleLoadedCallback` sob `m_threadMutex`, chamando `OnTitleLoaded()` fora do lock em cópia local (`411704f9`).

---

## 3. Otimizações de Desempenho & Economia de Bateria

### 3.1. Vulkan, ARM Mali (CSF + TBDR) e Mesa Turnip
- **Otimizações Mali CSF & Tile (`75fa8b8f`..`7edd9b16`):**
  - `frag_only_barriers`, sem `sem_chain`, `depth_store_none`, preservação de render pass em self-dependencies de pixel shader, `LOAD_OP_DONT_CARE` em cópias de superfície completa.
  - **Command buffer de prólogo (`cc877c66`, `3be21c9d`, `a3d54fca`):** uploads `bufferCache_upload` e cópias `texture_copyImageSubData` não usados no command buffer atual gravam em `m_prologueCommandBuffers` com rastreamento separado em `m_bufferCacheLastUse`, evitando quebrar render passes ativos.
  - **Loteamento de barreiras (`d4f67a6b`):** reduz de 4 para 2 `vkCmdPipelineBarrier` por cópia e usa máscaras exatas `TRANSFER_READ`/`TRANSFER_WRITE`.
  - **`copy_via_buffer` automático em Mali (`7edd9b16`):** desativa desvio por staging buffer em ARM Mali (`-1 = auto`, preservado em Adreno).
  - **Pré-carregamento seguro de `vkpipeline.bin` (`05e3c98b`):** limita threads de boot no Android (`1` com <6 GB RAM, `2` com ≥6 GB) evitando picos de 3,2 GB de RAM, e corrige 4 vazamentos em retornos antecipados.
- **Turnip no Adreno (`44640dad`):** `sem_chain=0`, `depth_store_none=1` e `frag_only_barriers=1` habilitados por padrão para Mesa Turnip (`m_isTurnip`), além de leitura de carga de GPU preferencialmente via sysfs hardware (`/sys/class/kgsl/kgsl-3d0/gpubusy`) no HUD (`HudSensors.kt`) para corrigir leituras subestimadas em drivers como PurpleVK 25.1.

### 3.2. `LatteBufferCache`, `LatteTexture` e Despacho Vulkan
- **Contagem exata de streamout + fila de liberação segura (`44747bd7`):** substituiu flag booleana presa por `m_numStreamoutPages` e adicionou `g_deferredFreeQueue` (zerou `rename_skip_busy: 13,5 → 0,0/s`).
- **Sync dinâmico de texturas sem sobrescrita e batch de slices (`515328ab`):** pula cópias 100% sobrescritas e agrupa slices contíguos (`copies_via_buffer -33,4%`, `-116` barreiras/s no Odin 3).
- **Deduplicação de estado dinâmico e Vertex Buffers (`65355f1f`):** pula `vkCmdSetScissor`/`vkCmdSetBlendConstants` redundantes e agrupa slots contíguos em um único `vkCmdBindVertexBuffers`.
- **ARMv8 CRC32C + escrita direta zero-copy (`466c05de`, `a755e579`):** hashing de páginas 1 KB via `__crc32cd` (4 vias) fundido em `copyAndHashPage` direto no buffer Vulkan mapeado quando ocioso.
- **Cache de marcação por Descriptor Set, dedup de bind e skip de UBs limpos (`9fcfd316`):** `-3,6%` de `LatteThread` por 100k draws no Odin 3.
- **Cache MRU de 8 nós no BufferCache (`f1fe8d03`) e 2048 buckets potência de 2 no `LatteTextureView` (`fabeb6df`):** elimina duplo `% 1061` nas 5 funções de lookup e reduz mais `-0,9%` de `LatteThread`/draw.

### 3.3. Recompilador PowerPC → ARM64 (`PPCRec/AArch64`) e Economia de Bateria
- **3 levas de otimização do JIT ARM64 (`a0530309`, `42ebef32`, `ab8377bb`, `82892df6`, `94d0edab`, `7eb86634`):**
  - Imediatos lógicos de 1 instrução (`and_imm`/`orr_imm`/`eor_imm`), `rev16` em 16-bit big-endian, reuso de flags `fcmp`, `fres`/`frsqrte`/`ps_res`/`ps_rsqrte` inline sem `CALL_IMM`, `ubfx`/`ubfiz`, `rlwinm`/`rlwimi` 3-operandos, `bic`/`orn`/`eon`/`mvn`, FPU/PS 3-operandos + `fmadd`/`fnmsub`, fusão `ands`/`bics`, carry direto (`subs`/`sbcs`/`adcs`), caminhos frios em `OP_DIVIDE_SIGNED`, dedup de `frsp` e `ps_cmpo0`/`ps_cmpo1`.
  - **Impacto medido:** **`372.523` instruções ARM64 (`-1,49 MB`) removidas em *BotW***; *Darksiders II* no RG Cube caiu **`PPCRecompiler` de `35% → 23%`** com menor CPU total já registrada (`167%`) e **`0` fallbacks** em `jitfail.txt`; *SM3DW* no Mi A3 zerou completamente `jitfail.txt`.
- **Economia de bateria em SoCs all-big (`2fca1f61`):** em chips modernos sem núcleos LITTLE (ex.: Snapdragon 8 Elite — 6× 3,53 GHz + 2× 4,32 GHz), `Economizar bateria` mantém `OSSched[0..2]`, `LatteThread` e `PPCRecompiler` fora dos núcleos prime (`0x3f`), mantendo big.LITTLE (`0xf0`) inalterado. No Odin 3 (*BotW* `1080p`), derruba o consumo de **`13,98 W → 11,05–11,78 W`**, sobe o `1% low` em **`+12,9%` (`48,0 → 54,2 FPS`)** e reduz a temperatura de `53 °C` para `50 °C` pico.

---

## 4. Interface, Launcher e Personalização

- **Launcher vertical (retrato) e telas 1:1 (`2394fa9a`):**
  - Carrossel responsivo para telas quadradas (`Anbernic RG Cube 720×720`) e celulares em retrato (`Mi A3`, `POCO X6 Pro`), sem cortar `Jogar`, `Configurar jogo` e `Mais`.
  - Rail lateral do Material You vira barra superior automaticamente em telas `< 600 dp`.
  - Contraste sincronizado das barras do sistema (`SyncSystemBars`), cabeçalho fixo no `ActionSheet` e respeito à barra de gestos.
- **Opções selecionáveis de visual das capas no Carrossel (Configurações › Aparência):**
  - Todos os estilos de capa trabalhados passaram a ser selecionáveis pelo usuário em **Estilo das capas no carrossel**:
    1. **Pilha 3D fosca** *(padrão Xbox 360 com vidro fosco progressivo)*
    2. **Vidro jateado intenso** *(desfoque forte e brilho leitoso com borda de vidro)*
    3. **Plano fosco** *(capas lado a lado com efeito de vidro fosco nas laterais)*
    4. **Pilha 3D nítida** *(perspectiva 3D empilhada sem desfoque nas capas)*
    5. **Clássico plano** *(carrossel original: capa central maior e laterais escurecidas)*
    6. **Destaque limpo** *(faixa plana com realce e brilho suaves)*
  - Inclui toggle **Arte do jogo ao fundo** (mostrar ou ocultar a arte desfocada do jogo atrás do carrossel) e controles de **Intensidade do desfoque** e **Transparência** disponíveis sempre que um tema ou estilo de vidro fosco estiver ativo.
- **Nova aba "Sobre o Fractal" (`dev.dfd.fractal.about`):**
  - Tela principal enxuta com identidade do app, versão e aviso curto.
  - **Botões clicáveis dedicados** com ícone oficial de cada plataforma: **YouTube (`@DFDX47`)**, **Discord (Servidor oficial)**, **Ko-fi (Apoiar o projeto)** e **GitHub (`dfdx047/Fractal`)**.
  - **Página separada clicável ("Bibliotecas e avisos legais")** reunindo autores originais do Cemu, aviso legal, lista de bibliotecas nativas e lista interativa de licenças Kotlin.

---

## 5. Tabela Comparativa por Aparelho (`v0.2-beta` → `v0.3-dev`)

| Aparelho (GPU / Driver) | Jogo / Cena | `v0.2-beta` | `v0.3-dev` | Destaque |
|---|---|---:|---:|---|
| **AYN Odin 3** (`Adreno 830` / `Turnip Gen8`) | *Breath of the Wild* (`1080p` FPS++) | `54,56 FPS` | **`60,0 FPS`** | **+10,0%**, `0` >50 ms; com `Save battery`: **`11,05–11,78 W` (-21% W)** e `1% low 54,2 FPS` |
| **AYN Odin 3** (`Adreno 830`) | *AC III* / *AC IV: Black Flag* / *Watch Dogs* | Quebrados | **`60,1`** / **`59,8`** / **`52,4 FPS`** | Todos os 3 Ubisoft corrigidos e jogáveis sem apagões |
| **Retroid Pocket 5** (`Adreno 650` / `PurpleVK 25.1`) | *Breath of the Wild* (`720p`) | `24,46 FPS` *(antes `44640dad`)* | **`27,18 FPS`** | **+11,1% FPS** (`1% low 18,31 → 20,04`), **-71%** stalls de `vkQueueSubmit` (`44640dad`) |
| **POCO X6 Pro** (`Mali-G615` / `System r44p1`) | *Breath of the Wild* (`540p` FPS++) | `14,6 FPS` | **`27,8 FPS`** | **+90,4% FPS**, **-90,9%** quadros >50 ms (`789 → 72`) |
| **POCO X6 Pro** (`Mali-G615` / `System r44p1`) | *Bayonetta 2* (`720p`) / *NFS MW U* (`900p`) | `40,8` / `25,9 FPS` | **`53,8`** / **`28,9 FPS`** | **+31,9%** / **+11,6%**, fim do crash de áudio em Bayonetta 2 |
| **Anbernic RG Cube** (`Mali-G57` / `System r40p0`) | *Darksiders II* / *Injustice* | `10,36` / `36,33 FPS` | **`15,1`** / **`41,0 FPS`** | **+45,8%** / **+12,9%**, `0` fallbacks JIT, `0` >50 ms em Injustice |
| **Xiaomi Mi A3** (`Adreno 610` / `Turnip T30`) | *Shovel Knight* (`180p`) / *DuckTales* (`180p`) | — / `11,78 FPS` | **`60,00`** / **`50,66 FPS`** | `0` fallbacks JIT em *SM3DW*; *DuckTales* **`4,3×`** mais rápido |

---

## 6. Checklist Rápido para o Vídeo de Amanhã

1. **Abertura:** mostrar que a atualização junta correções de jogos pedidos (Ubisoft, Bayonetta 2, Mario Kart 8, Spider-Man), salto gigante em Mali/Turnip e novas opções de visual.
2. **Ubisoft na prática (Odin 3 / POCO):** trechos de *AC IV Black Flag* cruzando a ponte a 60 FPS sem apagão, *AC III* sem explosão de ragdoll/tela preta e *Watch Dogs* a ~52 FPS.
3. **Salto em Mali e Turnip (POCO X6 Pro, RP5, RG Cube):** comparação *BotW* (`14,6 → 27,8 FPS` no POCO; `+11,1%` no RP5), *Bayonetta 2* sem crash a ~54 FPS, *Economizar bateria* no Odin 3 derrubando Watts sem perder 60 FPS.
4. **Issues da comunidade:** mencionar brevemente overlay multitouch (`#12`), tela externa USB-C (`#22`), PowerVR (`#15/#25`), *MK8* sem reboot no Adreno 650 (`#18`), OneUI (`#21`) e auto-updater (`#19`).
5. **Visual novo na tela do app:**
   - Mostrar **Configurações › Aparência › Estilo das capas no carrossel** alternando entre vidro fosco 3D, vidro jateado, plano fosco, 3D nítido e clássico.
   - Mostrar a nova aba **Sobre o Fractal** limpa com os botões de **YouTube, Discord, Ko-fi e GitHub** e a página separada de **Bibliotecas e avisos legais**.
