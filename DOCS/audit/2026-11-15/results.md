# Pixie Engine Codebase Audit — 2026-11-15

**Audit Scope:** Full multi-module audit (`:pixie-engine`, `:pixie-android`, `:app` — `dinorun`, `raptor`, `arkanoid`, `platformer` / Super Pixie, `menu` & `ui.theme`), evaluated against [`DOCS/audit/rules.md`](../rules.md) and [`AGENTS.md`](../../../AGENTS.md), with dedicated deep-dives into **Showcase-to-Engine Reusability Extractions** and **UI/UX (UIX) Improvements**.  
**Build & Test Baseline:** Verified via `gradle testDebugUnitTest :pixie-engine:test` — **BUILD SUCCESSFUL** across `:pixie-engine`, `:pixie-android`, and `:app`.

---

## 1. Executive Summary

Since the 2026-10-26 audit, the project has completed all 9 prior roadmap items and added a major new milestone: **Super Pixie (`v0.7.0`)**, a full NES-style 2D tilemap platformer showcase plus `:pixie-engine` platformer/tilemap subsystems (`TilemapChunkLayer`, `TilemapCollisionQuery`, `PlatformerPhysicsController`, `PlatformerEnemy`, `InteractiveBlockController`, `SuperMushroom`, `PlatformerFollowViewMode`) and procedural platformer SFX (`PlatformerAudioWaveforms`). All four playable showcases now adopt the `PixieGame` fluent DSL without raw `detectTapGestures` or `withFrameNanos` loops in game screens.

However, rapid feature expansion in Super Pixie and incremental additions to `:pixie-android` have introduced targeted **`AGENTS.md` compliance regressions**, **duplicated game-session/modal boilerplate across all four showcases**, **unwired/broken UI controls**, and **widespread UI/UX (UIX) accessibility & theming gaps**:

1. **`AGENTS.md` File & Function Size Violations:**
   - **Rule 2 (> 500 lines):** `SuperPixieGameCoordinator.kt` (**580 lines**) and `KoopaEnemy.kt` (**523 lines**) exceed the 500-line ceiling, while `PixieGame.kt` (495), `SuperPixieHudComponents.kt` (493), `InteractiveBlockController.kt` (488), `PlatformerEnemy.kt` (485), `PlatformerLevelParser.kt` (474), and `PlatformerPhysicsController.kt` (464) sit right against the limit.
   - **Rule 3 (> 100–150 lines / > 50-line target):** `PixieGame.Render(...)` (**209 lines**), `PixieGameScaffold(...)` (**338 lines**, dead/unused code), `RaptorPixieGameView(...)` (**108 lines**, 38 parameters), and `AndroidCanvasRenderer.renderMotionBlurGhost` (~82 lines) & `drawSprite` (~75 lines) break function-size limits.
2. **Unsafe Reflection & Dead-End UI Controls:**
   - `SuperPixieControls.kt` and `SuperPixieModals.kt` expose `coordinator: Any` overloads using `javaClass.getMethod(...).invoke(...)` reflection. Calling `SuperPixieModals(state, coordinator, onExitToMenu)` silently leaves **8-Bit Audio** and **Tactile Haptics** switches wired to no-op `{}` lambdas!
   - `SuperPixieGameCoordinator.nextLevel()` simply calls `restartGame()` on World 1-1 while presenting a `"CONTINUE ADVENTURE"` victory button.
3. **High-Value Showcase-to-Engine Extraction Opportunities:**
   - Super Pixie introduced generic 2D platformer building blocks in `app/platformer` that belong in `:pixie-engine` (`PlatformerLevelParser` + configurable char registry, `PlatformerCombatSystem`, `ThrowableCrate` / carry-and-throw mechanics, `PlatformerVictorySequence`, `PlatformerFollowViewMode.clampTarget()`, and discrete-formation `PlatformerParallaxBackdrop`).
   - All 4 games duplicate lifecycle setup (`AudioPort`/`HapticPort`/`DualModeInputAdapter`, `BackHandler`, pause/sound/haptic toggles), top HUD headers, and modal dialogs (`Pause` / `Game Over` / `Victory`). Extracting `PixieGameSession` and reusable `PixieGameDialogs` into `:pixie-android` will eliminate hundreds of lines of copy-pasted UI and immediately fix missing/broken sound & haptic toggles in Arkanoid and Super Pixie.
4. **UIX & Accessibility Deficiencies:**
   - HUD `IconButton`s (`28.dp` in Super Pixie and Arkanoid, `36.dp` in DinoRun and Raptor) and compact arcade/terminal buttons (`36.dp`–`44.dp`) violate Android's **48.dp** minimum touch target, and `TactileArcadeButton` lacks Compose `semantics` (`Role.Button`, `contentDescription`).
   - `Theme.kt` (`MyApplicationTheme`), `Color.kt`, and `Type.kt` remain unused Android Studio template files while every screen hardcodes hex `Color(...)` literals and `FontFamily.Monospace`. `strings.xml` contains only `app_name`.
   - The `PixieGame` active input badge (`TOUCH`/`GAMEPAD`/`KEYS`) overlaps bottom-right controls, `PixieGame` lost `PixieGameScaffold`'s runtime floating-vs-docked and pixel-grid switchers, and `GameSelectorScreen` lacks `WindowSizeClass` / `widthIn(max = ...)` constraints for tablets/foldables.

---

## 2. Scorecard Matrix

| Component / Module | Modularity | Reusability | Extensibility | Readability | Easy to Understand | Easy to Use | Overall Quality |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :---: |
| **`:pixie-engine` (Core & Platformer)** | 8 | 8 | 8 | 8 | 8 | 8 | **8** |
| **`:pixie-android` (Adapters & DSL)** | 6 | 8 | 7 | 7 | 7 | 8 | **7** |
| **`app/dinorun` Showcase** | 8 | 7 | 8 | 8 | 8 | 8 | **8** |
| **`app/raptor` Showcase** | 7 | 6 | 8 | 7 | 7 | 7 | **7** |
| **`app/arkanoid` Showcase** | 8 | 7 | 8 | 8 | 8 | 8 | **8** |
| **`app/platformer` (Super Pixie)** | 6 | 6 | 7 | 7 | 7 | 6 | **6** |
| **`app/menu` & Core App Shell / Theme** | 7 | 5 | 6 | 7 | 8 | 7 | **6** |

---

## 3. Section-by-Section Analysis

### 3.1. `:pixie-engine` (Core, Tilemap & Platformer Subsystems)

- **Scores:** Modularity `8` | Reusability `8` | Extensibility `8` | Readability `8` | Easy to Understand `8` | Easy to Use `8` | **Overall `8`**
- **`AGENTS.md` Compliance Checklist:**
  - [x] **Rule 1 (Fluent / Chainable API & Boilerplate Encapsulation):** Core facade (`PixieEngine`), `PlatformerEnemy`, `PlatformerPhysicsController`, `InteractiveBlockController`, `SuperMushroom`, `TilemapChunkLayer`, and `PlatformerFollowViewMode` expose fluent `.with*()` / chainable builders.
  - [x] **Rule 2 (File Size Limits 300–500 lines):** All files remain under 500 lines, though `InteractiveBlockController.kt` (488), `PlatformerEnemy.kt` (485), and `PlatformerPhysicsController.kt` (464) sit near the upper threshold.
  - [x] **Rule 3 (Function Size Limits < 50 target, max 100–150):** All audited functions stay below the 100-line ceiling; a few rendering/physics helpers (`InteractiveBlockController`, `SkyLayer`) approach 50–70 lines.
- **Strengths:**
  - Clean pure-Kotlin architecture with port abstractions (`AudioPort`, `HapticPort`, `InputPort`, `RenderBatchPort`, `VirtualResolution`) and deterministic 60 Hz fixed-timestep loop (`PixieGameLoop`).
  - Rich cross-genre capabilities: `GameContext.calculateDynamicProperty`, `DestructibleMatrixLayer`, `ContinuousCollision`, `ProjectilePool`, `TilemapChunkLayer` + `TilemapCollisionQuery`, and `PlatformerFollowViewMode` with forward-bias lead smoothing.
  - Strong unit test coverage across `PixieEngineTest`, `camera/`, `platformer/`, `ports/`, and `tilemap/`.
- **Areas for Improvement & Violations Found:**
  - **Near-ceiling files mixing logic & pixel rendering:** `InteractiveBlockController.kt` (488 lines) combines domain models (`BlockContent`, `BlockHitResult`), block-bump state management, coin/mushroom spawn triggers, and low-level `drawRect` pixel art rendering for `PoppingCoin` and `RisingMushroom`.
  - **Missing camera clamp API:** `PlatformerFollowViewMode` exposes `getPlayableTargetXRange()`, forcing `SuperPixieGameCoordinator.clampPlayerToPlayableBounds()` to manually clamp coordinates and zero velocity. Adding `clampTarget(entity)` directly to `PlatformerFollowViewMode` avoids per-game boilerplate.
  - **Platformer gap in engine completeness:** Core platformer mechanics (ASCII entity-spawn parsing, stomp combat, carry/throw objects, and stage goal sequences) still reside in `app/platformer` instead of `com.pixie.engine.core.platformer` (detailed in Section 4).

---

### 3.2. `:pixie-android` (Adapters, Renderer, Input & `PixieGame` DSL)

- **Scores:** Modularity `6` | Reusability `8` | Extensibility `7` | Readability `7` | Easy to Understand `7` | Easy to Use `8` | **Overall `7`**
- **`AGENTS.md` Compliance Checklist:**
  - [x] **Rule 1 (Fluent / Chainable API & Boilerplate Encapsulation):** `PixieGame`, `PixieScreenLayout`, `AndroidHapticAdapter`, and `DualModeInputAdapter` provide expressive fluent DSLs and encapsulate `withFrameNanos`, pointer gestures, hardware key routing, and `safeDrawingPadding()`.
  - [x] **Rule 2 (File Size Limits 300–500 lines):** Largest files are `PixieGame.kt` (**495 lines**), `RetroAudioPresets.kt` (**451 lines**), and `PixieGameScaffold.kt` (**421 lines**).
  - [ ] **Rule 3 (Function Size Limits < 50 target, max 100–150):** **VIOLATIONS FOUND:**
    - `PixieGame.kt:286–494`: `PixieGame.Render(...)` is **209 lines** (exceeds 150-line maximum), duplicating the center playfield + `topOverlayStatusBar` + `bottomOverlayDeck` + `FloatingAdjustableDeck` assembly between `if (hasLateralWings)` and `else`.
    - `PixieGameScaffold.kt:83–421`: `PixieGameScaffold(...)` is **338 lines** (more than 2x the 150-line maximum).
    - `AndroidCanvasRenderer.kt`: `drawSprite(...)` (lines 123–198, ~75 lines) and `renderMotionBlurGhost(...)` (lines 235–316, ~82 lines) exceed the 50-line target.
- **Strengths:**
  - `PixieGame` + `PixieScreenLayout` (`arcadeCabinet`, `splitWings`, `fullCanvas`) dramatically reduced game-screen boilerplate across all four games.
  - `RetroAudioSynthesizer` + `PlatformerAudioWaveforms` + `AndroidSoundPoolAudioAdapter` deliver zero-asset procedural 8-bit audio out of the box.
  - `DualModeInputAdapter` unifies virtual touch buttons, swipe gestures, keyboard, and gamepad input with automatic source tracking.
- **Areas for Improvement & Violations Found:**
  - **Dead / Orphaned Legacy Scaffold (`PixieGameScaffold.kt` & `PixieScaffoldShowcaseDialog.kt`):** Workspace `grep` confirms **zero** usages of `PixieGameScaffold` in `app/` or tests after all games migrated to `PixieGame`. Meanwhile, `PixieGame` lacks the runtime showcase/input-mode/pixel-grid switcher that `PixieGameScaffold` originally provided.
  - **Missing Accessibility Semantics in `ArcadeButtonView.kt`:** `TactileArcadeButton` handles pointer events via raw `pointerInput` without `Modifier.semantics { role = Role.Button; contentDescription = ... }` or `minimumInteractiveComponentSize()`.
  - **Per-Frame Allocation in `PixelSpriteView` (`ArcadeButtonView.kt:273`):** Allocates a fresh `android.graphics.Paint()` inside `Canvas { drawIntoCanvas { ... } }` on every redraw instead of `remember`-ing the `Paint`.
  - **Hardcoded Wing & Deck Dimensions (`ArcadeControlDeck.kt`):** `DockedBottomConsoleDeck` hardcodes `height(72.dp)` and `ArcadeWingPillar` hardcodes `width(120.dp)` rather than adapting to `BoxWithConstraints` / `WindowSizeClass`.

---

### 3.3. `app/dinorun` Showcase

- **Scores:** Modularity `8` | Reusability `7` | Extensibility `8` | Readability `8` | Easy to Understand `8` | Easy to Use `8` | **Overall `8`**
- **`AGENTS.md` Compliance Checklist:**
  - [x] **Rule 1 (Fluent / Chainable API & Boilerplate Encapsulation):** `DinoGameScreen.kt` cleanly uses `PixieGame` fluent DSL with `fullCanvas` presets.
  - [x] **Rule 2 (File Size Limits 300–500 lines):** Every file is within limits (max `DinoPauseComponents.kt` at 373 lines).
  - [x] **Rule 3 (Function Size Limits < 50 target, max 100–150):** All functions in `DinoGameScreen.kt`, `DinoHud.kt`, `DinoPauseDialog.kt`, and `DinoControls.kt` are concise and modularized under 50 lines.
- **Strengths:**
  - Cleanest session state extraction (`DinoGameState` in `DinoGameScreen.kt`) and working Sound/Haptic toggles + live `LayerStack` inspector in `DinoPauseDialog`.
  - Only showcase providing runtime **PAD / SWIPE** (`ControlMode`) and **SOLID / GRID** (`pixelsGap`) HUD toggles.
- **Areas for Improvement & Violations Found:**
  - **Touch Target Violations (`DinoHud.kt:180–191`):** Pause and Exit `IconButton`s use `Modifier.size(36.dp)`, and `DinoPixelGapPill`/`DinoControlModePill`/`DinoPixelGapBadge` lack minimum `48.dp` hit targets.
  - **Overlay Sizing Conflict (`DinoControls.kt:118`):** `DinoVirtualControlDeck` applies `Modifier.fillMaxSize()` inside `PixieGame`'s `bottomOverlayDeck`, expanding to cover the full canvas rather than anchoring cleanly to a bottom bar.
  - **Hardcoded Version Label:** `DinoHud.kt:142` and `DinoPauseComponents.kt:46` hardcode `"v0.3"`.

---

### 3.4. `app/raptor` Showcase

- **Scores:** Modularity `7` | Reusability `6` | Extensibility `8` | Readability `7` | Easy to Understand `7` | Easy to Use `7` | **Overall `7`**
- **`AGENTS.md` Compliance Checklist:**
  - [ ] **Rule 1 (Fluent / Chainable API & Boilerplate Encapsulation):** Mostly compliant, but `RaptorGameScreen.kt:324` manually checks `LocalConfiguration.current` inside `.canvasOverlay` to hide `RaptorIntegrityGauges` in landscape.
  - [x] **Rule 2 (File Size Limits 300–500 lines):** All files are under 500 lines (largest: `RaptorHudComponents.kt` at 431, `RaptorGameCoordinator.kt` at 413, `RaptorTerminalComponents.kt` at 407, `RaptorGameScreen.kt` at 389).
  - [ ] **Rule 3 (Function Size Limits < 50 target, max 100–150):** **VIOLATION FOUND:** `RaptorPixieGameView` (`RaptorGameScreen.kt:230–337`) is **108 lines** long and accepts **38 parameters**, creating high cognitive overhead.
- **Strengths:**
  - Most feature-complete arcade loop: Title screen, Tactical Briefing with difficulty & sector selection, Supply Depot buy/sell/equip armory, 3 campaign sectors, boss encounters, and working Sound/Haptic/Difficulty/Sector controls in `RaptorPauseDialog`.
  - Proper separation of `RaptorLevelDefinition`, `RaptorWaveSpawner`, `RaptorCollisionSystem`, and `RaptorDropCatalog`.
- **Areas for Improvement & Violations Found:**
  - **38-Parameter `RaptorPixieGameView`:** Should be refactored around a `RaptorCombatUiState` data class + callback holder (similar to `DinoGameState` / `SuperPixieUiState`).
  - **Landscape Vertical Space Leak (`RaptorGameScreen.kt:315–317`):** `.landscape { topStatusBar(topHud); splitWings(...) }` keeps a docked `topStatusBar` above the playfield in landscape instead of placing Score/Sector/Weapon/Back inside the lateral wings like Arkanoid and Super Pixie.
  - **Touch Target Violations:** `RaptorHudBackButton` & `RaptorPauseButton` (`36.dp` in `RaptorHudComponents.kt:131,207`), `RaptorControls.createPauseButton` (`sizeDp = 44.dp`), `TerminalTopBar` FLY button (`height(34.dp)`), `TerminalControlDeck` `<<` / `>>` buttons (`height = 36.dp`), and `BriefingMissionCard` sector buttons (`height(36.dp)`).

---

### 3.5. `app/arkanoid` Showcase

- **Scores:** Modularity `8` | Reusability `7` | Extensibility `8` | Readability `8` | Easy to Understand `8` | Easy to Use `8` | **Overall `8`**
- **`AGENTS.md` Compliance Checklist:**
  - [x] **Rule 1 (Fluent / Chainable API & Boilerplate Encapsulation):** `ArkanoidGameScreen.kt` (133 lines) is an exemplary, compact `PixieGame` assembly using `arcadeCabinet`, `splitWings`, `onTap`, `onDragDelta`, and `canvasOverlay`.
  - [x] **Rule 2 (File Size Limits 300–500 lines):** All files under 500 lines (`ArkanoidGameCoordinator.kt` is 441 lines; `ArkanoidHudComponents.kt` is 395).
  - [x] **Rule 3 (Function Size Limits < 50 target, max 100–150):** All UI composables remain well under 60 lines.
- **Strengths:**
  - Best landscape `splitWings` integration in the codebase—true 0px vertical overhead in landscape while keeping Score, Hi-Score, Level, Lives, Combo, and Power-Up visible in the wings.
  - Clean integration of engine `ContinuousCollision` (CCD) and `DestructibleMatrixLayer`.
- **Areas for Improvement & Violations Found:**
  - **Missing Audio/Haptic Settings (`ArkanoidModals.kt:78–131`):** Unlike DinoRun and Raptor, `ArkanoidModals`'s `PauseDialog` provides **no** Sound or Haptics toggles.
  - **Missing `Modifier.testTag` (`ArkanoidModals.kt`):** None of the buttons or dialogs in `ArkanoidModals.kt` have `testTag(...)` modifiers, violating the UI Identification guidelines.
  - **Touch Target Violations (`ArkanoidHudComponents.kt:65,83,132,210`):** Exit and Pause `IconButton`s are sized to **`28.dp`**, well below the `48.dp` accessibility minimum.

---

### 3.6. `app/platformer` (Super Pixie Showcase)

- **Scores:** Modularity `6` | Reusability `6` | Extensibility `7` | Readability `7` | Easy to Understand `7` | Easy to Use `6` | **Overall `6`**
- **`AGENTS.md` Compliance Checklist:**
  - [x] **Rule 1 (Fluent / Chainable API & Boilerplate Encapsulation):** `SuperPixieGameScreen.kt` (125 lines) uses `PixieGame` cleanly; entities (`GoombaEnemy`, `KoopaEnemy`, `ThrowableCrate`, `World11StageBuilder`) provide fluent builders.
  - [ ] **Rule 2 (File Size Limits 300–500 lines):** **VIOLATIONS FOUND:**
    - `SuperPixieGameCoordinator.kt`: **580 lines** (exceeds 500-line ceiling; handles engine wiring, level loading, camera bounds, crate/mushroom updates, victory sequence, score/coins/lives state, and `renderPlayfield`).
    - `KoopaEnemy.kt`: **523 lines** (exceeds 500-line ceiling; inlines ~190 lines of ASCII sprites & animation sequences instead of extracting a `KoopaEnemySprites.kt` file like `PlatformerPlayerSprites.kt`).
    - Near-ceiling files: `SuperPixieHudComponents.kt` (493), `PlatformerLevelParser.kt` (474), `PlatformerSuperPlayerSprites.kt` (456), `PlatformerParallaxBackdrop.kt` (426), `SuperPixieModals.kt` (419).
  - [ ] **Rule 3 (Function Size Limits < 50 target, max 100–150):** Minor target breaches in `PlatformerLevelParser.parse(...)` (~69 lines) and `processTileCell(...)` (~56 lines); UI composables are properly split.
- **Strengths:**
  - Deep, faithful NES gameplay mechanics: bumpable `?` blocks, breakable bricks, Goombas, Koopas with kickable shells, Chip 'n Dale-style `ThrowableCrate` pick/carry/throw/shielding, and flagpole-to-castle `PlatformerVictorySequence`.
  - Excellent Robolectric/unit test coverage under `app/src/test/java/com/example/platformer/`.
- **Areas for Improvement & Violations Found:**
  - **Unsafe Reflection (`SuperPixieControls.kt:157–166`, `SuperPixieModals.kt:85–100`):** Passing `coordinator: Any` and invoking `"togglePause"`, `"restartGame"`, and `"nextLevel"` via `javaClass.getMethod(name).invoke(coordinator)` sacrifices compile-time safety, breaks IDE refactoring, and risks R8 obfuscation failures.
  - **Dead Sound & Haptic Switches (`SuperPixieGameScreen.kt:116–120` & `SuperPixieModals.kt:85–99`):** Calling the `coordinator: Any` overload omits `isSoundEnabled`, `isHapticEnabled`, `onToggleSound`, and `onToggleHaptic`—leaving both switches in `SuperPixiePauseDialog` permanently stuck ON and completely non-functional!
  - **Misleading `"CONTINUE ADVENTURE"` Button (`SuperPixieGameCoordinator.kt:516–519`, `SuperPixieModals.kt:408`):** `nextLevel()` just calls `restartGame()` on World 1-1.
  - **Touch Target Violations:** `SuperPixieHudComponents.kt:131,151,435,479` uses `28.dp` `IconButton`s; `SuperPixieControls.kt:148` sets Pause pill height to `36.dp`.
  - **Broken Landscape Status Metrics (`SuperPixieGameScreen.kt:97–111`):** `SuperPixieGameScreen` passes `SuperPixieControls`-style wings (`SuperPixieLandscapeLeftWing` / `SuperPixieLandscapeRightWing`) which omit `SuperPixieLandscapeLeftHeader` and `SuperPixieLandscapeRightHeader` defined in `SuperPixieHudComponents.kt`—so Score, Coins, World, Time, Lives, and Back-to-Menu are **completely hidden** in Landscape mode!

---

### 3.7. `app/menu` & Core App Shell / Theme

- **Scores:** Modularity `7` | Reusability `5` | Extensibility `6` | Readability `7` | Easy to Understand `8` | Easy to Use `7` | **Overall `6`**
- **`AGENTS.md` Compliance Checklist:**
  - [x] **Rule 1 (Fluent / Chainable API & Boilerplate Encapsulation):** Uses standard Compose UI cleanly; `MainActivity` enables `enableEdgeToEdge()`.
  - [x] **Rule 2 (File Size Limits 300–500 lines):** All files within limits (`RoadmapComponents.kt` 393, `PocGameCard.kt` 337, `GameDetailDialog.kt` 300, `GameSelectorHeader.kt` 297).
  - [x] **Rule 3 (Function Size Limits < 50 target, max 100–150):** Composables are small and well-extracted.
- **Strengths:**
  - Clear visual hierarchy in the PoC Hub, interactive `GameDetailDialog` with subsystem breakdown, and multi-tab `RoadmapScreen` with `BackHandler`.
- **Areas for Improvement & Violations Found:**
  - **Untouched Template Theme (`Theme.kt`, `Color.kt`, `Type.kt`):** `MyApplicationTheme` defines default `Purple80`/`Purple40`/`Pink80` schemes that zero screens actually consume; all UIs hardcode hex literals (`Color(0xFF10141D)`, `Color(0xFF00E5FF)`, `FontFamily.Monospace`).
  - **Untranslatable Strings (`strings.xml`):** Only `app_name` is in `strings.xml`; all UI copy across the app is hardcoded inline.
  - **State Loss on Process Recreation (`MainActivity.kt:54`):** Uses `remember { mutableStateOf(AppScreen.MENU) }` instead of `rememberSaveable` or Navigation Compose `@Serializable` routes.
  - **Stale / Duplicate Copy:** `GameSelectorHeader.kt:290` still reads `"Developing Raptor, Arkanoid, and Chiki step by step."`; `PocGameInfo.kt` displays `"POC CLOSED (PLAYABLE)"` badges and `"SPECS"` jargon; both `ArcadeHeader` and `SelectorSectionHeader` display redundant Roadmap buttons directly above one another.

---

## 4. Showcase-to-Engine Extraction Candidates

The showcase games—especially **Super Pixie** and **Raptor**—have incubated several general-purpose systems that belong in `:pixie-engine` or `:pixie-android` so future games can reuse them without copy-pasting:

| Priority | Showcase Source | Proposed Engine / Android API | Target Module | Reusability Benefit |
| :---: | :--- | :--- | :--- | :--- |
| **High** | `DinoGameScreen`, `RaptorGameScreen`, `ArkanoidGameScreen`, `SuperPixieGameScreen` | **`PixieGameSession` + `PixieAudioHapticState`**: Owns `AndroidSoundPoolAudioAdapter`, `AndroidHapticAdapter`, `DualModeInputAdapter`, `isPaused`, `isGameOver`, `isVictory`, `DisposableEffect` cleanup, and standard `BackHandler` pause/exit logic. | `:pixie-android` | Eliminates ~40–60 lines of lifecycle & audio/haptic wiring per game screen and guarantees sound/haptic toggles stay synced. |
| **High** | `DinoModals`, `RaptorModals`, `ArkanoidModals`, `SuperPixieModals` | **`PixiePauseDialog`, `PixieGameOverDialog`, `PixieVictoryDialog`** (slot-based / fluent themeable M3 retro dialogs with built-in Sound & Haptics switches + `testTag`s). | `:pixie-android` | Unifies UX across all games; immediately resolves Arkanoid's missing audio/haptic toggles and Super Pixie's dead switches. |
| **High** | `app/platformer/world/PlatformerLevelParser.kt` | **`TilemapLevelLoader<T>`**: Generic ASCII char-token registry (`tileMap`, `entitySpawners`) separating engine tile grid parsing from game-specific `Goomba`/`Koopa`/`Crate` instantiation. | `:pixie-engine` | Extends `TilemapChunkLayer` so any platformer, puzzle, or top-down tile game gets declarative level loading out of the box. |
| **High** | `app/platformer/world/PlatformerCombatSystem.kt` | **`PlatformerCombatSystem` + `Stompable` / `ShellKickable` capabilities on `PlatformerEnemy`**: Moves top-stomp vs lateral hit, i-frame recoil, and enemy-vs-enemy projectile collisions into `:pixie-engine`. | `:pixie-engine` | Removes showcase `is KoopaEnemy` casts and gives every platformer standard stomp/shell physics. |
| **Medium** | `app/platformer/entities/crate/*` (`ThrowableCrate`, `CrateThrowController`, `CrateImpactResolver`) | **`CarryableObject` + `CarryThrowController`**: Generic pick-up, overhead anchor sync, aimed arc throw, duck-shield defense, and tile/entity impact hooks. | `:pixie-engine` | Reusable across Chip 'n Dale-style platformers, Zelda-like top-down games, and puzzle-platformers. |
| **Medium** | `SuperPixieGameCoordinator.clampPlayerToPlayableBounds()` | **`PlatformerFollowViewMode.clampTarget(entity)`** | `:pixie-engine` | Encapsulates left-scroll prevention and velocity clamping directly in the camera mode. |
| **Medium** | `app/platformer/world/PlatformerVictorySequence.kt` & `PlatformerParallaxBackdrop.kt` | **`StageSequenceController`** (timer-freeze + scripted cutscene state machine) & **`DiscreteParallaxPropLayer`** (patterned clouds/hills/bushes). | `:pixie-engine` | Reusable goal sequences (flagpoles, portals, boss intros) and retro multi-plane backdrops. |
| **Low** | `RaptorShip.moveTo`, `RaptorCollisionSystem.triggerAoeDamage` | **`PixieSteeringHelpers`** (bounded smooth chase-to-pointer) & **`AoeDamageResolver`** (radius splash damage). | `:pixie-engine` | Accelerates future top-down shooters, twin-stick games, and explosive projectiles. |
| **Low** | `*HudComponents.kt` (`Score`, `Lives`, `Exit`, `Pause`, `WingHeader`) | **`PixieHudBar` / `PixieHudMetrics`** (reusable compact `ScoreColumn`, `LivesRow`, `StatusPill`, and accessible `48.dp` Back/Pause icon buttons). | `:pixie-android` | Standardizes touch targets, typography, and `testTag`s across Portrait top bars and Landscape wings. |

---

## 5. UI/UX (UIX) Audit & Improvement Recommendations

### 5.1. Critical Accessibility & Touch Target Issues
1. **Sub-48dp Touch Targets Everywhere:**
   - `SuperPixieHudComponents.kt` (`131, 151, 435, 479`) and `ArkanoidHudComponents.kt` (`65, 83, 132, 210`) size Exit and Pause `IconButton`s at **`28.dp`**.
   - `DinoHud.kt` (`182, 188`) and `RaptorHudComponents.kt` (`131, 207`) size them at **`36.dp`**, and `GameDetailDialog.kt:120` sizes Close at **`36.dp`**.
   - `SuperPixieControls.kt:148` sets Pause pill height to `36.dp`; `RaptorControls.kt:81` sets Pause to `44.dp`; `TerminalControlDeck` prev/next (`36.dp`), `TerminalTopBar` FLY (`34.dp`), `BriefingMissionCard` sector buttons (`36.dp`), and `QuickRoadmapBadge` (~`22.dp`) are all below **48.dp**.
   - **Recommendation:** Enforce `Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)` (or M3 `minimumInteractiveComponentSize()`) on all interactive controls while keeping visual badges/icons crisp inside padded hit boxes.
2. **Missing Semantics & Content Descriptions:**
   - `TactileArcadeButton` (`ArcadeButtonView.kt:197`) intercepts raw `pointerInput` without `Modifier.semantics { role = Role.Button; contentDescription = config.label ?: config.id }`. TalkBack cannot announce or activate virtual arcade buttons.
   - `ArkanoidModals.kt` lacks `testTag` modifiers on all modal containers and buttons.

### 5.2. Broken & Confusing User Flows
1. **Unwired Sound/Haptic Controls in Super Pixie & Missing in Arkanoid:**
   - Super Pixie renders 8-Bit Audio and Tactile Haptics switches that silently do nothing because `SuperPixieGameScreen` calls the reflection overload of `SuperPixieModals`. Arkanoid omits audio/haptic toggles completely.
2. **Missing HUD in Super Pixie Landscape Mode:**
   - `SuperPixieGameScreen.kt:96–112` renders `SuperPixieLandscapeLeftWing` and `SuperPixieLandscapeRightWing`, neither of which displays `SuperPixieLandscapeLeftHeader` / `SuperPixieLandscapeRightHeader`—hiding **Score, Coins, Time, Lives, and the Back button** whenever the user rotates to landscape!
3. **False Progression in Super Pixie Victory:**
   - `"CONTINUE ADVENTURE"` (`SuperPixieModals.kt:408`) replays World 1-1 via `nextLevel() -> restartGame()`. Label it `"REPLAY WORLD 1-1"` (or add World 1-2) so expectations match behavior.
4. **Raptor Landscape Vertical Space Leak:**
   - `RaptorGameScreen.kt:316` keeps `topStatusBar(topHud)` in landscape `splitWings`, shrinking the vertical playfield height unnecessarily instead of showing Sector/Score/Back inside the lateral wings.

### 5.3. Layout, Insets & Adaptive / Tablet Polish
1. **Input Badge Overlap (`PixieGame.kt:455–492`):** The floating `"TOUCH"` / `"GAMEPAD"` / `"KEYS"` pill is pinned to `Alignment.BottomEnd` of the root `Box`, directly overlapping DinoRun's Jump button, Arkanoid's right docked deck/wing, and Raptor's bottom-right controls. Integrate it into the top bar / wing footer or make it an unobtrusive header chip.
2. **Missing Runtime Layout & Pixel-Grid Switcher in `PixieGame`:** `PixieGameScaffold` supported toggling **Docked vs. Floating** buttons and **Solid vs. Pixel-Grid (`pixelsGap`)** from an in-game tune menu. Exposing an optional settings/tune strip in `PixieGame` brings that capability back to all 4 games.
3. **No Tablet / Foldable `WindowSizeClass` Support in Launcher & Wings:**
   - `GameSelectorScreen` stretches single-column cards across full tablet widths (`fillMaxWidth()`). Apply `Modifier.widthIn(max = 640.dp)` or a 2-column adaptive grid on `Medium`/`Expanded` widths, plus `navigationBarsPadding()` on bottom scroll content.
   - `ArcadeWingPillar` hardcodes `120.dp` width; `BoxWithConstraints` should scale wings proportionally on foldables/tablets so the center viewport maintains clean margins.
4. **Navigation State & Safe-Area Consistency:**
   - Upgrade `MainActivity.kt` from `remember { mutableStateOf(...) }` to `rememberSaveable` (or Navigation Compose `@Serializable` destinations) and remove redundant bottom/header Roadmap buttons in `GameSelectorHeader.kt` alongside stale `"Chiki"` text.

### 5.4. Visual Design System & Copy Polish
1. **Adopt Centralized `PixieArcadeTheme` (`Theme.kt`, `Color.kt`, `Type.kt`):** Replace the unused Material template colors (`Purple80`/`Pink80`) with the app's actual dark arcade palette (`VoidBlack = #070A0F`, `PanelSlate = #141924`, `NeonCyan = #00E5FF`, `AmberGold = #FFD54F`, `ArcadeRed = #FF1744`, `PhosphorGreen = #00E676`) and monospace/display typography tokens so colors are never hardcoded across 25+ UI files.
2. **Externalize User-Facing Strings (`strings.xml`):** Migrate UI labels and dialog copy into `res/values/strings.xml` for localization and maintainability.
3. **Clean Up Dev-Jargon Copy in Menu:** Replace `"POC CLOSED (PLAYABLE)"` (and its constant distracting pulse animation) and `"SPECS"` on `PocGameCard` with player-friendly labels (`"PLAYABLE"`, `"DETAILS"`, single clean `"PLAY"` icon+label without redundant `▶`).
