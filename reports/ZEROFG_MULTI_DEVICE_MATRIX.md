# Matriz Multi-Aparelho `ZeroFG v1.3` + `SmartFramePacer` + `DRS` — Fractal `v0.4-beta`

Validação em hardware real nos **5 aparelhos autorizados da bancada** cobrindo 4 arquiteturas distintas de GPU (Adreno 830, Adreno 650/Turnip, Adreno 610 Vulkan 1.1, Mali-G615 MC6 e Mali-G57 MC4), painéis de **60 Hz** e **120 Hz**, modos `Zero` / `ZeroLight` / `ReallyZero`, backends `Auto` / `Compat` / `Lite` (Vulkan 1.1), multiplicadores `2×` / `3×` / `4×`, `SmartFramePacer` (render-skip 1:2 para jogos 60 FPS), `DRS` e proteção contra stall de `FIFO` por taxa de atualização da tela.

---

## 1. Arquitetura Validada na `v0.4-beta`

1. **Seleção de Backend (`ZeroFgBackend`):**
   - `0 = Auto`: Compute Vulkan 1.3 com `subgroup` nativo em GPUs compatíveis (Adreno 830/650 Turnip), `Compat` em Mali (`subgroup 16`), e fallback automático para `Lite` (fullscreen-triangle Vulkan 1.1 graphics pipeline) em GPUs sem Vulkan 1.3 / `sync2` (ex.: Adreno 610 no Mi A3).
   - `1 = Compat`: Shader compute compatível sem operações avançadas de subgrupo (útil em Mali e drivers proprietários).
   - `2 = Lite`: Pipeline gráfico fullscreen-triangle Vulkan 1.1 (menor custo de GPU em SoCs intermediários/básicos e único caminho suportado em Adreno 610).
2. **Detecção Real de Refresh Rate da Tela (`EmulationActivity` → `NativeFrameGen.setDisplayRefreshRate`):**
   - Quando `ZeroFG` está ativo (`NativeFrameGen.isEnabled()`), a `EmulationActivity` seleciona o maior modo de refresh da tela (`updatePreferredRefreshRate`), monitora trocas via `DisplayListener.onDisplayChanged` e confirma após `700 ms` a taxa real entregue pelo `Display.Mode` para o pacer nativo.
3. **Trava de Segurança Contra Loop de `FIFO` (`FrameGenPacer::Plan`):**
   - Em telas `60 Hz`, tentar apresentar `2×` em um jogo rodando a 60 FPS (ou `4×` em 30 FPS) trava o `vkQueuePresentKHR` em `FIFO` pela metade da velocidade (feedback loop que derrubava o jogo para 30 FPS ou 15 FPS).
   - Correção validada em Wave 3: o pacer ancora `baseRate = max(measuredBase, expectedBase)`, onde `expectedBase = (swapInterval <= 1 && !SmartFramePacer_IsRenderSkipActive()) ? 60.0f : 30.0f`, reduzindo automaticamente `2× → 1×` (em jogos 60 FPS numa tela 60 Hz) ou `4× → 2×` (em 30 FPS numa tela 60 Hz) e protegendo contra regressão.
4. **Render-Skip 1:2 do `SmartFramePacer` para Jogos 60 FPS (`SwapInterval == 1`):**
   - Em jogos de lógica acoplada a 60 Hz (como *Super Mario 3D World*), `SmartFramePacer_ShouldSkipRenderFrame()` pula os draw calls pesados da GPU em quadros alternados (`VulkanRenderer::draw_execute_first`, com exclusões seguras para streamout, queries ativas, readbacks, FBOs `<320×240` e máscaras quadradas `>=1024` estilo Splatoon), mantendo a lógica/áudio em ritmo fluido e elevando o FPS efetivo em GPUs fracas.

---

## 2. Matriz Completa Medida nos 5 Aparelhos

| Aparelho (GPU / Painel) | Jogo | Preset / Backend / Mult | `SmartFramePacer` / `DRS` | FPS do Jogo (Steady / 1% Low) | FPS Apresentado (`ZeroFG` / HUD) | Trava Refresh / Telemetria Chave | Visual & `jitfail` |
|---|---|---|---|---|---|---|---|
| **AYN Odin 3** (Adreno 830 / **120 Hz**) | *Super Mario 3D World* | `ReallyZero` / `Auto` / **2×** | `OFF` / `OFF` | **59,80 FPS** (`low1 51,96`, em fase `59,95`) | **121,8 FPS** (`FG 119` no HUD) | GPU 20%, `53°C`, `cb_hz=333.3`, `soft_limited=0` | Limpo, `0 jitfail` |
| **AYN Odin 3** (Adreno 830 / **120 Hz**) | *Super Mario 3D World* | `Zero` / `Auto` / **4×** | `Smart30` / `OFF` | **55,13 FPS** (`low1 47,95`) | **98,0 FPS** | Sem artefatos graves, estável | Limpo, `0 jitfail` |
| **AYN Odin 3** (Adreno 830 / **120 Hz**) | *Zelda: BotW* | `ZeroLight` / `Auto` / **4×** | `Smart30` / **`DRS ON`** | **31,34 FPS** (`low1 26,97`, em fase `29,97`) | **122,0 FPS** (`FG 122` no HUD) | GPU 60%, `8,0 W`, clamp seguro `4× → 3×` quando `base > 34 FPS` | Limpo, `0 jitfail` |
| **AYN Odin 3** (Adreno 830 / **120 Hz**) | *Zelda: BotW* | `ReallyZero` / `Auto` / **2×** | `OFF` / `OFF` | **44,74 FPS** (`low1 24,98`) | **78,3 FPS** | Fluidez alta, zero crash | Limpo, `0 jitfail` |
| **AYN Odin 3** (Adreno 830 / **120 Hz**) | *Stress Sleep/Wake* | `ReallyZero` / `Auto` / **2×** | `OFF` / `OFF` | Sobreviveu sleep/wake | Ativo após retorno | `EmulationProcess` vivo sem crash (`#35`) | Limpo, `0 err` |
| **POCO X6 Pro** (Mali-G615 / 120 Hz*) | *Super Mario 3D World* | `ReallyZero` / `Compat` / **2×** | `OFF` / `OFF` | **49,15 FPS** (em fase `59,82`, `low1 50,95`) | **61–81 FPS** (teto compositor HyperOS*) | `subgroup 16`, `mali true`, `cb_hz=333.2` | Limpo, `0 jitfail` |
| **POCO X6 Pro** (Mali-G615 / 120 Hz*) | *Super Mario 3D World* | `ReallyZero` / **`Lite`** / **2×** | `Smart30` / `OFF` | **57,60 FPS** (`low1 40,84`) | **56,4 FPS** | Backend `Lite` muito leve na Mali | Limpo, `0 jitfail` |
| **POCO X6 Pro** (Mali-G615 / 120 Hz*) | *Super Mario 3D World* | `ZeroLight` / `Compat` / **3×** | `Smart30` / `OFF` | **40,19 FPS** (`low1 30,91`) | **59,6 FPS** (teto HyperOS 60 Hz*) | Estável no limite do SurfaceFlinger | Limpo, `0 jitfail` |
| **POCO X6 Pro** (Mali-G615 / 120 Hz*) | *Super Mario 3D World* | `ReallyZero` / `Compat` / **4×** | `Smart30` / `OFF` | **32,05 FPS** (`low1 29,62`) | **60,0 FPS** (teto HyperOS 60 Hz*) | Sem crash ou desync | Limpo, `0 jitfail` |
| **Retroid Pocket 5** (Adreno 650 Turnip T30 / **60 Hz**) | *Super Mario 3D World* | `ReallyZero` / `Auto` / **2×** | `OFF` / `OFF` | **59,81 FPS** (`low1 50,91`) | **59,9 FPS** (clamped `2× → 1×`) | **Prova Wave 3:** `clamping 2x -> 1x (base 59.3, expected 60 Hz)` — antes caía para `38,77 FPS`! | Limpo, `0 jitfail` |
| **Retroid Pocket 5** (Adreno 650 Turnip T30 / **60 Hz**) | *Super Mario 3D World* | `ReallyZero` / `Auto` / **2×** | `Smart30` / `OFF` | **40,65 FPS** (`low1 38,93`) | **40,8 FPS** | `45°C`, `2,1 W`, estável | Limpo, `0 jitfail` |
| **Retroid Pocket 5** (Adreno 650 Turnip T30 / **60 Hz**) | *Super Mario 3D World* | `ReallyZero` / `Auto` / **4×** | `Smart30` / `OFF` | **40,62 FPS** (`low1 39,92`) | **40,8 FPS** (clamped `4× → 2×`) | **Prova Wave 3:** `clamping 4x -> 2x (expected 30 Hz)` — antes caía para `29,39 FPS`! | Limpo, `0 jitfail` |
| **Anbernic RG Cube** (Mali-G57 `r40p0` / **60 Hz**) | *Super Mario 3D World* | `ReallyZero` / `Compat` / **2×** | `Smart30` / `OFF` | **39,62 FPS** (`low1 30,94`) | **40,7 FPS** | `720×720`, zero artefato | Limpo, `0 jitfail` |
| **Anbernic RG Cube** (Mali-G57 `r40p0` / **60 Hz**) | *Super Mario 3D World* | `ReallyZero` / **`Lite`** / **2×** | `Smart30` / `OFF` | **51,44 FPS** (`low1 38,75`) | **47,6 FPS** | GPU `41%`, `51°C`, `4,3 W` | Limpo, `0 jitfail` |
| **Anbernic RG Cube** (Mali-G57 `r40p0` / **60 Hz**) | *Darksiders II* (30 FPS nativo) | `ReallyZero` / `Compat` / **2×** | `OFF` / **`DRS ON`** | **20,67 FPS** (base `26,28`, leve `29,94`) | **27,3–54 FPS** (cena pesada/leve) | `clamping 2x -> 1x` quando menu sobe a 60 FPS | Limpo, `0 jitfail` |
| **Xiaomi Mi A3** (Adreno 610 Vk 1.1 / **60 Hz**) | *Super Mario 3D World* | `OFF` (Baseline) | `OFF` / `OFF` | **45,98 FPS** (em fase **`27,92 FPS`**, `low1 18,85`) | — | Referência slow-mo de GPU fraca | Limpo, `0 jitfail` |
| **Xiaomi Mi A3** (Adreno 610 Vk 1.1 / **60 Hz**) | *Super Mario 3D World* | `OFF` (**Render-Skip 1:2**) | **`Smart30`** / `OFF` | **49,14 FPS** (em fase **`42,89 FPS`**, `low1 30,30`) | — | **+54% velocidade em fase / +61% no 1% low**, áudio `clipped=0` | Limpo, `0 jitfail` |
| **Xiaomi Mi A3** (Adreno 610 Vk 1.1 / **60 Hz**) | *Super Mario 3D World* | `ReallyZero` / **`Lite`** / **2×** | `OFF` / `OFF` | **41,84 FPS** (em fase `51,87`) | **51,9 FPS** (clamped `2× → 1×`) | **Prova Wave 3:** `clamping 2x -> 1x (base 47.8, expected 60 Hz)` | Limpo, `0 jitfail` |
| **Xiaomi Mi A3** (Adreno 610 Vk 1.1 / **60 Hz**) | *Super Mario 3D World* | `ReallyZero` / **`Lite`** / **2×** | `Smart30` / `OFF` | **31,14 FPS** (em fase `31,82`) | **30–39,5 FPS** | Fallback gráfico Vulkan 1.1 100% funcional | Limpo, `0 jitfail` |

---

## 3. Descobertas Técnicas Importantes Documentadas

1. **Teto de Compositor HyperOS/MIUI no POCO X6 Pro (`*`):**
   - Mesmo com o painel reportando `Display.Mode = 120 Hz` ao aplicativo, o compositor SurfaceFlinger do HyperOS limita apps não whitelisted (como `dev.dfd.fractal`) a **60,0 FPS** de apresentação real a menos que o usuário libere `120 Hz` por app nas configurações do MIUI/HyperOS (*Configurações → Tela → Taxa de atualização → Personalizada → Aplicativos que usam taxa alta*). No AYN Odin 3 (Android limpo 120 Hz), o `ZeroFG` entrega livremente **`121,8 FPS`** (*SM3DW*) e **`122,0 FPS`** (*BotW*).
2. **Interação `Smart30` + `ZeroFG 2×` em Telas `60 Hz`:**
   - Em painéis 60 Hz (RP5, RG Cube), `Smart30` (render-skip 1:2 em jogos de 60 Hz) combinado com `ZeroFG 2×` estabiliza perto de `~40 FPS` apresentados devido à cadência alternada de `FIFO` (quadro renderizado entrega 2 presents = 2 VSyncs / `33,3 ms`, enquanto o quadro pulado aguarda a fronteira do próximo VSync = `+16,7 ms`, resultando em `50 ms / 2 quadros = 40 FPS`).
   - **Recomendação prática por perfil de hardware:**
     - **Portáteis 120 Hz (AYN Odin 3):** `ZeroFG 2×` (`ReallyZero`/`ZeroLight`) em jogos 60 FPS → **120 FPS reais**; `Smart30` + `ZeroFG 4×` + `DRS` em jogos 30 FPS (*BotW*) → **120 FPS reais**.
     - **Portáteis 60 Hz fortes (RP5):** Em jogos 30 FPS (*BotW*, *Wind Waker*, *Darksiders II*), `ZeroFG 2×` entrega **60 FPS** fluidos; em jogos 60 FPS, a trava automática `2× → 1×` protege o 60 FPS nativo sem slow-mo.
     - **SoCs de entrada 60 Hz (Mi A3 Adreno 610 / RG Cube Mali-G57):** Para jogos 60 FPS pesados (*SM3DW*), **`SmartFramePacer = Smart30` (sozinho)** dá o maior salto real de jogabilidade (**+54% velocidade** no Mi A3, de `27,9 → 42,9 FPS`); para jogos 30 FPS (*Darksiders II*), **`DRS` + `ZeroFG Lite/Compat 2×`** maximiza fluidez.

---

## 4. Evidências e Logs de Referência

Todos os logs (`log.txt`), séries temporais (`seconds.csv`) e capturas visuais inspecionadas estão arquivados em:
- `/home/dfdx047/AndroidStudioProjects/Fractal-trabalho/bench_v04_wave2/` (5 aparelhos)
- `/home/dfdx047/AndroidStudioProjects/Fractal-trabalho/bench_v04_wave3/` (validação pós-fix `expectedBase` + Batman AC Stock/Turnip + Stress Sleep/Wake + Post-`LoadState` Audio 5 ciclos + Cold Restart)
