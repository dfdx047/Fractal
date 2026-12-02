# AYN Odin 3

**Última atualização:** 2026-12-02 08:03 WET

## Especificações (coletadas em 01/12/2026)
- **ADB:** `192.168.1.203:5555`
- **Modelo / Device:** `Odin3` / `sun`
- **SoC:** Qualcomm Snapdragon 8 Elite (`CQ8725S`, topologia all-big: 6× `cap=792` 3,53 GHz + 2× `cap=1024` 4,32 GHz)
- **GPU:** Qualcomm Adreno 830 (`OpenGL ES 3.2 V@0891.7.5`)
- **RAM:** 16 GB (`15.504.128 kB` total)
- **Android:** Android 15 (SDK 35, `arm64-v8a`)
- **Tela:** `1080×1920` (horizontal nativa, 120 Hz)
- **Armazenamento livre:** `21 GB` interno (`/storage/emulated`), `191 GB` no microSD (`/storage/6A58-CDFA`)
- **Versão instalada no início:** `Fractal 0.2-beta` (`versionCode=4`, linha de base publicada)
- **Versão testada na run:** `Fractal 0.3-dev` (Dia 1 `54d79339` / `0d665ab9` -> Dia 2 até `fabeb6df`)
- **Drivers disponíveis:**
  - Driver do sistema Qualcomm (`V@0891.7.5`, Gen8)
  - `Turnip Gen8 V39` (`StevenMXZ`, Vulkan `1.4.367`)
  - `Turnip Gen8 V39-patched` (`StevenMXZ`, Vulkan `1.4.367` — driver ativo padrão)

## Matriz de Drivers, Graphic Packs & `v0.2-beta` vs `v0.3-dev`

### The Legend of Zelda: Breath of the Wild (`00050000101c9400`)
Cena controlada (`botw_odin3_play`, `KEEP_SAVE=1`, Hyrule aberta com **FPS++ 60FPS** ativo, janela idêntica `110–200s`, `n=91`):

| Build | Driver | Resolução (Pack) | FPS médio | 1% low | Máx FPS | GPU | RSS máx | Observação |
|---|---|---|---:|---:|---:|---:|---:|---|
| `v0.3-dev` (`fabeb6df`, Dia 2) | `Turnip Gen8 V39-patched` | `1920×1080` + FPS++ (`sb=0`) | **60,0** | **48,5–49,4** | **60,0+** | **83%** | — | **`+10,0%` sobre `v0.2-beta`**, pior quadro **`26–34 ms`**, `0` >50 ms, `rpe_buffer_upload -71%`, `copies_via_buffer -33,4%`, `LatteThread 57,06%` a `202,5k draws/s` (`-3,6%` com `9fcfd316` + `-0,9%` com `f1fe8d03`), **372.523 instruções ARM64 (`-1,49 MB`) removidas** |
| `v0.3-dev` (`2fca1f61` + `a0530309`, Dia 2) | `Turnip Gen8 V39-patched` | `1920×1080` + FPS++ + **`Save battery`** | **60,0** | **54,1–54,2** | **60,0+** | **82%** | — | **Consumo cai `13,98 W -> 11,05–11,78 W` (`-15,7%` a `-21,0%`)**, `1% low +12,9%`, carcaça `53 -> 50 °C` pico (threads fora dos núcleos prime `0x3f`) |
| `v0.3-dev` (`54d79339`, Dia 1) | `Turnip Gen8 V39-patched` | `1280×720` + FPS++ | **59,95** | **49,93** | **67,80** | **79,6%** | 2.360 MB | **60 FPS cravados** com 20% de folga de GPU |
| `v0.3-dev` (`54d79339`, Dia 1) | `Turnip Gen8 V39-patched` | `1920×1080` + FPS++ | **58,15** | **47,93** | **64,92** | **88,7%** | 2.327 MB | **`+6,6%` sobre `v0.2-beta`** no Dia 1 |
| `v0.3-dev` (`0d665ab9`, revalidação) | `Turnip Gen8 V39-patched` | `1920×1080` + FPS++ (`Shadows High 200%`) | **60,1** *(150–200s)* | **46,8** | — | **84%** | — | **0 quadros >50 ms** (`16,6 ms` médio, Shrine of Resurrection, zero regressão pós-`0d665ab9`; `screenshots/aaa_sweep/odin3_botw_1080p_60fps_0d665ab9.png`) |
| `v0.3-dev` (`17858057`) | `Turnip Gen8 V39-patched` | `2560×1440 (2K)` + FPS++ | **38,33** | **33,66** | **45,96** | **94,8%** | 2.389 MB | Limitado pela GPU em 2K nativo (`+2,3×` pixels vs 1080p) |
| `v0.2-beta` (`4fef8fde`) | `Turnip Gen8 V39-patched` | `1920×1080` + FPS++ | 54,56 | 46,95 | 63,94 | 92,1% | 2.244 MB | Linha de base |
| `v0.3-dev` (`54d79339`) | Qualcomm System Gen8 | `1920×1080` + FPS++ | 49,64 | 45,92 | 56,95 | 99,7% | 2.605 MB | `-14,6%` mais lento, `+278 MB` RAM, GPU saturada (61 °C) |

**Conclusão BotW no Odin 3:** `Turnip Gen8 V39-patched` entrega **60,0 FPS cravados em 1080p Full HD** (**+10,0%** sobre `v0.2-beta` e **+20,9%** sobre o driver Qualcomm do sistema), consome **278 MB a menos de RAM**, e com **`Save battery` (`2fca1f61`)** mantém os mesmos **60,0 FPS** derrubando o consumo total em **até `-21,0%` (`13,98 -> 11,05 W`)** e elevando o `1% low` para **`54,2 FPS`**.

### Need for Speed: Most Wanted U (`0005000010128800`, versão base `v0`) — Bloom Fix
- **Problema reportado:** o Graphic Pack `NeedforSpeedMostWantedU_BloomFix` (`0265594cffa53eb8_00000003c92492d9_ps.txt`) deixou de casar com a versão base `v0` após a mudança no `auxHash` do shader (`0dd9c5ba`), deixando a folhagem noturna estourada em branco puro na ponte.
- **Correção (`17858057`):** adicionado fallback `legacyAuxHash` no lookup de custom shaders de Graphic Packs em `LatteShader.cpp`, preservando 100% da compatibilidade com todos os Graphic Packs existentes do Cemu (sem regredir o fix de Watch Dogs).
- **Validação na `v0` (`nfs_sky`, `Turnip Gen8 V39-patched`, `30,0 FPS` cravados, GPU ~32%, 47–50 °C):** toda a sequência noturna (`166s–195s`, incluindo cutscene e ponte) passou a exibir folhagem escura natural sem estouro branco — evidências em [nfs_v0_antes_bloom_branco.png](../screenshots/nfs/nfs_v0_antes_bloom_branco.png) e [nfs_v0_depois_legacyAuxHash_ok.png](../screenshots/nfs/nfs_v0_depois_legacyAuxHash_ok.png).

### Watch Dogs (`0005000010142000`) — Prioridade Ubisoft
Save real restaurado (`savegame.dat`), gameplay controlada completa (Profiler `Y`, movimentação, escalada `A`, hack `X`, corredor do estádio após Maurice):

| Build | Driver | FPS médio | 1% low | Máx FPS | GPU | RSS máx | SoC | Status |
|---|---|---:|---:|---:|---:|---:|---:|---|
| `v0.3-dev` (`54d79339`) | `Turnip Gen8 V39-patched` | **52,39** | **40,96** | **63,94** | 48,2% | 2.158 MB | 54 °C | **Jogável**, superexposição e colisões de VS corrigidas; artefato localizado de bloom/reflexo verde no chão molhado do estádio |
| `v0.3-dev` (`54d79339`) | Qualcomm System Gen8 | — | — | — | — | 3.195 MB | — | Crash durante compilação de pipelines no boot (`t=25s`) |
| `v0.3-dev` (`54d79339`) | `Turnip Gen8 V39` (sem patch) | — | — | — | — | 3.209 MB | — | Crash no boot (`t=5s`) |

**Conclusão Watch Dogs no Odin 3:** O único driver estável no Adreno 830 é o **`Turnip Gen8 V39-patched`**. Ver relatório detalhado em [watch-dogs.md](../watch-dogs.md).

### Assassin's Creed IV: Black Flag (`0005000010138b00`) — Prioridade Ubisoft
Save real da primeira ilha (`ASSASSINSCREED4SAVEGAME0.SAV`), validado na exploração da enseada/naufrágio e em **4 travessias consecutivas da ponte de madeira** onde ocorria o apagão (~40% antes dos fixes):

| Cena | Driver | FPS médio | 1% low | Máx FPS | GPU | RSS máx | Apagão |
|---|---|---:|---:|---:|---:|---:|---|
| Enseada + naufrágio (`130–240s`) | `Turnip Gen8 V39-patched` | **59,80** | **55,95** | 62,93 | 53,4% | 1.736 MB | Nenhum |
| Ponte + selva #1 (`95–205s`) | `Turnip Gen8 V39-patched` | **58,87** | 49,95 | 63,94 | 51,1% | 1.793 MB | Nenhum |
| Ponte + selva #2 (`95–205s`) | `Turnip Gen8 V39-patched` | **59,58** | **55,94** | 62,91 | 50,0% | 1.763 MB | Nenhum |
| Ponte + selva #3 (`95–205s`) | `Turnip Gen8 V39-patched` | **59,74** | **55,94** | 63,94 | 50,3% | 1.757 MB | Nenhum |
| Ponte + selva #4 (`95–205s`) | Qualcomm System Gen8 | **59,58** | **55,94** | 62,94 | 50,0% | 1.763 MB | Nenhum |
| Ponte + selva #5 (`95–205s`, `0d665ab9`) | Qualcomm System Gen8 | **59,4** | **50,7** | — | 50,0% | — | Nenhum (`0` quadros >50 ms, pior `26 ms`) |

**Conclusão AC IV no Odin 3:** **60 FPS estáveis** (~50% GPU, ~1,76 GB RAM, 45–55 °C) com **0/5 apagões** na travessia da ponte (tanto em Turnip Gen8 quanto no Qualcomm System), revalidado após `0d665ab9`.

### Assassin's Creed III (`0005000010106b00`) — Prioridade Ubisoft (`0d665ab9`)
Save real da floresta (`ASSASSINSCREED3SAVEGAME0.SAV`), gameplay controlada de 4,5 min (`ac3_sunlit_play`, janela `155–255s`, andando pela floresta e girando a câmera):

| Build | Driver | FPS médio | 1% low | Pior Frametime | Quadros >50 ms | GPU | Carcaça | Status |
|---|---|---:|---:|---:|---:|---:|---:|---|
| `v0.3-dev` (`0d665ab9`) | **Qualcomm System Gen8** | **60,1** | **53,1** | **25 ms** | **0** | **44%** | 47 °C | **60 FPS cravados**, terreno/ragdoll 100% íntegros, zero apagão |
| `v0.3-dev` (`0d665ab9`) | **`Turnip Gen8 V39-patched`** *(cache frio)* | **56,4** | **40,0** | **31 ms** | **0** | **54%** | 46 °C | Picos de **`60 FPS / 16,6 ms`** mesmo compilando `698` shaders, visual perfeito (`screenshots/ac3/odin3_ac3_turnip_260s_60fps.png`) |

**Conclusão AC III no Odin 3:** **100% corrigido e validado** (`01d39116` + `0d665ab9`) — zero rochas azuis, zero explosão de ragdoll e zero apagão em ambos os drivers, rodando a 60 FPS no Snapdragon 8 Elite. Cópia temporária `AC3_tmp.wua` (20 GB) removida após validação (`20 GB` livres restaurados).

## Melhor Driver Recomendado
- **`Turnip Gen8 V39-patched` (`StevenMXZ`)**: superior em desempenho (`+17,1%` no BotW 1080p), consumo de memória (`-278 MB` no BotW, `-1 GB` vs crash no Watch Dogs) e compatibilidade (único driver que abre e roda Watch Dogs sem crash no boot).
- Evitar `Turnip Gen8 V39` sem patch (crash imediato em jogos pesados como Watch Dogs) e usar o driver do sistema Qualcomm apenas como fallback pontual se um título específico apresentar regressão visual no Turnip.
