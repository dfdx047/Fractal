# Bugs Pendentes e Limitações Conhecidas — Fractal v0.3-dev

**Última atualização:** 2026-12-01 22:10 WET (branch `run/2026-12-01`, HEAD `0d665ab9`)

---

## 1. Limitações Remanescentes em Jogos Prioritários (Ubisoft)

*(Nota: **Assassin's Creed III** foi 100% resolvido em causa raiz pelo commit `0d665ab9` em `IMLRegisterAllocatorRanges.cpp` — ver [assassins-creed-3.md](assassins-creed-3.md); **Assassin's Creed IV: Black Flag** validado com 0/4 apagões a ~60 FPS no Odin 3.)*

### 1.1. *Watch Dogs* (`0005000010142000`) — Artefato Localizado de Bloom/Reflexo Verde no Piso Molhado
- **Aparelho / Driver:** AYN Odin 3 (Adreno 830), `Turnip Gen8 V39-patched`.
- **Status geral:** **Jogável a `52,39 FPS`** (`1% low 40,96`, superexposição e colisões de VS corrigidas em `0dd9c5ba`).
- **Limitação visual remanescente:** artefato localizado de bloom/reflexo verde no piso molhado/meio-fio do estádio (ver [watch-dogs.md](watch-dogs.md)).
- **Limitação de drivers no Adreno 830:** Qualcomm System Gen8 (`t=25s`) e `Turnip Gen8 V39` sem patch (`t=5s`) fecham no boot por estouro de memória do compilador de pipelines (`~3,2 GB` RSS). Usar exclusivamente **`Turnip Gen8 V39-patched`**.

---

## 2. Bugs Visuais e de Driver Identificados em Testes Reais

### 2.1. *The Legend of Zelda: The Wind Waker HD* — Tela 3D Vermelha Sólida no Driver Mali Proprietário (`r40p0`)
- **Aparelho / Driver:** Anbernic RG Cube (Mali-G57 MC4 / Unisoc T820), driver nativo `v1.r40p0`.
- **Sintoma:** toda a cena 3D (ilha, oceano, Link) renderiza em **vermelho sólido**, restando apenas caixas de diálogo 2D (`relatorios/screenshots/drivers_mali/wwhd_mali_system_red.png`, `11,99 FPS`).
- **Workaround comprovado (100% funcional):** trocar para **`PanVK-FristOneRR-V.3.7.0`** (Mesa 27.0.0-devel). Corrige 100% o visual e eleva para `15,08 FPS` em 1080p (**+25,8%**) e **`21,58 FPS` média / `30,95 FPS` máx** em `640×360` (**+80,0%**).

### 2.2. *The Binding of Isaac: Rebirth* — Piso da Sala Ausente/Parcial (Bug de Núcleo em Adreno e Mali)
- **Aparelhos / Drivers:** Xiaomi Mi A3 (Adreno 610 / `Turnip Purple T30`, `12,14 FPS`) e POCO X6 Pro (Mali-G615 / System Mali `r44p1`, `56,1 FPS`, `0` >50 ms).
- **Diagnóstico (`readback_dump=1`):** as paredes da sala (`15629800`, `1024×468`), personagens, lágrimas, portas e HUD renderizam normalmente, mas o FBO de piso da sala (`15429800`, `1024×468`) sai vazio (0 ou apenas 1 de 4 quadrantes preenchidos) independentemente de `AsyncCompile` (`true`/`false`) e de `Singlecore`/`Multicore`.

### 2.3. *Splinter Cell: Blacklist* (`000500001010e300`) — Crash Intermitente de Heap no Guest + Geometria de Missão (Problema Conhecido do Cemu)
- **Aparelho / Driver:** POCO X6 Pro (`0d665ab9`, System Mali `r44p1`), cena `scb_fl`.
- **Sintoma:** na rodada #1, `OSSched[core=1]` falhou aos `126s` com `SIGSEGV` (`fault addr 0x6e633d2769`) ao ler o ponteiro de freelist em `0x34f5dffc` sobrescrito por ASCII `"c='i"`; na rodada #2, completou todos os `301s` a **`29,5 FPS`** (`30 FPS` estáveis) sem crash — confirmando corrupção intermitente de memória do guest já observada historicamente em `fec3837f` / Cemu upstream (somada ao bug conhecido de cidade invisível em missões).

### 2.4. Drivers Incompatíveis / Instáveis Documentados
- **`malisx2 0.4.0` (`v1.r44p1-malisx2`) no RG Cube:** menus a 60 FPS, mas **trava (`0,00 FPS` / `0 draws`)** ao carregar combate 3D (*Injustice: Gods Among Us*).
- **`Mesa-PanVK-26.3.0-devel-795ca7ff` no RG Cube (Unisoc T820):** falha antes do boot (`vkCreateSwapchainKHR failed: -1000072003`; isolamento de namespace Android `rc=-95` no `u_gralloc`, mesmo com `PANVK_MAPPER_NAMES=arm`). Usar `PanVK-FristOneRR-V.3.7.0`.
- **`Turnip Purple EOL 24.3.4` no Xiaomi Mi A3 (Android 17):** incompatível (`No physical GPU could be found`).
- **`Turnip Purple T19` no Xiaomi Mi A3:** 23,8% mais lento que Turnip T30 e causa **hard reboot** conhecido em *Mario Kart 8*. Não utilizar.
- **Qualcomm System Gen8 e `Turnip Gen8 V39` (sem patch) no AYN Odin 3:** crash no boot em *Watch Dogs* (`~3,2 GB` RSS); em *BotW 1080p*, Qualcomm System é `14,6%` mais lento e consome `+278 MB` de RAM vs `Turnip Gen8 V39-patched`.
- **Drivers PanVK (`faux123 v1.1.7`, `JimVulkan`, `Reborn`) no POCO X6 Pro (Mali-G615 MC6):** em `v0.3-dev`, ficam de `-22%` a `-50%` abaixo do driver nativo MediaTek `r44p1` e o `PanVK faux123 v1.1.7` produz **cubos verdes brilhantes** em *Breath of the Wild* (`screenshots/drivers_mali/pocox6_botw_panvk_faux_glitches.png`). Usar o driver nativo MediaTek `r44p1`.

---

## 3. Limitações de Hardware (Xiaomi Mi A3 — SD665 / Adreno 610 / 4 GB RAM)
- **Fillrate e largura de banda do Adreno 610:** jogos 2D/3D em 1080p nativo sem Graphic Pack de resolução (*Teslagrad* `4,81 FPS`, *Terraria* `6,25 FPS`, *DuckTales Remastered* `11,78 FPS`) saturam a GPU. Com pack `320×180`, *Shovel Knight* atinge `60,00 FPS` (+171,6%) e *DuckTales Remastered* sobe para `50,66 FPS` (+330,1%).
- **Emulação dupla de CPU em *NES Remix Pack*:** emulação de NES por software dentro do PowerPC (`203%` CPU), resultando em `9,12 FPS` no SD665.
- **Teto de RAM de 4 GB:** jogos Nintendo de `1,3–1,45 GB` RSS (*SM3DW*, *NSMBU*) atingem `85–88%` da RAM total sem crash OOM, mas exigem aplicativos em segundo plano fechados.
