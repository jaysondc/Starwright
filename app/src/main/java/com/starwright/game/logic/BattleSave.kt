package com.starwright.game.logic

/**
 * Saves a battle in progress so the app can be closed and reopened mid-fight, exactly where it was.
 * One `key=value` per line. Animation-only fields (hit popups, the last strike) aren't kept.
 */
object BattleSave {

    private val STAR_CODES = Board.STAR_CODES
    private val HAZARD_CODES = mapOf(
        Hazard.HOLLOWED to 'H', Hazard.ROOTED to 'R', Hazard.DRIFTING to 'D', Hazard.SHROUDED to 'S', Hazard.THORNED to 'T',
        Hazard.BLIGHTED to 'B', Hazard.TETHERED to 'K',
    )

    /** Tethered pairs as `position:position`, comma-separated. */
    private fun encodeTethers(board: Board): String = board.tiles.indices
        .mapNotNull { p -> board.partnerOf(p)?.takeIf { it > p }?.let { "$p:$it" } }
        .joinToString(",")

    private fun decodeTethers(board: Board, text: String?): Board {
        val pairs = text.orEmpty().split(",").mapNotNull { pair ->
            pair.split(":").takeIf { it.size == 2 }?.let { (a, b) -> a.toIntOrNull()?.let { x -> b.toIntOrNull()?.let { y -> x to y } } }
        }.filter { (a, b) -> a in board.tiles.indices && b in board.tiles.indices && a != b }
        val link = pairs.flatMap { (a, b) -> listOf(a to board[b].id, b to board[a].id) }.toMap()
        // Tethered tiles keep their partner; any without one (an older or damaged save) are free.
        return board.copy(tiles = board.tiles.mapIndexed { i, t -> link[i]?.let { t.copy(link = it) } ?: t }).untieOrphans()
    }

    /** Four characters per tile: letter, star, hazard, the hazard's countdown. The tile count gives the shape. */
    fun encodeBoard(board: Board): String = board.tiles.joinToString("") { t ->
        "${t.letter}${t.star?.let { STAR_CODES[it] } ?: '-'}${t.hazard?.let { HAZARD_CODES[it] } ?: '-'}${t.hazardTurns.coerceIn(0, 9)}"
    }

    fun decodeBoard(text: String): Board? {
        val size = BoardShape.ofSize(text.length / 4)?.size?.takeIf { text.length % 4 == 0 } ?: return null
        val tiles = (0 until size).map { i ->
            val letter = text[i * 4]
            if (letter !in 'A'..'Z') return null
            val star = STAR_CODES.entries.firstOrNull { it.value == text[i * 4 + 1] }?.key
            val hazard = HAZARD_CODES.entries.firstOrNull { it.value == text[i * 4 + 2] }?.key
            val turns = text[i * 4 + 3].digitToIntOrNull() ?: 0
            // Saves from before hazards faded kept a countdown only for roots; the rest start a fresh one.
            Tile(i.toLong(), letter, star, hazard, if (hazard == null) 0 else if (turns > 0) turns else Board.HAZARD_TURNS)
        }
        return Board(tiles, size.toLong())
    }

    fun encode(state: BattleState): String = buildList {
        add("enemy=${state.enemy.id}")
        add("enemyHp=${state.enemyHp}")
        add("heroHp=${state.heroHp}")
        add("heroMaxHp=${state.heroMaxHp}")
        add("inventory=${state.inventory.encode()}")
        add("board=${encodeBoard(state.board)}")
        add("tethers=${encodeTethers(state.board)}")
        add("charms=${state.charms.joinToString(",") { it.name }}")
        add("selection=${state.selection.joinToString(",")}")
        add("moveIndex=${state.moveIndex}")
        add("brace=${state.brace}")
        add("ember=${state.emberReady}")
        add("ward=${state.ward}")
        add("phase=${state.phase.name}")
        add("turn=${state.turn}")
        add("message=${state.message.replace('\n', ' ')}")
        add("wordsCast=${state.wordsCast}")
        state.bestWord?.let { add("best=${it.word}:${it.damage}") }
        add("drops=${state.drops.joinToString(",") { it.name }}")
        add("damageTaken=${state.damageTaken}")
        add("newLetters=${state.usedNewLetters}")
        add("invincible=${state.invincible}")
        add("luck=${state.luck.encode()}")
        add("events=${state.eventCounter}")
        state.finish?.let { add("finish=${it.name}") }
        add("itemUsed=${state.itemUsed}")
        add("spent=${state.spent.joinToString(",") { it.name }}")
        add("guard=${state.guard}")
        add("focus=${state.focusPct}")
        add("scorch=${state.scorch}")
        add("dazed=${state.dazed}")
        add("salted=${state.salted}")
        add("windUp=${state.windUp}")
        add("hardened=${state.hardened}")
        add("echo=${state.echo}")
        add("weakened=${state.weakened}")
        add("stolen=${state.stolen.joinToString(",") { it.name }}")
        add("enemyScorch=${state.enemyScorch}")
        add("familiar=${state.familiarCharge}")
        add("escaped=${state.escaped}")
        add("stage2=${state.stage2}")
        add("stage=${state.stage}")
        add("lastWord=${state.lastWord}")
        add("muted=${state.muted}")
        add("barbs=${state.barbs}:${state.barbTurns}")
        add("hushed=${state.hushed}")
        add("highTide=${state.highTide}")
        add("lastLight=${state.lastLightUsed}")
        add("stolenStars=${state.stolenStars.joinToString(",") { it.name }}")
        // Tile ids are made fresh on loading, so marks are saved by position; they're for the move that's next.
        if (state.markedFor != null) add("marked=${state.markedPositions.joinToString(",")}")
    }.joinToString("\n")

    /** Reads a saved battle; [enemyById] finds the enemy. Returns null for anything unreadable. */
    fun decode(text: String?, enemyById: (String) -> EnemyDef?): BattleState? {
        if (text.isNullOrBlank()) return null
        val m = text.lines().mapNotNull { line -> line.split("=", limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap()
        fun int(k: String) = m[k]?.toIntOrNull()
        val enemy = m["enemy"]?.let(enemyById) ?: return null
        val board = m["board"]?.let(::decodeBoard)?.let { decodeTethers(it, m["tethers"]) } ?: return null
        val heroMaxHp = int("heroMaxHp") ?: return null
        val phase = Phase.entries.firstOrNull { it.name == m["phase"] } ?: return null
        val selection = m["selection"].orEmpty().split(",").mapNotNull { it.toIntOrNull() }
            .filter { it in board.tiles.indices }.distinct()
        return BattleState(
            enemy = enemy,
            enemyHp = (int("enemyHp") ?: return null).coerceIn(0, enemy.maxHp),
            heroHp = (int("heroHp") ?: return null).coerceIn(0, heroMaxHp),
            heroMaxHp = heroMaxHp,
            inventory = Inventory.decode(m["inventory"]) ?: Inventory(),
            board = board,
            charms = m["charms"].orEmpty().split(",").mapNotNull { n -> Charm.entries.firstOrNull { it.name == n } },
            selection = selection,
            moveIndex = int("moveIndex") ?: 0,
            brace = int("brace") ?: 0,
            emberReady = m["ember"] == "true",
            ward = int("ward") ?: 0,
            phase = phase,
            turn = int("turn") ?: 1,
            message = m["message"].orEmpty(),
            wordsCast = int("wordsCast") ?: 0,
            bestWord = m["best"]?.split(":")?.takeIf { it.size == 2 }?.let { (w, d) -> d.toIntOrNull()?.let { BestWord(w, it) } },
            drops = m["drops"].orEmpty().split(",").mapNotNull { n -> Item.entries.firstOrNull { it.name == n } },
            damageTaken = int("damageTaken") ?: 0,
            usedNewLetters = m["newLetters"] == "true",
            invincible = m["invincible"] == "true",
            luck = Luck.decode(m["luck"]),
            eventCounter = m["events"]?.toLongOrNull() ?: 0,
            finish = OverkillGrade.entries.firstOrNull { it.name == m["finish"] },
            itemUsed = m["itemUsed"] == "true",
            spent = m["spent"].orEmpty().split(",").mapNotNull { n -> Item.entries.firstOrNull { it.name == n } },
            guard = int("guard") ?: 0,
            focusPct = int("focus") ?: 0,
            scorch = int("scorch") ?: 0,
            dazed = m["dazed"] == "true",
            salted = m["salted"] == "true",
            windUp = m["windUp"] == "true",
            hardened = int("hardened") ?: 0,
            echo = int("echo") ?: 0,
            weakened = m["weakened"] == "true",
            stolen = m["stolen"].orEmpty().split(",").mapNotNull { n -> Item.entries.firstOrNull { it.name == n } },
            enemyScorch = int("enemyScorch") ?: 0,
            familiarCharge = int("familiar") ?: 0,
            escaped = m["escaped"] == "true",
            // Saves from before stages only knew whether a finale was in its second phase.
            stage = (int("stage") ?: if (m["stage2"] == "true") 1 else 0).coerceIn(0, enemy.phases.size),
            lastWord = m["lastWord"].orEmpty().filter { it in 'A'..'Z' },
            muted = int("muted") ?: 0,
            barbs = m["barbs"]?.substringBefore(":")?.toIntOrNull() ?: 0,
            barbTurns = m["barbs"]?.substringAfter(":", "")?.toIntOrNull() ?: 0,
            hushed = m["hushed"] == "true",
            highTide = m["highTide"]?.let { it == "true" } ?: enemy.traits.tideRhythm,
            lastLightUsed = m["lastLight"] == "true",
            stolenStars = m["stolenStars"].orEmpty().split(",").mapNotNull { n -> StarKind.entries.firstOrNull { it.name == n } },
        ).let { s ->
            val marked = m["marked"]?.split(",")?.mapNotNull { it.toIntOrNull() }?.filter { it in board.tiles.indices }?.distinct()
            if (marked.isNullOrEmpty() || BattleEngine.telegraphCount(s.nextMove) == 0) s
            else s.copy(marked = marked.map { board[it].id }, markedFor = s.nextMove)
        }
    }
}
