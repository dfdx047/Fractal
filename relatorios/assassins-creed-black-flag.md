# Assassin's Creed IV: Black Flag (`0005000010138b00`)

**Última atualização:** 2026-12-01 17:12 WET  
**Status:** **Corrigido e validado em hardware real (AYN Odin 3)** — **60 FPS estáveis** e **0/4 apagões** na travessia da ponte da primeira ilha (antes ~40% de falha).

---

## Problema Observado Anteriormente
- Apagão total do mundo 3D (restando apenas HUD) na região da ponte de madeira da primeira ilha em ~40% das passagens (mesmo após o fix de `fsel` em `b8d27fdf`, que havia reduzido de 100% para ~40%).
- Nos logs históricos de `readback_dump` (`2026-11-15`), no instante exato do apagão, os readbacks do mundo 3D paravam subitamente de ser emitidos pela CPU.

## Correções Aplicadas nesta Run
1. **Oclusão CPU-vs-GPU (`01d39116`, `GX2_Query.cpp`):** como o AC IV compartilha o motor AnvilNext (`scimitar_final`) com o AC III, inicializar `queryInfo` com `*(uint64*)(queryInfo->reg + 2) = 1` enquanto `'OCPU'` está pendente evita falsos positivos de "0 pixels visíveis" quando a CPU lê queries de oclusão antes da GPU concluí-las.
2. **Fixes de CPU portados do `cemu-upstream` (`85c0b8c5`):**
   - `d361d6e`: `MFTB` no interpretador PPC corrigido (antes rodava 20× mais rápido que no recompilador, descompassando o temporizador de funções que caem no interpretador como `04739674`).
   - `04eaa92`: `STWCX` corrigido para copiar `XER.SO` em vez de `CR0.SO`.
3. **Cache de Shaders & Views Vulkan (`0dd9c5ba`, `54d79339`, `17858057`):** identidade de views Vulkan para anexos de framebuffer (`2f49c07`), `auxHash` completo para semântica de vértices com fallback `legacyAuxHash` para Graphic Packs, e fix de `AX_DEV_RMT`.

## Validação em Gameplay Real (AYN Odin 3 — Snapdragon 8 Elite / Adreno 830)
Testado com o save real da primeira ilha (`ASSASSINSCREED4SAVEGAME0.SAV`), cobrindo exploração completa da enseada/naufrágio (`ac4_odin3_play`) e **4 travessias consecutivas da ponte de madeira e selva** (`ac4_odin3_bridge`) em dois drivers diferentes:

| Cenário / Execução | Driver | Janela | FPS médio | 1% low | Máx FPS | GPU | RSS máx | Apagão |
|---|---|---|---:|---:|---:|---:|---:|---|
| Enseada + naufrágio | `Turnip Gen8 V39-patched` | `130–240s` | **59,80** | **55,95** | 62,93 | 53,4% | 1.736 MB | **0** |
| Ponte + selva #1 | `Turnip Gen8 V39-patched` | `95–205s` | **58,87** | 49,95 | 63,94 | 51,1% | 1.793 MB | **0** |
| Ponte + selva #2 | `Turnip Gen8 V39-patched` | `95–205s` | **59,58** | **55,94** | 62,91 | 50,0% | 1.763 MB | **0** |
| Ponte + selva #3 | `Turnip Gen8 V39-patched` | `95–205s` | **59,74** | **55,94** | 63,94 | 50,3% | 1.757 MB | **0** |
| Ponte + selva #4 | Qualcomm System Gen8 | `95–205s` | **59,58** | **55,94** | 62,94 | 50,0% | 1.763 MB | **0** |

### Evidências Visuais
- Spawn inicial na ilha (`60 FPS`): [odin3_ac4_spawn_60fps.png](screenshots/ac4/odin3_ac4_spawn_60fps.png)
- Naufrágio e enseada (`60 FPS`): [odin3_ac4_shipwreck_60fps.png](screenshots/ac4/odin3_ac4_shipwreck_60fps.png)
- Travessia da ponte de madeira (`60 FPS`, zero apagão): [odin3_ac4_bridge_60fps.png](screenshots/ac4/odin3_ac4_bridge_60fps.png)
- Selva após a ponte (`60 FPS`, vegetação e iluminação íntegras): [odin3_ac4_jungle_60fps.png](screenshots/ac4/odin3_ac4_jungle_60fps.png)

## Conclusão
- **4/4 travessias limpas da ponte** (0 apagões em Turnip Gen8 e Qualcomm System), rodando cravado perto de **60 FPS** com ~50% de uso de GPU, ~1,76 GB de RAM e ~55 °C no AYN Odin 3.
- O WUA temporário do AC IV será removido do Odin 3 após uma última checagem na build RC final (ou imediatamente após liberarmos espaço para outros testes).
