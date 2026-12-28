# Diagnóstico Técnico de Bugs e Drivers — Fractal `v0.4-beta`

Este documento consolida os diagnósticos de causa raiz, correções aplicadas no emulador e limitações confirmadas de drivers Vulkan em hardware real durante o sprint da `v0.4-beta` (base `fe6cb383`).

---

## 1. Bugs de Driver Vulkan Confirmados em Hardware (Com Contorno Validado)

### 1.1 Mesa Turnip `27.0.0-devel R3` (`git-c5ef4bdfab`) — Regressão em Adreno 650 (Retroid Pocket 5)
- **Sintomas reproduzidos em bancada (`192.168.1.89:5555`):**
  1. **#36 / #41 *Star Fox Zero* (`00050000-101b0400`):** `SIGSEGV` dentro do compilador NIR do driver (`custom_vulkan.so` na thread `compilePl`) ao compilar o par de shaders `vs da8f5395dc0235e6` / `ps db3df55453b33428` durante o carregamento da fase Corneria.
  2. **#31 *Ninja Gaiden 3: Razor's Edge* (`00050000-10110a00`):** Travamento em `0 FPS` na tela de carregamento com `LatteThread` bloqueada a 100% em `vkWaitForFences` / `GX2SwapScanBuffers` (hang de GPU no driver).
  3. **#35 *Paper Mario: Color Splash* (`00050000-1f600a00`):** `SIGSEGV` idêntico no compilador NIR (`custom_vulkan.so + 0x55cd34`, `vs 49e9ea6875bf3fc9 / ps 0111382add7112a8`).
- **Prova A/B em hardware real:**
  - Mantendo o **mesmo APK (`v50`/`v51`)** e trocando o driver no Retroid Pocket 5 para **MrPurple Turnip T30 (`26.3.0-T30`, `driver-9ff52603-ba42-44da-ba5b-4ad9e328cc9d`)**:
    - ***Star Fox Zero*:** **60,0 FPS travados** (`16,7 ms`, `2,1 W`), cockpit 3D da Arwing sobre Corneria renderizado sem falhas, áudio do rádio do Peppy (GamePad) mixado na TV via `MixPadAudioToTV=true`, `jitfail.txt == 0 bytes`.
    - ***Ninja Gaiden 3: Razor's Edge*:** **59,93 FPS médios** (`1% low 57,43 FPS`, `16,66 ms`), zero freeze no loading e em combate 3D, `jitfail.txt == 0 bytes`.
    - ***Paper Mario: Color Splash*:** **29,97 FPS travados** (`1% low 30,01 FPS`, `33,3 ms`), `selfdep_copy` limpo sem pontos coloridos na praça 3D, zero crash, `jitfail.txt == 0 bytes`.
- **Recomendação:** Em Adreno 6xx/7xx com driver Turnip customizado, preferir **Turnip T30 (`26.3.0-T30`)** ou superior estável em vez da build experimental `27.0.0-devel R3`.

### 1.2 PowerVR (`#42` — *Zelda: Breath of the Wild* com passagens pretas / descartadas)
- **Causa raiz:** Drivers PowerVR (Imagination) reportam suporte a `VK_KHR_load_store_op_none` e `VK_EXT_attachment_feedback_loop_layout`, porém descartam ou corrompem render passes intermediários com `LOAD_OP_NONE`/`STORE_OP_NONE` ou feedback loop dinâmico.
- **Correção aplicada (`VulkanRenderer.cpp`):** Desabilitados `load_store_op_none` e `attachment_feedback_loop_layout` quando `m_isPowerVR` é verdadeiro, forçando fallback padrão de load/store e self-dependency copy.

### 1.3 Xiaomi Mi A3 (Adreno 610 / Vulkan 1.1) — Restrição de Segurança Conhecida
- **Nota permanente:** Nunca utilizar driver Turnip T19 em *Mario Kart 8* no Xiaomi Mi A3 (causa reinício imediato por TrustZone do firmware).
- **Solução `v0.4-beta`:** `ZeroFG v1.3.0` agora inclui fallback gráfico puro em **Vulkan 1.1** (`lite true`, fullscreen-triangle sem compute/sync2), validado a **44,0 FPS** em *Super Mario 3D World* no Mi A3 com driver stock, além de `DRS 100% → 50%` funcional e `jitfail.txt == 0 bytes`.

---

## 2. Bugs do Emulador Diagnosticados e Corrigidos na Fase 6

### 2.1 JIT ARM64 — Instruções Faltantes (`#49` Watch Dogs & `#29` OE-bit)
- **#49 *Watch Dogs* (`op=0xfc6d1ab8` em `duniademo.GetAngularVelocityTemplate`):** `fmsub` com `frB == frD` caía no interpretador (`jitfail.txt`) por causa do guard conservador contra aliasing `regR == regB` que causava escrita nula em *Splinter Cell: Blacklist*.
  - **Correção (`PPCRecompilerImlGenFPU.cpp`):** Sob `_UseFusedMultiplyAdd(false)` (ARM64), quando `frB == frD`, emite `OP_FPR_FMSUB` para um registrador temporário `fprTemp` distinto seguido de `OP_FPR_ASSIGN` para `fprD` — elimina o aliasing sem quebrar *Splinter Cell: Blacklist* e zera `jitfail.txt`.
- **#29 Opcodes com bit `OE` (`0x7c000400` `mcrxr`, `0x7c0004d1` `nego.`, `0x7c6325d7` `mullwo.`):**
  - **Correção (`PPCRecompilerImlGen.cpp`):** Implementados `MCRXR` (case 512), `NEGO` (case 616, overflow iff `rA == 0x80000000`) e `MULLWO` (case 747, overflow iff `high32 != (low32 >> 31)`), atualizando `XER[OV]`/`XER[SO]` e `CR0` corretamente.

### 2.2 SAF `.wux` via `content://` (`#39`)
- **Causa raiz:** `FileStreamSAF` usava `FdStream` / `boost::iostreams` sobre o descritor SAF, sofrendo com `eofbit` preso em seeks aleatórios e limites de offset 32-bit em imagens `.wux` multi-GB.
- **Correção (`FileStream_saf.h/.cpp`):** Reescrito com POSIX 64-bit direto (`pread64` / `fstat64` / `close` sobre `m_fd`). Validado em hardware real (RG Cube) com *Minecraft Wii U Edition.wux* (2,2 GB): leitura do cabeçalho `WUX0` e tabela de setores limpa sem crash.

### 2.3 Orçamento de Memória RAM/VRAM em *Zelda: BotW* (`#44`)
- **Causa raiz:** `LatteTC_CleanupUnusedTextures()` usava janela fixa de 120 s / 2000 frames e scan de apenas 25 texturas/ciclo, permitindo que jogos open-world (*BotW*) atingissem >95% de RAM em dispositivos de 4–8 GB antes de reciclar texturas antigas.
- **Correção (`LatteTextureCache.cpp`):** Monitor de pressão de memória via `/proc/meminfo` (`MemAvailable` amostrado a cada 60 frames) com 2 níveis adaptativos:
  - Nível 1 (`< 1536 MB` livres): janela 30 s / 600 frames, scan 80 / delete 25.
  - Nível 2 (`< 900 MB` livres): janela 8 s / 180 frames, views em 1 s / 15 frames, scan 200 / delete 50.
  - Quando há RAM abundante (`>= 1536 MB`), mantém 100% o comportamento original (zero regressão).

### 2.4 Áudio `snd_core` — Preditor ADPCM em Vozes Reutilizadas (`#40` *CoD: BO2* SFX de Tiros) e `PCM8_NoSrc`
- **Causa raiz:** `AXSetVoiceAdpcm()` (`ax_voice.cpp`) e a sincronização `AX_SYNCFLAG_ADPCMDATA` (`ax_ist.cpp`) copiavam `coef`, `gain` e `scale`, mas **não copiavam `yn1`/`yn2`** (histórico do preditor ADPCM), e `AXVPB_SetVoiceDefault()` não zerava `adpcmData.yn1`/`yn2`. Ao reutilizar uma voz para efeitos curtos e intensos (disparos/explosões em *Call of Duty: Black Ops II*), o decodificador herdava o estado anterior, gerando estalos/distorção/clipping. Além disso, `AX_DecodeSamplesPCM8_NoSrc()` (`ax_mix.cpp`) era um stub vazio (`cemu_assert_debug(false)`).
- **Correção (`ax_voice.cpp`, `ax_ist.cpp`, `ax_mix.cpp`):** Sincronização completa de `adpcmData.yn1`/`yn2`, limpeza no reset de voz e implementação completa de `AX_DecodeSamplesPCM8_NoSrc()`.

### 2.5 Prioridade da Thread de Compilação de Pipelines & Deduplicação de Pipelines Streamout (`#49` *Watch Dogs*)
- **Causa raiz medida em hardware (POCO X6 Pro / Mali-G615):**
  1. Mesmo quando `rasterizerDiscardEnable == VK_TRUE` (jobs GPGPU streamout de 2,5 MB do *Watch Dogs*), `draw_calculateGraphicsPipelineHash()` e `InitDescriptorSetLayouts()` continuavam incluindo o pixel shader anterior, `CB_BLEND*`, `DB_DEPTH_CONTROL` e `PA_SU_SC_MODE_CNTL`, disparando **7 compilações seguidas de 5,4–16,6 s** (`stages 1, discard 1, cache hit false`) para o mesmo vertex shader streamout.
  2. No preload de `vkpipeline.bin` com 2 threads, compilar dois shaders streamout de 2,5 MB em paralelo elevava o RSS do compilador Mali de `756 MB → 3.030 MB` em 3 s (`SIGABRT` / `VK_ERROR_INITIALIZATION_FAILED`).
- **Correções aplicadas (`VulkanRendererCore.cpp`, `VulkanPipelineCompiler.cpp`, `VulkanPipelineStableCache.cpp`):**
  - Canonização completa do hash, `VkPipelineLayout` (sem `m_pixelDSL`) e estados fixos (blend/depth/cull) quando `rasterizerDiscardEnable == VK_TRUE`.
  - Deduplicação por hash **antes** da compilação em `VulkanPipelineStableCache::LoadPipelineFromCache()`.
  - Serialização das compilações `rasterizerDiscardEnable == VK_TRUE` via mutex (`s_discardCompileMutex`) + prioridade `nice +10` em `compilePipeline_thread`.
- **Prova Antes × Depois (POCO X6 Pro, Mali-G615):** RSS estabilizado em **1.808–1.885 MB** (queda de ~1,2 GB no pico de preload), `pipeline_failed = 0`, `jitfail.txt = 0 bytes` e **0 `slow pipeline` stalls** com cache quente (`7.363 KB`).
