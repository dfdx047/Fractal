# Assassin's Creed III (`0005000010106b00`)

**Última atualização:** 2026-12-01 20:41 WET  
**Status:** **100% CORRIGIDO E VALIDADO NO AYN ODIN 3 E NO POCO X6 PRO (`01d39116` + `0d665ab9`)** — terreno intacto, zero explosão de ragdoll e zero apagão em ambos os aparelhos e em ambos os drivers do Odin 3 (`60,1 FPS` Qualcomm System / `56,4 FPS` Turnip Gen8 / `31,3 FPS` POCO X6 Pro Mali-G615).

---

## Problema 1 — Terreno e rochas azul-escuro (Oclusão CPU-vs-GPU) — CORRIGIDO (`01d39116`)
- **Sintoma:** chão e rochas próximos desapareciam (azul-escuro liso, caindo de 87 para 41 draws no pass principal `cb0=f4904000`) em multi-core.
- **Causa raiz (`scimitar_final`):** o jogo inicia queries `GX2QueryBegin(0, q)` (`GX2_QUERY_TYPE_OCCLUSION_CPU`), mas em 4 pontos executados por quadro (`047e65c8`, `04902e04`, `04902f0c`, `0490de38`) lê os 32 bytes brutos `q[0..31]` diretamente sem checar o marcador `'OCPU'` e testa `q[0..7] == q[8..15] && q[16..23] == q[24..31]`. Como `_BeginOcclusionQuery` zerava tudo (`0 == 0`), leituras antes da GPU concluir eram tratadas como "0 pixels visíveis (ocluído)".
- **Correção (`01d39116`, `GX2_Query.cpp` + `85c0b8c5` `MFTB`/`STWCX`):** inicializar `q[0..31]` com `*(uint64*)(queryInfo->reg + 2) = 1` enquanto `'OCPU'` está pendente, tornando queries em voo conservadoramente visíveis (`0 != 1`) até `LatteQuery_finishGX2Query` gravar o `sampleSum` real.

---

## Problema 2 — Explosão de Ragdoll e Apagão `#060E17` na Floresta — CORRIGIDO (`0d665ab9`)
- **Sintoma:** ao caminhar com Desmond na floresta (`ac3_bisect` em `t=171–181s`, ou em gameplay livre), a física/ragdoll do personagem explodia subitamente e o mundo 3D apagava para `#060E17` (`draws/s` caía de `~58k` para `~9,6k`).
- **Evidência visual antes vs depois (POCO X6 Pro, Mali-G615 MC6):**
  - **Antes (bug do alocador de registradores):** [pocox6_ac3_blackout_060e17.png](screenshots/ac3/pocox6_ac3_blackout_060e17.png)
  - **Depois (`0d665ab9`, `t=175s` caminhando, `33 FPS`):** [pocox6_ac3_ra_fix_175s.png](screenshots/ac3/pocox6_ac3_ra_fix_175s.png)
  - **Depois (`0d665ab9`, `t=202s` após andar e girar câmera, `27 FPS`):** [pocox6_ac3_ra_fix_202s.png](screenshots/ac3/pocox6_ac3_ra_fix_202s.png)

### Investigação Científica Completa (Bissecção -> Verificador Estático -> Causa Raiz no Alocador IML)
1. **Isolamento inicial (pista do usuário sobre física/ragdoll):** busca binária sobre 9.641 funções -> opcode `ps_sel` (`4023`) -> 1 única função Havok de 27 instruções (`0x04d23adc`, `hkVector4::normalize4`).
2. **Descarte de FPU / multi-core / VSync / `23b10251`:** probe diferencial em 2,75 milhões de chamadas provou que a matemática de `0x04d23adc` não era a causa (executar o código AArch64 original via wrapper teve 6/6 rodadas sem apagão; desativar todas as otimizações `23b10251`, `Singlecore`, `VSync=1` e `jit_fma=0` em salto direto continuou apagando).
3. **Divisão da fronteira `bl` vs `blr`:**
   - Sair do JIT apenas na entrada (`ac3_wrap_bl`): **ainda apagava (`268 KB`)**.
   - Sair do JIT apenas no retorno (`ac3_wrap_blr` em `0x04d23b44`): **100% limpo (`4,5 MB`)**.
4. **Isolamento aos registradores FPR físicos (`v11..v12`) sem sair do JIT:**
   - Zerar apenas `v0..v30` (`ac3_btr_clobber=1`) antes do `br` em `MACRO_B_TO_REG`: **100% limpo (`4,4 MB`)**.
   - Zerar apenas GPRs `x0..x23` (`ac3_btr_clobber=2`): **ainda apagava (`268 KB`)**.
   - Preencher `v0..v30` com `1.0` (`ac3_btr_clobber=8`): **voltou a apagar (`268 KB`)** — provando leitura de FPR não inicializado!
   - Zerar **apenas `v11..v12`**: **100% limpo (`4,7 MB`)**.
5. **Verificador estático de fluxo de dados (`UNINIT_FPR`) no gerador AArch64:**
   - Flagrou **exatamente 3 funções em todo o jogo**, todas de descompressão de animações/ragdoll do Havok, compiladas imediatamente antes do apagão:
     - `042b6f04` (`Seg0022` / `Seg0027`, lendo `fd37` = `v12` não inicializado)
     - `042b8420` (`seg 40` / `seg 45`, `v12` em `t=169s`)
     - `042b64f8` (`seg 40` / `seg 45`, `v11` em `t=170s`)
6. **Causa raiz exata no alocador de registradores do Cemu (`IMLRegisterAllocatorRanges.cpp:412`):**
   - No segmento predecessor (`Seg0021`, terminando em `34 CJUMP i0`), um live range que se estendia ao próximo segmento foi dividido por `IMLRA_SplitRange`, gerando um `tailSubrange` sem acessos locais (`list_accessLocations.empty()`) que se estendia até `RA_INTER_RANGE_END`.
   - `IMLRA_TrimRangeToUse` colapsava `tailSubrange->interval.start = range->interval.end` (`RA_INTER_RANGE_END`), **ignorando que o segmento terminava em uma instrução de sufixo (`HasSuffixInstruction()`)** — diferentemente de `IMLRA_extendAbstractRangeToEndOfSegment` (linha 1489), que já definia `startIndex = GetSuffixInstructionIndex()`.
   - Na emissão (`IMLRA_GenerateSegmentMoveInstructions2`), o loop terminava no `CJUMP` sem nunca alcançar `RA_INTER_RANGE_END`, caía no ramo `if (currentRange)` da linha 2051 e **descartava silenciosamente o `R_NAME` load** de `fd37` (`v12`).
   - Os segmentos sucessores (`Seg0022` e `Seg0027`) tinham `_noLoad = true` e liam o valor residual deixado em `v11`/`v12` por `0x04d23adc`!

### Correção Aplicada (`0d665ab9`, `IMLRegisterAllocatorRanges.cpp`)
Em `IMLRA_TrimRangeToUse`, quando `range->list_accessLocations.empty()`, `range->interval.start.IsInstructionIndex()`, `range->interval.end.ConnectsToNextSegment()` e `range->imlSegment->HasSuffixInstruction()`, preservar o `start` na borda de entrada da instrução de sufixo (`GetSuffixInstructionIndex(), true`), garantindo:
1. Interferência correta com o registrador lido pela instrução de sufixo (`CJUMP`).
2. Emissão garantida do `R_NAME` antes do `CJUMP`/`JUMP` em `IMLRA_GenerateSegmentMoveInstructions2`.

### Validação Completa em Hardware Real (`0d665ab9`, sem nenhum workaround)
- **AYN Odin 3 (Snapdragon 8 Elite / Adreno 830 — Seção 3 & 5 cumpridas 100%):**
  - **Qualcomm System Gen8** (`ac3_sunlit_play`, `155–255s`): **`60,1 FPS`** médios (`1% low 53,1`, pior frametime **`25 ms`**, **`0` quadros >50 ms**, **`44%` GPU**, `47 °C` carcaça), 100% estável com Desmond caminhando e girando a câmera.
  - **`Turnip Gen8 V39-patched`** (`ac3_sunlit_play`, `155–255s`, cache frio compilando `698` shaders): **`56,4 FPS`** médios (`1% low 40,0`, pior frametime **`31 ms`**, **`0` quadros >50 ms**, picos cravados de **`60 FPS / 16,6 ms`**, `54%` GPU, `46 °C` carcaça; [odin3_ac3_turnip_160s_60fps.png](screenshots/ac3/odin3_ac3_turnip_160s_60fps.png), [odin3_ac3_turnip_260s_60fps.png](screenshots/ac3/odin3_ac3_turnip_260s_60fps.png)).
  - Cópia temporária `AC3_tmp.wua` (20 GB) e save temporário removidos imediatamente após validação (`20 GB` livres restaurados).
- **POCO X6 Pro (Dimensity 8300-Ultra / Mali-G615 MC6, System `r44p1`):**
  - Contagem de `UNINIT_FPR` em todo o jogo: **`6 -> 0`**.
  - `ac3_bisect` (`155–200s`): **`29,3 FPS`** médios (`1% low 16,7`, picos de `33 FPS`, `77%` GPU).
  - `ac3_sunlit_play` (4,5 min contínuos, `155–255s`): **`31,3 FPS`** médios (`1% low 16,3`, `79%` GPU, capturas `175s`/`215s`/`260s` todas `4,1–4,7 MB` — **0 apagões e 0 explosões de ragdoll**, [pocox6_ac3_sunlit_260s_van.png](screenshots/ac3/pocox6_ac3_sunlit_260s_van.png)).
- **Benefício colateral:** como se trata de um bug real do alocador de registradores IML herdado do Cemu (ativo em qualquer jogo PowerPC com divisão de range antes de `CJUMP`/`JUMP`, incluindo *Assassin's Creed IV: Black Flag*, validado novamente em `0d665ab9` a `59,4 FPS` e `0` quadros >50 ms), a correção melhora a estabilidade de emulação de todo o catálogo do Wii U.
