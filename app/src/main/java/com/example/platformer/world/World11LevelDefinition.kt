package com.example.platformer.world

import com.pixie.engine.core.math.Vec2

/**
 * Handcrafted World 1-1 level definition conforming to authentic NES Super Mario Bros.
 * and Chip 'n Dale 2 mechanical and aesthetic conventions.
 *
 * Stage Specifications:
 * - Total Dimensions: 210 tiles wide (3,360 virtual pixels) by 15 tiles high (240 virtual pixels).
 * - Standard NES virtual tile size: 16x16 pixels.
 *
 * Four Distinct Zones:
 * 1. **Zone 1: Training Run (Tiles 0–40, width 41):**
 *    Introductory flat ground runway, player spawn, single introductory Goomba,
 *    first '?' coin block, floating brick & '?' mushroom trio, and short 2-tile pipe.
 * 2. **Zone 2: Pipes & Pits (Tiles 41–90, width 50):**
 *    Varying height pipes (3-tile and 4-tile), patrolling Koopa turtle, first ground pit gap,
 *    and a stack of 3 liftable wooden crates for aerial tossing.
 * 3. **Zone 3: Brick Pyramids & Stacks (Tiles 91–150, width 60):**
 *    Ascending and descending stepped brick pyramid, high hidden 1-Up block, elevated
 *    crate targets, pit jump, and a multi-enemy gauntlet of Goombas and Koopa.
 * 4. **Zone 4: Flagpole & Castle (Tiles 151–209, width 59):**
 *    Grand 8-step ascending staircase, high-score flagpole goal, runway, and crenellated
 *    brick castle fortress with entrance doorway.
 */
object World11LevelDefinition {

    const val STAGE_ID = "world_1_1"
    const val STAGE_NAME = "WORLD 1-1"
    const val TOTAL_COLS = 210
    const val TOTAL_ROWS = 15
    const val TILE_SIZE = 16f
    const val STAGE_WIDTH_PX = TOTAL_COLS * TILE_SIZE   // 3,360px
    const val STAGE_HEIGHT_PX = TOTAL_ROWS * TILE_SIZE // 240px

    val DEFAULT_PLAYER_SPAWN = Vec2(48f, 192f) // Col 3, Row 12

    /**
     * Zone metadata categorization for level progression and HUD checkpoints.
     */
    enum class Zone(
        val title: String,
        val startCol: Int,
        val endCol: Int
    ) {
        TRAINING_RUN("Zone 1: Training Run", 0, 40),
        PIPES_AND_PITS("Zone 2: Pipes & Pits", 41, 90),
        BRICK_PYRAMIDS("Zone 3: Brick Pyramids & Stacks", 91, 150),
        FLAGPOLE_CASTLE("Zone 4: Flagpole & Castle", 151, 209);

        val widthCols: Int get() = endCol - startCol + 1
        val startPx: Float get() = startCol * TILE_SIZE
        val endPx: Float get() = (endCol + 1) * TILE_SIZE
    }

    // --- Zone 1: Training Run (Cols 0..40, width 41) ---
    val ZONE_1_LINES: List<String> = listOf(
        ".........................................", // Row 0
        ".........................................", // Row 1
        ".........................................", // Row 2
        ".........................................", // Row 3
        ".........................................", // Row 4
        ".........................................", // Row 5
        ".........................................", // Row 6
        ".........................................", // Row 7
        ".........................................", // Row 8
        "................?....?BM.................", // Row 9: ? (coin), ? (coin), B (brick), M (mushroom)
        ".........................................", // Row 10
        "............................[]...........", // Row 11: 2-tile pipe top
        "...P..................G.....|/...........", // Row 12: Player start, Goomba walker, pipe body
        "#########################################", // Row 13: Ground
        "#########################################"  // Row 14: Bedrock
    )

    // --- Zone 2: Pipes & Pits (Cols 41..90, width 50) ---
    val ZONE_2_LINES: List<String> = listOf(
        "..................................................", // Row 0
        "..................................................", // Row 1
        "..................................................", // Row 2
        "..................................................", // Row 3
        "..................................................", // Row 4
        "..................................................", // Row 5
        "..................................................", // Row 6
        "..................................................", // Row 7
        "..................................................", // Row 8
        "..................[]..................?...........", // Row 9: 4-tile pipe top, '?' coin block
        ".....[]...........|/....C.........................", // Row 10: 3-tile pipe top, 4-pipe body, top crate
        ".....|/...........|/....C.........................", // Row 11: 3-pipe body, 4-pipe body, mid crate
        ".....|/.....K.....|/....C...G.....................", // Row 12: 3-pipe body, Koopa, 4-pipe body, base crate, Goomba
        "#################################..###############", // Row 13: Ground with 2-tile pit at cols 33..34
        "#################################..###############"  // Row 14: Bedrock with pit gap
    )

    // --- Zone 3: Brick Pyramids & Stacks (Cols 91..150, width 60) ---
    val ZONE_3_LINES: List<String> = listOf(
        "............................................................", // Row 0
        "............................................................", // Row 1
        "............................................................", // Row 2
        "............................................................", // Row 3
        "............................................................", // Row 4
        "............................................................", // Row 5
        "...........M................................................", // Row 6: High 1-Up Mushroom cache
        "............................................................", // Row 7
        ".........................G..................................", // Row 8: Elevated Goomba target
        "...........BB.......B...BBB..............?..................", // Row 9: Pyramid peak, elevated brick ledge, '?' block
        "..........BBBB..............................................", // Row 10: Pyramid tier 3
        ".........BBBBBB.............................................", // Row 11: Pyramid tier 2
        "........BBBBBBBB....C.......G...G..C..K.....................", // Row 12: Pyramid base, crate, Goombas, crate, Koopa
        "#############################################..#############", // Row 13: Ground with pit gap at cols 45..46
        "#############################################..#############"  // Row 14: Bedrock with pit gap
    )

    // --- Zone 4: Flagpole & Castle (Cols 151..209, width 59) ---
    val ZONE_4_LINES: List<String> = listOf(
        "...........................................................", // Row 0
        "...........................................................", // Row 1
        "...........................................................", // Row 2
        "........................^..................................", // Row 3: Flagpole gold finial ball
        "........................F..................................", // Row 4: Flagpole shaft
        "...............#........F..................................", // Row 5: 8-step staircase step 8
        "..............##........F..................................", // Row 6: Step 7
        ".............###........F..................................", // Row 7: Step 6
        "............####........F...............*.*.*.*............", // Row 8: Step 5, castle battlements
        "...........#####........F...............*******............", // Row 9: Step 4, castle upper wall
        "..........######........F...............*******............", // Row 10: Step 3, castle mid wall
        ".........#######........F...............***.***............", // Row 11: Step 2, castle arch
        "........########........F...............***.***............", // Row 12: Step 1, castle doorway entrance
        "###########################################################", // Row 13: Solid ground runway
        "###########################################################"  // Row 14: Solid bedrock
    )

    /**
     * Stitches the 4 handcrafted zones row-by-row into a complete 15-line ASCII level representation.
     * Guaranteed to output exactly 15 rows of 210 characters each.
     */
    fun getStageLines(): List<String> {
        val rows = mutableListOf<String>()
        for (i in 0 until TOTAL_ROWS) {
            val combinedRow = ZONE_1_LINES[i] + ZONE_2_LINES[i] + ZONE_3_LINES[i] + ZONE_4_LINES[i]
            rows.add(combinedRow)
        }
        return rows
    }

    /**
     * Returns the full stage as a multi-line newline-separated ASCII string.
     */
    fun getRawAscii(): String = getStageLines().joinToString("\n")

    /**
     * Parses and instantiates a complete [ParsedPlatformerStage] using standard stage parameters.
     */
    fun createStage(
        tileSize: Float = TILE_SIZE,
        parser: PlatformerLevelParser = PlatformerLevelParser(tileSize = tileSize)
    ): ParsedPlatformerStage {
        return parser.parse(getStageLines())
    }

    /**
     * Returns a fluent builder for configuring custom speeds, tile scales, and spawn points.
     */
    fun builder(): World11StageBuilder = World11StageBuilder()
}

/**
 * Fluent builder for creating customized instances of World 1-1 conforming to AGENTS.md.
 */
class World11StageBuilder {
    private var tileSize: Float = World11LevelDefinition.TILE_SIZE
    private var goombaSpeed: Float = PlatformerLevelParser.DEFAULT_GOOMBA_SPEED
    private var koopaSpeed: Float = PlatformerLevelParser.DEFAULT_KOOPA_SPEED
    private var koopaShellSpeed: Float = PlatformerLevelParser.DEFAULT_KOOPA_SHELL_SPEED
    private var customPlayerSpawn: Vec2? = null

    fun withTileSize(size: Float): World11StageBuilder = apply {
        this.tileSize = size
    }

    fun withGoombaSpeed(speed: Float): World11StageBuilder = apply {
        this.goombaSpeed = speed
    }

    fun withKoopaSpeed(speed: Float): World11StageBuilder = apply {
        this.koopaSpeed = speed
    }

    fun withKoopaShellSpeed(speed: Float): World11StageBuilder = apply {
        this.koopaShellSpeed = speed
    }

    fun withPlayerSpawn(spawnPos: Vec2): World11StageBuilder = apply {
        this.customPlayerSpawn = spawnPos
    }

    fun build(): ParsedPlatformerStage {
        val parser = PlatformerLevelParser(
            tileSize = tileSize,
            defaultPlayerSpawn = customPlayerSpawn ?: World11LevelDefinition.DEFAULT_PLAYER_SPAWN,
            goombaPatrolSpeed = goombaSpeed,
            koopaPatrolSpeed = koopaSpeed,
            koopaShellSpeed = koopaShellSpeed
        )
        val stage = World11LevelDefinition.createStage(tileSize = tileSize, parser = parser)
        return if (customPlayerSpawn != null) {
            stage.copy(playerSpawnPosition = customPlayerSpawn!!)
        } else {
            stage
        }
    }
}
