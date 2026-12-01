# Auditoria e Correções do Launcher em Modo Vertical (Retrato) e 1:1

**Aparelhos auditados:**
- **Xiaomi Mi A3** — Tela `720×1560` (retrato e paisagem; `override density 224` -> `514×1114 dp`, sistema Android em modo claro)
- **Anbernic RG Cube** — Tela quadrada 1:1 `720×720` (`213 dpi` -> `540×540 dp`, controle integrado com barra de legenda inferior)

**Telas percorridas na auditoria:**
Biblioteca (Carrossel, Grade, Lista, Busca, Ordenação, Menu "Mais" / ActionSheet, Configurações do jogo / Perfil), Configurações gerais, Pastas de jogos, Gerenciador de títulos, Pasta de dados, Contas, Configuração inicial (Welcome), Gráficos, Drivers (Adreno e Mali), Graphic packs, Geração de quadros, Controles na tela, Teclas de atalho, Áudio, Aparência (Sólido, Liquid Glass, Material You, seletores de tema, cor e papel de parede), Sobreposição (HUD), Dispositivos USB emulados, Sobre o Fractal e Menu lateral em jogo.

**Screenshots salvos:**
- Antes: `relatorios/screenshots/launcher_antes/{mia3_portrait,mia3_landscape,rgcube_1x1}/`
- Depois: `relatorios/screenshots/launcher_depois/{mia3_portrait,mia3_landscape,rgcube_1x1}/`

---

## Problemas encontrados e corrigidos

### 1. Ícones da barra de status invisíveis (preto sobre fundo escuro)
- **Sintoma:** Quando o Android do aparelho está em tema claro (caso do Mi A3), `res/values/themes.xml` definia `android:windowLightStatusBar = ?attr/isLightTheme`. Com isso, todos os temas escuros do Fractal (Sólido, Liquid Glass, Desfoque, Synthwave) e o fundo escuro desfocado do Carrossel no tema Material You claro ficavam com relógio, Wi-Fi e bateria em **preto sobre fundo escuro** (praticamente ilegíveis).
- **Correção:** Adicionado `SyncSystemBars` em `ActivityContent.kt` usando `WindowCompat.getInsetsController` para sincronizar `isAppearanceLightStatusBars` e `isAppearanceLightNavigationBars` com o tema ativo do Fractal (`!tokens.isDark`), com override em `LibraryScreen.kt` mantendo ícones claros sempre que o fundo escuro desfocado do Carrossel estiver ativo.
- **Evidência:** `launcher_antes/mia3_portrait/01_home_carousel.png` vs `launcher_depois/mia3_portrait/01b_home_carousel_centered.png` e `32b_home_material_you_carousel_fixed.png`.

### 2. Carrossel cortando botões de ação na tela 1:1 (RG Cube) e mal centralizado em retrato alto (Mi A3)
- **Sintoma:**
  - No **RG Cube (`720×720`, 1:1)**, `LibraryCarousel` calculava o tamanho da capa apenas pela largura (`maxWidth * 0.68f`, mínimo `230 dp` até `280 dp`), ignorando a altura útil (`~445 dp`). Com isso, os botões **Jogar**, **Configurar jogo** e **Mais (`...`)** ficavam completamente cortados fora da tela.
  - No **Mi A3 em retrato (`720×1560`)**, todo o bloco do carrossel ficava colado na metade superior, deixando ~45% da tela vazia abaixo.
- **Correção:** Em `LibraryViews.kt`, o tamanho da capa no modo retrato/1:1 agora respeita simultaneamente a largura e a altura útil (`minOf(byWidth, byHeight)` com modo compacto para `availHeight < 560.dp`), garantindo que capa, título, chips e todos os botões caibam juntos no RG Cube 1:1. Em telas altas em retrato, o conteúdo usa `heightIn(min = availHeight)` com `Arrangement.Center`, centralizando o conjunto verticalmente sem quebrar a rolagem.
- **Evidência:** `launcher_antes/rgcube_1x1/02_home_carousel.png` vs `launcher_depois/rgcube_1x1/02_home_carousel.png`; `launcher_antes/mia3_portrait/01_home_carousel.png` vs `launcher_depois/mia3_portrait/01b_home_carousel_centered.png`.

### 3. Material You (`NavStyle.RAIL`) espremendo a biblioteca em retrato e chip ilegível no Carrossel
- **Sintoma:**
  - No tema **Material You**, a barra lateral vertical (`88 dp`) permanecia ativa em retrato, reduzindo a largura útil da tela e truncando títulos na Grade (`Shovel Knight: Treasu...`, `SUPER MARIO 3D WOR...`).
  - O chip `StatusChip(highlight = true)` (`Configuração própria`) usava `colors.accent.copy(alpha = 0.22f)` sobre o fundo escuro do Carrossel, deixando texto azul escuro quase ilegível no Material You claro.
- **Correção:**
  - Em `LibraryScreen.kt`, `NavStyle.RAIL` agora adapta automaticamente para `NavStyle.TOP_BAR` quando `maxWidth < 600.dp` (celulares em retrato e telas 1:1), mantendo o rail lateral em paisagem/tablets (`>= 600.dp`). Sobre o fundo escuro do Carrossel em tema claro, a barra superior usa cápsula clara translúcida para alto contraste.
  - Em `Components.kt`, `StatusChip(highlight = true)` passou a usar `colors.selected`, garantindo contraste nítido em temas claros e escuros.
- **Evidência:** `launcher_antes/mia3_portrait/32_home_material_you_rail_carousel.png` e `33_home_material_you_rail_grid.png` vs `launcher_depois/mia3_portrait/32b_home_material_you_carousel_fixed.png` e `33_home_material_you_grid.png`.

### 4. Barra flutuante (`Liquid Glass`) encostando nas bordas ao abrir Busca
- **Sintoma:** Ao abrir a busca em retrato no tema Liquid Glass (`NavStyle.FLOATING_PILL`), a cápsula tocava as bordas esquerda e direita da tela sem margem.
- **Correção:** Adicionado `padding(horizontal = 12.dp)` ao contêiner do `FLOATING_PILL` em `LibraryScreen.kt`.
- **Evidência:** `launcher_antes/mia3_portrait/31_home_liquid_glass_search.png` vs `launcher_depois/mia3_portrait/31_home_liquid_glass_search.png`.

### 5. Barra de navegação por gestos cobrindo o último item em Configurações
- **Sintoma:** Em celulares com navegação por gestos (sem barra de controle), o último item de `FractalScreen` (`Sobre o Fractal`, último controle de `Aparência`, etc.) ficava atrás da barra branca de gestos.
- **Correção:** Adicionado `windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))` ao conteúdo rolável de `FractalScreen.kt` e `LibraryScreen.kt` (compatível com `ButtonLegendHost`, que consome o inset inferior quando a barra de controle está visível).
- **Evidência:** `launcher_antes/mia3_portrait/08b_settings_home_bottom.png` vs `launcher_depois/mia3_portrait/08b_settings_home_bottom.png`.

### 6. Menu "Mais" (`ActionSheet`) colado nas bordas em tela 1:1 (RG Cube)
- **Sintoma:** No RG Cube (`720×720`), o menu de 9 opções do jogo encostava na barra de status e rolava o título junto com os botões.
- **Correção:** Em `LibraryScreen.kt`, o título do `ActionSheet` agora fica fixo no topo separado por um divisor sutil acima da lista rolável, com margem vertical externa (`12 dp`) e espaçamento interno otimizado.
- **Evidência:** `launcher_antes/rgcube_1x1/06_game_more_menu.png` vs `launcher_depois/rgcube_1x1/06_game_more_menu.png`.

### 7. Títulos cortados à esquerda no Gerenciador de Títulos
- **Sintoma:** O modificador `.padding(horizontal = 4.dp).basicMarquee(...).weight(1.0f)` em `TitleManagerScreen.kt` cortava as primeiras letras de nomes longos à esquerda (`dventure Time...`, `iana Sisters...`, `ung Fu Panda...`).
- **Correção:** Substituído por `.weight(1.0f).padding(horizontal = 8.dp, vertical = 4.dp)` com `maxLines = 2` e `TextOverflow.Ellipsis`, exibindo os nomes completos com clareza.
- **Evidência:** `launcher_antes/mia3_portrait/11_settings_title_manager.png` vs `launcher_depois/mia3_portrait/11_settings_title_manager.png`.

### 8. Card da GPU Mali/Xclipse espremido na tela de Drivers
- **Sintoma:** Os chips `Experimental` e `Mali-G57` na mesma linha horizontal do texto espremiam a descrição da GPU em 4 linhas estreitas em telas 1:1 e retrato.
- **Correção:** Em `DriversScreen.kt`, para `maxWidth < 560.dp`, os chips passam a aparecer em `FlowRow` logo abaixo da descrição da GPU, e `DriverRow` usa `heightIn(min = 60.dp)`.
- **Evidência:** `launcher_antes/rgcube_1x1/16_settings_drivers_mali.png` vs `launcher_depois/rgcube_1x1/16_settings_drivers_mali.png`.

### 9. Nomes truncados no seletor de Papel de Parede
- **Sintoma:** `WallpaperPicker` forçava no mínimo 3–4 colunas mesmo em telas estreitas, truncando quase todos os nomes (`Facetas: nanq...`, `Facetas: mage...`).
- **Correção:** Em `AppearancePickers.kt`, ajustado cálculo de colunas para `(maxWidth / 128.dp).toInt().coerceIn(2, 6)` e `maxLines = 2` no nome do papel de parede.
- **Evidência:** `launcher_antes/mia3_portrait/23_settings_appearance.png` vs `launcher_depois/mia3_portrait/23_settings_appearance.png`.

---

## Status

- **Commit:** aplicado na branch `run/2026-12-01`
- **Paisagem (regressão):** verificado em `launcher_depois/mia3_landscape/01_home_carousel.png` — zero regressões; barra de status e margem inferior também melhoraram na paisagem.
- **Conferência adicional nos 2 consoles de alta resolução (01/12/2026 18:00 WET, após desbloqueio):**
  - **AYN Odin 3 (`1920×1080` horizontal / paisagem):** barra superior completa, estado vazio centralizado e tela de Configurações em grade de 2 colunas com foco do controle (`A Selecionar / B Voltar`) sem cortes ou sobreposições (`screenshots/launcher/odin3_launcher_landscape.png`, `screenshots/launcher/odin3_settings_landscape.png`).
  - **POCO X6 Pro (`1220×2712` vertical / retrato):** lista de biblioteca com 25 jogos, ícones, região/versão/DLC, tempo de jogo, barra de ferramentas compacta e menu de Configurações em coluna única totalmente legíveis e sem cortes (`screenshots/launcher/pocox6_launcher_portrait.png`, `screenshots/launcher/pocox6_settings_portrait.png`).
- **Status final:** **100% validado nos 4 formatos de tela** (Mi A3 retrato pequeno `720×1560`, RG Cube 1:1 `720×720`, POCO X6 Pro retrato alto `1220×2712` e AYN Odin 3 paisagem `1920×1080`).
