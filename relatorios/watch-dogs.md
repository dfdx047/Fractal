# Watch Dogs (`0005000010142000`)

**Última atualização:** 2026-12-01 14:11 WET (validado em hardware real no AYN Odin 3)

## Problemas Observados
1. **Superexposição na sala inicial (sala do Maurice) no Android**: sala saía clara demais quando `transferable/0005000010142000_shaders.bin` estava presente (6/6 claras reconstruindo do cache vs 6/6 escuras corretas sem `shaders.bin`).
2. **Crash/OOM no boot no driver Qualcomm do AYN Odin 3**: vertex shader com streamout + rasterizer discard `vs dfb37d3546258850` (334 KB R600 → 1,76 MB GLSL) travava 12,7s e abortava por OOM (`bad_alloc`/Scudo) no compilador Adreno 830.

## Diagnóstico Definitivo
1. **Análise do cache real do Odin 3 (`0005000010142000_shaders.bin`, 849 shaders) + `diff -u` contra compilação ao vivo (`467` shaders em gameplay com save)**:
   - **0 Pixel Shaders** divergiram (`PS=0`, `GS=0`).
   - **33 Vertex Shaders divergiram em código GLSL funcional** (ex.: `7754e1125832a2c4`, `7c0d6af4ff8ba2d6`, `2bff2e038d9c8489`, `137ec8c9331498a5`): carregavam o registrador errado (`R7i` no lugar de `R4i`) ou omitiam totalmente a decodificação de atributos (`R4i`/`R4f`/`R8i`/`R9i`)!
   - **Causa raiz #1**: `LatteSHRC_CalcVSAuxHash` (`LatteShader.cpp:587`) **não incluía `mmSQ_VTX_SEMANTIC_0..31`** (já havia um `// todo` na linha 897). O Watch Dogs reutiliza o mesmo `(VS, FetchShader)` com tabelas `SQ_VTX_SEMANTIC` diferentes, causando 33 colisões no `shaders.bin` e no cache em runtime!
2. **Causa raiz #2 (43 pipelines `RECTS` de pós-processamento/exposição no `vkpipeline.bin`)**:
   - `rectsEmulationGS_generate` (`VulkanPipelineCompiler.cpp:23`) lia o **global** `LatteSHRC_GetPSInputTable()` em vez de construir uma tabela local a partir de `latteRegister` (como o Metal já faz no `cemu-upstream`).
   - Durante o preload multi-thread do `vkpipeline.bin` logo após `LatteShaderCache_Load()`, todos os 43 pipelines `RECTS` (passes fullscreen de exposição/pós-processamento) usavam o `_activePSImportTable` residual do último shader carregado do `shaders.bin`, gerando `passParameterSem` errados e `dummyPassParameter = vec4(0.0)`.
   - Quando `shaders.bin` era apagado, os 43 pipelines `RECTS` eram pulados no boot e compilados ao vivo (com o global correto) → 6/6 escuras!
3. **Causa raiz #3 (`PA_CL_CLIP_CNTL_MASK`)**: `LatteShader.cpp:1138` não incluía `1 << 22` (`DX_RASTERIZATION_KILL`) na chave de `s_shaderStateCache`, embora `LatteSHRC_UpdateVSBaseHash` e `_vsParamExportsUnused` dependam dele.
4. **Causa raiz #4 (Crash/OOM `vs dfb37d3546258850` no driver Qualcomm)**: `LatteDecompilerRegisterDataTypeTracker.cpp` expandia leituras+escritas indexadas em GPR via `relread_select=1` mesmo em shaders gigantes de streamout (explodindo o GLSL para 1,76 MB); em `odin3_wdrel.log`, `relread_select=0` zerou os crashes no Adreno 830.

## Correções Aplicadas
- Commit `6f0aaa8d`: `rectsEmulationGS_generate` usa `LatteShaderPSInputTable` local; `PA_CL_CLIP_CNTL_MASK` inclui `DX_RASTERIZATION_KILL` (`1 << 22`); guard `parsedGSCopyShader == nullptr` (`5a0430b`).
- Commit de `LatteShader.cpp` + `LatteShaderCache.cpp`: `CalcVSAuxHash` agora hasheia `mmSQ_VTX_SEMANTIC_0..31` e `word0` dim; `CalcPSAuxHash` agora hasheia `SPI_PS_IN_CONTROL_1`, `SPI_INTERP_CONTROL_0` e `word4` integer format; `LatteShaderCache` recalcula `auxHash` do `lcr` desserializado (mantendo compatibilidade com caches antigos).
- Commit de `LatteDecompilerRegisterDataTypeTracker.cpp`: `relread_select` padrão automático (`-1`) desliga para shaders com `writesStreamout` (evitando OOM no `vs dfb37d3546258850` no Adreno 830, mantendo Pikmin 3 intacto).

## Validacao em Hardware Real — AYN Odin 3 (`v0.3-dev` `54d79339`, Snapdragon 8 Elite Gen 5 / Adreno 830)

Testado com recarregamento real do save (`savegame.dat`, `KEEP_SAVE=1`), entrada no corredor do estadio apos Maurice, ativacao do Profiler (`Y`), movimentacao controlada, escalada (`A`), hack (`X`) e rotacao de camera:

| Driver no AYN Odin 3 | Status | FPS medio | 1% low | Max FPS | RSS Max | GPU % | Observacoes Visuais / Estabilidade |
|---|---|---:|---:|---:|---:|---:|---|
| **`Turnip Gen8 V39-patched`** (`Mesa 27.0.0-devel`, `driver-603edd37`) | **JOGAVEL — Gameplay real validada** | **52,39** *(52,28 na 1a rodada)* | **40,96** | **63,94** | **2.158 MB** | 48,2% | **Iluminacao da sala/corredor corrigida** (sem superexposicao branca), zero explosoes de vertex shader, zero crash, save/reload OK, `54°C` SoC. **Restante menor**: leve artefato colorido/verde de reflexo/bloom no piso umido (`screenshots/watch_dogs/odin3_wd_v03_profiler_49fps.png`, `odin3_wd_v03_concourse_49fps.png`). |
| **`Turnip Gen8 V39`** (sem patch, `driver-steven-gen8-v39`) | **Crash na compilacao de pipelines (`t=5s`)** | — | — | — | 3.209 MB | — | RSS dispara de `920 MB -> 2.355 MB -> 3.209 MB` durante o precompile de 399 pipelines e encerra antes do menu. |
| **Qualcomm System Gen8** (`Driver Build 2c926a2fa4`) | **Crash na compilacao de pipelines (`t=25s`)** | — | — | — | 3.195 MB | — | RSS dispara de `986 MB -> 1.872 MB -> 2.673 MB -> 3.195 MB` ao compilar ~399 pipelines no boot e encerra antes do menu, mesmo com `relread_select` desativado para streamout (`38ad1151`). |

## Estado Atual
- **Veredito:** **Parcialmente corrigido / Jogavel no AYN Odin 3 com `Turnip Gen8 V39-patched` (`52,39 FPS` medios em gameplay real controlada, iluminacao/exposicao corrigida, zero explosao de vertex shader, save/reload validado).**
- **Pendencias honestas (registradas tambem em `bugs-pendentes.md`):**
  1. Compilacao de pipelines no boot ainda excede memoria (`~3,2 GB` RSS) e fecha no driver **Qualcomm System Gen8** e no **`Turnip Gen8 V39` sem patch** — usar obrigatoriamente **`Turnip Gen8 V39-patched`**.
  2. Artefato localizado de brilho/reflexo colorido no piso molhado do estadio no Turnip Gen8.
- **Limpeza feita:** `/sdcard/WII U/WATCH DOGS.wua` (12 GB) removido do Odin 3 apos validacao para liberar 21 GB e testar *Assassin's Creed IV: Black Flag*.
