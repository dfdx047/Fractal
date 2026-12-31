<p align="center">
  <a href="README.md">English</a> · <b>Português (Brasil)</b> · <a href="README.es.md">Español</a>
</p>

<p align="center">
  <img src="docs/images/icon.png" alt="Ícone do Fractal" width="128" height="128">
</p>

<h1 align="center">Fractal</h1>

<p align="center">
  <b>Emulação de Wii U feita para portáteis e celulares Android.</b><br>
  Um fork do Cemu ajustado para GPUs Adreno e Mali, com uma interface nova pensada para controle.
</p>

<p align="center">
  <a href="https://github.com/dfdx047/Fractal/releases"><img alt="Downloads" src="https://img.shields.io/github/downloads/dfdx047/Fractal/total?style=flat-square&color=FF2D95&label=downloads"></a>
  <a href="https://github.com/dfdx047/Fractal/releases"><img alt="Última versão" src="https://img.shields.io/github/v/release/dfdx047/Fractal?include_prereleases&style=flat-square&label=vers%C3%A3o&color=8A5CF6"></a>
  <a href="#requisitos"><img alt="Android 11+" src="https://img.shields.io/badge/Android-11%2B-3DDC84?style=flat-square&logo=android&logoColor=white"></a>
  <a href="#requisitos"><img alt="ABI arm64-v8a" src="https://img.shields.io/badge/ABI-arm64--v8a-555555?style=flat-square"></a>
  <a href="#requisitos"><img alt="Vulkan 1.1+" src="https://img.shields.io/badge/Vulkan-1.1%2B-AC162C?style=flat-square&logo=vulkan&logoColor=white"></a>
  <a href="LICENSE.txt"><img alt="Licença MPL-2.0" src="https://img.shields.io/badge/licen%C3%A7a-MPL--2.0-orange?style=flat-square"></a>
  <a href="docs/ROADMAP.pt-BR.md"><img alt="Status: beta pública" src="https://img.shields.io/badge/status-beta%20p%C3%BAblica-FF2D95?style=flat-square"></a>
</p>

> [!WARNING]
> **O Fractal está em beta pública (v0.3-beta).** Muitos jogos rodam, muitos ainda não, e o mesmo jogo pode se
> comportar de um jeito diferente em outro aparelho ou driver de GPU. Faça backup dos seus saves e
> [conte o que encontrar](#como-reportar-bugs).

## Conteúdo

- [Destaques](#destaques)
- [Capturas de tela](#capturas-de-tela)
- [Requisitos](#requisitos)
- [Instalação](#instalação)
- [Primeiros passos](#primeiros-passos)
- [Drivers de GPU](#drivers-de-gpu)
- [Geração de quadros](#geração-de-quadros)
- [Segunda tela (GamePad)](#segunda-tela-gamepad)
- [Desempenho](#desempenho)
- [Problemas conhecidos](#problemas-conhecidos)
- [Controles](#controles)
- [O que o Fractal corrige](#o-que-o-fractal-corrige)
- [Como reportar bugs](#como-reportar-bugs)
- [Roadmap e changelog](#roadmap-e-changelog)
- [Como compilar](#como-compilar)
- [Créditos](#créditos)
- [Licença](#licença)

## Destaques

- **Feito para portáteis e celulares.** Toda tela funciona com controle, com legenda de botões de uma linha e layouts
  adaptativos que cabem em portáteis na horizontal (Retroid Pocket, Anbernic, AYN), telas quadradas 1:1 (RG Cube) e
  celulares na vertical.
- **Cinco temas e carrossel personalizável:** Solid, Liquid Glass, Blur, Material You e Synthwave, com papéis de parede
  estáticos ou animados (ou imagem sua), animação de abertura por tema, música e sons do menu (ou áudios seus), e um
  carrossel 3D fosco inspirado no Xbox 360 com **6 estilos de capa selecionáveis** e controle da **arte ao fundo**.
- **Uma biblioteca de verdade:** grade, carrossel ou lista; tempo de jogo, última vez jogado, favoritos e ordenação;
  configurações por jogo com **Resolução e FPS** dos graphic packs da comunidade; **caches de shaders da comunidade**
  (download e envio anônimo); **pasta de dados** personalizável (memória interna ou cartão SD); instalador de mods por
  `.zip` ou pasta; exportar/importar save e cache de shaders.
- **Menu no jogo e HUD de desempenho:** ative **graphic packs e cheats** com o jogo rodando, edite as configurações do
  jogo com **Reiniciar o jogo** e ligue o **HUD de desempenho** no estilo do tema (FPS, frame time, uso de CPU/GPU,
  temperaturas, RAM, bateria e consumo — com leitura de carga via sysfs KGSL na Adreno).
- **Drivers de GPU com um toque:** catálogo de builds do Turnip para Adreno (incluindo variantes Samsung OneUI),
  drivers RADV customizados para **Samsung Xclipse (Exynos)** e drivers experimentais para Mali (PanVK / malisx2), no
  geral ou por jogo, com volta automática ao driver do sistema e correções para PowerVR BXM-8-256.
- **GamePad na segunda tela:** em portáteis de duas telas (AYN Thor) ou monitor externo USB-C, o GamePad vai para o
  outro display com suporte a toque, escala e tamanho ajustáveis no menu do jogo e montagem sem travamentos.
- **Geração de quadros (Lossless Scaling) e upscaling:** com o **seu** `Lossless.dll`, multiplica os quadros (2x, 3x, 4x)
  ou completa até 60, 90 ou 120 FPS (pedindo a maior taxa de atualização da tela), além de AMD FSR 1 e Snapdragon GSR
  com nitidez RCAS.
- **Otimizado para GPUs móveis e ARM64:** otimizações Vulkan para Mali CSF/TBDR e Mesa Turnip (command buffer de
  prólogo, barreiras fragment-only, `depth_store_none`, BC1–BC3 → ASTC 4x4, cópias de streamout adiadas), aceleração
  ARMv8 AES/CRC32C/NEON, modo **Economizar bateria** (inclusive evitando núcleos prime em SoCs all-big como Snapdragon 8
  Elite) e recompilador PowerPC → ARM64 otimizado.
- **Controles na tela e controles físicos:** multitoque e deslize entre botões corrigidos, perfis, macros, turbo,
  alternância e atalhos; mapeamento automático de controles físicos; tipo de controle por jogo; calibração de giroscópio.
- **Atualizador automático e relatório de depuração:** verifique e instale novas versões direto no app e envie o
  `debug_report.zip` oferecido automaticamente após qualquer crash.
- **English, Português (Brasil) e Español**, escolhidos pelo idioma do aparelho na primeira abertura.

## Capturas de tela

**Novidades da v0.3-beta (interface e menus)**

<table>
  <tr>
    <td align="center"><img src="docs/images/screens/carousel-frosted-3d.png" alt="Carrossel 3D com vidro fosco" width="400"><br><sub>Carrossel 3D fosco</sub></td>
    <td align="center"><img src="docs/images/screens/appearance-carousel-styles.png" alt="Estilos selecionáveis do carrossel" width="400"><br><sub>Estilos das capas no carrossel</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/screens/settings-v03.png" alt="Configurações renovadas com atualizador" width="400"><br><sub>Configurações e atualizador</sub></td>
    <td align="center"><img src="docs/images/screens/about-fractal.png" alt="Nova aba Sobre o Fractal" width="400"><br><sub>Sobre o Fractal e links oficiais</sub></td>
  </tr>
  <tr>
    <td align="center" colspan="2"><img src="docs/images/screens/launcher-portrait.png" alt="Launcher responsivo em modo retrato" width="240"><br><sub>Launcher em retrato</sub></td>
  </tr>
</table>

**Temas**

<table>
  <tr>
    <td align="center"><img src="docs/images/screens/theme-solid.png" alt="Tema Solid, biblioteca em grade" width="400"><br><sub>Solid</sub></td>
    <td align="center"><img src="docs/images/screens/theme-liquid-glass.png" alt="Tema Liquid Glass, biblioteca em carrossel" width="400"><br><sub>Liquid Glass</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/screens/theme-blur.png" alt="Tema Blur, biblioteca em lista" width="400"><br><sub>Blur</sub></td>
    <td align="center"><img src="docs/images/screens/theme-material-you.png" alt="Tema Material You, biblioteca em grade" width="400"><br><sub>Material You</sub></td>
  </tr>
  <tr>
    <td align="center" colspan="2"><img src="docs/images/screens/theme-synthwave.png" alt="Tema Synthwave, biblioteca em carrossel" width="400"><br><sub>Synthwave</sub></td>
  </tr>
</table>

**Interface**

<table>
  <tr>
    <td align="center"><img src="docs/images/screens/welcome-setup.png" alt="Configuração inicial" width="400"><br><sub>Configuração inicial</sub></td>
    <td align="center"><img src="docs/images/screens/game-settings.png" alt="Configurações por jogo" width="400"><br><sub>Configurações por jogo</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/screens/drivers.png" alt="Página de drivers de GPU" width="400"><br><sub>Drivers de GPU</sub></td>
    <td align="center"><img src="docs/images/screens/settings.png" alt="Tela de configurações" width="400"><br><sub>Configurações</sub></td>
  </tr>
  <tr>
    <td align="center" colspan="2"><img src="docs/images/screens/ingame-menu.png" alt="Menu lateral no jogo" width="400"><br><sub>Menu no jogo</sub></td>
  </tr>
</table>

**Controles**

<table>
  <tr>
    <td align="center"><img src="docs/images/screens/controls-overlay.png" alt="Controles na tela durante o jogo" width="400"><br><sub>Controles na tela</sub></td>
    <td align="center"><img src="docs/images/screens/controls-edit.png" alt="Modo de edição dos controles na tela" width="400"><br><sub>Modo de edição</sub></td>
  </tr>
  <tr>
    <td align="center" colspan="2"><img src="docs/images/screens/controls-mapping.png" alt="Mapeamento de controle físico" width="400"><br><sub>Mapeamento de controle</sub></td>
  </tr>
</table>

## Requisitos

| | Mínimo | Observações |
|---|---|---|
| Android | **11** (API 30) | |
| CPU | **ARM 64 bits (arm64-v8a)** | Não há builds de 32 bits nem x86. |
| GPU | **Vulkan 1.1** | Adreno 6xx/7xx é o alvo principal. Mali funciona, com mais problemas (veja [Drivers de GPU](#drivers-de-gpu)). |
| RAM | Sem mínimo fixo | Testado com até 4 GB (Mi A3). Aparelhos com menos de 6 GB compilam shaders em uma thread só. |
| Armazenamento | Espaço para os jogos e os caches de shaders | |

O Fractal é desenvolvido e testado em:

- **Retroid Pocket 5**: Snapdragon 865, Adreno 650, Android 13
- **POCO X6 Pro**: Dimensity 8300-Ultra, Mali-G615 MC6, Android 16
- **Anbernic RG Cube**: Unisoc T820, Mali-G57 MC4, Android 13
- **Xiaomi Mi A3**: Snapdragon 665, Adreno 610 (referência de celular de entrada)
- **AYN Odin 2 Mini**: Snapdragon 8 Gen 2, Adreno 740, Android 13
- **AYN Odin 3**: Snapdragon 8 Elite, Adreno 830, Android 15
- **AYN Thor**: Snapdragon 8 Gen 2, Adreno 740, Android 13, duas telas (GamePad na tela de baixo)

Emular o Wii U é pesado. Espere velocidade cheia nos jogos mais leves em aparelhos da classe do Snapdragon 865 e
taxas de quadros menores nos mais pesados (Breath of the Wild, Xenoblade Chronicles X). GPUs mais fracas, em especial
as Mali, vão rodar mais devagar.

## Instalação

1. Baixe o APK na página de [Releases](https://github.com/dfdx047/Fractal/releases).
2. Abra o arquivo no aparelho e permita a instalação de apps dessa origem quando o Android pedir.
3. Abra o **Fractal**. A configuração inicial passa por idioma, tema, papel de parede, pasta de jogos, chaves, graphic
   packs e driver de GPU. Dá para pular qualquer passo e reabrir depois em **Opções › Configuração inicial**.

O Fractal é instalado como um app separado (`dev.dfd.fractal`) e não mexe em outras versões do Cemu que você tenha.

## Primeiros passos

### Seus jogos

O Fractal **não** inclui nem baixa jogos, chaves ou firmware. Use cópias dos jogos que você tem, feitas do seu próprio
console e dos seus discos. Não peça nem compartilhe arquivos protegidos por direitos autorais neste repositório.

- Escolha a pasta dos jogos na configuração inicial ou em **Opções › Pastas de jogos**. O Fractal também procura nas
  pastas dentro dela.
- Formatos aceitos: **.wua**, **.wux**, **.wud**, **.iso** e **.rpx** (e pastas com `code/content/meta`).
- **Jogos descriptografados** (.wua, ou pastas `code/content/meta`) funcionam **sem chaves**.
- **Jogos criptografados** (.wud, .wux) precisam de um `keys.txt` com a chave de disco de cada jogo na pasta do Fractal.
- Atualizações e DLC: use um .wua que já as contenha, ou instale pelo **Opções › Gerenciador de títulos**. O
  gerenciador também converte conteúdo instalado para .wua.
- Recursos online precisam do `otp.bin` e do `seeprom.bin` tirados do **seu** console.

O menu **Opções** fica na barra superior da biblioteca (ou no **Start** do controle). A pasta do Fractal é
`Android/data/dev.dfd.fractal/files`; **Opções › Abrir pasta do Fractal** abre ela num gerenciador de arquivos.

### Graphic packs

Os graphic packs da comunidade trazem opções de resolução e de taxa de quadros e corrigem problemas de alguns jogos.
Baixe na configuração inicial ou em **Opções › Graphic packs**; eles são muito recomendados. Algumas correções da
comunidade conferidas nos aparelhos de teste já vêm ligadas (por exemplo o Bloom Fix do Need for Speed: Most Wanted U)
e podem ser desligadas.

### Configurações por jogo

Aperte **Y** com um jogo selecionado (ou escolha **Editar perfil do jogo** no menu dele) para abrir as configurações
dele: Resolução e FPS, CPU, gráficos, driver de GPU, graphic packs, saves e cache de shaders. Um toque longo no jogo (ou
**Select**) abre o menu dele: exportar e importar save, exportar e importar cache de shaders, apagar caches de shaders,
criar atalho na tela inicial.

## Drivers de GPU

No Android o driver da GPU pesa tanto quanto o emulador. O Fractal deixa escolher um no geral ou um para cada jogo.

**Adreno (Snapdragon)**

- **Driver do sistema (Qualcomm):** funciona sem instalar nada. Alguns jogos esbarram em bugs do compilador de shaders
  dele; o Fractal contorna os que foram encontrados até agora.
- **Turnip (Mesa):** driver de código aberto, muitas vezes mais rápido e compatível. **Opções › Drivers** lista as
  builds por desenvolvedor (incluindo variantes Samsung OneUI Turnip) e instala com um toque. A série T do MrPurple666
  para Adreno 6xx/7xx aparece primeiro e é um bom ponto de partida.
- No Turnip o Fractal renderiza na memória do sistema por padrão (opção por jogo, desativada no perfil padrão de Mario
  Kart 8), o que evita travamentos de GPU vistos com a renderização em blocos, e ativa `sem_chain=0`,
  `depth_store_none=1` e `frag_only_barriers=1` por padrão.

**Samsung Xclipse (Exynos)**

- GPUs Exynos 2200/2400/2500 e 1480/1580 são detectadas e recebem drivers RADV customizados de cinco fontes (ainda
  não testado em hardware; volta automática para o driver do sistema se algum driver falhar).

**Mali**

- O driver do sistema é o padrão (com otimizações Mali CSF/TBDR e `copy_via_buffer=0`). Drivers customizados (builds do
  PanVK, incluindo o pacote universal do faux123, e o malisx2) podem ser instalados pela mesma página, mas são
  **experimentais**.

**Se um driver falhar** ao abrir um jogo, o Fractal roda o jogo no driver do sistema e, na abertura seguinte, volta
para o driver do sistema a configuração que escolheu aquele driver e explica o motivo. Trocar de driver apaga só o cache
de pipelines daquele driver; o seu cache de shaders fica.

Se um jogo aparecer com gráficos quebrados ou fechar sozinho, a primeira coisa a fazer é testar outro driver, e o
driver usado é a informação mais útil num relato de bug.

## Geração de quadros

A geração de quadros cria quadros intermediários entre os quadros do jogo, com os shaders do
[Lossless Scaling](https://store.steampowered.com/app/993090/Lossless_Scaling/) (portado do Cemu Plus, que veio do
lsfg-vk e do Eden). O Fractal **não** inclui nem baixa o Lossless Scaling: você importa o `Lossless.dll` da **sua**
cópia (fica na pasta de instalação dele no Windows). O arquivo só é lido, nunca executado.

1. Copie o `Lossless.dll` para o aparelho.
2. Importe em **Configurações › Gráficos › Geração de quadros** ou no **menu do jogo › Geração de quadros**. Ele vale
   para todos os jogos.
3. Ligue a geração de quadros e reabra o jogo (os recursos de Vulkan que ela usa são ativados quando o jogo abre).

Ajustes, todos também no menu do jogo e aplicados na hora:

- **Modo:** *multiplicador fixo* (2x, 3x ou 4x cada quadro) ou *adaptativo* (gera só o que falta para chegar a 60, 90 ou
  120 FPS).
- **Resolução da estimativa de movimento:** automática, 50 %, 75 % ou 100 %. Menor pesa menos na GPU.

Ela funciona só na tela da TV e força o VSync enquanto está ligada. Precisa de um driver com Vulkan memory model, float16
e null descriptors; o status no menu diz se o seu driver tem. O contador de FPS mostra os quadros
exibidos, o multiplicador e o FPS base do jogo. Exemplo: The Wind Waker HD no AYN Thor, 30 FPS base → 60 FPS com 2x.

Os quadros gerados não mudam a resposta dos controles nem a velocidade do jogo: um jogo a 20 FPS continua respondendo
como 20 FPS.

## Segunda tela (GamePad)

Com **Mostrar tela do GamePad** ligado no menu do jogo, o GamePad aparece:

- **na outra tela**, se houver uma (AYN Thor, monitor ou TV ligados por cabo). A opção **GamePad na segunda tela** aparece
  quando o Fractal acha esse display, e dá para desligá-la para ver o GamePad ao lado da TV;
- **ao lado da TV** na mesma tela, na posição escolhida em **Configurações › Configurações gerais**.

**Escala da tela do GamePad** (manter proporção ou esticar) e **Tamanho da tela do GamePad** (25 % a 100 %) ficam no
menu do jogo, e o toque acompanha a imagem. **Trocar TV e GamePad** coloca a imagem da TV na tela do GamePad e vice-versa.
As escolhas ficam salvas para os próximos jogos.

## Desempenho

Resultados validados em hardware real na **v0.3-beta** (roteiros de entrada repetidos, cache de shaders quente):

| Aparelho (GPU / Driver) | Jogo / Cena | v0.2-beta | v0.3-beta | Destaque |
|---|---|---:|---:|---|
| **AYN Odin 3** (`Adreno 830` / `Turnip Gen8`) | *Breath of the Wild* (`1080p` FPS++) | `54,56 FPS` | **`60,0 FPS`** | **+10,0%**, `0` >50 ms; com `Economizar bateria`: **`11,05–11,78 W` (-15,7% a -21,0%)** e `1% low 54,2 FPS` |
| **AYN Odin 3** (`Adreno 830`) | *AC IV: Black Flag* / *AC III* / *Watch Dogs* | Quebrados / apagões | **`59,8`** / **`60,1`** / **`52,4 FPS`** | Todos os 3 jogos da Ubisoft corrigidos (0/5 apagões na ponte em AC IV) |
| **Retroid Pocket 5** (`Adreno 650` / `PurpleVK 25.1`) | *Breath of the Wild* (`720p`) | `24,46 FPS` *(pré-`44640dad`)* | **`27,18 FPS`** | **+11,1% FPS** (`1% low 18,31 → 20,04`), **-71%** stalls de `vkQueueSubmit` na CPU |
| **POCO X6 Pro** (`Mali-G615` / `System r44p1`) | *Breath of the Wild* (`540p` FPS++) | `14,6 FPS` | **`27,8 FPS`** | **+90,4% FPS**, **-90,9%** engasgos >50 ms (`789 → 72`) |
| **POCO X6 Pro** (`Mali-G615` / `System r44p1`) | *Bayonetta 2* (`720p`) / *NFS MW U* (`900p`) | `40,8` / `25,9 FPS` | **`53,8`** / **`28,9 FPS`** | **+31,9%** / **+11,6%**, fim do crash de áudio aos 42 s em Bayonetta 2 |
| **Anbernic RG Cube** (`Mali-G57` / `System r40p0`) | *Darksiders II* / *Injustice* | `10,36` / `36,33 FPS` | **`15,1`** / **`41,0 FPS`** | **+45,8%** / **+12,9%**, `0` fallbacks JIT, `0` >50 ms em Injustice |
| **Xiaomi Mi A3** (`Adreno 610` / `Turnip T30`) | *Shovel Knight* (`180p`) / *DuckTales* (`180p`) | — / `11,78 FPS` | **`60,00`** / **`50,66 FPS`** | `0` fallbacks JIT em *SM3DW*; *DuckTales* **`4,3×`** mais rápido |

- **AYN Thor:** The Wind Waker HD a 30 FPS (o limite do jogo), 60 com geração de quadros 2x.
- **Varredura AAA no POCO X6 Pro (`v0.3-dev`):** *Batman: Arkham City* (`56,5 FPS`), *CoD: Black Ops II* (`46,3 FPS`), *FIFA 13* (`45,3 FPS`), *ZombiU* (`30,1 FPS`), *Resident Evil Revelations* (`29,9 FPS`), *Deus Ex HR* (`29,9 FPS`), *LEGO Batman 3* (`29,6 FPS`), *Darksiders Warmastered* (`28,7 FPS`).

## Problemas conhecidos

- **Watch Dogs:** brilho verde localizado no piso molhado do estádio; no Adreno 830, o driver Qualcomm System Gen8 e o Turnip Gen8 V39 sem patch estouram a memória do compilador no boot (~3,2 GB RSS — use o Turnip Gen8 com patch); no RG Cube (Mali-G57) trava compilando os shaders de streamout enormes.
- **The Binding of Isaac: Rebirth (USA):** o FBO do piso da sala sai vazio ou parcial (0 ou 1 de 4 quadrantes) tanto na Adreno quanto na Mali (áudio e jogo rodam sem crash).
- **Splinter Cell: Blacklist:** nas missões só o céu e o chão são desenhados (mesmo problema do Cemu oficial); corrupção intermitente de heap do guest vista em 1 de 2 execuções no POCO.
- **The Legend of Zelda: The Wind Waker HD no RG Cube (Mali `r40p0`):** cena 3D sai toda vermelha no driver Mali proprietário (corrigido trocando para `PanVK-FristOneRR v3.7.0`).
- **FIFA 13:** gramado e estádio pretos em qualquer GPU (Cemu oficial #1907); crash ocasional na thread de áudio no RP5 (~3 de 10 runs).
- **Mario Kart 8 no Mi A3 (Adreno 610):** fecha ao carregar uma corrida (falha no driver Qualcomm / reboot no Turnip T19).
- **Ninja Gaiden 3 no Turnip:** algumas cabeças escuras e o céu estourado em certas fases.
- **Xenoblade Chronicles X no driver do sistema da Qualcomm:** personagens viram silhuetas brancas; use o Turnip.
- **Pokkén Tournament no Odin 3 (driver do sistema da Qualcomm):** a arena vira ruído colorido nas batalhas; use o Turnip.
- **Mali:** mais lenta e com mais problemas que a Adreno; drivers customizados para Mali são experimentais.

A lista completa, com o que está em andamento, está no [roadmap](docs/ROADMAP.pt-BR.md#em-andamento).

## Controles

- **Controles na tela** aparecem por padrão quando nenhum controle está conectado. No menu do jogo dá para editar:
  mover, redimensionar, alinhar à grade, mudar opacidade, estilo e formato de cada botão, salvar layouts como perfis,
  fazer um botão alternar ou repetir (turbo), criar macros (combinações ou sequências com tempo) e botões de atalho que
  executam ações do emulador.
- **Controles físicos** (os controles embutidos do portátil, controles Bluetooth e USB) são mapeados automaticamente
  num controle emulado vazio quando conectados. O jogador 1 é um Wii U GamePad por padrão. Os mapeamentos podem ser
  mudados em **Configurações › Controles**, e o botão HOME do Wii U fica no botão Mode/Guide do controle.
- **Atalhos (hotkeys):** pausar, capturar a tela, trocar tela da TV/GamePad, mostrar ou esconder os controles na tela,
  contador de FPS, proporção da tela, filtro de upscaling e movimento.
- **Menu no jogo:** tela do GamePad (na segunda tela, com escala e tamanho próprios), troca TV/GamePad, escala, geração de quadros, contador de FPS, filtro de upscaling e nitidez, VSync,
  controles na tela, mapeamento de controle, atalhos, pausa e capturas de tela (salvas em `Pictures/Fractal`).

## O que o Fractal corrige

O Fractal começou a partir do port de Android do Cemu feito pelo SSimco e desde então ganhou mais de 350 commits
próprios, além de um merge do branch `main` do Cemu oficial. Parte das correções está no núcleo do emulador que a
versão de PC também usa, então também resolve problemas que existem no Cemu oficial:

| Jogo | Problema | Corrigido com |
|---|---|---|
| The Amazing Spider-Man | Nunca mostra imagem ("no display" na wiki de compatibilidade do Cemu) e deadlock em `__ghsLock` no Android | Apresentação de cópias `GX2CopySurface`, proteção de limites em escritas de registradores e `OSMutex` do guest em `__ghsLock` |
| Assassin's Creed III | Terreno azul, explosão de ragdoll e apagão `#060E17` | Queries de oclusão CPU conservadoras não-zero (`GX2`) + correção no alocador IML preservando arestas em `IMLRA_TrimRangeToUse` |
| Assassin's Creed IV: Black Flag | Apagões na ponte e descarte de geometria | Queries de oclusão CPU conservadoras (`GX2`) + portes `MFTB`/`STWCX` (0/5 apagões a ~60 FPS no Odin 3) |
| Watch Dogs | Fecha na abertura e no jogo, imagem congelada, superexposição, colisões de VS e OOM na Gen8 | Memória alinhada a 128 KiB, readback de streamout, sem descarte em rects, corrida na abertura corrigida, `auxHash` completo e `relread_select=0` em streamout |
| Injustice: Gods Among Us | Travamento da GPU, lutadores esticados | Constantes de laço dos shaders emuladas, offsets de streamout corrigidos |
| Need for Speed: Most Wanted U | Estalos no motor e folhagem branca na versão v0 | `AXDecodeAdpcmData`, biquad em precisão total e fallback `legacyAuxHash` restaurando graphic packs de shaders customizados na v0 e v32 |
| Bayonetta 2 | Crash aos ~42 s em builds Release (`SIGTRAP`) | Removido `assert_dbg()` legado em `AXSetVoiceDeviceMix(AX_DEV_RMT)` |
| Todos os jogos | Shaders pré-compilados recompilados no jogo; corrupção do cache ao crescer | Estado do pipeline pelos registradores do cache; tabela do arquivo gravada junto e autocura de caches |

E muitas correções para GPUs e drivers do Android: Tekken Tag Tournament 2, Ninja Gaiden 3: Razor's Edge, Xenoblade
Chronicles X, Mario Kart 8 (Adreno 650), Pokkén Tournament, Breath of the Wild, Batman: Arkham Origins, PowerVR
BXM-8-256 e outros. A lista completa, com os commits de cada item, está no [roadmap](docs/ROADMAP.pt-BR.md).

## Como reportar bugs

Relatos de bug com o relatório de depuração anexado são o caminho mais rápido para um jogo ser corrigido.

1. Reproduza o problema (fechamento, travamento ou defeito gráfico) e abra o Fractal de novo.
2. Na biblioteca, abra **Opções › Compartilhar relatório de depuração**. O Fractal gera o `debug_report.zip` com o
   `log.txt`, o log da sessão anterior (útil depois de um fechamento), as duas últimas sessões de jogo (aparelho,
   driver, configurações, tempos de quadro e problemas encontrados), o `settings.xml` e os perfis desses jogos.
3. Salve ou envie o zip, abra uma [nova issue](https://github.com/dfdx047/Fractal/issues/new/choose) e anexe o arquivo.

Informe o aparelho, o SoC, a versão do Android, o driver de GPU, o jogo com o **Title ID** e a versão, e os passos para
reproduzir. Os formulários de issue estão em inglês, mas pode escrever em português. O `settings.xml` tem os caminhos
das suas pastas de jogos; tire o que não quiser compartilhar.

**Não reporte bugs do Fractal para a equipe do Cemu.** Se o jogo também falha do mesmo jeito no Cemu oficial no PC,
diga isso na issue.

## Roadmap e changelog

- [Roadmap](docs/ROADMAP.pt-BR.md): o que está feito, o que está em andamento e o que está planejado
- [Changelog](CHANGELOG.md) (em inglês)

## Como compilar

Veja o [BUILD.md](BUILD.md#android) (em inglês). O projeto Android fica em `src/android` (Gradle, NDK). Contribuições são bem-vindas;
leia o [CONTRIBUTING.md](CONTRIBUTING.md) antes.

## Créditos

O Fractal se apoia no trabalho de:

- **[Cemu](https://github.com/cemu-project/Cemu)**, da equipe do Cemu: o núcleo do emulador (recompilador PowerPC,
  emulação da GPU Latte, Cafe OS, áudio, entrada) e a maior parte do código deste repositório.
- **[Port de Android do Cemu](https://github.com/SSimco/Cemu)**, do SSimco: a build de Android, a camada JNI, o app em
  Kotlin/Jetpack Compose e o trabalho de ARM64 de onde o Fractal saiu.
- **[Cemu Plus](https://github.com/danielcamilo1/cemu-plus)**, do danielcamilo1: upscaling AMD FSR 1 e Snapdragon GSR com
  nitidez RCAS, a geração de quadros com Lossless Scaling, a correção de atômicos de 64 bits desalinhados (Star Fox
  Zero), detalhes de crash no log e duas correções de texturas e de log.
- **[lsfg-vk](https://github.com/PancakeTAS/lsfg-vk)** e **[Eden](https://git.eden-emu.dev/eden-emu/eden)**: a
  implementação de Vulkan da geração de quadros do Lossless Scaling que o Cemu Plus portou.
- **[SapphireRhodonite](https://github.com/SapphireRhodonite/Cemu)**: a base do GamePad na segunda tela
  (branch `android-port-dual`).
- **[Winlator-Ludashi](https://github.com/StevenMXZ/Winlator-Ludashi)**, do StevenMXZ: o HUD de desempenho portado
  para o Fractal (GPL-3.0).
- **Comunidade e colaboradores:** todos que compartilham caches de shaders no
  [Fractal_Shaders](https://github.com/dfdx047/Fractal_Shaders) e relatam/testam issues no GitHub.
- **Projetos de drivers de GPU** listados na página de drivers do app, cada um com nome e link. O Fractal não inclui
  nenhum driver.
- Comunidade dos **[graphic packs do Cemu](https://github.com/cemu-project/cemu_graphic_packs)**.
- **Fontes:** Space Grotesk e Inter (SIL Open Font License 1.1).

Detalhes no [NOTICE.md](NOTICE.md).

## Como dar crédito

Se você fizer fork, redistribuir ou reutilizar código do Fractal, mantenha [LICENSE.txt](LICENSE.txt) e [NOTICE.md](NOTICE.md) intactos e preserve o crédito a:

- **DFD (dfdx047)** — [https://github.com/dfdx047/Fractal](https://github.com/dfdx047/Fractal) (port Android Fractal e adições)
- **Cemu** (`cemu-project/Cemu`), **SSimco** (port Android do Cemu), **danielcamilo1** (`cemu-plus`) e todos os contribuidores upstream listados em [NOTICE.md](NOTICE.md)

## Licença

O Fractal usa a [Mozilla Public License 2.0](LICENSE.txt), como o Cemu. Os arquivos em `dependencies/` e alguns
arquivos em `src/` mantêm as licenças indicadas nos seus cabeçalhos. A geração de quadros
(`src/Cafe/HW/Latte/Renderer/Vulkan/FrameGen/`) é **GPL-3.0 ou posterior**, então o APK, que a inclui, também segue os
termos da GPL-3.0. Veja o [NOTICE.md](NOTICE.md).

O Fractal não tem relação com a Nintendo nem é endossado por ela. Wii U é marca registrada da Nintendo. O Fractal não é
uma versão oficial do Cemu.
