<p align="center">
  <a href="README.md">English</a> · <a href="README.pt-BR.md">Português (Brasil)</a> · <b>Español</b>
</p>

<p align="center">
  <img src="docs/images/icon.png" alt="Icono de Fractal" width="128" height="128">
</p>

<h1 align="center">Fractal</h1>

<p align="center">
  <b>Emulación de Wii U hecha para consolas portátiles y teléfonos Android.</b><br>
  Un fork de Cemu ajustado para GPUs Adreno y Mali, con una interfaz nueva pensada para mando.
</p>

<p align="center">
  <a href="https://github.com/dfdx047/Fractal/releases"><img alt="Descargas" src="https://img.shields.io/github/downloads/dfdx047/Fractal/total?style=flat-square&color=FF2D95&label=descargas"></a>
  <a href="https://github.com/dfdx047/Fractal/releases"><img alt="Última versión" src="https://img.shields.io/github/v/release/dfdx047/Fractal?include_prereleases&style=flat-square&label=versi%C3%B3n&color=8A5CF6"></a>
  <a href="#requisitos"><img alt="Android 11+" src="https://img.shields.io/badge/Android-11%2B-3DDC84?style=flat-square&logo=android&logoColor=white"></a>
  <a href="#requisitos"><img alt="ABI arm64-v8a" src="https://img.shields.io/badge/ABI-arm64--v8a-555555?style=flat-square"></a>
  <a href="#requisitos"><img alt="Vulkan 1.1+" src="https://img.shields.io/badge/Vulkan-1.1%2B-AC162C?style=flat-square&logo=vulkan&logoColor=white"></a>
  <a href="LICENSE.txt"><img alt="Licencia MPL-2.0" src="https://img.shields.io/badge/licencia-MPL--2.0-orange?style=flat-square"></a>
  <a href="docs/ROADMAP.es.md"><img alt="Estado: beta pública" src="https://img.shields.io/badge/estado-beta%20p%C3%BAblica-FF2D95?style=flat-square"></a>
</p>

> [!WARNING]
> **Fractal está en beta pública (v0.3-beta).** Muchos juegos funcionan, muchos todavía no, y el mismo juego puede
> comportarse distinto en otro dispositivo o driver de GPU. Haz copias de seguridad de tus partidas y
> [cuéntanos lo que encuentres](#cómo-reportar-errores).

## Contenido

- [Destacados](#destacados)
- [Capturas de pantalla](#capturas-de-pantalla)
- [Requisitos](#requisitos)
- [Instalación](#instalación)
- [Primeros pasos](#primeros-pasos)
- [Drivers de GPU](#drivers-de-gpu)
- [Generación de fotogramas](#generación-de-fotogramas)
- [Segunda pantalla (GamePad)](#segunda-pantalla-gamepad)
- [Rendimiento](#rendimiento)
- [Problemas conocidos](#problemas-conocidos)
- [Controles](#controles)
- [Qué corrige Fractal](#qué-corrige-fractal)
- [Cómo reportar errores](#cómo-reportar-errores)
- [Roadmap y changelog](#roadmap-y-changelog)
- [Cómo compilar](#cómo-compilar)
- [Créditos](#créditos)
- [Licencia](#licencia)

## Destacados

- **Hecho para portátiles y teléfonos.** Todas las pantallas funcionan con mando, con una leyenda de botones de una
  línea y diseños adaptativos que caben en consolas portátiles horizontales (Retroid Pocket, Anbernic, AYN), pantallas
  cuadradas 1:1 (RG Cube) y teléfonos en vertical.
- **Cinco temas y carrusel personalizable:** Solid, Liquid Glass, Blur, Material You y Synthwave, con fondos estáticos o
  animados (o tu propia imagen), animación de inicio por tema, música y sonidos del menú (o tus propios audios) y un
  carrusel 3D esmerilado inspirado en Xbox 360 con **6 estilos de carátula seleccionables** y control del **arte de
  fondo**.
- **Una biblioteca de verdad:** cuadrícula, carrusel o lista; tiempo de juego, última partida, favoritos y orden;
  ajustes por juego con **Resolución y FPS** detectados en los paquetes gráficos de la comunidad; **cachés de shaders de
  la comunidad** (descarga y envío anónimo); **carpeta de datos** personalizable (almacenamiento interno o tarjeta SD);
  instalador de mods desde `.zip` o carpeta; exportar/importar partidas y caché de shaders.
- **Menú en el juego y HUD de rendimiento:** activa **paquetes gráficos y trucos** con el juego en marcha, edita los
  ajustes del juego con **Reiniciar juego** y activa el **HUD de rendimiento** con el estilo del tema (FPS, frame time,
  uso de CPU/GPU, temperaturas, RAM, batería y consumo — con carga por sysfs KGSL en Adreno).
- **Drivers de GPU con un toque:** catálogo de builds de Turnip para Adreno (incluyendo variantes Samsung OneUI),
  drivers RADV personalizados para **Samsung Xclipse (Exynos)** y drivers experimentales para Mali (PanVK / malisx2), en
  general o por juego, con vuelta automática al driver del sistema y correcciones para PowerVR BXM-8-256.
- **GamePad en la segunda pantalla:** en portátiles de dos pantallas (AYN Thor) o monitores externos USB-C, el GamePad
  pasa a la otra pantalla con soporte táctil, escala y tamaño ajustables en el menú del juego y montaje sin bloqueos.
- **Generación de fotogramas (Lossless Scaling) y escalado:** con **tu** `Lossless.dll`, multiplica los fotogramas (2x,
  3x, 4x) o completa hasta 60, 90 o 120 FPS (pidiendo la tasa de refresco más alta de la pantalla), además de AMD FSR 1
  y Snapdragon GSR con nitidez RCAS.
- **Optimizado para GPUs móviles y ARM64:** optimizaciones Vulkan para Mali CSF/TBDR y Mesa Turnip (command buffer de
  prólogo, barreras fragment-only, `depth_store_none`, BC1–BC3 → ASTC 4x4, copias de streamout diferidas), aceleración
  ARMv8 AES/CRC32C/NEON, modo **Ahorrar batería** (incluso evitando núcleos prime en SoCs all-big como Snapdragon 8
  Elite) y recompilador PowerPC → ARM64 optimizado.
- **Controles en pantalla y mandos físicos:** multitáctil y deslizamiento entre botones corregidos, perfiles, macros,
  turbo, alternar y atajos; asignación automática de mandos físicos; tipo de mando por juego; calibración de giroscopio.
- **Actualizador automático e informe de depuración:** busca e instala nuevas versiones dentro de la app y comparte
  `debug_report.zip` ofrecido automáticamente tras cualquier cierre.
- **English, Português (Brasil) y Español**, elegidos según el idioma del dispositivo la primera vez.

## Capturas de pantalla

**Novedades de la v0.3-beta (interfaz y menús)**

<table>
  <tr>
    <td align="center"><img src="docs/images/screens/carousel-frosted-3d.png" alt="Carrusel 3D esmerilado" width="400"><br><sub>Carrusel 3D esmerilado</sub></td>
    <td align="center"><img src="docs/images/screens/appearance-carousel-styles.png" alt="Estilos seleccionables del carrusel" width="400"><br><sub>Estilos de carátulas</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/screens/settings-v03.png" alt="Ajustes renovados con actualizador" width="400"><br><sub>Ajustes y actualizador</sub></td>
    <td align="center"><img src="docs/images/screens/about-fractal.png" alt="Nueva pestaña Acerca de Fractal" width="400"><br><sub>Acerca de Fractal y enlaces</sub></td>
  </tr>
  <tr>
    <td align="center" colspan="2"><img src="docs/images/screens/launcher-portrait.png" alt="Lanzador adaptable en vertical" width="240"><br><sub>Lanzador en vertical</sub></td>
  </tr>
</table>

**Temas**

<table>
  <tr>
    <td align="center"><img src="docs/images/screens/theme-solid.png" alt="Tema Solid, biblioteca en cuadrícula" width="400"><br><sub>Solid</sub></td>
    <td align="center"><img src="docs/images/screens/theme-liquid-glass.png" alt="Tema Liquid Glass, biblioteca en carrusel" width="400"><br><sub>Liquid Glass</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/screens/theme-blur.png" alt="Tema Blur, biblioteca en lista" width="400"><br><sub>Blur</sub></td>
    <td align="center"><img src="docs/images/screens/theme-material-you.png" alt="Tema Material You, biblioteca en cuadrícula" width="400"><br><sub>Material You</sub></td>
  </tr>
  <tr>
    <td align="center" colspan="2"><img src="docs/images/screens/theme-synthwave.png" alt="Tema Synthwave, biblioteca en carrusel" width="400"><br><sub>Synthwave</sub></td>
  </tr>
</table>

**Interfaz**

<table>
  <tr>
    <td align="center"><img src="docs/images/screens/welcome-setup.png" alt="Configuración inicial" width="400"><br><sub>Configuración inicial</sub></td>
    <td align="center"><img src="docs/images/screens/game-settings.png" alt="Ajustes por juego" width="400"><br><sub>Ajustes por juego</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/screens/drivers.png" alt="Página de drivers de GPU" width="400"><br><sub>Drivers de GPU</sub></td>
    <td align="center"><img src="docs/images/screens/settings.png" alt="Pantalla de configuración" width="400"><br><sub>Configuración</sub></td>
  </tr>
  <tr>
    <td align="center" colspan="2"><img src="docs/images/screens/ingame-menu.png" alt="Menú lateral en el juego" width="400"><br><sub>Menú en el juego</sub></td>
  </tr>
</table>

**Controles**

<table>
  <tr>
    <td align="center"><img src="docs/images/screens/controls-overlay.png" alt="Controles en pantalla durante el juego" width="400"><br><sub>Controles en pantalla</sub></td>
    <td align="center"><img src="docs/images/screens/controls-edit.png" alt="Modo de edición de los controles en pantalla" width="400"><br><sub>Modo de edición</sub></td>
  </tr>
  <tr>
    <td align="center" colspan="2"><img src="docs/images/screens/controls-mapping.png" alt="Asignación de mando físico" width="400"><br><sub>Asignación de mando</sub></td>
  </tr>
</table>

## Requisitos

| | Mínimo | Notas |
|---|---|---|
| Android | **11** (API 30) | |
| CPU | **ARM de 64 bits (arm64-v8a)** | No hay builds de 32 bits ni x86. |
| GPU | **Vulkan 1.1** | Adreno 6xx/7xx es el objetivo principal. Mali funciona, con más problemas (ver [Drivers de GPU](#drivers-de-gpu)). |
| RAM | Sin mínimo fijo | Probado con hasta 4 GB (Mi A3). Los dispositivos con menos de 6 GB compilan shaders en un solo hilo. |
| Almacenamiento | Espacio para los juegos y las cachés de shaders | |

Fractal se desarrolla y se prueba en:

- **Retroid Pocket 5**: Snapdragon 865, Adreno 650, Android 13
- **POCO X6 Pro**: Dimensity 8300-Ultra, Mali-G615 MC6, Android 16
- **Anbernic RG Cube**: Unisoc T820, Mali-G57 MC4, Android 13
- **Xiaomi Mi A3**: Snapdragon 665, Adreno 610 (referencia de teléfono de gama baja)
- **AYN Odin 2 Mini**: Snapdragon 8 Gen 2, Adreno 740, Android 13
- **AYN Odin 3**: Snapdragon 8 Elite, Adreno 830, Android 15
- **AYN Thor**: Snapdragon 8 Gen 2, Adreno 740, Android 13, dos pantallas (GamePad en la pantalla de abajo)

Emular Wii U es exigente. Espera velocidad completa en los juegos más ligeros en dispositivos de la clase del
Snapdragon 865 y menos cuadros por segundo en los más pesados (Breath of the Wild, Xenoblade Chronicles X). Las GPUs más
débiles, sobre todo las Mali, irán más lentas.

## Instalación

1. Descarga el APK en la página de [Releases](https://github.com/dfdx047/Fractal/releases).
2. Ábrelo en el dispositivo y permite instalar apps de ese origen cuando Android lo pida.
3. Abre **Fractal**. La configuración inicial recorre idioma, tema, fondo, carpeta de juegos, claves, paquetes gráficos y
   driver de GPU. Cualquier paso se puede saltar y volver a abrir luego en **Opciones › Configuración inicial**.

Fractal se instala como una app aparte (`dev.dfd.fractal`) y no toca otras versiones de Cemu que tengas.

## Primeros pasos

### Tus juegos

Fractal **no** incluye ni descarga juegos, claves ni firmware. Usa copias de juegos que tengas, hechas desde tu propia
consola y tus discos. No pidas ni compartas archivos protegidos por derechos de autor en este repositorio.

- Elige la carpeta de los juegos en la configuración inicial o en **Opciones › Carpetas de juegos**. Fractal también
  busca en las carpetas que hay dentro.
- Formatos admitidos: **.wua**, **.wux**, **.wud**, **.iso** y **.rpx** (y carpetas con `code/content/meta`).
- **Juegos descifrados** (.wua, o carpetas `code/content/meta`) funcionan **sin claves**.
- **Juegos cifrados** (.wud, .wux) necesitan un `keys.txt` con la clave de disco de cada juego en la carpeta de Fractal.
- Actualizaciones y DLC: usa un .wua que ya las incluya, o instálalas con **Opciones › Administrador de títulos**. El
  administrador también convierte contenido instalado a .wua.
- Las funciones en línea necesitan `otp.bin` y `seeprom.bin` extraídos de **tu** consola.

El menú **Opciones** está en la barra superior de la biblioteca (o en **Start** del mando). La carpeta de Fractal es
`Android/data/dev.dfd.fractal/files`; **Opciones › Abrir carpeta de Fractal** la abre en un gestor de archivos.

### Paquetes gráficos

Los paquetes gráficos (graphic packs) de la comunidad añaden opciones de resolución y de cuadros por segundo y corrigen
problemas de algunos juegos. Descárgalos en la configuración inicial o en **Opciones › Paquetes gráficos**; son muy
recomendables. Algunas correcciones de la comunidad comprobadas en los dispositivos de prueba vienen activadas (por
ejemplo el Bloom Fix de Need for Speed: Most Wanted U) y se pueden desactivar.

### Ajustes por juego

Pulsa **Y** con un juego seleccionado (o elige **Editar perfil del juego** en su menú) para abrir sus ajustes:
Resolución y FPS, CPU, gráficos, driver de GPU, paquetes gráficos, partidas y caché de shaders. Una pulsación larga
sobre el juego (o **Select**) abre su menú: exportar e importar partida, exportar e importar caché de shaders, borrar
cachés de shaders, crear acceso directo.

## Drivers de GPU

En Android el driver de la GPU importa tanto como el emulador. Fractal permite elegir uno en general o uno por juego.

**Adreno (Snapdragon)**

- **Driver del sistema (Qualcomm):** funciona sin instalar nada. Algunos juegos chocan con bugs de su compilador de
  shaders; Fractal sortea los encontrados hasta ahora.
- **Turnip (Mesa):** driver de código abierto, a menudo más rápido y compatible. **Opciones › Drivers** muestra las
  builds por desarrollador (incluyendo variantes Samsung OneUI Turnip) y las instala con un toque. La serie T de
  MrPurple666 para Adreno 6xx/7xx aparece primero y es un buen punto de partida.
- En Turnip, Fractal renderiza en la memoria del sistema por defecto (opción por juego, desactivada en el perfil por
  defecto de Mario Kart 8), lo que evita cuelgues de la GPU vistos con el renderizado por bloques, y activa
  `sem_chain=0`, `depth_store_none=1` y `frag_only_barriers=1` por defecto.

**Samsung Xclipse (Exynos)**

- Las GPUs Exynos 2200/2400/2500 y 1480/1580 se detectan y ofrecen drivers RADV personalizados de cinco fuentes (aún
  sin probar en hardware; si falla algún driver vuelve automáticamente al driver del sistema).

**Mali**

- El driver del sistema es el predeterminado (con optimizaciones Mali CSF/TBDR y `copy_via_buffer=0`). Los drivers
  personalizados (builds de PanVK, incluido el paquete universal de faux123, y malisx2) se pueden instalar desde la
  misma página, pero son **experimentales**.

**Si un driver falla** al abrir un juego, Fractal lo ejecuta con el driver del sistema y, en el siguiente inicio,
devuelve al driver del sistema el ajuste que eligió ese driver y explica el motivo. Cambiar de driver borra solo la
caché de pipelines de ese driver; tu caché de shaders se conserva.

Si un juego se ve mal o se cierra, lo primero es probar otro driver, y el driver usado es el dato más útil en un
reporte de error.

## Generación de fotogramas

La generación de fotogramas crea fotogramas intermedios entre los fotogramas del juego, con los shaders de
[Lossless Scaling](https://store.steampowered.com/app/993090/Lossless_Scaling/) (portado de Cemu Plus, que lo tomó de
lsfg-vk y de Eden). Fractal **no** incluye ni descarga Lossless Scaling: importas `Lossless.dll` de **tu** copia (está
en su carpeta de instalación en Windows). El archivo solo se lee, nunca se ejecuta.

1. Copia `Lossless.dll` al dispositivo.
2. Impórtala en **Configuración › Gráficos › Generación de fotogramas** o en el **menú del juego › Generación de
   fotogramas**. Sirve para todos los juegos.
3. Activa la generación de fotogramas y vuelve a abrir el juego (las funciones de Vulkan que usa se activan al abrir el
   juego).

Ajustes, todos también en el menú del juego y aplicados al momento:

- **Modo:** *Multiplicador fijo* (2x, 3x o 4x cada fotograma) o *Adaptativo* (genera solo lo que falta para llegar a
  60, 90 o 120 FPS).
- **Resolución de la estimación de movimiento:** Automático, 50 %, 75 % o 100 %. Cuanto menor, menos carga la GPU.

Solo funciona en la pantalla de la TV y fuerza el VSync mientras está activa. Necesita un driver con Vulkan memory model,
float16 y null descriptors; el estado en el menú indica si tu driver los tiene. El contador de FPS muestra los
fotogramas mostrados, el multiplicador y los FPS base del juego. Ejemplo: The Wind Waker HD en el AYN Thor, 30 FPS base
→ 60 FPS con 2x.

Los fotogramas generados no cambian la respuesta de los controles ni la velocidad del juego: un juego a 20 FPS sigue
respondiendo como a 20 FPS.

## Segunda pantalla (GamePad)

Con **Mostrar pantalla del GamePad** activado en el menú del juego, el GamePad aparece:

- **en la otra pantalla**, si hay una (AYN Thor, monitor o TV conectados por cable). La opción **GamePad en la segunda
  pantalla** aparece cuando Fractal encuentra esa pantalla, y se puede desactivar para ver el GamePad junto a la TV;
- **junto a la TV** en la misma pantalla, en la posición elegida en **Configuración › Configuración general**.

**Escala de la pantalla del GamePad** (Mantener relación de aspecto o Estirar) y **Tamaño de la pantalla del GamePad**
(25 % a 100 %) están en el menú del juego, y el toque sigue a la imagen. **Intercambiar TV y GamePad** pone la imagen de
la TV en la pantalla del GamePad y viceversa. Las elecciones se guardan para los siguientes juegos.

## Rendimiento

Resultados validados en hardware real en **v0.3-beta** (guiones de entrada repetidos, caché de shaders caliente):

| Dispositivo (GPU / Driver) | Juego / Escena | v0.2-beta | v0.3-beta | Destacado |
|---|---|---:|---:|---|
| **AYN Odin 3** (`Adreno 830` / `Turnip Gen8`) | *Breath of the Wild* (`1080p` FPS++) | `54,56 FPS` | **`60,0 FPS`** | **+10,0%**, `0` >50 ms; con `Ahorrar batería`: **`11,05–11,78 W` (-15,7% a -21,0%)** y `1% low 54,2 FPS` |
| **AYN Odin 3** (`Adreno 830`) | *AC IV: Black Flag* / *AC III* / *Watch Dogs* | Rotos / apagones | **`59,8`** / **`60,1`** / **`52,4 FPS`** | Los 3 juegos de Ubisoft corregidos (0/5 apagones en el puente en AC IV) |
| **Retroid Pocket 5** (`Adreno 650` / `PurpleVK 25.1`) | *Breath of the Wild* (`720p`) | `24,46 FPS` *(pre-`44640dad`)* | **`27,18 FPS`** | **+11,1% FPS** (`1% low 18,31 → 20,04`), **-71%** esperas de `vkQueueSubmit` en CPU |
| **POCO X6 Pro** (`Mali-G615` / `System r44p1`) | *Breath of the Wild* (`540p` FPS++) | `14,6 FPS` | **`27,8 FPS`** | **+90,4% FPS**, **-90,9%** tirones >50 ms (`789 → 72`) |
| **POCO X6 Pro** (`Mali-G615` / `System r44p1`) | *Bayonetta 2* (`720p`) / *NFS MW U* (`900p`) | `40,8` / `25,9 FPS` | **`53,8`** / **`28,9 FPS`** | **+31,9%** / **+11,6%**, sin cierre de audio a los 42 s en Bayonetta 2 |
| **Anbernic RG Cube** (`Mali-G57` / `System r40p0`) | *Darksiders II* / *Injustice* | `10,36` / `36,33 FPS` | **`15,1`** / **`41,0 FPS`** | **+45,8%** / **+12,9%**, `0` fallbacks JIT, `0` >50 ms en Injustice |
| **Xiaomi Mi A3** (`Adreno 610` / `Turnip T30`) | *Shovel Knight* (`180p`) / *DuckTales* (`180p`) | — / `11,78 FPS` | **`60,00`** / **`50,66 FPS`** | `0` fallbacks JIT en *SM3DW*; *DuckTales* **`4,3×`** más rápido |

- **AYN Thor:** The Wind Waker HD a 30 FPS (el límite del juego), 60 con generación de fotogramas 2x.
- **Barrido AAA en POCO X6 Pro (`v0.3-dev`):** *Batman: Arkham City* (`56,5 FPS`), *CoD: Black Ops II* (`46,3 FPS`), *FIFA 13* (`45,3 FPS`), *ZombiU* (`30,1 FPS`), *Resident Evil Revelations* (`29,9 FPS`), *Deus Ex HR* (`29,9 FPS`), *LEGO Batman 3* (`29,6 FPS`), *Darksiders Warmastered* (`28,7 FPS`).

## Problemas conocidos

- **Watch Dogs:** artefacto verde localizado en el suelo mojado del estadio; en Adreno 830, Qualcomm System Gen8 y Turnip Gen8 V39 sin parche siguen agotando la memoria del compilador al iniciar (~3,2 GB RSS — usa Turnip Gen8 parcheado); en RG Cube (Mali-G57) se queda compilando los enormes shaders de streamout.
- **The Binding of Isaac: Rebirth (EE. UU.):** el FBO del suelo de la sala sale vacío o parcial (0 o 1 de 4 cuadrantes) tanto en Adreno como en Mali (sonido y juego funcionan sin cierres).
- **Splinter Cell: Blacklist:** en las misiones solo se dibujan el cielo y el suelo (el mismo problema que en Cemu oficial); corrupción intermitente de heap del guest vista en 1 de 2 ejecuciones en el POCO.
- **The Legend of Zelda: The Wind Waker HD en RG Cube (Mali `r40p0`):** la escena 3D sale en rojo sólido en el driver Mali propietario (se soluciona cambiando a `PanVK-FristOneRR v3.7.0`).
- **FIFA 13:** césped y estadio negros en cualquier GPU (Cemu oficial #1907); cierre ocasional en el hilo de audio en la RP5 (~3 de 10 ejecuciones).
- **Mario Kart 8 en el Mi A3 (Adreno 610):** se cierra al cargar una carrera (fallo del driver Qualcomm / reinicio en Turnip T19).
- **Ninja Gaiden 3 en Turnip:** algunas cabezas oscuras y el cielo quemado en ciertas fases.
- **Xenoblade Chronicles X con el driver del sistema de Qualcomm:** los personajes se ven como siluetas blancas; usa Turnip.
- **Pokkén Tournament en Odin 3 (driver del sistema de Qualcomm):** la arena se vuelve ruido de colores en los combates; usa Turnip.
- **Mali:** más lenta y con más problemas que Adreno; los drivers personalizados para Mali son experimentales.

La lista completa, con lo que está en curso, está en el [roadmap](docs/ROADMAP.es.md#en-curso).

## Controles

- **Controles en pantalla:** aparecen por defecto cuando no hay ningún mando conectado. Desde el menú del juego se
  pueden editar: mover, cambiar tamaño, ajustar a la cuadrícula, cambiar opacidad, estilo y forma de cada botón, guardar
  diseños como perfiles, hacer que un botón alterne o repita (turbo), crear macros (combinaciones o secuencias con
  tiempo) y botones de atajo que ejecutan acciones del emulador.
- **Mandos físicos** (los controles integrados de la portátil, mandos Bluetooth y USB) se asignan automáticamente a un
  mando emulado libre al conectarse. El jugador 1 es un Wii U GamePad por defecto. Las asignaciones se cambian en
  **Configuración › Controles**, y el botón HOME de Wii U queda en el botón Mode/Guide del mando.
- **Atajos (hotkeys):** pausar, captura de pantalla, cambiar pantalla TV/GamePad, mostrar u ocultar los controles en
  pantalla, contador de FPS, relación de aspecto, filtro de escalado y movimiento.
- **Menú en el juego:** pantalla del GamePad (en la segunda pantalla, con escala y tamaño propios), cambio TV/GamePad, escalado, generación de fotogramas, contador de FPS, filtro de escalado y
  nitidez, VSync, controles en pantalla, asignación de mandos, atajos, pausa y capturas (guardadas en `Pictures/Fractal`).

## Qué corrige Fractal

Fractal partió del port de Android de Cemu hecho por SSimco y desde entonces sumó más de 350 commits propios, además de
un merge de la rama `main` del Cemu oficial. Parte de las correcciones están en el núcleo del emulador que comparte la
versión de PC, así que también resuelven problemas que existen en el Cemu oficial:

| Juego | Problema | Corregido con |
|---|---|---|
| The Amazing Spider-Man | Nunca muestra imagen ("no display" en la wiki de compatibilidad de Cemu) y deadlock en `__ghsLock` en Android | Presentación de copias `GX2CopySurface`, protección de límites en escritas de registros y `OSMutex` del guest en `__ghsLock` |
| Assassin's Creed III | Terreno azul, explosión de ragdoll y apagón `#060E17` | Consultas de oclusión CPU conservadoras distintas de cero (`GX2`) + corrección en el asignador IML que preserva bordes en `IMLRA_TrimRangeToUse` |
| Assassin's Creed IV: Black Flag | Apagones en el puente y descarte de geometría | Consultas de oclusión CPU conservadoras (`GX2`) + portes `MFTB`/`STWCX` (0/5 apagones a ~60 FPS en Odin 3) |
| Watch Dogs | Cierres al iniciar/jugar, imagen congelada, sobreexposición, colisiones VS y OOM en Gen8 | Memoria alineada a 128 KiB, readback de streamout, sin descarte en rects, carrera al iniciar corregida, `auxHash` completo y `relread_select=0` en streamout |
| Injustice: Gods Among Us | Cuelgue de la GPU, luchadores estirados | Constantes de bucle de los shaders emuladas, offsets de streamout corregidos |
| Need for Speed: Most Wanted U | Chasquidos en el motor y follaje blanco en la versión v0 | `AXDecodeAdpcmData`, biquad con precisión completa y respaldo `legacyAuxHash` restaurando paquetes gráficos de shaders personalizados en v0 y v32 |
| Bayonetta 2 | Cierre a los ~42 s en builds Release (`SIGTRAP`) | Eliminado `assert_dbg()` heredado en `AXSetVoiceDeviceMix(AX_DEV_RMT)` |
| Todos los juegos | Shaders precompilados recompilados en juego; corrupción de caché al crecer | Estado del pipeline desde los registros de caché; tabla escrita junto a los datos y caché autorreparable |

Y muchas correcciones para GPUs y drivers de Android: Tekken Tag Tournament 2, Ninja Gaiden 3: Razor's Edge, Xenoblade
Chronicles X, Mario Kart 8 (Adreno 650), Pokkén Tournament, Breath of the Wild, Batman: Arkham Origins, PowerVR
BXM-8-256 y más. La lista completa, con los commits de cada punto, está en el [roadmap](docs/ROADMAP.es.md).

## Cómo reportar errores

Los reportes con el informe de depuración adjunto son la forma más rápida de que un juego se corrija.

1. Reproduce el problema (cierre, cuelgue o defecto gráfico) y vuelve a abrir Fractal.
2. En la biblioteca, abre **Opciones › Compartir informe de depuración**. Fractal crea `debug_report.zip` con
   `log.txt`, el log de la sesión anterior (útil tras un cierre), las dos últimas sesiones de juego (dispositivo, driver,
   ajustes, tiempos de cuadro y problemas encontrados), `settings.xml` y los perfiles de esos juegos.
3. Guarda o envía el zip, abre un [nuevo issue](https://github.com/dfdx047/Fractal/issues/new/choose) y adjúntalo.

Indica el dispositivo, el SoC, la versión de Android, el driver de GPU, el juego con su **Title ID** y versión, y los
pasos para reproducirlo. Los formularios de issue están en inglés, pero puedes escribir en español. `settings.xml`
contiene las rutas de tus carpetas de juegos; quita lo que no quieras compartir.

**No reportes errores de Fractal al equipo de Cemu.** Si el juego también falla igual en el Cemu oficial de PC,
menciónalo en el issue.

## Roadmap y changelog

- [Roadmap](docs/ROADMAP.es.md): lo que está hecho, lo que está en curso y lo planeado
- [Changelog](CHANGELOG.md) (en inglés)

## Cómo compilar

Consulta [BUILD.md](BUILD.md#android) (en inglés). El proyecto Android está en `src/android` (Gradle, NDK). Las contribuciones
son bienvenidas; lee [CONTRIBUTING.md](CONTRIBUTING.md) antes.

## Créditos

Fractal se apoya en el trabajo de:

- **[Cemu](https://github.com/cemu-project/Cemu)**, del equipo de Cemu: el núcleo del emulador (recompilador PowerPC,
  emulación de la GPU Latte, Cafe OS, audio, entrada) y la mayor parte del código de este repositorio.
- **[Port de Android de Cemu](https://github.com/SSimco/Cemu)**, de SSimco: la build de Android, la capa JNI, la app en
  Kotlin/Jetpack Compose y el trabajo de ARM64 del que nace Fractal.
- **[Cemu Plus](https://github.com/danielcamilo1/cemu-plus)**, de danielcamilo1: escalado AMD FSR 1 y Snapdragon GSR con
  nitidez RCAS, la generación de fotogramas con Lossless Scaling, la corrección de atómicos de 64 bits desalineados
  (Star Fox Zero), detalles de cierres en el log y dos correcciones de texturas y de log.
- **[lsfg-vk](https://github.com/PancakeTAS/lsfg-vk)** y **[Eden](https://git.eden-emu.dev/eden-emu/eden)**: la
  implementación en Vulkan de la generación de fotogramas de Lossless Scaling que portó Cemu Plus.
- **[SapphireRhodonite](https://github.com/SapphireRhodonite/Cemu)**: la base del GamePad en la segunda pantalla
  (rama `android-port-dual`).
- **[Winlator-Ludashi](https://github.com/StevenMXZ/Winlator-Ludashi)**, de StevenMXZ: el HUD de rendimiento portado a
  Fractal (GPL-3.0).
- **Comunidad y colaboradores:** todos los que comparten cachés de shaders en
  [Fractal_Shaders](https://github.com/dfdx047/Fractal_Shaders) y reportan/prueban issues en GitHub.
- **Proyectos de drivers de GPU** listados en la página de drivers de la app, cada uno con nombre y enlace. Fractal no
  incluye ningún driver.
- Comunidad de los **[paquetes gráficos de Cemu](https://github.com/cemu-project/cemu_graphic_packs)**.
- **Fuentes:** Space Grotesk e Inter (SIL Open Font License 1.1).

Detalles en [NOTICE.md](NOTICE.md).

## Cómo dar crédito

Si haces fork, redistribuyes o reutilizas código de Fractal, conserva [LICENSE.txt](LICENSE.txt) y [NOTICE.md](NOTICE.md) intactos y preserva el crédito a:

- **DFD (dfdx047)** — [https://github.com/dfdx047/Fractal](https://github.com/dfdx047/Fractal) (port Android Fractal y adiciones)
- **Cemu** (`cemu-project/Cemu`), **SSimco** (port Android de Cemu), **danielcamilo1** (`cemu-plus`) y todos los colaboradores upstream listados en [NOTICE.md](NOTICE.md)

## Licencia

Fractal usa la [Mozilla Public License 2.0](LICENSE.txt), como Cemu. Los archivos en `dependencies/` y algunos
archivos en `src/` conservan las licencias indicadas en sus cabeceras. La generación de fotogramas
(`src/Cafe/HW/Latte/Renderer/Vulkan/FrameGen/`) es **GPL-3.0 o posterior**, así que el APK, que la incluye, también
sigue los términos de la GPL-3.0. Ver [NOTICE.md](NOTICE.md).

Fractal no está afiliado a Nintendo ni respaldado por ella. Wii U es una marca registrada de Nintendo. Fractal no es una
versión oficial de Cemu.
