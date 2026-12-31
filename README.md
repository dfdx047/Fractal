<p align="center">
  <b>English</b> · <a href="README.pt-BR.md">Português (Brasil)</a> · <a href="README.es.md">Español</a>
</p>

<p align="center">
  <img src="docs/images/icon.png" alt="Fractal icon" width="128" height="128">
</p>

<h1 align="center">Fractal</h1>

<p align="center">
  <b>Wii U emulation built for Android handhelds and phones.</b><br>
  A Cemu fork tuned for Adreno and Mali GPUs, with a new interface made for gamepads.
</p>

<p align="center">
  <a href="https://github.com/dfdx047/Fractal/releases"><img alt="Downloads" src="https://img.shields.io/github/downloads/dfdx047/Fractal/total?style=flat-square&color=FF2D95&label=downloads"></a>
  <a href="https://github.com/dfdx047/Fractal/releases"><img alt="Latest release" src="https://img.shields.io/github/v/release/dfdx047/Fractal?include_prereleases&style=flat-square&label=release&color=8A5CF6"></a>
  <a href="#requirements"><img alt="Android 11+" src="https://img.shields.io/badge/Android-11%2B-3DDC84?style=flat-square&logo=android&logoColor=white"></a>
  <a href="#requirements"><img alt="ABI arm64-v8a" src="https://img.shields.io/badge/ABI-arm64--v8a-555555?style=flat-square"></a>
  <a href="#requirements"><img alt="Vulkan 1.1+" src="https://img.shields.io/badge/Vulkan-1.1%2B-AC162C?style=flat-square&logo=vulkan&logoColor=white"></a>
  <a href="LICENSE.txt"><img alt="License MPL-2.0" src="https://img.shields.io/badge/license-MPL--2.0-orange?style=flat-square"></a>
  <a href="docs/ROADMAP.md"><img alt="Status: public beta" src="https://img.shields.io/badge/status-public%20beta-FF2D95?style=flat-square"></a>
</p>

> [!WARNING]
> **Fractal is in public beta (v0.3-beta).** Many games run, many don't yet, and the same game can behave differently
> from one device or GPU driver to another. Keep backups of your saves and please
> [report what you find](#reporting-bugs).

## Contents

- [Highlights](#highlights)
- [Screenshots](#screenshots)
- [Requirements](#requirements)
- [Installation](#installation)
- [Getting started](#getting-started)
- [GPU drivers](#gpu-drivers)
- [Frame generation](#frame-generation)
- [Second screen (GamePad)](#second-screen-gamepad)
- [Performance](#performance)
- [Known issues](#known-issues)
- [Controls](#controls)
- [What Fractal fixes](#what-fractal-fixes)
- [Reporting bugs](#reporting-bugs)
- [Roadmap and changelog](#roadmap-and-changelog)
- [Building from source](#building-from-source)
- [Credits](#credits)
- [License](#license)

## Highlights

- **Made for handhelds and phones.** Every screen works with a gamepad, with a one-line button legend and adaptive layouts
  that fit landscape handhelds (Retroid Pocket, Anbernic, AYN), 1:1 square screens (RG Cube), and portrait phones.
- **Five themes & customizable carousel:** Solid, Liquid Glass, Blur, Material You and Synthwave, with static or animated
  wallpapers (or your own image), theme intro animations, library background music & menu sounds (or your own audio),
  and an Xbox 360-inspired frosted 3D carousel with **6 selectable cover styles** and a **Game art backdrop** toggle.
- **A real game library:** grid, carousel or list; play time, last played, favorites and sorting; per-game settings with
  **Resolution & FPS** options detected from the community graphic packs; **community shader caches** (download and
  anonymous upload); custom **emulator data folder** (internal storage or SD card); `.zip`/folder mod installer; save
  and shader cache export/import.
- **In-game menu & Performance HUD:** change **graphic packs and cheats** while the game is running, edit per-game
  settings with **Restart game**, and toggle a theme-styled **Performance HUD** (FPS, frame time, CPU/GPU load,
  temperatures, RAM, battery and power draw — with hardware KGSL sysfs load on Adreno).
- **GPU drivers in one tap:** catalog of Turnip builds for Adreno (including Samsung OneUI variants), **Samsung Xclipse
  (Exynos)** RADV custom drivers, and experimental Mali drivers (PanVK / malisx2), selectable globally or per game, with
  automatic fallback to the system driver and PowerVR BXM-8-256 pipeline fixes.
- **GamePad on the second screen:** on dual-screen handhelds (AYN Thor) or with an external display, the GamePad screen
  moves to the other display and takes touch, with adjustable scaling and size in the in-game menu and smooth mounting
  over USB-C displays.
- **Frame generation (Lossless Scaling) & Upscaling:** with **your own** `Lossless.dll`, multiplies the frame rate
  (2x, 3x, 4x) or fills in up to 60, 90 or 120 FPS (requesting the display's max refresh rate), alongside AMD FSR 1 and
  Snapdragon GSR with RCAS sharpening.
- **Tuned for mobile GPUs & ARM64:** Mali CSF/TBDR & Mesa Turnip Vulkan optimizations (prologue command buffers,
  fragment-only barriers, `depth_store_none`, BC1–BC3 → ASTC 4x4, deferred streamout copies), ARMv8 AES/CRC32C/NEON
  acceleration, **Save battery** mode (including prime-core avoidance on all-big SoCs like Snapdragon 8 Elite), and an
  optimized ARM64 PowerPC recompiler.
- **On-screen controls & physical gamepads:** multitouch & slide-between-buttons overlay with profiles, macros, turbo,
  toggle and shortcuts; automatic physical controller mapping; per-game controller type; gyro calibration.
- **Built-in auto-updater & debug report:** check and install new Fractal releases inside the app, and share a full
  `debug_report.zip` automatically offered after any crash.
- **English, Português (Brasil) and Español**, picked from the device language on first run.

## Screenshots

<!-- Captured on a Retroid Pocket 5 (1920x1080, landscape) with the app in English. -->

**New in v0.3-beta (UI & menus)**

<table>
  <tr>
    <td align="center"><img src="docs/images/screens/carousel-frosted-3d.png" alt="Frosted 3D stack carousel" width="400"><br><sub>Frosted 3D carousel</sub></td>
    <td align="center"><img src="docs/images/screens/appearance-carousel-styles.png" alt="Selectable carousel cover styles" width="400"><br><sub>Carousel cover styles</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/screens/settings-v03.png" alt="Overhauled Settings with auto-updater" width="400"><br><sub>Settings &amp; auto-updater</sub></td>
    <td align="center"><img src="docs/images/screens/about-fractal.png" alt="Redesigned About Fractal screen" width="400"><br><sub>About Fractal &amp; community links</sub></td>
  </tr>
  <tr>
    <td align="center" colspan="2"><img src="docs/images/screens/launcher-portrait.png" alt="Responsive portrait launcher" width="240"><br><sub>Portrait launcher</sub></td>
  </tr>
</table>

**Themes**

<table>
  <tr>
    <td align="center"><img src="docs/images/screens/theme-solid.png" alt="Solid theme, library grid" width="400"><br><sub>Solid</sub></td>
    <td align="center"><img src="docs/images/screens/theme-liquid-glass.png" alt="Liquid Glass theme, library carousel" width="400"><br><sub>Liquid Glass</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/screens/theme-blur.png" alt="Blur theme, library list" width="400"><br><sub>Blur</sub></td>
    <td align="center"><img src="docs/images/screens/theme-material-you.png" alt="Material You theme, library grid" width="400"><br><sub>Material You</sub></td>
  </tr>
  <tr>
    <td align="center" colspan="2"><img src="docs/images/screens/theme-synthwave.png" alt="Synthwave theme, library carousel" width="400"><br><sub>Synthwave</sub></td>
  </tr>
</table>

**Interface**

<table>
  <tr>
    <td align="center"><img src="docs/images/screens/welcome-setup.png" alt="Welcome setup" width="400"><br><sub>Welcome setup</sub></td>
    <td align="center"><img src="docs/images/screens/game-settings.png" alt="Per-game settings" width="400"><br><sub>Per-game settings</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/images/screens/drivers.png" alt="GPU drivers page" width="400"><br><sub>GPU drivers</sub></td>
    <td align="center"><img src="docs/images/screens/settings.png" alt="Settings home" width="400"><br><sub>Settings</sub></td>
  </tr>
  <tr>
    <td align="center" colspan="2"><img src="docs/images/screens/ingame-menu.png" alt="In-game side menu" width="400"><br><sub>In-game menu</sub></td>
  </tr>
</table>

**Controls**

<table>
  <tr>
    <td align="center"><img src="docs/images/screens/controls-overlay.png" alt="On-screen controls in game" width="400"><br><sub>On-screen controls</sub></td>
    <td align="center"><img src="docs/images/screens/controls-edit.png" alt="On-screen controls edit mode" width="400"><br><sub>Edit mode</sub></td>
  </tr>
  <tr>
    <td align="center" colspan="2"><img src="docs/images/screens/controls-mapping.png" alt="Physical controller mapping" width="400"><br><sub>Controller mapping</sub></td>
  </tr>
</table>

## Requirements

| | Minimum | Notes |
|---|---|---|
| Android | **11** (API 30) | |
| CPU | **64-bit ARM (arm64-v8a)** | No 32-bit or x86 builds. |
| GPU | **Vulkan 1.1** | Adreno 6xx/7xx is the main target. Mali works, with more issues (see [GPU drivers](#gpu-drivers)). |
| RAM | No fixed minimum | Tested down to 4 GB (Mi A3). Devices under 6 GB compile shaders on one thread. |
| Storage | Space for your games plus shader caches | |

Fractal is developed and tested on:

- **Retroid Pocket 5**: Snapdragon 865, Adreno 650, Android 13
- **POCO X6 Pro**: Dimensity 8300-Ultra, Mali-G615 MC6, Android 16
- **Anbernic RG Cube**: Unisoc T820, Mali-G57 MC4, Android 13
- **Xiaomi Mi A3**: Snapdragon 665, Adreno 610 (low-end phone reference)
- **AYN Odin 2 Mini**: Snapdragon 8 Gen 2, Adreno 740, Android 13
- **AYN Odin 3**: Snapdragon 8 Elite, Adreno 830, Android 15
- **AYN Thor**: Snapdragon 8 Gen 2, Adreno 740, Android 13, dual screen (GamePad on the bottom screen)

Wii U emulation is heavy. Expect full speed in lighter games on Snapdragon 865-class devices and lower frame rates in the
heaviest ones (Breath of the Wild, Xenoblade Chronicles X). Weaker GPUs, Mali in particular, will be slower.

## Installation

1. Download the APK from the [Releases](https://github.com/dfdx047/Fractal/releases) page.
2. Open it on your device and allow installing apps from that source when Android asks.
3. Open **Fractal**. The welcome setup walks you through language, theme, wallpaper, game folder, keys, graphic packs
   and GPU driver. Every step can be skipped and reopened later from **Options › Welcome setup**.

Fractal installs as its own app (`dev.dfd.fractal`) and does not touch other Cemu builds you may have installed.

## Getting started

### Your games

Fractal does **not** include or download games, keys or firmware. Use dumps of games you own, made from your own
console and discs. Do not ask for or share copyrighted files in this repository.

- Pick the folder with your games in the welcome setup or in **Options › Game folders**. Fractal also looks in the
  folders inside it.
- Supported formats: **.wua**, **.wux**, **.wud**, **.iso** and **.rpx** (and folders with `code/content/meta`).
- **Decrypted games** (.wua, or `code/content/meta` folders) work **without keys**.
- **Encrypted games** (.wud, .wux) need a `keys.txt` with the disc key of each game in the Fractal folder.
- Updates and DLC: use a .wua that contains them, or install them with **Options › Title manager**. The title manager can
  also convert installed content to .wua.
- Online features need `otp.bin` and `seeprom.bin` dumped from **your** console.

The **Options** menu is in the library's top bar (or **Start** on a controller). The Fractal folder is
`Android/data/dev.dfd.fractal/files`; **Options › Open Fractal folder** opens it in a file manager.

### Graphic packs

The community graphic packs add resolution and frame rate options and fix problems in some games. Download them in the
welcome setup or in **Options › Graphic packs**; they are strongly recommended. Some community fixes that were checked on
the test devices are turned on by default (for example the Need for Speed: Most Wanted U Bloom Fix) and can still be
turned off.

### Per-game settings

Press **Y** on a selected game (or pick **Edit game profile** in its menu) for its settings: Resolution & FPS, CPU,
graphics, GPU driver, graphic packs, saves and shader cache. Long-press a game (or press **Select**) for its menu:
export/import save, export/import shader cache, remove shader caches, create a home screen shortcut.

## GPU drivers

On Android the GPU driver matters as much as the emulator. Fractal lets you pick one globally or for each game.

**Adreno (Snapdragon)**

- **System driver (Qualcomm):** works out of the box. Some games hit bugs in its shader compiler; Fractal works around
  the ones found so far.
- **Turnip (Mesa):** an open-source driver that is often faster and more compatible. **Options › Drivers** lists builds
  by developer (including Samsung OneUI Turnip variants) and installs them with one tap. MrPurple666's T-series for
  Adreno 6xx/7xx is listed first and is a good starting point.
- On Turnip, Fractal renders in system memory by default (a per-game option, disabled in Mario Kart 8's default profile),
  which avoids GPU hangs seen with tiled rendering, and enables `sem_chain=0`, `depth_store_none=1` and
  `frag_only_barriers=1` by default.

**Samsung Xclipse (Exynos)**

- Exynos 2200/2400/2500 and 1480/1580 GPUs are detected and offered custom RADV drivers from five sources (untested on
  hardware yet; automatic fallback to the system driver applies if a driver fails).

**Mali**

- The system driver is the default (with Mali CSF/TBDR optimizations and `copy_via_buffer=0`). Custom drivers (PanVK
  builds including faux123's universal package and malisx2) can be installed from the same page but are **experimental**.

**If a driver fails** to start a game, Fractal runs it on the system driver, and on the next start switches the setting
that chose that driver back to the system driver and tells you why. Changing drivers clears only that driver's pipeline
cache; your shader cache is kept.

If a game shows broken graphics or crashes, trying another driver is the first thing to do, and the driver you used is
the most useful detail in a bug report.

## Frame generation

Frame generation creates in-between frames between the game's frames, using the shaders of
[Lossless Scaling](https://store.steampowered.com/app/993090/Lossless_Scaling/) (ported from Cemu Plus, which took it
from lsfg-vk and Eden). Fractal does **not** include or download Lossless Scaling: you import `Lossless.dll` from **your
own** copy (it is in its installation folder on Windows). The file is only read, never run.

1. Copy `Lossless.dll` to the device.
2. Import it in **Settings › Graphics › Frame generation** or in the **in-game menu › Frame generation**. It applies to
   every game.
3. Turn frame generation on and reopen the game (the Vulkan features it uses are enabled when the game starts).

Options, all also in the in-game menu and applied immediately:

- **Mode:** *Fixed multiplier* (2x, 3x or 4x every frame) or *Adaptive* (generates only what is missing to reach 60, 90
  or 120 FPS).
- **Motion estimation resolution:** Auto, 50%, 75% or 100%. Lower is lighter on the GPU.

It only works on the TV screen and forces VSync while it is on. It needs a driver with Vulkan memory model, float16 and
null descriptors; the status in the menu tells you whether your driver has them. The FPS counter shows the displayed
frames, the multiplier and the game's base FPS. Example: The Wind Waker HD on the AYN Thor, 30 FPS base → 60 FPS with
2x.

Generated frames do not change controller response or game speed: a game running at 20 FPS still responds like 20 FPS.

## Second screen (GamePad)

With **Show GamePad screen** on in the in-game menu, the GamePad shows:

- **on the other screen**, if there is one (AYN Thor, a monitor or TV connected by cable). The **GamePad on the second
  screen** option appears when Fractal finds that display, and you can turn it off to see the GamePad next to the TV;
- **next to the TV** on the same screen, in the position chosen in **Settings › General settings**.

**GamePad screen scaling** (Keep aspect ratio or Stretch) and **GamePad screen size** (25% to 100%) are in the in-game
menu, and touch follows the image. **Swap TV and GamePad** puts the TV image on the GamePad screen and vice versa. Your
choices are saved for the next games.

## Performance

Validated results on real hardware in **v0.3-beta** (repeated input scripts, warm shader cache):

| Device (GPU / Driver) | Game / Scene | v0.2-beta | v0.3-beta | Highlight |
|---|---|---:|---:|---|
| **AYN Odin 3** (`Adreno 830` / `Turnip Gen8`) | *Breath of the Wild* (`1080p` FPS++) | `54.56 FPS` | **`60.0 FPS`** | **+10.0%**, `0` frames >50 ms; with `Save battery`: **`11.05–11.78 W` (-15.7% to -21.0%)** & `1% low 54.2 FPS` |
| **AYN Odin 3** (`Adreno 830`) | *AC IV: Black Flag* / *AC III* / *Watch Dogs* | Broken / blackouts | **`59.8`** / **`60.1`** / **`52.4 FPS`** | All 3 Ubisoft titles fixed (0/5 bridge blackouts in AC IV) |
| **Retroid Pocket 5** (`Adreno 650` / `PurpleVK 25.1`) | *Breath of the Wild* (`720p`) | `24.46 FPS` *(pre-`44640dad`)* | **`27.18 FPS`** | **+11.1% FPS** (`1% low 18.31 → 20.04`), **-71%** `vkQueueSubmit` CPU stalls |
| **POCO X6 Pro** (`Mali-G615` / `System r44p1`) | *Breath of the Wild* (`540p` FPS++) | `14.6 FPS` | **`27.8 FPS`** | **+90.4% FPS**, **-90.9%** stutters >50 ms (`789 → 72`) |
| **POCO X6 Pro** (`Mali-G615` / `System r44p1`) | *Bayonetta 2* (`720p`) / *NFS MW U* (`900p`) | `40.8` / `25.9 FPS` | **`53.8`** / **`28.9 FPS`** | **+31.9%** / **+11.6%**, no 42 s audio crash in Bayonetta 2 |
| **Anbernic RG Cube** (`Mali-G57` / `System r40p0`) | *Darksiders II* / *Injustice* | `10.36` / `36.33 FPS` | **`15.1`** / **`41.0 FPS`** | **+45.8%** / **+12.9%**, `0` JIT fallbacks, `0` >50 ms in Injustice |
| **Xiaomi Mi A3** (`Adreno 610` / `Turnip T30`) | *Shovel Knight* (`180p`) / *DuckTales* (`180p`) | — / `11.78 FPS` | **`60.00`** / **`50.66 FPS`** | `0` JIT fallbacks in *SM3DW*; *DuckTales* **`4.3×`** faster |

- **AYN Thor:** The Wind Waker HD at 30 FPS (the game's cap), 60 with 2x frame generation.
- **POCO X6 Pro multi-engine AAA sweep (`v0.3-dev`):** *Batman: Arkham City* (`56.5 FPS`), *CoD: Black Ops II* (`46.3 FPS`), *FIFA 13* (`45.3 FPS`), *ZombiU* (`30.1 FPS`), *Resident Evil Revelations* (`29.9 FPS`), *Deus Ex HR* (`29.9 FPS`), *LEGO Batman 3* (`29.6 FPS`), *Darksiders Warmastered* (`28.7 FPS`).

## Known issues

- **Watch Dogs:** localized green bloom/reflection artifact on the wet stadium floor; on Adreno 830, Qualcomm System Gen8 and unpatched Turnip Gen8 V39 still hit compiler OOM at boot (~3.2 GB RSS — use patched Turnip Gen8); on RG Cube (Mali-G57) it gets stuck compiling large streamout shaders.
- **The Binding of Isaac: Rebirth (USA):** the room floor FBO renders empty/partial (0 or 1 of 4 quadrants) on both Adreno and Mali (audio and gameplay run with no crash).
- **Splinter Cell: Blacklist:** in missions only the sky and ground draw (same issue as official Cemu); intermittent guest heap corruption seen in 1 of 2 runs on the POCO.
- **The Legend of Zelda: The Wind Waker HD on RG Cube (Mali `r40p0`):** 3D scenes render solid red on the proprietary Mali driver (fixed by switching to `PanVK-FristOneRR v3.7.0`).
- **FIFA 13:** black pitch and stadium on every GPU (official Cemu #1907); occasional audio thread crash on the RP5 (~3 of 10 runs).
- **Mario Kart 8 on the Mi A3 (Adreno 610):** closes when loading a race (Qualcomm driver fault / Turnip T19 reboot).
- **Ninja Gaiden 3 on Turnip:** some dark heads and a blown-out sky in certain stages.
- **Xenoblade Chronicles X on the Qualcomm system driver:** characters turn into white silhouettes; use Turnip.
- **Pokkén Tournament on Odin 3 (Qualcomm system driver):** arena turns into colored noise in battles; use Turnip.
- **Mali:** slower and with more issues than Adreno; custom Mali drivers are experimental.

The full list, with what is being worked on, is in the [roadmap](docs/ROADMAP.md#in-progress).

## Controls

- **On-screen controls** show by default when no controller is connected. In the in-game menu you can edit them:
  move, resize, snap to a grid, change opacity, style and shape per button, save layouts as profiles, make a button a
  toggle or turbo, add macros (button combos or timed sequences) and shortcut buttons that run emulator actions.
- **Physical controllers** (built-in handheld controls, Bluetooth and USB gamepads) are mapped to an empty emulated
  controller automatically when connected. Player 1 is a Wii U GamePad by default. Mappings can be changed in
  **Settings › Controls**, and the Wii U HOME button maps to the controller's Mode/Guide button.
- **Hotkeys:** pause, screenshot, swap TV/GamePad screen, show or hide the on-screen controls, FPS counter, aspect ratio,
  upscale filter and motion.
- **In-game menu:** GamePad screen (on the second screen, with its own scaling and size), TV/GamePad swap, scaling, frame generation, FPS counter, upscale filter and sharpness, VSync,
  on-screen controls, controller mapping, hotkeys, pause and screenshots (saved to `Pictures/Fractal`).

## What Fractal fixes

Fractal started from SSimco's Android port of Cemu and has since added more than 350 commits of its own, plus a merge of
the official Cemu `main` branch. Some fixes are in the emulator core that the PC version shares, so they also
address problems that exist in official Cemu:

| Game | Problem | Fixed by |
|---|---|---|
| The Amazing Spider-Man | Never shows a picture (listed as "no display" on the Cemu compatibility wiki) & `__ghsLock` deadlock on Android | `GX2CopySurface` scan-buffer presentation, register write bounds guard, guest `OSMutex` for `__ghsLock` |
| Assassin's Creed III | Blue terrain, ragdoll explosion & `#060E17` blackout | Conservative non-zero pending CPU occlusion queries (`GX2`) + IML register allocator fix preserving suffix edges in `IMLRA_TrimRangeToUse` |
| Assassin's Creed IV: Black Flag | Bridge blackouts and geometry culling | Conservative pending CPU occlusion queries (`GX2`) + upstream `MFTB`/`STWCX` fixes (0/5 blackouts at ~60 FPS on Odin 3) |
| Watch Dogs | Boot/gameplay crashes, frozen picture, overexposure, VS collisions & Gen8 OOM | 128 KiB aligned guest memory, streamout readback, no face culling on rects, boot race patch, complete `auxHash` semantics/dimensions, `relread_select=0` for streamout |
| Injustice: Gods Among Us | GPU hang, stretched fighters | Shader loop constants emulated, streamout offsets corrected |
| Need for Speed: Most Wanted U | Engine sound pops/crackles & v0 white foliage without update | `AXDecodeAdpcmData`, full-precision biquad history, `legacyAuxHash` fallback restoring custom shader graphic packs on both v0 and v32 |
| Bayonetta 2 | Crash ~42 s in on Release builds (`SIGTRAP`) | Removed legacy `assert_dbg()` in `AXSetVoiceDeviceMix(AX_DEV_RMT)` |
| Every game | Precompiled shaders rebuilt in game; shader cache corruption at growth | Pipeline state built from cached registers; file table entry written with relocated table & self-healing cache |

And many fixes for Android GPUs and drivers: Tekken Tag Tournament 2, Ninja Gaiden 3: Razor's Edge, Xenoblade Chronicles X,
Mario Kart 8 (Adreno 650), Pokkén Tournament, Breath of the Wild, Batman: Arkham Origins, PowerVR BXM-8-256 and more. The
full list, with the commits behind each item, is in the [roadmap](docs/ROADMAP.md).

## Reporting bugs

Bug reports with a debug report attached are the fastest way to get a game fixed.

1. Reproduce the problem (crash, freeze or graphics bug), then open Fractal again.
2. In the library, open **Options › Share debug report**. Fractal builds `debug_report.zip` with `log.txt`, the log of
   the previous session (useful after a crash), the last two game sessions (device, driver, settings, frame times and
   problems found), `settings.xml` and the profiles of those games.
3. Save or send the zip, then open a [new issue](https://github.com/dfdx047/Fractal/issues/new/choose) and attach it.

Include the device, SoC, Android version, GPU driver, the game with its **Title ID** and version, and the steps to
reproduce. `settings.xml` contains the paths of your game folders; remove anything you don't want to share.

**Please do not report Fractal bugs to the Cemu team.** If a game also fails the same way in official Cemu on PC, say so
in the issue.

## Roadmap and changelog

- [Roadmap](docs/ROADMAP.md): what is done, what is being worked on, what is planned
- [Changelog](CHANGELOG.md)

## Building from source

See [BUILD.md](BUILD.md#android). The Android project is in `src/android` (Gradle, NDK). Contributions are welcome; read
[CONTRIBUTING.md](CONTRIBUTING.md) first.

## Credits

Fractal stands on the work of:

- **[Cemu](https://github.com/cemu-project/Cemu)** by the Cemu team: the emulator core (PowerPC recompiler, Latte GPU
  emulation, Cafe OS, audio, input) and most of the code in this repository.
- **[Cemu Android port](https://github.com/SSimco/Cemu)** by SSimco: the Android build, JNI layer, Kotlin/Jetpack
  Compose app and ARM64 work that Fractal is forked from.
- **[Cemu Plus](https://github.com/danielcamilo1/cemu-plus)** by danielcamilo1: AMD FSR 1 and Snapdragon GSR upscaling
  with RCAS sharpening, Lossless Scaling frame generation, the misaligned 64-bit atomics fix (Star Fox Zero), crash
  details in the log, and two texture and logging fixes.
- **[lsfg-vk](https://github.com/PancakeTAS/lsfg-vk)** and **[Eden](https://git.eden-emu.dev/eden-emu/eden)**: the
  Vulkan implementation of Lossless Scaling frame generation that Cemu Plus ported.
- **[SapphireRhodonite](https://github.com/SapphireRhodonite/Cemu)**: the base for the GamePad on the second screen
  (`android-port-dual` branch).
- **[Winlator-Ludashi](https://github.com/StevenMXZ/Winlator-Ludashi)** by StevenMXZ: the Performance HUD ported into
  Fractal (GPL-3.0).
- **Community & contributors:** everyone sharing shader caches in [Fractal_Shaders](https://github.com/dfdx047/Fractal_Shaders)
  and reporting/testing issues on GitHub.
- **GPU driver projects** listed in the app's drivers page, each credited with its name and link. Fractal does not
  bundle any driver.
- **[Cemu graphic packs](https://github.com/cemu-project/cemu_graphic_packs)** community.
- **Fonts:** Space Grotesk and Inter (SIL Open Font License 1.1).

Details are in [NOTICE.md](NOTICE.md).

## How to Credit

If you fork, redistribute, or reuse code from Fractal, keep [LICENSE.txt](LICENSE.txt) and [NOTICE.md](NOTICE.md) intact and preserve credit to:

- **DFD (dfdx047)** — [https://github.com/dfdx047/Fractal](https://github.com/dfdx047/Fractal) (Fractal Android port and additions)
- **Cemu** (`cemu-project/Cemu`), **SSimco** (Cemu Android port), **danielcamilo1** (`cemu-plus`), and all upstream contributors listed in [NOTICE.md](NOTICE.md)

## License

Fractal is licensed under the [Mozilla Public License 2.0](LICENSE.txt), like Cemu. Files in `dependencies/` and some
files in `src/` keep the licenses stated in their headers. Frame generation
(`src/Cafe/HW/Latte/Renderer/Vulkan/FrameGen/`) is **GPL-3.0 or later**, so the APK, which includes it, also follows the
terms of the GPL-3.0. See [NOTICE.md](NOTICE.md).

Fractal is not affiliated with or endorsed by Nintendo. Wii U is a trademark of Nintendo. Fractal is not an official
Cemu release.
