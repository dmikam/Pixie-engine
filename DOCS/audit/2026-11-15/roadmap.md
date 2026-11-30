# Pixie Engine Remediation & Evolution Roadmap — 2026-11-15

Actionable task checklist derived from [`DOCS/audit/2026-11-15/results.md`](results.md) following [`DOCS/audit/rules.md`](../rules.md) and [`AGENTS.md`](../../../AGENTS.md).

---

## Priority 1: Critical Fixes & `AGENTS.md` Violations

- [x] **Fix Unwired Audio/Haptics & Remove Unsafe Reflection in Super Pixie**
  - **Target:** `app/src/main/java/com/example/platformer/ui/SuperPixieModals.kt`, `SuperPixieControls.kt`, `SuperPixieGameScreen.kt`, `app/src/main/java/com/example/platformer/SuperPixieGameCoordinator.kt`
  - **Action:** Delete the `coordinator: Any` reflection overloads (`javaClass.getMethod(...).invoke(...)`) in `SuperPixieControls.kt` (`createPauseButton`) and `SuperPixieModals.kt`. Add explicit `isSoundEnabled` / `isHapticEnabled` state and `toggleSound()` / `toggleHaptic()` methods on `SuperPixieGameCoordinator` (or `PixieGameSession`), and pass typed lambdas directly from `SuperPixieGameScreen.kt`.
  - **Rationale:** Restores broken Audio/Haptics switches in `SuperPixiePauseDialog`, removes dead-end UI affordances, and eliminates runtime R8/ProGuard reflection fragility.

- [x] **Restore Missing HUD & Back Navigation in Super Pixie Landscape Mode**
  - **Target:** `app/src/main/java/com/example/platformer/ui/SuperPixieControls.kt`, `SuperPixieGameScreen.kt`, `SuperPixieHudComponents.kt`
  - **Action:** Wire `SuperPixieLandscapeLeftHeader` into `SuperPixieLandscapeLeftWing` and `SuperPixieLandscapeRightHeader` into `SuperPixieLandscapeRightWing` (passing `state`, `onExitToMenu`, and `onPause`), removing the duplicate pause button placement.
  - **Rationale:** Players rotating to landscape currently lose visibility of Score, Coins, World, Time, Lives, and the Exit-to-Menu button.

- [x] **Fix `SuperPixieVictoryDialog` Misleading `"CONTINUE ADVENTURE"` Action**
  - **Target:** `app/src/main/java/com/example/platformer/SuperPixieGameCoordinator.kt`, `app/src/main/java/com/example/platformer/ui/SuperPixieModals.kt`
  - **Action:** Either introduce a second playable stage (World 1-2) or update `SuperPixieVictoryDialog` copy/action when `hasNextLevel == false` to `"REPLAY WORLD 1-1"` (matching `RaptorVictoryDialog`'s `hasNextLevel` pattern).
  - **Rationale:** `nextLevel()` currently calls `restartGame()` on World 1-1, creating a false progression cue.

- [x] **Split `SuperPixieGameCoordinator.kt` (580 lines) Below 500-Line Ceiling**
  - **Target:** `app/src/main/java/com/example/platformer/SuperPixieGameCoordinator.kt`
  - **Action:** Extract `SuperPixieWorldInitializer` / entity update orchestration and `SuperPixiePlayfieldRenderer` into dedicated files under `app/src/main/java/com/example/platformer/world/` or `ui/` so the coordinator stays under 300–400 lines.
  - **Rationale:** Direct violation of `AGENTS.md` Rule 2 (soft limit 300–500 lines).

- [x] **Extract `KoopaEnemySprites.kt` from `KoopaEnemy.kt` (523 lines)**
  - **Target:** `app/src/main/java/com/example/platformer/entities/KoopaEnemy.kt`
  - **Action:** Move the ~190 lines of ASCII pixel matrices and `AnimationSequence` definitions into `KoopaEnemySprites.kt`, matching the pattern already used by `PlatformerPlayerSprites.kt`.
  - **Rationale:** Direct violation of `AGENTS.md` Rule 2 (523 > 500 lines).

- [x] **Decompose `PixieGame.Render(...)` (209 lines)**
  - **Target:** `pixie-android/src/main/kotlin/com/pixie/android/ui/PixieGame.kt`
  - **Action:** Extract shared playfield slot composition (`PixiePlayfieldBox` handling `gameCanvas`, `canvasOverlays`, `topOverlayStatusBar`, `bottomOverlayDeck`, `FloatingAdjustableDeck`, and `overlaysContent`), `PixieWingedLayout`, `PixieColumnLayout`, and `PixieInputSourceBadge` into focused sub-composables under 50 lines each.
  - **Rationale:** Direct violation of `AGENTS.md` Rule 3 (209 lines exceeds the 100–150 line maximum) and eliminates duplicated slot code between lateral-wing and column branches.

- [x] **Remove or Consolidate Dead `PixieGameScaffold.kt` (421 lines, 338-line function)**
  - **Target:** `pixie-android/src/main/kotlin/com/pixie/android/ui/PixieGameScaffold.kt`, `PixieScaffoldShowcaseDialog.kt`
  - **Action:** Port any desirable runtime controls (floating-vs-docked toggle, pixel-grid toggle) into `PixieGame` as an optional tune/inspector sheet, then delete the unused `PixieGameScaffold.kt` and `PixieScaffoldShowcaseDialog.kt` files.
  - **Rationale:** Resolves the 338-line `AGENTS.md` Rule 3 violation and removes ~688 lines of dead code in `:pixie-android`.

- [x] **Refactor `RaptorPixieGameView` (108 lines, 38 parameters)**
  - **Target:** `app/src/main/java/com/example/raptor/ui/RaptorGameScreen.kt`
  - **Action:** Introduce a `RaptorCombatUiState` immutable data class and a `RaptorCombatActions` callback holder; split `topHud`, `bottomDeck`, and `PixieGame` assembly into < 50-line composables.
  - **Rationale:** Resolves `AGENTS.md` Rule 3 violation (108 lines, excessive parameter list).

---

## Priority 2: Architecture & Modularity Improvements

- [x] **Refactor Near-Ceiling `:pixie-engine` Platformer & Android Renderer Files**
  - **Target:** `pixie-engine/.../platformer/InteractiveBlockController.kt` (488 lines), `PlatformerEnemy.kt` (485 lines), `PlatformerPhysicsController.kt` (464 lines), `pixie-android/.../render/AndroidCanvasRenderer.kt`
  - **Action:** Separate pixel-art `PoppingCoin`/`RisingMushroom` rendering out of `InteractiveBlockController` into a dedicated `PlatformerItemsRenderer`; split `AndroidCanvasRenderer.drawSprite` (~75 lines) and `renderMotionBlurGhost` (~82 lines) into focused helper methods under 50 lines.
  - **Rationale:** Keeps core engine files well inside the 300–500 line `AGENTS.md` Rule 2 window and sub-50-line Rule 3 target.

- [x] **Eliminate `LocalConfiguration.current` Branching in `RaptorGameScreen.kt`**
  - **Target:** `app/src/main/java/com/example/raptor/ui/RaptorGameScreen.kt`
  - **Action:** Move portrait-only `RaptorIntegrityGauges` into `.portrait { ... }` overlay configuration (or `PixieScreenLayout.canvasOverlay`), and move Sector/Score/Weapon/Back metrics into Raptor's landscape wings while removing `topStatusBar(topHud)` from `.landscape { ... }`.
  - **Rationale:** Enforces `AGENTS.md` Rule 1 (no raw `LocalConfiguration` checks inside game screens) and achieves true 0px vertical space overhead in Raptor landscape mode.

- [x] **Break Up Near-500-Line Files in `app/platformer`**
  - **Target:** `SuperPixieHudComponents.kt` (493 lines), `PlatformerLevelParser.kt` (474 lines), `PlatformerSuperPlayerSprites.kt` (456 lines)
  - **Action:** Split `SuperPixieHudComponents.kt` into `SuperPixiePortraitHud.kt` and `SuperPixieLandscapeHud.kt`, and split `PlatformerLevelParser.parse` (~69 lines) & `processTileCell` (~56 lines) during engine extraction.
  - **Rationale:** Prevents future edits from crossing the 500-line Rule 2 threshold and satisfies the < 50-line Rule 3 target.

- [x] **Adopt Type-Safe Navigation / `rememberSaveable` in `MainActivity.kt`**
  - **Target:** `app/src/main/java/com/example/MainActivity.kt`, `app/src/main/AndroidManifest.xml`
  - **Action:** Migrate `currentScreen` from `remember { mutableStateOf(AppScreen.MENU) }` to Jetpack Navigation Compose (`@Serializable` route keys) or `rememberSaveable` so process recreation and configuration changes do not silently reset the active screen to `MENU`.
  - **Rationale:** Aligns with Android architecture guidelines for Navigation Compose and lifecycle durability.

---

## Priority 3: API Ergonomics & Reusability Enhancements (Showcase-to-Engine Extractions)

- [x] **Extract `PixieGameSession` State & Lifecycle Wrapper into `:pixie-android`**
  - **Target:** `pixie-android/src/main/kotlin/com/pixie/android/ui/`, `DinoGameScreen.kt`, `RaptorGameScreen.kt`, `ArkanoidGameScreen.kt`, `SuperPixieGameScreen.kt`
  - **Action:** Create a reusable `rememberPixieGameSession(coordinatorFactory)` helper that manages `AndroidSoundPoolAudioAdapter`, `AndroidHapticAdapter`, `DualModeInputAdapter`, `isSoundEnabled`, `isHapticEnabled`, `DisposableEffect` cleanup, and standard `BackHandler` pause/exit handling.
  - **Rationale:** Eliminates ~40–60 lines of duplicated boilerplate per showcase screen and guarantees consistent audio/haptic state synchronization.

- [x] **Extract Standard `PixiePauseDialog`, `PixieGameOverDialog`, and `PixieVictoryDialog` into `:pixie-android`**
  - **Target:** `pixie-android/src/main/kotlin/com/pixie/android/ui/`, `*Modals.kt` across all 4 games
  - **Action:** Build themeable, slot-based M3 retro dialogs (`PixiePauseDialog` with built-in Audio/Haptic switches and optional custom settings slot for DinoRun's Layer Inspector or Raptor's Difficulty/Sector selector, plus `PixieGameOverDialog` and `PixieVictoryDialog` with standardized `testTag`s).
  - **Rationale:** Removes ~1,200 lines of duplicated modal code, adds missing Audio/Haptics toggles to Arkanoid, and enforces consistent UX and test tags across all games.

- [x] **Graduate `PlatformerLevelParser` & `PlatformerCombatSystem` into `:pixie-engine`**
  - **Target:** `app/platformer/world/PlatformerLevelParser.kt`, `PlatformerCombatSystem.kt` -> `pixie-engine/src/main/kotlin/com/pixie/engine/core/platformer/`
  - **Action:** Generalize `PlatformerLevelParser` into `TilemapLevelLoader<T>` with a configurable char-token registry (`TileToken` + `EntitySpawnPoint`), and move `PlatformerCombatSystem` + `Stompable` / `ShellKickable` capabilities onto `PlatformerEnemy` (removing `enemy is KoopaEnemy` showcase casts).
  - **Rationale:** Makes tilemap level spawning and stomp/shell combat first-class reusable engine features alongside `PlatformerPhysicsController`.

- [ ] **Graduate Carry-and-Throw Mechanics & Camera Bounds Clamp into `:pixie-engine`**
  - **Target:** `app/platformer/entities/crate/*`, `SuperPixieGameCoordinator.clampPlayerToPlayableBounds()`, `pixie-engine/.../camera/PlatformerFollowViewMode.kt`
  - **Action:** Extract `CarryableObject` / `CarryThrowController` into `com.pixie.engine.core.platformer` (or `interaction`) and add a fluent `.clampTarget(entity)` method to `PlatformerFollowViewMode`.
  - **Rationale:** Eliminates per-game camera clamping boilerplate and promotes Chip 'n Dale-style object carrying/tossing into a reusable engine module.

- [ ] **Graduate `PlatformerVictorySequence` & `PlatformerParallaxBackdrop` into `:pixie-engine`**
  - **Target:** `app/platformer/world/PlatformerVictorySequence.kt`, `PlatformerParallaxBackdrop.kt` -> `pixie-engine/.../layer/` & `sequence/`
  - **Action:** Generalize `PlatformerVictorySequence` into a reusable multi-phase `StageSequenceController` (input lock, timer freeze, scripted actor choreography, bonus tally) and integrate discrete cloud/hill/bush formations into `SkyLayer`/`LandscapeLayers`.
  - **Rationale:** Enables scripted stage intros, flagpoles, and retro patterned parallax across future games.

- [ ] **Fix `DinoVirtualControlDeck` Sizing & Cache `Paint` in `PixelSpriteView`**
  - **Target:** `app/src/main/java/com/example/dinorun/ui/DinoControls.kt`, `pixie-android/src/main/kotlin/com/pixie/android/input/ArcadeButtonView.kt`
  - **Action:** Change `DinoVirtualControlDeck` from `Modifier.fillMaxSize()` to `Modifier.fillMaxWidth().wrapContentHeight()` inside `bottomOverlayDeck`; `remember` the `android.graphics.Paint` instance in `PixelSpriteView` instead of allocating per frame.
  - **Rationale:** Prevents overlay touch interception across the entire canvas and removes GC churn during sprite button rendering.

---

## Priority 4: Quality & Polish Items (UIX, Accessibility, Theme & Hygiene)

- [ ] **Enforce 48.dp Minimum Touch Targets & Accessibility Semantics Across All UIs**
  - **Target:** `ArcadeButtonView.kt`, `SuperPixieHudComponents.kt`, `ArkanoidHudComponents.kt`, `DinoHud.kt`, `RaptorHudComponents.kt`, `RaptorControls.kt`, `SuperPixieControls.kt`, `RaptorTerminalComponents.kt`, `RaptorBriefingScreen.kt`, `GameDetailDialog.kt`, `GameSelectorHeader.kt`, `ArkanoidModals.kt`
  - **Action:**
    - Upgrade all `28.dp` / `36.dp` `IconButton`s (Exit, Pause, Close) and `< 48.dp` buttons (`TerminalTopBar` FLY, `TerminalControlDeck` `<<`/`>>`, `BriefingMissionCard` sector pills, `QuickRoadmapBadge`, `RaptorControls`/`SuperPixieControls` pause buttons) to at least `48.dp` touch targets via `minimumInteractiveComponentSize()` or padded hit boxes.
    - Add `Modifier.semantics { role = Role.Button; contentDescription = ... }` to `TactileArcadeButton`.
    - Add missing `Modifier.testTag(...)` to every button and dialog in `ArkanoidModals.kt`.
  - **Rationale:** Meets Android Accessibility & Material Design 3 standards (`48.dp` minimum touch targets, TalkBack support, and full UI testability).

- [ ] **Fix Input Source Badge Overlap & Add Runtime Control/Grid Switcher to `PixieGame`**
  - **Target:** `pixie-android/src/main/kotlin/com/pixie/android/ui/PixieGame.kt`, `ArcadeControlDeck.kt`
  - **Action:** Move the `TOUCH` / `GAMEPAD` / `KEYS` indicator pill out of `Alignment.BottomEnd` (where it overlaps DinoRun's Jump button and bottom decks) into an unobtrusive top/wing corner or status-bar slot; expose an optional quick-tune action for switching `ControlMode` (Buttons vs. Gestures, Docked vs. Floating) and `pixelsGap` (Solid vs. Grid).
  - **Rationale:** Restores `PixieGameScaffold`'s runtime customization ergonomics cleanly without occluding gameplay controls.

- [ ] **Centralize `PixieArcadeTheme` (`Theme.kt`, `Color.kt`, `Type.kt`) & `strings.xml`**
  - **Target:** `app/src/main/java/com/example/ui/theme/{Color,Theme,Type}.kt`, `app/src/main/res/values/strings.xml`, all `app/*/ui/*` screens
  - **Action:** Replace the unused Android Studio template (`MyApplicationTheme`, `Purple80`, `Pink80`) with semantic `PixieArcadeTheme` tokens (`VoidBlack`, `PanelSlate`, `NeonCyan`, `AmberGold`, `ArcadeRed`, `PhosphorGreen`, monospace/display typography) and extract hardcoded UI strings into `strings.xml`.
  - **Rationale:** Enforces Material 3 centralized theming (no hardcoded hex strings in composables) and enables localization.

- [ ] **Make `GameSelectorScreen` & `ArcadeWingPillar` Adaptive for Tablets & Foldables**
  - **Target:** `app/src/main/java/com/example/menu/ui/GameSelectorScreen.kt`, `pixie-android/src/main/kotlin/com/pixie/android/input/ArcadeControlDeck.kt`
  - **Action:** Use `BoxWithConstraints` / `WindowSizeClass` in `GameSelectorScreen` to constrain single-column card widths (`widthIn(max = 600.dp)`) or display a 2-column grid on `Medium`/`Expanded` screens, add `navigationBarsPadding()`, and adapt `ArcadeWingPillar` / `DockedBottomConsoleDeck` sizing on wide displays.
  - **Rationale:** Prevents stretched layouts on tablets/foldables and ensures clean bottom safe-area clearance under edge-to-edge mode.

- [ ] **Polish Launcher Hub UX & Remove Stale Copy**
  - **Target:** `app/src/main/java/com/example/menu/ui/GameSelectorHeader.kt`, `PocGameCard.kt`, `GameDetailDialog.kt`, `PocGameInfo.kt`
  - **Action:**
    - Update `GameSelectorHeader.kt:290` from `"Developing Raptor, Arkanoid, and Chiki step by step."` to reflect all four playable paradigms.
    - Remove the redundant `QuickRoadmapBadge` (since `ArcadeHeader` already has `"VIEW DOCS / ROADMAP"` right above it).
    - Replace internal dev jargon (`"POC CLOSED (PLAYABLE)"`, `"SPECS"`) with user-friendly badges (`"PLAYABLE"`, `"DETAILS"`), stop continuous badge alpha pulsing, add `Modifier.weight(1f)` to `GameCardTopHeader`'s title column so long titles don't collide with badges, and remove the duplicate `"▶"` glyph next to `Icons.Default.PlayArrow`.
  - **Rationale:** Improves visual hierarchy, readability, and polish on the first screen users see.
