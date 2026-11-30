package com.example.raptor.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.raptor.RaptorGameCoordinator
import com.pixie.android.audio.AndroidSoundPoolAudioAdapter
import com.pixie.android.input.ArcadeButtonConfig
import com.pixie.android.ui.PixieGame
import com.pixie.android.ui.PixieGameSession
import com.pixie.android.ui.rememberPixieGameSession
import com.pixie.engine.core.context.DifficultyPreset
import com.pixie.engine.core.ports.AudioEvent

enum class RaptorScreenMode {
    TITLE, BRIEFING, TERMINAL_SHOP, COMBAT
}

@Immutable
data class RaptorCombatUiState(
    val selectedDifficulty: DifficultyPreset,
    val currentLevelIndex: Int,
    val levelName: String,
    val targetDistance: Float,
    val isPaused: Boolean,
    val isGameOver: Boolean,
    val isVictory: Boolean,
    val isSoundEnabled: Boolean,
    val isHapticEnabled: Boolean,
    val isAutoFire: Boolean,
    val score: Long,
    val hullHp: Float,
    val shieldHp: Float,
    val missilesLeft: Int,
    val bombsLeft: Int,
    val weaponTier: Int,
    val activeWeaponId: String,
    val unlockedWeapons: List<String>,
    val activePerks: List<String>,
    val levelDistance: Float
)

@Immutable
data class RaptorCombatActions(
    val onPauseClick: () -> Unit,
    val onBackClick: () -> Unit,
    val onExitToTitle: () -> Unit,
    val onResume: () -> Unit,
    val onRestart: () -> Unit,
    val onGoToHangar: () -> Unit,
    val onNextLevel: () -> Unit,
    val onToggleAutoFire: () -> Unit,
    val onCycleWeapon: () -> Unit,
    val onSelectWeapon: (String) -> Unit,
    val onFireMissiles: () -> Unit,
    val onTriggerBomb: () -> Unit,
    val onToggleSound: (Boolean) -> Unit,
    val onToggleHaptic: (Boolean) -> Unit,
    val onSelectDifficulty: (DifficultyPreset) -> Unit,
    val onSelectLevel: (Int) -> Unit,
    val onSyncHud: () -> Unit
)

private class RaptorCombatButtons(
    val autoFireBtn: ArcadeButtonConfig,
    val weaponBtn: ArcadeButtonConfig,
    val missileBtn: ArcadeButtonConfig,
    val bombBtn: ArcadeButtonConfig,
    val pauseBtn: ArcadeButtonConfig,
    val floatingBtns: List<ArcadeButtonConfig>
)

@Composable
fun RaptorGameScreen(
    onExitToMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedDifficulty by remember { mutableStateOf(DifficultyPreset.MEDIUM) }
    var currentLevelIndex by remember { mutableIntStateOf(1) }
    var currentScreenMode by remember { mutableStateOf(RaptorScreenMode.TITLE) }
    var isPaused by remember { mutableStateOf(false) }
    var isGameOver by remember { mutableStateOf(false) }
    var isVictory by remember { mutableStateOf(false) }

    val session = rememberPixieGameSession(
        engine = { it.engine },
        autoStartEngine = false,
        isGameplayActive = { currentScreenMode == RaptorScreenMode.COMBAT && !isPaused && !isGameOver && !isVictory }
    ) { audio, haptic, input ->
        RaptorGameCoordinator(
            audio = audio,
            haptics = haptic,
            inputAdapter = input,
            selectedDifficulty = selectedDifficulty,
            currentLevelIndex = currentLevelIndex
        )
    }
    val coordinator = session.coordinator

    HandleRaptorBack(session, currentScreenMode, isPaused, isGameOver, isVictory, onExitToMenu) { mode, pause, over, vic ->
        currentScreenMode = mode; isPaused = pause; isGameOver = over; isVictory = vic
    }
    coordinator.onGameOver = { isGameOver = true }
    coordinator.onVictory = { isVictory = true }

    LaunchedEffect(currentScreenMode, isPaused, isGameOver, isVictory) {
        if (currentScreenMode == RaptorScreenMode.COMBAT && !isPaused && !isGameOver && !isVictory) coordinator.engine.start()
        else coordinator.engine.pause()
    }

    RaptorScreenContent(
        session, currentScreenMode, selectedDifficulty, currentLevelIndex,
        isPaused, isGameOver, isVictory, onExitToMenu,
        { currentScreenMode = it }, { isPaused = it }, { isGameOver = it }, { isVictory = it },
        { selectedDifficulty = it }, { currentLevelIndex = it },
        modifier
    )
}

@Composable
private fun RaptorScreenContent(
    session: PixieGameSession<RaptorGameCoordinator>,
    currentScreenMode: RaptorScreenMode,
    selectedDifficulty: DifficultyPreset,
    currentLevelIndex: Int,
    isPaused: Boolean,
    isGameOver: Boolean,
    isVictory: Boolean,
    onExitToMenu: () -> Unit,
    onSetMode: (RaptorScreenMode) -> Unit,
    onSetPaused: (Boolean) -> Unit,
    onSetGameOver: (Boolean) -> Unit,
    onSetVictory: (Boolean) -> Unit,
    onSetDifficulty: (DifficultyPreset) -> Unit,
    onSetLevel: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val coordinator = session.coordinator
    val audioAdapter = session.audioAdapter
    when (currentScreenMode) {
        RaptorScreenMode.TITLE -> RaptorIntroTitleScreen(
            audioAdapter, { onSetMode(RaptorScreenMode.BRIEFING) },
            { onSetMode(RaptorScreenMode.TERMINAL_SHOP) },
            { onSetMode(RaptorScreenMode.BRIEFING) }, onExitToMenu, modifier
        )
        RaptorScreenMode.BRIEFING -> RaptorBriefingScreen(
            selectedDifficulty, currentLevelIndex, coordinator.engine.context.credits, audioAdapter,
            { onSetDifficulty(it); coordinator.setDifficulty(it) },
            { onSetLevel(it); coordinator.setLevel(it) },
            { coordinator.setupGame(); onSetMode(RaptorScreenMode.COMBAT) },
            { onSetMode(RaptorScreenMode.TERMINAL_SHOP) },
            { onSetMode(RaptorScreenMode.TITLE) }, modifier
        )
        RaptorScreenMode.TERMINAL_SHOP -> RaptorTerminalShopScreen(
            coordinator, audioAdapter,
            { coordinator.setupGame(); onSetMode(RaptorScreenMode.COMBAT) },
            { onSetMode(RaptorScreenMode.TITLE) }, modifier
        )
        RaptorScreenMode.COMBAT -> RaptorCombatScreen(
            session, selectedDifficulty, currentLevelIndex,
            isPaused, isGameOver, isVictory,
            onExitToMenu, onSetMode, onSetPaused, onSetGameOver, onSetVictory,
            onSetDifficulty, onSetLevel, modifier
        )
    }
}

@Composable
private fun HandleRaptorBack(
    session: PixieGameSession<RaptorGameCoordinator>,
    mode: RaptorScreenMode, isPaused: Boolean, isGameOver: Boolean, isVictory: Boolean,
    onExitToMenu: () -> Unit, onUpdate: (RaptorScreenMode, Boolean, Boolean, Boolean) -> Unit
) {
    BackHandler {
        when (mode) {
            RaptorScreenMode.TITLE -> onExitToMenu()
            RaptorScreenMode.BRIEFING, RaptorScreenMode.TERMINAL_SHOP -> onUpdate(RaptorScreenMode.TITLE, false, false, false)
            RaptorScreenMode.COMBAT -> session.handleBack(
                isGameplayActive = !isPaused && !isGameOver && !isVictory,
                onPause = { onUpdate(RaptorScreenMode.COMBAT, true, false, false) },
                onExit = { onUpdate(RaptorScreenMode.TERMINAL_SHOP, false, false, false) }
            )
        }
    }
}

@Composable
private fun rememberRaptorButtons(
    uiState: RaptorCombatUiState,
    actions: RaptorCombatActions
): RaptorCombatButtons {
    val autoFireBtn = remember(uiState.isAutoFire, uiState.weaponTier, actions) {
        RaptorControls.createAutoFireButton(uiState.isAutoFire, uiState.weaponTier, actions.onToggleAutoFire)
    }
    val weaponBtn = remember(uiState.activeWeaponId, uiState.unlockedWeapons.size, actions) {
        RaptorControls.createWeaponSwitchButton(uiState.activeWeaponId, uiState.unlockedWeapons.size, actions.onCycleWeapon)
    }
    val missileBtn = remember(uiState.missilesLeft, actions) {
        RaptorControls.createMissileButton(uiState.missilesLeft, actions.onFireMissiles)
    }
    val bombBtn = remember(uiState.bombsLeft, actions) {
        RaptorControls.createMegaBombButton(uiState.bombsLeft, actions.onTriggerBomb)
    }
    val pauseBtn = remember(actions) {
        RaptorControls.createPauseButton(actions.onPauseClick)
    }
    val floatingBtns = remember(autoFireBtn, weaponBtn, missileBtn, bombBtn) {
        RaptorControls.createFloatingButtons(autoFireBtn, missileBtn, bombBtn, pauseBtn = null, weaponBtn = weaponBtn)
    }
    return remember(autoFireBtn, weaponBtn, missileBtn, bombBtn, pauseBtn, floatingBtns) {
        RaptorCombatButtons(autoFireBtn, weaponBtn, missileBtn, bombBtn, pauseBtn, floatingBtns)
    }
}

@Composable
fun RaptorCombatScreen(
    session: PixieGameSession<RaptorGameCoordinator>,
    selectedDifficulty: DifficultyPreset,
    currentLevelIndex: Int,
    isPaused: Boolean,
    isGameOver: Boolean,
    isVictory: Boolean,
    onExitToMenu: () -> Unit,
    onSetMode: (RaptorScreenMode) -> Unit,
    onSetPaused: (Boolean) -> Unit,
    onSetGameOver: (Boolean) -> Unit,
    onSetVictory: (Boolean) -> Unit,
    onSetDifficulty: (DifficultyPreset) -> Unit,
    onSetLevel: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val coordinator = session.coordinator
    var score by remember { mutableLongStateOf(0L) }
    var hullHp by remember { mutableFloatStateOf(100f) }
    var shieldHp by remember { mutableFloatStateOf(100f) }
    var missilesLeft by remember { mutableIntStateOf(6) }
    var bombsLeft by remember { mutableIntStateOf(2) }
    var weaponTier by remember { mutableIntStateOf(1) }
    var activeWeaponId by remember { mutableStateOf(coordinator.playerShip.activeWeaponId) }
    var unlockedWeapons by remember { mutableStateOf(coordinator.unlockedWeapons.toList()) }
    var activePerksList by remember { mutableStateOf(listOf<String>()) }
    var levelDistance by remember { mutableFloatStateOf(0f) }
    var isAutoFire by remember { mutableStateOf(coordinator.isAutoFireEnabled) }

    val uiState = RaptorCombatUiState(
        selectedDifficulty = selectedDifficulty, currentLevelIndex = currentLevelIndex,
        levelName = coordinator.currentLevel.name, targetDistance = coordinator.currentLevel.targetDistance,
        isPaused = isPaused, isGameOver = isGameOver, isVictory = isVictory,
        isSoundEnabled = session.isSoundEnabled, isHapticEnabled = session.isHapticEnabled, isAutoFire = isAutoFire,
        score = score, hullHp = hullHp, shieldHp = shieldHp, missilesLeft = missilesLeft, bombsLeft = bombsLeft,
        weaponTier = weaponTier, activeWeaponId = activeWeaponId, unlockedWeapons = unlockedWeapons,
        activePerks = activePerksList, levelDistance = levelDistance
    )
    val actions = rememberRaptorCombatActions(
        session, currentLevelIndex, onExitToMenu, onSetMode, onSetPaused,
        onSetGameOver, onSetVictory, onSetDifficulty, onSetLevel, { isAutoFire = it }
    ) {
        score = coordinator.engine.context.score; hullHp = coordinator.playerShip.hull; shieldHp = coordinator.playerShip.shield
        missilesLeft = coordinator.playerShip.missileSalvoes; bombsLeft = coordinator.playerShip.megaBombs
        weaponTier = coordinator.playerShip.weaponTier; activeWeaponId = coordinator.playerShip.activeWeaponId
        unlockedWeapons = coordinator.unlockedWeapons.toList(); activePerksList = coordinator.engine.context.activePerks.toList()
        levelDistance = coordinator.engine.context.distance; isAutoFire = coordinator.isAutoFireEnabled
    }
    val buttons = rememberRaptorButtons(uiState, actions)
    RaptorPixieGameView(session, uiState, actions, buttons, modifier)
}

@Composable
private fun rememberRaptorCombatActions(
    session: PixieGameSession<RaptorGameCoordinator>,
    currentLevelIndex: Int,
    onExitToMenu: () -> Unit,
    onSetMode: (RaptorScreenMode) -> Unit,
    onSetPaused: (Boolean) -> Unit,
    onSetGameOver: (Boolean) -> Unit,
    onSetVictory: (Boolean) -> Unit,
    onSetDifficulty: (DifficultyPreset) -> Unit,
    onSetLevel: (Int) -> Unit,
    onToggleAutoFireState: (Boolean) -> Unit,
    onSyncHud: () -> Unit
): RaptorCombatActions {
    val coordinator = session.coordinator
    val audioAdapter: AndroidSoundPoolAudioAdapter = session.audioAdapter
    return remember(session, currentLevelIndex) {
        RaptorCombatActions(
            onPauseClick = { session.playClickIfEnabled(); onSetPaused(true) },
            onBackClick = { session.playClickIfEnabled(); onExitToMenu() },
            onExitToTitle = { session.playClickIfEnabled(); onSetPaused(false); onSetGameOver(false); onSetVictory(false); onSetMode(RaptorScreenMode.TITLE) },
            onResume = { session.playClickIfEnabled(); onSetPaused(false) },
            onRestart = { session.playClickIfEnabled(); coordinator.setupGame(); onSetPaused(false); onSetGameOver(false) },
            onGoToHangar = { session.playClickIfEnabled(); onSetPaused(false); onSetGameOver(false); onSetVictory(false); onSetMode(RaptorScreenMode.TERMINAL_SHOP) },
            onNextLevel = {
                val nextLvl = currentLevelIndex + 1
                onSetLevel(nextLvl); coordinator.setLevel(nextLvl)
                onSetVictory(false); onSetMode(RaptorScreenMode.TERMINAL_SHOP)
            },
            onToggleAutoFire = {
                val next = !coordinator.isAutoFireEnabled
                coordinator.isAutoFireEnabled = next
                onToggleAutoFireState(next)
                audioAdapter.playSound(AudioEvent.BUTTON_CLICK)
            },
            onCycleWeapon = { coordinator.cycleWeapon(); onSyncHud() },
            onSelectWeapon = { coordinator.switchWeapon(it); onSyncHud() },
            onFireMissiles = { coordinator.fireSecondaryMissiles(); onSyncHud() },
            onTriggerBomb = { coordinator.triggerMegaBomb(); onSyncHud() },
            onToggleSound = { enabled -> session.setSoundEnabled(enabled) },
            onToggleHaptic = { enabled -> session.setHapticEnabled(enabled) },
            onSelectDifficulty = { diff -> session.playClickIfEnabled(); onSetDifficulty(diff); coordinator.setDifficulty(diff) },
            onSelectLevel = { lvl -> session.playClickIfEnabled(); onSetLevel(lvl); coordinator.setLevel(lvl) },
            onSyncHud = onSyncHud
        )
    }
}

@Composable
private fun RaptorPixieGameView(
    session: PixieGameSession<RaptorGameCoordinator>,
    uiState: RaptorCombatUiState,
    actions: RaptorCombatActions,
    buttons: RaptorCombatButtons,
    modifier: Modifier = Modifier
) {
    val coordinator = session.coordinator
    val topHud: @Composable () -> Unit = { RaptorCombatTopHud(uiState, actions) }
    val bottomDeck: @Composable () -> Unit = { RaptorCombatBottomDeck(uiState, actions) }

    PixieGame(coordinator.engine)
        .session(session)
        .onVirtualDragStart { vx, vy -> coordinator.handleDragStart(vx, vy) }
        .onVirtualDragDelta { dx, dy -> coordinator.movePlayer(dx, dy) }
        .onFrameTick { dt ->
            if (!uiState.isPaused && !uiState.isGameOver && !uiState.isVictory) {
                coordinator.update(dt)
                actions.onSyncHud()
            }
        }
        .portrait {
            arcadeCabinet(topBar = topHud, bottomDeck = bottomDeck)
            canvasOverlay {
                RaptorIntegrityGauges(
                    shieldHp = uiState.shieldHp,
                    hullHp = uiState.hullHp,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 12.dp)
                )
            }
        }
        .landscape {
            splitWings(
                leftWing = {
                    RaptorLandscapeLeftWing(
                        uiState = uiState,
                        onBackClick = actions.onBackClick,
                        autoFireBtn = buttons.autoFireBtn,
                        weaponBtn = buttons.weaponBtn
                    )
                },
                rightWing = {
                    RaptorLandscapeRightWing(
                        uiState = uiState,
                        missileBtn = buttons.missileBtn,
                        bombBtn = buttons.bombBtn,
                        pauseBtn = buttons.pauseBtn
                    )
                },
                floatingButtons = buttons.floatingBtns
            )
        }
        .overlays { RaptorCombatModalsOverlay(uiState, actions) }
        .Render(modifier = modifier)
}

@Composable
private fun RaptorCombatTopHud(
    uiState: RaptorCombatUiState,
    actions: RaptorCombatActions
) {
    RaptorTopHud(
        score = uiState.score,
        levelName = uiState.levelName,
        difficulty = uiState.selectedDifficulty,
        distance = uiState.levelDistance,
        targetDistance = uiState.targetDistance,
        activeWeaponId = uiState.activeWeaponId,
        weaponTier = uiState.weaponTier,
        onPauseClick = actions.onPauseClick,
        onBackClick = actions.onBackClick
    )
}

@Composable
private fun RaptorCombatBottomDeck(
    uiState: RaptorCombatUiState,
    actions: RaptorCombatActions
) {
    RaptorBottomControls(
        isAutoFire = uiState.isAutoFire,
        weaponTier = uiState.weaponTier,
        activeWeaponId = uiState.activeWeaponId,
        unlockedWeapons = uiState.unlockedWeapons,
        missilesLeft = uiState.missilesLeft,
        bombsLeft = uiState.bombsLeft,
        activePerks = uiState.activePerks,
        onToggleAutoFire = actions.onToggleAutoFire,
        onCycleWeapon = actions.onCycleWeapon,
        onSelectWeapon = actions.onSelectWeapon,
        onFireMissiles = actions.onFireMissiles,
        onTriggerBomb = actions.onTriggerBomb
    )
}

@Composable
private fun RaptorCombatModalsOverlay(
    uiState: RaptorCombatUiState,
    actions: RaptorCombatActions
) {
    RaptorModals(
        isPaused = uiState.isPaused,
        isGameOver = uiState.isGameOver,
        isVictory = uiState.isVictory,
        selectedDifficulty = uiState.selectedDifficulty,
        isSoundEnabled = uiState.isSoundEnabled,
        isHapticEnabled = uiState.isHapticEnabled,
        currentLevelIndex = uiState.currentLevelIndex,
        currentScore = uiState.score,
        levelName = uiState.levelName,
        onResume = actions.onResume,
        onRestart = actions.onRestart,
        onGoToHangar = actions.onGoToHangar,
        onNextLevel = actions.onNextLevel,
        onExitToTitle = actions.onExitToTitle,
        onToggleSound = actions.onToggleSound,
        onToggleHaptic = actions.onToggleHaptic,
        onSelectDifficulty = actions.onSelectDifficulty,
        onSelectLevel = actions.onSelectLevel
    )
}
