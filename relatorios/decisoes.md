# Registro de Decisões Autônomas

Cada decisão tomada sem intervenção do usuário durante a run autônoma (01/12/2026 – 04/12/2026), com data/hora (Lisboa / WET) e justificativa.

---

### 2026-12-01 08:15 WET — Branch base `run/2026-12-01` criada a partir do HEAD local (`75fa8b8f`)
- **Contexto:** A branch `main` local já possuía 4 commits prontos e validados pelo usuário na sessão anterior (`095541c7` UI/auto-updater/OneUI drivers, `94b793eb` tag de GPU no `vkpipeline.bin` + `LOAD_OP_DONT_CARE`, `67f4643f` barreiras fragment-only na Mali, `75fa8b8f` otimizações Mali CSF + perfil Bayonetta 2).
- **Decisão:** Criar `run/2026-12-01` a partir de `75fa8b8f` em vez de descartar esse trabalho, mantendo `v0.2-beta` (`4fef8fde`, publicado no GitHub) como linha de base oficial de comparação (`APK/baseline/Fractal-v0.2-beta-4fef8fde.apk`).
- **Motivo:** O prompt pede explicitamente para continuar a partir do trabalho já feito e comparar a versão publicada (`v0.2-beta`) contra a nova versão desta atualização.

### 2026-12-01 08:16 WET — Cemu oficial de referência clonado fora do projeto
- **Contexto:** O repositório do Fractal não contém mais o código de PC; o prompt orienta usar o Cemu oficial em pasta separada.
- **Decisão:** Clonado `https://github.com/cemu-project/Cemu.git` em `/home/dfdx047/AndroidStudioProjects/Fractal-trabalho/referencia/cemu-upstream`, mantendo tudo dentro de `/home/dfdx047/AndroidStudioProjects` conforme preferência global.
- **Motivo:** Permite comparar diretamente o código recente do Cemu (Latte/Vulkan, recompilador PPC, coreinit/gx2/nn_*) com o Fractal sem poluir o repositório do projeto.

### 2026-12-01 08:16 WET — Retroid Pocket 5 excluído dos testes da run
- **Contexto:** O RP5 está conectado no Wi-Fi (`192.168.1.89:5555`), mas a tabela da seção 4 do prompt define exatamente 4 aparelhos para esta run: AYN Odin 3, Poco X6 Pro, Anbernic RG Cube e Xiaomi Mi A3.
- **Decisão:** Não executar modificações nem testes no RP5 durante a run; focar estritamente nos 4 aparelhos da tabela.
- **Motivo:** Seguir exatamente o escopo solicitado e preservar o RP5 no modo `480+` configurado antes da run.

### 2026-12-01 08:16 WET — Proteção rigorosa do armazenamento do POCO X6 Pro (2,5 GB livres)
- **Contexto:** O POCO X6 Pro tem apenas 2,5 GB livres no `/storage/emulated`, mas já possui 25 jogos Wii U instalados (incluindo `Assassin's Creed III`, `Splinter Cell Blacklist`, `BotW`, `Bayonetta 2`, `NFS MW U`, `ZombiU`, `SM3DW`, etc.).
- **Decisão:** Nunca copiar `.wua` novos para o POCO X6 Pro; testar apenas com os jogos já presentes nele e usar o Odin 3 (21 GB internos + 191 GB no microSD) para os testes dos jogos da Ubisoft que precisem ser copiados e removidos em seguida.
- **Motivo:** Cumprir a seção 6 (nunca lotar o dispositivo nem apagar arquivos pré-existentes do usuário).

### 2026-12-01 08:40 WET — POCO X6 Pro encontrado com tela bloqueada (`secure=true`)
- **Contexto:** Ao iniciar o primeiro teste no POCO X6 Pro (`192.168.1.212:5555`), `dumpsys window policy` informou `Keyguard showing=true, secure=true`.
- **Decisão:** Não tentar contornar nem desbloquear o keyguard seguro. Prosseguir os testes autônomos nos aparelhos desbloqueados (Odin 3, RG Cube, Mi A3) e documentar o bloqueio de tela do POCO X6 Pro (reaproveitando também os dados A/B reais já medidos no POCO X6 Pro em 23–24/11 para Mali-G615 e retestando no POCO se a tela for desbloqueada depois).
- **Motivo:** Respeitar rigorosamente o controle de acesso do dispositivo.

### 2026-12-01 08:50 WET — Odin 3 entrou em tela de bloqueio segura (`secure=true`) durante cópia de 13 GB
- **Contexto:** Durante os ~24 minutos de cópia Wi-Fi de `WATCH DOGS.wua` (13 GB, MD5 verificado), a tela do Odin 3 (`192.168.1.203:5555`) bloqueou com keyguard seguro (`showing=true, secure=true`).
- **Decisão:** Não tentar contornar o keyguard seguro. Continuar o diagnóstico técnico dos jogos da Ubisoft via análise de código/cache/RE + `cemu-upstream` + testes no RG Cube (desbloqueado, `secure=false`, 13 GB livres), e executar em paralelo as prioridades 2 (Launcher vertical/1:1), 3 (compatibilidade/drivers/packs) e 4 (Xiaomi Mi A3) nos aparelhos desbloqueados (`RG Cube` e `Mi A3`). Se o Odin 3 ou POCO X6 Pro forem desbloqueados ao longo da run até sexta 19:00, retomar imediatamente a validação em tempo real neles.
- **Motivo:** Respeito estrito ao controle de acesso do dispositivo + aproveitamento contínuo do prazo até sexta 19:00.

### 2026-12-01 09:34 WET — Correções do Launcher em retrato (Mi A3) e 1:1 (RG Cube) (`2394fa9a`)
- **Contexto:** Auditoria completa tela por tela no Mi A3 (`720×1560`, modo claro no Android) e no RG Cube (`720×720`, 1:1) revelou 9 problemas reais de layout/contraste (barra de status preta sobre fundo escuro, botões do Carrossel cortados na tela 1:1, rail lateral do Material You espremendo retrato, chip de destaque ilegível sobre fundo escuro, menu "Mais" sem cabeçalho fixo, barra de gestos sobrepondo configurações, títulos cortados no Gerenciador de títulos, card Mali espremido em Drivers, nomes de papel de parede truncados).
- **Decisão:** Corrigir os 9 itens mantendo 100% do layout paisagem intacto (`NavStyle.RAIL` permanece em telas `>= 600 dp`, Carrossel paisagem intacto) e validar antes/depois em ambos os aparelhos com screenshots salvos em `relatorios/screenshots/`.
- **Motivo:** Atender integralmente a prioridade 2 do prompt sem regressão visual na paisagem.

### 2026-12-01 09:42 WET — Port de correções cirúrgicas do Cemu upstream (`1e48403a`, `54d79339`)
- **Contexto:** Comparação do branch `run/2026-12-01` com `cemu-upstream` (`097020d`) identificou duas correções de baixo risco e alto impacto: `922f617` (rastreamento completo de faixas do recompilador PPC para invalidação, corrige crashes em Mario Party 10 / Wii U Party e código sobreposto) e `2f49c07` (usar `GetIdentityView()` para anexos Vulkan de framebuffer em conformidade com a spec, crucial para drivers estritos como PanVK/Turnip/Mali, + correção de ponteiros não inicializados em `snd_core/ax_voice.cpp` para `AX_DEV_RMT`).
- **Decisão:** Portar ambos os commits de forma isolada e limpa na branch `run/2026-12-01`, mantendo `FMSUB frB==frD` no interpretador (Splinter Cell Blacklist) e todas as otimizações Mali protegidas por `m_isMali`.
- **Motivo:** Reduz falhas de validação Vulkan em drivers móveis e melhora compatibilidade geral sem risco de regressão.


### [2026-12-01 10:15 WET] Validacao de Shovel Knight e 5 drivers no Xiaomi Mi A3
- **Decisao:** Corrigir o script de teste do *Shovel Knight* para usar toques curtos de D-pad (`DOWN 180` x3, `RIGHT 180` x9, `DOWN 180` x1, `B 180`) em vez de segurar analogico, salvar `saveData.bin` ja na fase Plains (Stage 1) e reusar com `KEEP_SAVE=1` para testar recarga de save (Secao 5) e comparar os 5 drivers exatamente no mesmo ponto de gameplay.
- **Resultado:** Save recarregado com sucesso; `Turnip Purple T30` (22,09 FPS, 579 MB RSS) e `Turnip Steven 27.0.0-r2` (22,07 FPS, 596 MB) lideram; `System Qualcomm` faz 21,17 FPS; `Turnip T19` cai para 16,83 FPS (-23,8%); `Turnip EOL 24.3.4` falha no Android 17 (`No physical GPU`).
- **Decisao tecnica:** `UpscaleFilter=0` (Bilinear), `vkAccurateBarriers=false` e `GX2DrawdoneSync=false` nao alteraram o FPS em *Shovel Knight* (22,06 vs 22,09 FPS), confirmando gargalo de largura de banda/fillrate do Adreno 610 em 1080p nativo sem graphic pack de resolucao.

### [2026-12-01 10:40 WET] Matriz completa de 4 drivers Mali no RG Cube e descarte de `PANVK_MAPPER_NAMES`
- **Decisao:** Apos observar `Mesa-PanVK-26.3.0-devel` falhar com `vkCreateSwapchainKHR -1000072003` (`mapper load failed, first=mediatek`) no RG Cube (Unisoc T820), testamos `PANVK_MAPPER_NAMES=arm` via `perf/driver_env.txt` antes de alterar o codigo C++ do Fractal.
- **Resultado:** O driver leu `PANVK_MAPPER_NAMES=arm`, porem ainda falhou por isolamento de namespace do linker Android (`complete metadata unavailable rc=-95; refusing guessed layout`). Como o workaround nao resolve o build `795ca7ff` e o `PanVK-FristOneRR-V.3.7.0` (Mesa 27) ja funciona nativamente sem override, decidimos **nao** adicionar hack desnecessario em `VulkanAPI.cpp` e documentar o comportamento em `relatorios/drivers.md`.
- **Descarte de resultados invalidos (Secao 5):**
  - `rgcube_asm2_v03_sys` (15,66 FPS) descartado porque a tecla `PLUS` pausou o jogo (confirmado por screenshots); reteste limpo iniciado usando `asm2_plus` + `B` de seguranca.
  - Primeiras rodadas de `Injustice` com `PanVK FristOneRR` e `malisx2` (60 FPS) descartadas por terem parado no menu `Single Player -> History` devido a compilacao fria de shaders; repetidas com cache quente, revelando `22,73 FPS` reais no PanVK FristOneRR e **travamento total (`0 FPS`) no `malisx2 0.4.0`** ao carregar o combate 3D.

### [2026-12-01 13:34 WET] Keepalive de tela nos 4 consoles
- **Contexto:** Usuário solicitou persistência para impedir bloqueio de tela nos 4 consoles (AYN Odin 3, POCO X6 Pro, RG Cube, Mi A3).
- **Decisão:** Aplicado `stay_on_while_plugged_in=15`, `screen_off_timeout=2147483647` e `svc power stayon true` nos 4 aparelhos, mais cron a cada 20 min verificando `screenState` e acordando qualquer tela desligada via `KEYCODE_WAKEUP`.

### [2026-12-01 14:25 WET] Prioridade Ubisoft: Watch Dogs + AC IV Black Flag validados no AYN Odin 3
- **Watch Dogs (`0005000010142000`):** Validado em gameplay controlado completo (`52,39 FPS` médios, `1% low 40,96`, `2.158 MB` RSS, `48,2%` GPU, 54 °C) no `Turnip Gen8 V39-patched`. Superexposição e colisões de VS corrigidas (`0dd9c5ba`); artefato localizado de bloom/reflexo verde no piso molhado do estádio documentado honestamente. Qualcomm System e Turnip Gen8 V39 sem patch fecham no boot. WUA removido do Odin 3 após validação.
- **AC IV: Black Flag (`0005000010138b00`):** Save real da primeira ilha validado em enseada/naufrágio (`59,80 FPS`) e em 4 travessias consecutivas da ponte de madeira (3× Turnip Gen8 + 1× Qualcomm System, `58,87–59,74 FPS`) com **0/4 apagões**.

### [2026-12-01 15:10 WET] Correção do `legacyAuxHash` para Graphic Packs (`17858057`) e NFS Most Wanted U `v0`
- **Contexto:** Usuário reportou que o `NeedforSpeedMostWantedU_BloomFix` não funcionava na versão base `v0` do jogo (apenas `v32`), e descobrimos que o commit `0dd9c5ba` (Watch Dogs) alterou `auxHash`, quebrando lookups de custom shaders de Graphic Packs existentes.
- **Decisão:** Adicionar fallback `legacyAuxHash` em `LatteDecompilerShader` / `LatteShader.cpp` (`17858057`) para preservar 100% da compatibilidade com todos os Graphic Packs Cemu sem regredir o fix de Watch Dogs.
- **Resultado:** Testado na base `v0` no AYN Odin 3 (`166s–195s`, cutscene da cerca + ponte noturna) com cache limpo — árvores noturnas 100% corrigidas (sem estouro branco). WUA temporário da `v0` removido do Odin 3 (`8,3 GB` livres).

### [2026-12-01 16:45 WET] Investigação profunda do Assassin's Creed III (POCO X6 Pro)
- **Descoberta:** Bissecção completa (`jit_reject` -> `jit_rop` -> `ps_sel` -> busca binária por endereço) isolou o apagão `#060E17` + explosão de ragdoll do AC III à função única `0x04d23adc` (27 instruções / 108 bytes — `hkVector4::normalize4` do Havok).
- **Probe diferencial (2,75 milhões de chamadas):** Confirmamos que `OP_FPR_ROUND_TO_25BIT` (`ps_muls0`/`ps_muls1`), `frsqrte` em f64 e `ps_madd` zeram 100% dos desvios de saída (`outDiffs=0`), mas ainda assim `0x04d23adc` recompilada diretamente causa blackout, enquanto executá-la via wrapper (`probe_use_rec=1`) NÃO causa blackout — isolando a causa final à fronteira de chamada/transição do recompilador (`probe_use_rec=2` em execução).


## 2026-12-01 17:12 WET — Encerramento do bloco de 60 min em AC III e retorno à matriz POCO X6 Pro
- **Decisão:** Após provar que até o código AArch64 original sem alterações de `0x04d23adc` roda 6/6 sem blackout quando chamado pelo wrapper (`probe6_userec2_origfpu`), mas falha 7/7 em salto direto (inclusive em `Singlecore-Recompiler` puro, `jit_blr_cycle_check=1` e `VSync=1`), encerrar a tentativa no limite de 60 min (Seção 9), reverter todos os probes temporários com `git checkout -- src/`, documentar a descoberta completa em `assassins-creed-3.md` e `bugs-pendentes.md`, e avançar para a matriz de drivers/desempenho do POCO X6 Pro e validação do Bloom Fix de NFS Most Wanted U em `v32`.
- **Motivo:** Respeitar rigorosamente o limite de 60 min por tentativa em jogos Ubisoft e garantir cobertura completa da matriz de drivers/desempenho dos 4 aparelhos antes do freeze de sexta-feira.

## 2026-12-01 17:40 WET — Remoção de `assert_dbg()` fatal em `snd_core::AXSetVoiceDeviceMix(AX_DEV_RMT)` (`ac179ef1`)
- **Decisão:** Ao detectar crash imediato (`SIGTRAP` aos ~42s) em *Bayonetta 2* no POCO X6 Pro (em System Mali `r44p1` e em `PanVK JimVulkan`), identificado no tombstone como `snd_core::AXSetVoiceDeviceMix` linha 580 (`assert_dbg()` no ramo `device == AX_DEV_RMT`, cujo código já está implementado e cujo `assert_dbg()` foi removido no Cemu upstream PR #2050 `ac8379b`), remover o `assert_dbg()` imediatamente, recompilar e repetir a matriz de 4 drivers.
- **Motivo:** Bug real de crash em builds Release (porque `#define assert_dbg() DEBUG_BREAK` dispara `raise(SIGTRAP)` incondicionalmente no Android); correção cirúrgica de 4 linhas alinhada 100% ao Cemu upstream, validada com 0 crashes em todos os 4 drivers do POCO X6 Pro (`+31,9%` FPS no System Mali `r44p1`: `40,8 -> 53,8 FPS`).


## 2026-12-01 19:40 WET — Retorno ao Assassin's Creed III com nova hipótese e correção definitiva do alocador de registradores IML (`0d665ab9`)
- **Decisão:** Com todos os 4 aparelhos já testados e relatórios completos ainda no Dia 1 (~18:45 WET), retornar ao bug pendente do *Assassin's Creed III* (Seção 9) com uma nova hipótese focada na fronteira de transição `MACRO_B_TO_REG` (`0x04d23b44`) -> chamadores.
- **Descoberta e correção:** Em ~45 minutos de investigação cirúrgica (`wrap_bl` vs `wrap_blr` -> `clobber=1` FPR vs `clobber=2` GPR vs `clobber=8` `1.0` -> `v11..v12` -> verificador estático `UNINIT_FPR` -> dump de `042b6f04`), provamos um bug real no alocador de registradores IML herdado do Cemu (`IMLRA_TrimRangeToUse` em `IMLRegisterAllocatorRanges.cpp:412`), que colapsava `tailSubrange->interval.start` para `RA_INTER_RANGE_END` em segmentos com instrução de sufixo (`CJUMP`/`JUMP`), fazendo `IMLRA_GenerateSegmentMoveInstructions2` descartar o `R_NAME` load de `fd37` (`v12`). A correção de 16 linhas (`0d665ab9`) zerou `UNINIT_FPR` (`6 -> 0`) e eliminou 100% da explosão de ragdoll e do apagão `#060E17` em *AC III* no POCO X6 Pro (`29,3 FPS`, picos de `33 FPS`). Em seguida, copiar temporariamente o `.wua` de AC III para o AYN Odin 3 para cumprir integralmente a validação da Seção 3/5 também no Odin 3.


## 2026-12-02 00:35–02:05 WET — Rodada de Engenharia Dia 2 (Vulkan TBDR, BufferCache, UAF, Portes Upstream e Bissecção Mali)
- **Prólogo de uploads e cópias (`cc877c66`, `3be21c9d`) + teto de threads em `vkpipeline.bin` (`05e3c98b`):**
  - Estendemos `m_prologueCommandBuffers` para `bufferCache_upload` (quando o intervalo só está em voo em command buffers anteriores) e `texture_copyImageSubData` (quando nem origem nem destino foram usados no command buffer atual), com uma única barreira agrupada no fim do prólogo (`m_prologueNeedsBufferBarrier`). Validado no POCO X6 Pro (*BotW* `540p`: `27,0 -> 27,8 FPS`, `+90,4%` vs `v0.2-beta`, GPU `95,6% -> 90,1%`, `rpe_buffer_upload -48,9%`) e Odin 3 (`rpe_buffer_upload -54,2%`).
  - Limitamos `VulkanPipelineStableCache::m_numCompilationThreads` no Android a `1` (< 6 GB RAM) ou `2` (≥ 6 GB RAM), alinhado ao `PipelineCompiler`, eliminando picos de `3,2 GB` de RSS no preload de `vkpipeline.bin`, e corrigimos 4 vazamentos de memória em retornos antecipados de `LoadPipelineFromCache()`.
- **Correção de Use-After-Free (`9497407f`) e portes do Cemu upstream (`14a1e5f9`, `c818bc72`, `f3b3756c`):**
  - Identificamos e corrigimos a causa raiz do `SIGSEGV` em `LatteTextureViewVk::CreateView()` (*Batman: Arkham Origins*, item #52 do `PLANO-V0.3.md`): `~LatteTextureViewVk()` e `descriptorSets_untrack()` agora limpam referências em `m_state.boundTexture[128]`, `m_state.dsViewSubstFrom/To` e `m_state.active*DS`, e `draw_execute_continued()` reprepara DSs invalidados.
  - Portados commits limpos do Cemu upstream: `87f57ff` (`snd_core` DRC null-check + `AX_DEV_RMT` aux callbacks), `0874f32` (readback Vulkan `BC1` + loop linear genérico por `bpp`) e `3dc87ed` (workarounds isolados por Title ID para *Tekken Tag Tournament 2*).
- **`LatteBufferCache` exato (`44747bd7`) vs bissecção e reversão de `defer_submit_in_pass` (`c4f343d4` -> `992bd17e`):**
  - Em `LatteBufferCache.cpp`, substituímos o booleano `m_hasStreamoutData` (que nunca voltava a `false` após páginas de streamout serem sobrescritas pela CPU) por contagem exata `m_numStreamoutPages`, e introduzimos `g_deferredFreeQueue` para só devolver offsets renomeados ao heap quando livres na GPU. Resultado: `rename_skip_busy` zerado (`13,5 -> 0,0/s`), `rpe_buffer_upload -34,5%` no Odin 3 e `-79,4%` em *Injustice* no RG Cube.
  - Testamos adiar o submit periódico de 300 draws enquanto um render pass estava aberto (`c4f343d4`). Embora tenha reduzido `rs_submit` a `0/s`, a medição A/B no RG Cube (*Darksiders II*) revelou **regressão real de `-10,6%` (`14,1 -> 12,6 FPS`)** na Mali-G57 por derrubar os submits de ~2/frame para 1/frame (reduzindo sobreposição CPU/GPU e pressionando o tiler Mali) e leve queda de `1% low` no Odin 3 (`48,3 -> 46,5`). Bissecção com `defer_submit_in_pass=0` recuperou imediatamente **`14,1 FPS`**; revertido prontamente em `992bd17e`.
- **Loteamento `barrier_image2` (`d4f67a6b`) e `copy_via_buffer` automático em Mali (`7edd9b16`):**
  - `barrier_image2` reduz de 4 para 2 chamadas `vkCmdPipelineBarrier` por cópia em `texture_copyImageSubData` e `surfaceCopy_viaDrawcall`, usando máscaras exatas `TRANSFER_READ`/`TRANSFER_WRITE` e zerando `srcAccessMask` em origens somente leitura sem troca de layout (`gpu_busy_ms` caiu `-7,1 ms/s` no Odin 3 BotW `1080p`).
  - Desativar `copy_via_buffer` por padrão em ARM Mali (`-1 = auto`, preservado ativo em Adreno para evitar a falha de UBWC do Adreno 650 em *XCX*) somado a `d4f67a6b` elevou no RG Cube Mali-G57: *Darksiders II* de `14,1 -> 14,5 -> 14,8 FPS` (**+42,9%** vs `v0.2-beta` `10,36 FPS`) e *Injustice* (`inj_fight_gp`) de `35,7 -> 38,0 -> 41,0 FPS` (**+12,9%** vs `v0.2-beta`).
- **Respeito ao uso interativo no POCO X6 Pro:** desde `00:57 WET` o usuário está usando `dev.dfd.xenolith.debug` em primeiro plano no POCO X6 Pro (`192.168.1.212`); mantemos checagem de foco via `dumpsys window` antes de qualquer teste para nunca roubar a tela enquanto o app estiver ativo, direcionando os testes contínuos para Odin 3, RG Cube e Mi A3 até o POCO ficar livre.

## 2026-12-02 02:10–03:45 WET — Rodada de Engenharia Dia 2 (Parte 2: Energia SD 8 Elite, BufferCache, Texture Sync, JIT ARM64, Estado Vulkan e 2 Experimentos Revertidos)
- **Descarte rigoroso de `lazy_clear` (`de4fa52f` -> `a96a6ac4`):**
  - Testamos embutir clears adiados de cor/profundidade no `vkCmdBeginRenderPass` via variantes `VK_ATTACHMENT_LOAD_OP_CLEAR`. Embora tenha cortado `rpe_clear` em `-99,2%` no Odin 3 (`60,6 -> 0,5/s`) e `-67,7%` no RG Cube, causou **regressão real de `-4,5%` na Mali-G57 (*Darksiders II* `15,4 -> 14,7 FPS` com mesmos `draws/frame`, clock GPU maior e carcaça mais fria)** e elevou `gpu_busy_ms` (`830,1 -> 835,4`) + `rpe_buffer_upload` (`338 -> 377/s`) no Odin 3 (perda de AFBC fast-clear em `TRANSFER_DST_OPTIMAL` e render passes mantidos abertos sobre uploads). Revertido imediatamente em `a96a6ac4`.
- **`Save battery` sem núcleos prime em SoCs all-big (`2fca1f61`):**
  - Verificamos a topologia `/sys/devices/system/cpu/cpu*/cpu_capacity` nos 4 consoles: apenas o AYN Odin 3 (Snapdragon 8 Elite: 6× `cap=792` 3,53 GHz + 2× `cap=1024` 4,32 GHz) é all-big (`GetBigCoreMask() == 0`), enquanto POCO X6 Pro, RG Cube e Mi A3 são big.LITTLE (`0xf0`).
  - Adicionamos `GetSaveBatteryCoreMask()` (`save_battery_no_prime=1`), que fixa `OSSched[0..2]`, `LatteThread` e `PPCRecompiler` em `0x3f` quando `Save battery` está ativo em SoCs all-big, preservando `0xf0` em big.LITTLE (confirmado em `log.txt` do RG Cube em *ASM1* `618s` sem freeze). No Odin 3 (*BotW* `1080p`), apenas `save_battery=1` derrubou o consumo total de `13,98 W -> 11,05 W` (`-21,0%`), elevou o `1% low` de `48,0 -> 54,2 FPS` (`+12,9%`), manteve `60,0 FPS` cravados e baixou o pico de carcaça de `53 °C` para `50 °C`.
- **Bissecção de `bufcache_inv_trim` e commit limpo de prólogo/invalidação (`a3d54fca`):**
  - Ao testar o `else if` de trim de prefixo em `LatteBufferCache::checkAndSyncModificationsIfChrononChanged()`, observamos que em *Injustice* (RG Cube) ele **triplicou** `rpe_buffer_upload` (`95 -> 278,5/s`) ao fragmentar um buffer dinâmico `> 1 MB` não-renomeável em quebras de render pass por draw. A bissecção (`m0` vs `m1` vs `m2`) provou que 100% do ganho em *BotW* (`rpe_buffer_upload 309,2 -> 147,3/s`, `-52,4%`; `rs_buffer_upload -56,7%`) vinha da separação de 1 bit prólogo/main em `m_bufferCacheLastUse` + limpeza de `m_hasInvalidation` em `tryMoveForUpload()` + correção do double-hash exato — que no RG Cube *Injustice* reduziu `rs_buffer_upload` em `-30,3%` e subiu o `1% low` de `23,9 -> 26,5 FPS`. Descartamos o prefix-trim e comitamos apenas `m0` limpo em `a3d54fca`.
- **Análise de `frame_map=600` em *BotW* -> otimização de `LatteTexture` (`515328ab`):**
  - O `framemap_f010200.txt` revelou 79 `SYNC`s/frame em *BotW*, incluindo cópias `1920×1080` cross-format via staging buffer (`f5593000 001a -> 0816`) imediatamente sobrescritas na linha seguinte pela relação mais recente, além de cascatas de shadowmap (`s0, s1, s2`) copiadas 1 slice por vez. Em `515328ab`, pulamos syncs sobrescritos por cobertura total mais recente e agrupamos slices contíguos (`copies_via_buffer -33,4%`, `barriers -116/s`, `gpu_busy_ms -5,9 ms/s` no Odin 3, limpo no RG Cube).
- **JIT ARM64 (`a0530309`) e estado dinâmico Vulkan (`65355f1f`):**
  - Em `BackendAArch64.cpp`, `and_imm`/`orr_imm`/`eor_imm` + `rev16` + reuso de `fcmp` (`b.cond`) removeram **132.352 instruções ARM64 (`-529 KB`)** em 53.653 funções de *BotW* sem nenhuma falha de backend, reduzindo CPU total (`273% -> 268%`) e melhorando `1% low` / pior quadro (`35 -> 26 ms`). Em seguida, `65355f1f` eliminou chamadas redundantes de `vkCmdSetScissor`/`vkCmdSetBlendConstants` (corrigindo também a restauração ausente de scissor após `renderTarget_copyToDisplay`) e agrupou `vkCmdBindVertexBuffers` contíguos (`LatteThread 34% -> 31%` em *Injustice*, `60,0 FPS` limpo em *BotW* Odin 3 e *Shovel Knight* Mi A3).
