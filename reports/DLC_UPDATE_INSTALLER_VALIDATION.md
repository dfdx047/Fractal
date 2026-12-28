# Validação do Extrator `.wua` e Instalador Externo de Updates e DLCs — Fractal `v0.4-beta` (Fase 3)

- **Data:** 2026-12-28
- **Aparelho de validação real:** POCO X6 Pro (Dimensity 8300-Ultra / Mali-G615 MC6, `192.168.1.213:5555`)
- **APK validado:** `APK/teste/fractal-v0.4-beta-p3.apk` (Release assinado v3)

---

## 1. Extrator Host de `.wua` (`tools/wua_dlc_tool.cpp` + `tools/extract_wua_dlc_update.py`)

- Compilado nativamente no host (`build/wua_dlc_tool`) linkando `dependencies/ZArchive` + `zstd`.
- **Auditoria do acervo local (92 `.wua` em `/mnt/elements/Acervo de Emulacao/Nintendo/Wii U (WUA)/`):**
  - **53 jogos** contêm partições embarcadas de Update (`0005000e...`) e/ou DLC (`0005000c...`).
- **Kits "Base Only + Update/DLC Externos" gerados para prova real:**
  1. **New SUPER MARIO BROS. U (`0005000010101d00`):**
     - `New SUPER MARIO BROS. U_BASE_ONLY.wua` (1.41 GB, apenas partição Base `v0`)
     - `update_0005000e10101d00_v64.zip` (79.5 MB)
     - `dlc_0005000c10101d00_v16.zip` (755.0 MB — *New Super Luigi U*)
  2. **MARIO KART 8 (`000500001010ec00`):**
     - `MARIO KART 8_BASE_ONLY.wua` (3.10 GB, apenas partição Base `v1`)
     - `update_0005000e1010ec00_v64.zip` (462.7 MB — modo 200cc + balanceamentos)
     - `dlc_0005000c1010ec00_v80.zip` (1.71 GB — DLC Packs 1 & 2: 4 Copas + personagens/karts extras)

---

## 2. Arquitetura do Instalador Android (`ExternalTitleInstaller.kt`)

- **Streaming puro com buffer constante de 64 KB:** extrai `.zip` de até múltiplos GB (validado em 1.71 GB em **4 segundos** no UFS 4.0) sem estourar RAM.
- **Suporte completo a formatos:**
  - `.zip` simples ou multi-título (Update + DLC no mesmo arquivo), via SAF `OpenDocument`.
  - Pasta Loadiine (`meta/` + `content/` + `code/` opcional — corrigido bug pré-existente em `InstallTitleUseCase.kt` que quebrava em DLCs sem pasta `code/`).
  - Pasta NUS/WUP encriptada (`title.tmd` + `title.tik` + `*.app`) via JNI nativo `NativeGameTitles.installNusTitleFromFolder`.
- **Correção crítica descoberta durante validação real (`code/app.xml` vs `meta/meta.xml`):**
  - Updates oficiais de Wii U mantêm o TitleId Base (`00050000...`) dentro de `meta/meta.xml` e colocam o TitleId de Update (`0005000E...`) em `code/app.xml`.
  - `ExternalTitleInstaller` foi corrigido para priorizar `code/app.xml` sempre que presente, garantindo instalação canônica em `mlc01/usr/title/0005000e/<low>/` (updates) e `mlc01/usr/title/0005000c/<low>/` (DLCs), com teste unitário dedicado em `ExternalTitleInstallerTest.kt`.
- **Proteções ativas:**
  - Staging atômico (`.staging` -> `.backup` -> swap -> limpeza) preservando instalações existentes em caso de cancelamento ou erro.
  - Checagem de espaço livre antes de extrair.
  - **Guarda de TitleId cruzado (validada ao vivo!):** ao tentar instalar `update_0005000e10101d00_v64.zip` sobre *SUPER MARIO 3D WORLD*, Fractal bloqueou imediatamente exibindo *"Este pacote pertence a outro jogo (0005000010101d00)"* (`05_mismatch_guard_proof.png`).
- **Pontos de entrada na UI (traduzidos em PT-BR e ES):**
  - Menu `...` da Biblioteca (`LibraryScreen.kt`) — badges `vXX · DLC` atualizados ao vivo em Carrossel, Lista e Detalhes (`LibraryViews.kt`).
  - Configurações do Jogo (`GameProfileEditScreen.kt` → seção *ATUALIZAÇÕES E DLC*).
  - Gerenciador de Títulos (`TitleManagerScreen.kt`).

---

## 3. Prova Real Antes × Depois em Jogo (Zero Falso Positivo)

### Jogo 1 — *New SUPER MARIO BROS. U* (`0005000010101d00`)
- **ANTES (apenas `New SUPER MARIO BROS. U_BASE_ONLY.wua`, `mlc01` limpo):**
  - Biblioteca (`01_library_BEFORE.png`): `USA · Driver global · 1 graphic packs` (sem versão de update, sem badge DLC).
  - Log (`log_BEFORE.txt`): `Base: ... [WUA] [0005000010101d00_v0]`, `Update: Not present`, `DLC: Not present`, `TitleVersion: v0`.
  - Em jogo (`02_ingame_title_BEFORE.png`): tela de seleção de saves sem o botão verde **New Super Luigi U**.
- **INSTALAÇÃO VIA UI REAL DO FRACTAL:**
  - `dlc_0005000c10101d00_v16.zip` (755 MB) instalado via menu `...` → *"Instalar Update ou DLC (.zip)"* em **2 s** → snackbar *"Instalado: DLC v16"* (`06b_installing_dlc_progress.png`).
  - `update_0005000e10101d00_v64.zip` (79.5 MB) instalado via mesma UI → Biblioteca atualizou ao vivo para **`USA · v64 · DLC · Driver global`** (`07_library_AFTER.png`).
- **DEPOIS (mesmo `.wua` Base-only + Update/DLC externos na `mlc01`):**
  - Log (`log_AFTER.txt`): `TitleVersion: v64`, `Update` e `DLC` montados a partir de `mlc01`.
  - Em jogo (`08_ingame_title_AFTER.png`): banner oficial exibido ***"You can now play the New Super Luigi U version of the Story Mode World Map! On the main menu, choose Play New Super Luigi U to play these courses."*** com o botão verde **Play New Super Luigi U** visível no topo esquerdo!

### Jogo 2 — *MARIO KART 8* (`000500001010ec00`)
- **ANTES (apenas `MARIO KART 8_BASE_ONLY.wua`, `mlc01` limpo):**
  - Biblioteca (`01b_mk8_selected_BEFORE.png`): `USA · v1 · 2 min · Driver global` (sem badge DLC).
  - Log (`log_BEFORE.txt`): `Base: ... [WUA] [000500001010ec00_v1]`, `Update: Not present`, `DLC: Not present`, `TitleVersion: v1`.
  - Em jogo (`02_ingame_BEFORE.png`): jogo base `v1` rodando a 60 FPS sem conteúdo DLC/200cc.
- **INSTALAÇÃO VIA UI REAL DO FRACTAL (`GameProfileEditScreen` → *ATUALIZAÇÕES E DLC*):**
  - `dlc_0005000c1010ec00_v80.zip` (1.71 GB) instalado em **4 s** com diálogo de progresso ao vivo (`05_installing_dlc_progress.png`: `710 MB / 1,71 GB`) → gravado canonicamente em `mlc01/usr/title/0005000c/1010ec00/`.
  - `update_0005000e1010ec00_v64.zip` (463 MB) instalado em **2 s** → gravado canonicamente em `mlc01/usr/title/0005000e/1010ec00/` (validando o parser `code/app.xml`!).
  - Biblioteca atualizada ao vivo (`06_library_AFTER.png`): **`USA · v64 · DLC · 2 min · Driver global`**.
- **DEPOIS (mesmo `.wua` Base-only + Update/DLC externos na `mlc01`):**
  - Log (`log_AFTER.txt`):
    - `Base: ...MARIO KART 8_BASE_ONLY.wua [WUA] [000500001010ec00_v1]`
    - `Update: .../mlc01/usr/title/0005000e/1010ec00 [Folder]`
    - `DLC: .../mlc01/usr/title/0005000c/1010ec00 [Folder]`
    - `TitleId: 00050000-1010ec00` / **`TitleVersion: v64`**
  - Em jogo (`07_ingame_200cc_AFTER.png`): jogo carregado a **60 FPS (16.6 ms)** já na versão `v64` com Update `0005000e` e DLC `0005000c` montados simultaneamente sobre o `.wua` Base-only.
  - Arquivos temporários de prova removidos do POCO X6 Pro preservando 100% de `mlc01/usr/save`.

---

## 4. Testes Automatizados & Regressão

- `ExternalTitleInstallerTest` (4 testes JVM): **PASSOU** (ZIP multi-título Update+DLC sem `code/`, rejeição de TitleId cruzado, prioridade de `code/app.xml` `0005000E` sobre `meta/meta.xml` `00050000`, verificação de integridade).
- `tools/regression_guard.sh 192.168.1.89:5555`: **VERDE** (61 unit tests, 0 novas violações `ArchitectureTests`, todos os 8 testes nativos NEON/ARMv8 OK).
