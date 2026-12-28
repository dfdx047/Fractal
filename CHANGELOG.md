# Changelog

All notable changes to Fractal. Commit references point to `github.com/dfdx047/Fractal/commit/<hash>`; the
[roadmap](docs/ROADMAP.md) has the full list with the problem behind each fix.

Translations (release notes): v0.4-beta [Português (Brasil)](docs/release/v0.4-beta.md#português-brasil) ·
[Español](docs/release/v0.4-beta.md#español); v0.3-beta [Português (Brasil)](docs/release-notes/v0.3-beta.md#português-brasil) ·
[Español](docs/release-notes/v0.3-beta.md#español); v0.2-beta [Português (Brasil)](docs/release-notes/v0.2-beta.md#português-brasil) ·
[Español](docs/release-notes/v0.2-beta.md#español); v0.1-beta
[Português (Brasil)](docs/release-notes/v0.1-beta.md#português-brasil) ·
[Español](docs/release-notes/v0.1-beta.md#español).

## v0.4-beta (2026-12-28)

### Added

- **Native ZeroFG v1.3.0 optical-flow frame generation:** selectable `ReallyZero`, `Zero` (Quality), and `ZeroLight`
  presets with `Auto`, `Compat` (Mali), and `Lite` (Vulkan 1.1 graphics fallback for Adreno 610) backends, automatic
  60 / 90 / 120 Hz pacing (up to 4x / 120 FPS on 120 Hz displays + anti-stall FIFO cap on 60 Hz panels), Adreno 8xx
  KGSL preemption guard, finite 2 s swapchain fence timeout, and safe `SuspendAndDrain()` / `ResetHistoryAndResume()`
  across Save States and sleep/wake (`75c17108`, `c44f0143`, `494a9f81`, `e02260db`, `53506d03`).
- **PPSSPP-style 5-slot Save States (`.fsst`):** visual 16:9 thumbnails, Quick Save/Load, **Undo Load**, CRC32 + RPX
  hash verification, *Cold Restart* fallback, and 4 MB streaming Zstd compression (**+31 MB `VmHWM`** delta across 3/3
  consecutive Save/Load cycles on 4 GB RAM Mi A3, 0 OOM) (`3426d4e9`, `e02260db`).
- **Single-swapchain GamePad PiP & dual-screen support (#46, #47):** composites the GamePad (DRC) directly in the TV
  Vulkan output render pass with **0.0% FPS overhead** (RP5 *SM3DW* `59.90` vs `59.90 FPS`, `1% low 56.25`), prioritizes
  built-in secondary displays on dual-screen handhelds (AYN Thor `#47`), and adds an on-screen **Simulated Gyroscope**
  overlay (`#46`) (`0e5be19a`, `bed1205b`).
- **Per-game controller profiles (`TitleId`) & deadzone/gyro controls (#46, #49):** per-game P1 controller type
  (`GamePad VPAD`, `Pro Controller`, `Classic`), per-game GamePad display mode, configurable **Scaled Radial Deadzone**
  (`5–30%`), live gyro sensitivity (`50–250%`), automatic controller requirement hints, and `resetAllActiveInputs()` on
  focus loss / pause / menu open (`01f0fb1c`).
- **Streaming external Update/DLC installer & `keys.txt` manager (#39):** install Updates/DLCs directly from `.zip`
  archives or NUS/Loadiine folders with `TitleId` verification (`b873bc3b`) and import/reload `keys.txt` live in-app
  (`494a9f81`).
- **Smart Auto GamePad → TV audio mixer (#36):** orthogonal residual extraction brings GamePad-only voices (*Star Fox
  Zero*) to TV output without saturating mirrored games (*SM3DW*), plus post-LoadState DMA/Cubeb flush (`0e5be19a`,
  `494a9f81`).

### Performance

- **SmartFramePacer (1:2 early CPU/GX2 draw skip) & tuned `LatteDRS`:** skips GPU draw/texture work early in
  `draw_beginSequence()` while keeping 100% Wii U logic/physics/audio speed, paired with asymmetric-EWMA `LatteDRS`
  hysteresis and LIFO burst pipeline prioritization (`40452d62`).
  - **Mi A3 (Adreno 610):** *SM3DW* **58.83 FPS median** (`1% low 36.57`, `0` JIT fallbacks), **-92%** audio underruns.
  - **RG Cube (Mali-G57):** *SM3DW* **59.88 FPS median** (`1% low 55.22`, `0` JIT fallbacks), dynamic `100% ↔ 75%` DRS.
  - **POCO X6 Pro (Mali-G615):** *BotW* (`720p`) **+11.2%** (`16.96 → 18.86 FPS`, `1% low 14.37 → 15.13`) with RAM
    steady at **76–78%** (earlier Mali 6–8 GB texture eviction, `#44`, `#52`, `62c070c8`, `1d776e8b`).
- **O(1) `CubebAPI` circular ring buffer & anti-click ramp (#38):** removes mutex-held `std::vector::erase()` memmoves,
  enforces `>= 33 ms` Android jitter cushion, and adds a 32-frame fade-out/fade-in ramp on underruns (`1d776e8b`).

### Fixed

- **Call of Duty: Black Ops II (#40):** implemented missing **DRC0 AUX bus store** and fixed inverted 1-pole LPF
  feedback sign (`+ b0`) in `snd_core/ax_mix.cpp`, restoring rifle shots, machine gun fire, mortars, and grenade
  explosions at 59.95 FPS without external `.rpl` files (`53506d03`).
- **Game & Wario (#33):** added null-attachment guards in `LatteMRT::UpdateCurrentFBO()` fixing `SIGSEGV 0x8` (`59.84`
  FPS on POCO X6 Pro) (`1d776e8b`).
- **The Amazing Spider-Man 2 (#34):** atomic `.tmp` rename & `.loading` crash-sentinel for Mali driver pipeline cache
  (`59.85 FPS` on RG Cube, `0` crashes) (`e02260db`).
- **Paper Mario: Color Splash (#35):** Port Prisma shader stability & 3/3 ZeroFG x2 suspend/resume cycles on Odin 3
  (`60.1–61.9 FPS` presented, `0` `DEVICE_LOST`) (`e02260db`, `40452d62`).
- **Watch Dogs (#49):** removed orthogonal `kMinAxisValue` stick drift, fixed `fc6d1ab8` interpreter fallback, added
  streamout dedup; verified 5m 55s real Chicago 3D gameplay on POCO X6 Pro (`0` drift, `0` stuck buttons, `0` JIT
  fallbacks, `0` stalls after 2m 12s) (`62c070c8`, `01f0fb1c`, `1d776e8b`).
- **Large `.wux`/`.wud` > 4 GB, JIT opcodes & Vulkan output shader:** 64-bit `pread64` + `FST.cpp` overflow fixes
  (`62c070c8`, `494a9f81`), ARM64 JIT `fmsub`/`mcrxr`/`nego.`/`mullwo.`/`fctiw` (`#51`), ADPCM `yn1/yn2` +
  `AX_DecodeSamplesPCM8_NoSrc` (`62c070c8`), and output shader `max(rgb, 0.0)` / `alpha = 1.0` / `VkSubpassDependency`
  hardening (`#32`, `#41`, `#42`) (`1d776e8b`).

## v0.3-beta (2026-12-06)

### Added

- **Xbox 360-style frosted 3D carousel & selectable cover styles:** 6 selectable cover styles in **Settings › Appearance**
  (*Frosted 3D stack*, *Heavy frosted glass*, *Frosted flat*, *Sharp 3D stack*, *Classic flat*, *Minimal spotlight*), plus a
  **Game art backdrop** toggle and Glass/Blur sliders active whenever a glass theme or frosted carousel style is chosen
  (`095541c7`, `924c0319`).
- **Overhauled Settings & redesigned About Fractal screen:** categorized Settings home, clean *About Fractal* page with
  dedicated YouTube (`@DFDX47`), Discord, Ko-fi, and GitHub (`dfdx047/Fractal`) cards, and a separate *Libraries & legal
  notices* screen (`095541c7`, `924c0319`).
- **Built-in auto-updater (#19):** silent background checks (throttled to 6 h) with Android notification + manual check,
  download, and direct APK installation inside **Settings › Check for updates** (`095541c7`).
- **OneUI Turnip drivers (#21):** Samsung OneUI Turnip driver variants remain offered in **Drivers** even when the exact
  Adreno generation is unknown (`095541c7`, `393e831c`).
- **KGSL sysfs GPU load in HUD:** prefers `/sys/class/kgsl/kgsl-3d0/gpubusy` hardware counters on Adreno so custom drivers
  like PurpleVK 25.1 no longer under-report GPU load (`44640dad`).

### Performance

- **ARM Mali CSF & TBDR optimizations:** GPU-family-tagged `vkpipeline.bin`, `LOAD_OP_DONT_CARE` on full-surface copies,
  fragment-only image barriers (`67f4643f`), `sem_chain=0` + `depth_store_none=1` + self-dependency pass-split avoidance
  (`75fa8b8f`), batched src+dst image barriers (`d4f67a6b`), and `copy_via_buffer=0` default on Mali (`7edd9b16`).
  **POCO X6 Pro (Mali-G615):** *Breath of the Wild* (`540p`) jumped **14.6 → 27.8 fps (+90.4%)** with **-90.9%**
  stutters >50 ms (`789 → 72`); *Bayonetta 2* (`720p`) jumped **40.8 → 53.8 fps (+31.9%)**.
- **Prologue command buffer & pipeline preload cap:** idle `bufferCache_upload` and `texture_copyImageSubData` copies
  record into `m_prologueCommandBuffers` without breaking render passes (`cc877c66`, `3be21c9d`, `a3d54fca`);
  `vkpipeline.bin` preload threads capped (`1` for <6 GB RAM, `2` for ≥6 GB) with early-return leak fixes (`05e3c98b`).
- **Mesa Turnip defaults:** `sem_chain=0`, `depth_store_none=1`, and `frag_only_barriers=1` enabled by default on Turnip
  (`44640dad`). **Retroid Pocket 5 (PurpleVK 25.1):** *BotW* (`720p`) **24.46 → 27.18 fps (+11.1%)** with **-71%**
  `vkQueueSubmit` CPU stalls.
- **BufferCache, TextureView & Vulkan dispatch:** exact streamout page count + deferred GPU-busy offset freeing
  (`44747bd7`), dynamic texture sync skip + slice batching (`515328ab`), scissor/blend-constant dedup + contiguous VB
  binds (`65355f1f`), ARMv8 CRC32C page hashing + zero-copy idle upload (`466c05de`, `a755e579`), per-DS texture marking
  cache + clean UB sync skip (`9fcfd316`), 8-entry BufferCache MRU (`f1fe8d03`), and 2048 power-of-2 buckets in
  `LatteTextureView` (`fabeb6df`).
- **3 waves of PowerPC → ARM64 JIT optimizations:** logical immediates, `rev16`, `fcmp` flag reuse (`a0530309`), inline
  `fres`/`frsqrte`/`ps_res`/`ps_rsqrte` (`42ebef32`), `ubfx`/`ubfiz` & 3-operand `rlwinm`/`rlwimi` (`ab8377bb`),
  `bic`/`orn`/`eon`/`mvn` (`82892df6`), 3-operand FPU/PS & fused PS multiply-add (`94d0edab`), fused `ands`/`bics`,
  direct carry ops, cold `divw`, dedup `frsp` & `ps_cmpo0/1` (`7eb86634`). Removes `372,523` ARM64 instructions (`-1.49 MB`)
  in *BotW*. **Odin 3:** *BotW* (`1080p` FPS++) reached **60.0 fps** (`+10.0%`); **RG Cube:** *Darksiders II* **+45.8%**
  (`10.36 → 15.1 fps`), *Injustice* up to **41.0 fps**.
- **Save battery on all-big SoCs:** keeps threads off prime cores (`0x3f`) on Snapdragon 8 Elite when *Save battery* is on
  (`2fca1f61`). **Odin 3 (*BotW* `1080p`):** **13.98 → 11.05–11.78 W (-15.7% to -21.0%)**, `1% low` **48.0 → 54.2 fps**.

### Fixed

- **Assassin's Creed III:** fixed blue terrain/rocks via conservative non-zero pending CPU occlusion queries (`01d39116`)
  and fixed ragdoll explosion + `#060E17` blackout by preserving suffix input edges in `IMLRA_TrimRangeToUse` (`0d665ab9`).
  60.1 / 56.4 fps on Odin 3, 31.3 fps on POCO X6 Pro with 0 blackouts.
- **Assassin's Creed IV: Black Flag:** conservative pending CPU occlusion queries (`01d39116`) + upstream `MFTB`/`STWCX`
  fixes (`85c0b8c5`); 0/5 bridge blackouts at 59.4–59.8 fps on Odin 3.
- **Watch Dogs:** fixed overexposure, vertex shader cache collisions, and Adreno 830 compiler OOM via complete `auxHash`
  (`0dd9c5ba`, `b396d16e`), `relread_select=0` for streamout (`38ad1151`), and local `PSInputTable` in `RECTS` GS (`6f0aaa8d`).
- **Bayonetta 2:** removed legacy `assert_dbg()` in `AXSetVoiceDeviceMix(AX_DEV_RMT)` causing `SIGTRAP` ~42 s in (`ac179ef1`)
  and added `drawdone=false` default profile (`75fa8b8f`).
- **Need for Speed: Most Wanted U (v0):** kept `legacyAuxHash` fallback in `LatteShader.cpp` restoring custom shader
  graphic packs such as "Bloom Fix" on both v0 and v32 (`17858057`).
- **Batman: Arkham Origins / `LatteTextureViewVk` UAF:** cleared deleted texture views and descriptor sets from renderer
  state (`9497407f`).
- **Upstream Cemu ports:** `MFTB`/`STWCX` (`85c0b8c5`), PPCRec invalidation range tracking (`1e48403a`), identity
  attachment views & `AX_DEV_RMT` mix/DRC null check (`54d79339`, `14a1e5f9`), `BC1`/generic bpp linear readback
  (`c818bc72`), and Tekken Tag Tournament 2 workarounds (`f3b3756c`).
- **Community issues closed:**
  - **#12:** multitouch pointer ownership & `slideBetweenButtons` in `InputOverlayView` (`5e2c9e86`).
  - **#15 / #25:** PowerVR BXM-8-256 crash in `vkCreateGraphicsPipelines` (`859caea3`).
  - **#17:** *The Amazing Spider-Man* register write bounds guard & guest `OSMutex` for `__ghsLock` (`baa694c1`).
  - **#18:** *Mario Kart 8* `turnipSysmem = false` default profiles preventing Adreno 650 hard reboots (`5179a4de`).
  - **#22:** emulation stuck on loading dialog with external USB-C / desktop displays (`c74edbfa`).
  - **#23:** `GameTitleLoader` race condition / UAF crash (`411704f9`).
- **Responsive portrait & 1:1 launcher layout:** fixed action button clipping on square (`720×720`) and portrait screens,
  adaptive top nav on `<600 dp`, and synchronized system bar contrast (`2394fa9a`).

## v0.2-beta (2026-11-21)

### Added

- **Performance HUD:** FPS, CPU and GPU load, CPU and battery temperatures, RAM, power draw, battery level and charging
  and the GPU model over the game, drawn in the look of each app theme (Solid, Liquid Glass, Blur, Material You,
  Synthwave). Ported from StevenMXZ's Winlator-Ludashi HUD (GPL-3.0). Items, size, background opacity, row or column
  and position (presets or dragged with a finger) in the overlay settings and in the in-game menu. GPU usage comes from
  the emulator's own command buffer timestamps on phones that hide their GPU load (Mi A3, Kirby: fps unchanged,
  28.9 vs 29.1). The classic overlay's frame time, frame generation, draw calls and Fractal's own CPU and RAM use are
  HUD items too (`bc5372e2`, `b558e01a`, `378222ec`).
- **Graphic packs and cheats in the in-game menu:** the running game's packs, cheats and mods; turning a pack on or off
  or changing a preset applies it to the running game like Cemu's graphic packs window on PC. Packs with texture rules
  (most resolution packs) still need a restart, and a message says which of the two happened (issue #5) (`c6522627`).
- **Game settings in the in-game menu:** the running game's profile opens with the game paused, changes are saved at once
  and **Restart game** relaunches the title so they take effect (`98364ff2`).
- **Community shader caches** ([Fractal_Shaders](https://github.com/dfdx047/Fractal_Shaders)): a section in each game's
  settings downloads the shared cache, checks its size and version, backs up the local cache and merges the new entries
  into it. Sharing is anonymous (no GitHub account, each install sends only a random id) and every submission is
  reviewed before it is merged. Tested with Deus Ex: shared from the POCO, downloaded on the RP5, which then built all 92
  large shaders on the loading screen instead of during play (`63968db1`, `c75e10c7`).
- **Data folder of your choice** (Settings › System › Emulator data folder): a folder in internal storage or on an SD
  card instead of `Android/data`, which newer Android versions hide and which is deleted with the app. The data is moved
  (with progress when copied), the default folder is used again if the chosen one becomes unusable, and going back can
  move the data back or leave it (`5f607b21`, `af271be2`).
- **Mod install** from a .zip or a folder in the graphic packs screen. Packs with `rules.txt` go to `graphicPacks/mods`;
  console mods (SDCafiine `content`/`aoc`/`code` folders) ask for the game and get a `rules.txt` (`5f607b21`).
- **Samsung Xclipse GPUs** (Exynos 2200/2400/2500, 1480/1580) are detected and get RADV custom drivers in the drivers
  screen (JimVulkan, paulowesll, JesusChapman, aaditya-v-more, nowhere02). Not tested on an Xclipse device yet; if a
  driver fails, the driver guard goes back to the system driver (`8da0d804`).
- faux123's universal PanVK package for Mali-G57/G77/G610/G710 class GPUs in the driver list (`45be70a4`).
- **Controller type per game:** "Player 1 controller" (GamePad / Pro / Classic / Wiimote) in the game settings. About
  20 s into a game, a one-time hint when the game may ignore the setup (a Pro Controller in a game that reads the
  GamePad, or the reverse), with a button that sets it for this game. "Nintendo button layout" option; controller slots
  named "Player N · type" (`5e6c4e42`).
- **Gyro calibration:** "Calibrate gyro" in the in-game menu (and a hotkey) takes the position the device is held in as
  the pose that aims straight ahead in games that aim by tilting the GamePad (Splatoon); "Reset gyro calibration" goes
  back to the device's own axes. The motion estimate now starts at the device's tilt instead of sliding there over
  about 10 s (Splatoon's aim drifted to the floor or the sky after motion was turned on), the axes follow the display
  when it turns 180 degrees, and a stall of more than a second no longer feeds a huge time step to the estimate
  (`71f9f21a`).
- **Resolution hint:** after a minute of play at a median under 22 fps, a game whose graphic packs have a resolution
  option is offered 640x360 once, with a restart. On an Adreno 610: Kirby and the Rainbow Curse 12 → 27 fps, NSMBU
  20 → 34, Captain Toad 16 → 30 (`08c67298`).
- **Menu music and sounds:** library music per theme (an intro, then a gapless loop) and menu sound effects, each with
  on/off and volume; your own music file and effects (up to 5 s each) in Appearance › Sounds
  (`98364ff2`, `f1d24be9`, `c8e0da47`).
- **Debug report offer:** after a crash or a freeze, the next launch offers to share the debug report and says where to
  post it (issue #2) (`40d57923`).

### Performance

- **Streamout copies at the end of the render pass:** games that use streamout (transform feedback) no longer end the
  render pass on every draw that writes it; the copies to the buffer cache wait for the pass to end. Call of Duty: Black
  Ops II on the POCO: 17.2 → 34.6 fps on the Mali driver, 3.0 → 15.7 on PanVK; Sonic & All-Stars Racing 20.8 → 22.7.
  `so_defer_copies=0` in `perf/tuning.txt` turns it off (`451ecf49`).
- **Less RAM from guest memory clears:** clears of 16 KB or more skip 4 KB pages that are already zero, so Android does
  not have to back them with real memory. Mario Kart 8 on the Mi A3: 1410 → 997 MB of RAM 100 s in; Watch Dogs skips
  512 MB of clears. No fps change. `lazy_zero=0` turns it off (`e4ae9d51`).

- **BC1-BC3 textures as ASTC 4x4 on drivers without BCn** (the Qualcomm and Mali drivers): instead of decoding them to
  RGBA8 (4-8x larger), Fractal transcodes them to ASTC 4x4 on the CPU, at 8 bits per texel (BC1 53-58 dB, BC3 48.5 dB
  against the original). Super Mario 3D World on the Mi A3: texture memory 272 → 144 MB; Captain Toad 35.9 → 37.2 fps
  on the Mi A3, Batman: Arkham City 37.8 → 38.8 fps on the POCO. Regression on the RP5, POCO, Mi A3 and Odin 3 with every
  driver, no crash. `bc_transcode=0` in `perf/tuning.txt` turns it off; BC4/BC5 to EAC (`bc_transcode_etc`) and texture
  decode workers (`tex_decode_threads`) are in the build, off by default (`e7ca709f`).

- **ARMv8 extensions and NEON:** optional ARMv8 extensions (AES, PMULL, CRC32, LSE atomics, FP16, dot product) are
  detected at runtime, so the build stays ARMv8.0-A for every arm64-v8a phone (`b1078675`). Measured on the POCO X6 Pro
  (Dimensity 8300):
  - AES-128 with the Crypto Extension for encrypted disc reads (WUD/WUX sectors, NUS content): 32 MB/s → 4.1 GB/s for a
    32 KiB sector (`852801bb`).
  - CRC32 instructions for the checks of every RPX/RPL section at load: 1.2 → 13.6 GB/s (`64efc3e5`).
  - Index buffer maximum that skips the primitive restart index, with NEON: 30000 u16 indices 51.5 → 4.3 µs, u32
    35.6 → 8.4 µs (`bd6af3dc`).
  - BC1-BC5 texture decoding on the CPU (GPUs without BCn, such as Mali) through an 8 bit palette per block and NEON
    table lookups, bit exact with the old code: 1024x1024 BC1 4.0 → 1.5 ms, BC3 5.7 → 2.8, BC4 3.8 → 1.3, BC5 7.0 → 3.2
    (`c4e6b0aa`).
- **Big cores:** the emulated CPU cores and the GPU command thread stay off the little cluster (CPUs below 75% of the
  largest `cpu_capacity`); Android put them on the Cortex-A55 of the Snapdragon 865 often enough to cost a lot. Amazing
  Spider-Man 2 on the Retroid Pocket 5: 34.9 → 40.3 fps with CPU use 262 → 193 %. No change on the POCO X6 Pro and the
  Mi A3; nothing is pinned on CPUs without a little cluster (Snapdragon 8 Elite). `big_cores=0` in `perf/tuning.txt`
  turns it off (`683c6772`).
- **Save battery** (general settings, off by default): a game capped at its frame rate with time to spare kept a host
  core at 100% spinning in the emulated main core's idle loop. With the option on, the loop sleeps (at most 100 µs,
  until the next alarm) when the core was idle at least 80% of the last 250 ms and has been idle for 2 ms; a game that
  needs the core keeps spinning. Splatoon on the Odin 3: 6.7 → 4.8 W, CPU 144 → 120%; NSMBU on the RP5: CPU 147 → 131%.
  It costs 2-3 fps of 1% low (Splatoon 57 → 54, NSMBU 49 → 47); Super Mario 3D World on the RP5, the POCO X6 Pro and the
  Mi A3 unchanged. `save_battery`, `idle_sleep_min_pct`, `idle_spin_us` and `idle_wait_max_us` in `perf/tuning.txt`
  (`2b5b0dca`, `fb53ac0b`).
- **Profile guided optimization (PGO):** the native library is built with a profile collected on the Odin 3, the POCO
  X6 Pro and the Mi A3 (19 games, `src/android/pgo/fractal.profdata`). Watch Dogs on the Odin 3: 51.4 → 56.1 fps (1% low
  41 → 45); Bayonetta 2 and AC III on the POCO slightly up; Retroid Pocket 5 and Mi A3 unchanged. `FRACTAL_PGO=off`
  builds without it, `FRACTAL_PGO=generate` builds the instrumented library that collects a new profile (`0893c8b5`).
- **Android performance hints (ADPF):** a hint session for the emulated CPU cores and the GPU thread that reports each
  frame's work to the CPU governor; off by default because it cost fps on the POCO (Bayonetta 2 33.2 → 26.3) and 1% lows
  on the Odin 3, and saved 7% power in Watch Dogs. `adpf=1` in `perf/tuning.txt` turns it on (`0893c8b5`).
- **Recompiler:** `addo`/`subfo`/`addco`/`subfco`, `mfxer`/`mtxer`, `fcmpo`, `bdnzf`-style branches, conditional far
  branches, `subfme`, `divwo`/`divwuo` and `bcl 20` no longer send functions to the interpreter, and a huge contiguous
  function is translated in windows instead of whole for every new entry. Teslagrad on the Mi A3: host code 118 → 39 MB,
  1 % low 3.7 → 10.3 fps, interpreted functions 770 → 157 → 0; Disney Infinity 2.0: 145 → 0 (`66f59e89`, `85b29bd9`).

### Fixed

- **Shader and pipeline caches:** when a cache file grew, the relocated file table's own entry was written at the old
  table offset, into the new table, leaving an entry that claimed ~4 GB. Reading it took 2 GB of RAM at boot (Super
  Mario 3D World on the Mi A3 was killed by Android) and made every later pipeline read as corrupted (1247 of 1252
  recompiled). The entry is now written with the table, and damaged entries are dropped when the cache opens, so caches
  that were already damaged heal themselves. The same bug is in Cemu upstream (`9b3dde81`).
- **The Legend of Zelda: Breath of the Wild:** fell from 39 to 11 fps in the open world on Turnip (Odin 3, 1080p pack)
  since the Paper Mario fix below: every draw that samples its own color attachment copied the whole attachment first,
  ~330 times per frame. Pixel shaders that do it more than 8 times in a frame go back to the feedback loop; filter passes
  like Paper Mario's (once per frame) keep the copy. On PanVK it also lifted Need for Speed: Most Wanted U (9 to 18 fps),
  Resident Evil Revelations (13 to 23 fps) and FIFA 13 (36 to 46 fps) (`4edbc727`).
- **Same fix on the Mali and Qualcomm system drivers:** without `VK_EXT_attachment_feedback_loop_layout` those shaders
  still copied the attachment before every draw. They now split the render pass, as before the copy existed; filter
  passes (Paper Mario, Assassin's Creed IV's bloom) keep the copy. POCO X6 Pro (Mali): Need for Speed: Most Wanted U
  17.2 → 28.8 fps, Resident Evil Revelations 24.9 → 30.0 fps, Breath of the Wild 5.9 → 15.6 fps (opening); RP5 (Qualcomm): Ninja
  Gaiden 3 Razor's Edge 35.5 → 38.3 fps, the rest the same or slightly better (`b96b5dca`).
- **Frame generation** halved the game's own frame rate on phones that keep apps at 60 Hz (Moto Edge 30 Ultra, issue
  #9): the generated frames wait for the display. While frame generation is on, Fractal now asks Android for the
  display's highest refresh rate (`0f0cc53b`).
- **Super Smash Bros. for Wii U:** froze loading a stage on the RP5. `OSMutex` now has priority inheritance, as Cafe OS
  does. Default profile on the system driver: with Turnip the RP5 rebooted at the end of 4 of 4 matches
  (`5568a685`, `614d2531`).
- **Splinter Cell: Blacklist:** crash 27 s into the game (copy into a 1D surface) (`dd40e27e`); locked at 20 fps on every
  device and stuck on the mission loading screen on the RP5: occlusion query results now reach the game while the GPU is
  idle, 30 fps (its cap) on the POCO and the RP5 (`1557a268`); `OSGetMapVirtAddrRange` and `OSGetDataPhysAddrRange`
  implemented (`ad5d1dc1`).
- **Monster Hunter 3 Ultimate:** crash or freeze 245 s into a new game, when the opening movie ends (a race in the game's
  streaming loader); 6/6 runs reach the village (`dd4aa043`).
- **Batman: Arkham City:** froze for good after New Game ("Saving...") on every device: occlusion queries that ended with
  no host query running never finished (`e5dc06a1`).
- **Breath of the Wild:** closed while loading a community shader cache (issue #3): fetch shaders with 5-8 or 13-16
  fetches were misread; upstream Cemu has the same check (`42a2fbd7`).
- **New Super Mario Bros. U:** crash 57 s into the boot on slower phones (Mi A3), without the "Title Screen Crash Fix"
  pack (`ff719783`).
- **Resident Evil Revelations:** crash on Mali (system driver and PanVK) right after the opening (`71f3a05a`).
- **Yoshi's Woolly World:** on the Mali driver Yoshi and the enemies were missing and black patches covered the yarn:
  streamout through `VK_EXT_transform_feedback` where vertex pipeline stores are missing, and BC4/BC5 SNORM textures
  (normal maps, in any game) decoded correctly on the CPU (`95904874`). Default profile on the system driver: Turnip T30
  hung the RP5 GPU in World 1-1 (`5c8f856d`).
- **Pikmin 3:** Qualcomm driver crash on shaders that read and write registers by index (`ab851c1a`).
- **Twilight Princess HD:** black minimap on the Qualcomm driver (`a95f1b41`).
- **Cars 3:** sometimes stopped drawing when a 34 MB streamout range did not fit in the GPU buffer cache (4 of 14 runs
  on the Retroid Pocket 5); the cache is 256 MB on phones with 6 GB of RAM or more (Cemu's 164 MB below), 0 of 4 runs
  since and the 13-game regression unchanged. `buffer_cache_mb` in `perf/tuning.txt` overrides it (`f3f03341`).
- **Cars 3, Ninja Gaiden 3, Disney Infinity 3.0:** draws skipped on the Qualcomm driver because rect emulation pipelines
  failed (Cars 3: 25 → 0) (`eca58396`).
- **Sonic Lost World:** crash (SIGBUS) after the title screen (`70eb6796`); crash or hang when skipping the opening movie
  in multi-core, so its default profile uses the single-core recompiler and the system driver (PanVK rebooted the POCO)
  (`fdbc093c`, `122d88bb`).
- **Rayman Legends:** hang on the loading screen in multi-core, so its profile is single-core (RP5 17.3 vs 17.0 fps,
  nothing lost) and uses the system driver (RP5: Turnip 17 vs 59 fps; POCO: PanVK 18 vs 29.6) (`fdbc093c`, `1f6476e3`).
- **Paper Mario: Color Splash:** colored dots over the picture on Turnip and PanVK (`70eb6796`).
- **Kirby and the Rainbow Curse:** Turnip in system memory mode rebooted the RP5 entering Green Valley 1-1; default
  profile on the system driver, Turnip without sysmem (`803fed48`).
- **FIFA 13:** crash 8 s after start on Turnip T19 in system memory mode; profile without sysmem (`8d168fa9`).
- **LEGO Batman 2:** black flicker every other frame on every GPU (`de5d2869`).
- **Teslagrad:** stopped (SIGTRAP) when saving (`8daaafec`).
- **Disney Infinity 3.0:** stopped in `getsockname` (`6b27c9ae`) and when the buffer cache filled with streamout data
  (`146fdb6e`, `eca58396`).
- **Call of Duty: Ghosts:** crash when the game relaunches itself at first boot (`e2030e99`).
- **ZombiU (USA):** black screen with update v32 (also on Cemu for PC); the title now starts without that update
  (`b6cf7c8b`).
- **Hot Wheels: World's Best Driver:** freeze on a load (RP5 1 run in 3): two races in the game's render thread
  handshake; RP5 8 of 8 and POCO 5 of 5 runs without a freeze (`dfde2b64`).
- **Fast & Furious: Showdown:** froze on the load after the opening cutscene (RP5 Turnip T19 2 runs in 20, POCO Mali 1
  in 20). The game uses the Hot Wheels engine and has the same two races between its main and render threads; the same
  title fix, adapted to its code (its import calls stay `bl`, so the patterns accept `bl` or `bla`). 20 of 20 runs
  without a freeze on the RP5 and the POCO (`a71c3399`, `8355f2d5`).
- **The Binding of Isaac: Rebirth (USA):** 13 to 43 thousand broken GPU command buffers a run (Cemu's state reload
  workaround only knew the other release) and a crash on the POCO; now none, 58.7 fps on the RP5. The picture is still
  black, see known issues (`226c1868`).
- **Raster ops on the Adreno and Mali vendor drivers:** pipelines with a logic op other than COPY turned it on although
  the driver lacks the feature (invalid in Vulkan, result up to the driver); they now draw as COPY there. Turnip and
  PanVK are unchanged (`a0b305c5`).
- **PanVK:** every game crashed on its first frame with faux123's PanVK (`VK_KHR_present_wait` without
  `vkWaitForPresentKHR`) (`45be70a4`).
- **All games:** settings changed in the game menu were overwritten by the library (`e91a7121`); the app no longer closes
  at start on ROMs that deny `Android/data` and falls back to its private folder (issue #1) (`42a2fbd7`, `5f607b21`);
  the ARM64 recompiler fuses multiply-add like Espresso and the interpreter (`fec3837f`); draws that sample their own
  color attachment read a copy on every driver (`70eb6796`).

### Changed

- **Android only:** the desktop code is gone (wxWidgets GUI, OpenGL and Metal renderers, x86-64 recompiler, Windows,
  macOS and desktop Linux code, SDL/XInput/DirectInput input, desktop audio backends, Discord presence): 572 files,
  about 103 thousand lines. The native library is 22.7 → 18.4 MB (third-party symbols no longer exported), only arm64
  libraries are packaged, unused resources are dropped at build time and graphic packs download without Ktor
  (`9aa94b36`, `ee6e63b1`, `d07f65ea`, `54b44032`, `4d4403c3`, `4b0f2868`, `56d83cd7`, `054ddf0f`, `bc69967a`,
  `10bd5abd`, `5e0236a6`).
- Dialog buttons look like the app's buttons and share the dialog width, or stack when a label doesn't fit
  (`af271be2`).
- The classic overlay is renamed and points to the performance HUD (`378222ec`).

### Known issues

- **The Binding of Isaac: Rebirth (USA):** runs (sound, no crash) with a black picture on every phone tested.
- **FIFA 13:** crashes in the game's audio thread 10-20 s after boot on the RP5 (4 of 6 runs), with every driver:
  in multi-core the audio thread mixes before the output channels exist (single-core never gets past the black boot
  screen). The pitch and the stadium are black on every GPU (Adreno, Mali, Turnip, PanVK); official Cemu shows a black
  screen too (cemu-project/Cemu#1907).
- **Mario Kart 8 on the Mi A3 (Adreno 610):** the game closes when a race loads: a GPU page fault (address 0x80) right
  after the first shadow map sample, then a crash inside the Qualcomm driver; Turnip T19 restarts the phone. Not memory
  any more (lazy_zero and ASTC took care of that) and not new: the test build of 19/11 does it too. The RP5 runs it
  normally.
- **Pokkén Tournament on the Odin 3 (Adreno 830), Qualcomm system driver:** the arena is colored noise in battles; v0.1
  (`e44b3323`) does the same, and Turnip draws it correctly. Not the BC1-BC3 transcode, the self-dependency copy or
  pass keeping, nor the indexed GPR forms (`bc_transcode`, `selfdep_copy`, `selfdep_keep`, `relwrite_switch`,
  `relread_select` all off: no change).
- **Need for Speed: Most Wanted U without its update (v0, debug report from an Adreno 840 phone):** blown-out white
  foliage and lights at night and a darker picture. The "Bloom Fix" pack replaces pixel shader `0265594cffa53eb8`,
  which v0 also compiles, but on v0 the foliage stays white; with update v32 the game is correct. Not a regression in the
  code: v0.1 (`e44b3323`) and the v0.2 builds `3c1ce92c`, `b96b5dca` and `4fef8fde` all do the same on v0 (Odin 3,
  Turnip), and it happens with or without the shader cache. Adding the pack's G-buffer alpha test to the other three
  lighting shaders that read it (`9681b92b040e8d08`, `3693ec2543b04fca`, `4e24b65f3fbfb14d`) changed nothing. For now:
  install the v32 update. Scene `tools/perf/scenes/nfs_sky.txt` (opening up to the first night race).
- **Watch Dogs:** the first room comes out overexposed (bright instead of dark) in about half of the runs on the Odin 3,
  with the same build and settings; the results come in streaks, so something carries over between runs.
- **Shader caches from another phone:** Watch Dogs on the AYN Odin 3 (Adreno 830) closed at boot with a pipeline cache
  made on another device (the Turnip Gen8 and Qualcomm compilers crash on some of its pipelines); with its own cache it
  plays (900 s, 45-60 fps).

### Tools

- 79 new benchmark scenes (`tools/perf/scenes`), GamePad touch and frame-held presses in input scripts, write watch for
  recompiled code (`watch_jit=1`), NEON bit-exact tests (`tools/neon_tests`), a separate GPU wait for linear surface
  copies in the perf log, and `FRACTAL_TEST_BUILD=1` for a "Fractal Teste" build that installs next to the official app
  (`6a78d980`, `e79e82bd`, `52ff15de`, `a4363e5f`, "Perf scenes" commits).

## v0.1-beta, updated build (2026-11-15, version code 2)

### Added

- **GamePad screen on a second display:** dual screen handhelds (AYN Thor) and external monitors get the GamePad screen
  through a Presentation, with touch; GamePad screen scaling (keep aspect ratio / stretch) and size (25-100%) in the
  in-game menu; GamePad choices remembered between games. Based on SapphireRhodonite's `android-port-dual` (`f29f2800`).
- **Frame generation** (Lossless Scaling, ported from Cemu Plus, from lsfg-vk and Eden) with the user's own
  `Lossless.dll`: fixed 2x/3x/4x or adaptive to 60/90/120 FPS, motion estimation resolution, import and settings in
  Settings and in the in-game menu. Off by default; when off the Vulkan device is created as before
  (`0a4f24ce`, `1fa22cec`, `eb14d852`).
- Perf tools from the AC IV investigation, all off by default (`c23ca3b5`).

### Fixed

- **Assassin's Creed IV:** the recompiler's `fsel` copied only ps0, leaving garbage in ps1 that a frame time routine read;
  the jungle blackout is much rarer, not gone (`b8d27fdf`).
- Back button on handhelds whose gamepad sends it (AYN Odin 3) opens the in-game menu (`026b580a`).
- Releasing the GamePad swapchain while paused no longer hangs the UI (`2171c12e`).
- A GamePad surface created before the renderer (shown from the start, second display) no longer crashes (`f29f2800`).

### License

- The frame generation code (`src/Cafe/HW/Latte/Renderer/Vulkan/FrameGen/`) is GPL-3.0-or-later; builds that include it
  follow the GPL-3.0 terms (see `NOTICE.md`).

## v0.1-beta (2026-11-15) - first public beta

Based on SSimco's Android port of Cemu (`8759323e`) with official Cemu `main` merged up to `3b103161` (2026-11-04).

### Added

- **New interface:** five themes (Solid, Liquid Glass, Blur, Material You, Synthwave), static and animated wallpapers or
  a custom image, intro animation per theme, Sierpinski app icon (`73fd0c96`, `4489bc72`, `a59f82f8`).
- **Library:** grid, carousel and list views, play time, last played, sorting, favorites; welcome setup; appearance
  screen (`80712467`, `ecf40b3b`).
- **Per-game settings:** Resolution & FPS options detected from the community graphic packs, driver, graphic packs, saves
  and shader cache sections; save and shader cache export/import (`ecf40b3b`, `d95f0191`, `9a359b76`).
- **GPU drivers page:** catalog of Turnip builds for Adreno and experimental PanVK/malisx2 drivers for Mali from their
  GitHub releases, one-tap install, global or per-game choice, automatic fallback to the system driver
  (`3927b698`, `7ce49626`, `9e8cf0c3`, `0386ec86`).
- **On-screen controls:** profiles, macros, turbo, toggle, slide between buttons, edit mode, theme colors, per-button
  style, shortcut buttons (`c813042e`, `9c15535f`, `5af1e981`).
- **Controllers:** automatic mapping of connected gamepads, HOME on Mode/Guide, hotkeys for pause, screenshot, TV/PAD
  swap, overlay, FPS, aspect ratio, upscale filter and motion (`841f97a3`, `e1698c63`, `b343cab3`, `571c9d87`).
- **In-game side menu** with display, graphics, controls, pause and screenshots (`d6bba2e5`).
- **Gamepad navigation** and a compact button legend on every screen (`4008a538` to `572b8a9e`).
- **Languages:** English, Português (Brasil) and Español, picked from the device on first run (`c9d8a940`, `a74e2a35`).
- **Upscaling:** AMD FSR 1, Snapdragon GSR and RCAS sharpening, from Cemu Plus (`2c5dba03`, `8328081a`).
- **Debug report:** light performance log for every session, `events.txt`, freeze watchdog, crash notes, previous log
  kept, **Share debug report** in the library options (`be081807`).
- Performance log, benchmark scenes and profiling tools in `tools/perf`.

### Changed

- Vulkan renderer tuned for tile-based mobile GPUs: fewer render pass breaks for buffer uploads, occlusion queries,
  texture uploads and barriers; framebuffer compression kept; one pipeline cache per driver; 1-2 pipeline compile
  threads on Android (`2c1895ac`, `7b36890f`, `d9606be8`, `ec46fba8`, `2eeceaea`, `017be0ef`, `2e43b0b7`, `9893cf72`).
- Turnip: completion marker instead of blocking fence checks; system memory rendering by default
  (`65047547`, `7f8d5a0f`).
- ARM64 recompiler: cycle counter in a register, code arena, shorter code; more instructions recompiled
  (`23b10251`, `a26051bf`, `9107127b`).
- The main core and the GPU thread sleep when idle and while paused (`ff38f5b4`, `bf0944a4`).
- Settings home grouped in sections; older screens restyled (`b7428b86`, `383af9d2`).

### Fixed

- **The Amazing Spider-Man:** no picture; frames copied into the scan buffer with `GX2CopySurface` are now shown (`79f2f691`).
- **Watch Dogs:** crashes at boot and in gameplay, frozen picture from the prologue, long freeze entering gameplay, white
  stadium on Adreno, freeze after long sessions (`cb5321e6`, `d316661a`, `8b69778e`, `2eef8ff5`, `6d80adae`, `9b6ee09b`,
  `69ac8320`, `f8dbb223`, `210b613e`).
- **Injustice: Gods Among Us:** GPU hang and stretched fighters (`2eef8ff5`).
- **Need for Speed: Most Wanted U:** engine sound pops, crash entering the city; Bloom Fix pack on by default
  (`44cdd26b`, `1feba3d6`, `0386ec86`).
- **Ninja Gaiden 3: Razor's Edge:** freeze after a few minutes, recompiler crash, blurred picture on Turnip, allocator
  crash (`8eaae97a`, `a26051bf`, `64c4b75c`).
- **Tekken Tag Tournament 2:** Qualcomm driver crash on the first fight (`1293cd7d`).
- **Assassin's Creed IV:** colored blocks on the Qualcomm driver (`64c4b75c`).
- **Xenoblade Chronicles X:** Turnip GPU hang, Adreno 650 submission failure (`2a72a16b`, `017be0ef`).
- **Bayonetta 2:** crash/hang at boot (`613dc67b`).
- **Pokkén Tournament:** crash leaving menus (`8ea62197`).
- **Breath of the Wild:** Turnip hang at boot; per-game `GX2DrawDone` sync off (`525a6907`, `951eb1e7`).
- **Star Fox Zero:** SIGBUS on misaligned atomics, from Cemu Plus (`c35755ec`).
- **Mario Kart 8:** sound mixer crash, from official Cemu (`c62e6977`).
- **All games:** precompiled pipelines built with the wrong state (`69ac8320`); settings and game list lost after a
  reboot (`9db92543`); error dialogs that could not be closed with a gamepad (`5879e1f5`); quick on-screen taps lost
  (`8929b786`); flush-to-zero not enabled on Android (`b385304f`).

### Known issues

See [In progress](docs/ROADMAP.md#in-progress) in the roadmap.
