package com.starwright.game.logic

/**
 * Saves a battle in progress so the app can be closed and reopened mid-fight, exactly where it was.
 * One `key=value` per line. Animation-only fields (hit popups, the last strike) aren't kept.
 */
object BattleSave {

    private val STAR_CODES = Board.STAR_CODES
    /** Older saves also have S (shrouded) and K (tethered); those hazards are gone, so their tiles load plain. Don't reuse the codes. */
    private val HAZARD_CODES = mapOf(
        Hazard.HOLLOWED to 'H', Hazard.ROOTED to 'R', Hazard.DRIFTING to 'D', Hazard.THORNED to 'T',
        Hazard.BLIGHTED to 'B', Hazard.SHADOWED to 'W', Hazard.LURING to 'L', Hazard.RIMED to 'I', Hazard.FROZEN to 'F', Hazard.SMOULDERING to 'C',
        Hazard.HEXED to 'X', Hazard.WILTED to 'P', Hazard.WILDFIRE to 'E',
    )

    /** Letter, star, hazard, countdown. Lowercase letter marks Glow and lowercase hazard marks resistance. */
    fun encodeBoard(board: Board): String = board.tiles.joinToString("") { t ->
        val code = t.hazard?.let { HAZARD_CODES[it] } ?: '-'
        "${if (t.glow) t.letter.lowercaseChar() else t.letter}${t.star?.let { STAR_CODES[it] } ?: '-'}${if (t.resistant) code.lowercaseChar() else code}${t.hazardTurns.coerceIn(0, 9)}"
    }

    fun decodeBoard(text: String): Board? {
        val size = BoardShape.ofSize(text.length / 4)?.size?.takeIf { text.length % 4 == 0 } ?: return null
        val tiles = (0 until size).map { i ->
            val letter = text[i * 4].uppercaseChar()
            if (letter !in 'A'..'Z') return null
            val star = STAR_CODES.entries.firstOrNull { it.value == text[i * 4 + 1] }?.key
            val hazard = HAZARD_CODES.entries.firstOrNull { it.value == text[i * 4 + 2].uppercaseChar() }?.key
            val turns = text[i * 4 + 3].digitToIntOrNull() ?: 0
            // Saves from before hazards faded kept a countdown only for roots; the rest start a fresh one.
            Tile(i.toLong(), letter, star, hazard, if (hazard == null) 0 else if (turns > 0) turns else Board.HAZARD_TURNS,
                glow = text[i * 4].isLowerCase(), resistant = hazard != null && text[i * 4 + 2].isLowerCase())
        }
        return Board(tiles, size.toLong())
    }

    /** Keep the compact legacy board readable, with exact identities and timers alongside it. */
    internal fun snapshot(board: Board): String = buildList {
        add(encodeBoard(board))
        add(board.nextId.toString())
        board.tiles.forEach { add("${it.id}:${it.hazardTurns}:${it.suppressed}" + if (it.budding) ":true" else "") }
    }.joinToString(",")

    internal fun restoreBoard(value: String): Board? {
        val parts = value.split(',')
        val board = decodeBoard(parts.first()) ?: return null
        if (parts.size != board.tiles.size + 2) return null
        val tiles = board.tiles.mapIndexed { i, tile ->
            val fields = parts[i + 2].split(':')
            if (fields.size !in 3..4) return null
            tile.copy(id = fields[0].toLongOrNull() ?: return null,
                hazardTurns = fields[1].toIntOrNull() ?: return null,
                suppressed = fields[2].toBooleanStrictOrNull() ?: return null,
                budding = fields.getOrNull(3) == "true")
        }
        return Board(tiles, parts[1].toLongOrNull() ?: return null)
    }

    fun encode(state: BattleState): String = buildList {
        add("enemy=${state.enemy.id}")
        add("enemyHp=${state.enemyHp}")
        add("heroHp=${state.heroHp}")
        add("heroMaxHp=${state.heroMaxHp}")
        add("lowestBeforeHeal=${state.lowestBeforeHeal}")
        add("damageBonusFifths=${state.damageBonusFifths}")
        add("streak=${state.plainStreak}")
        (listOfNotNull(state.bestWord) + state.runnersUp).forEachIndexed { i, best ->
            add("faces$i=" + best.faces.joinToString(";") { t ->
                listOf(t.id, t.letter, t.star, t.hazard, t.hazardTurns, t.suppressed, t.glow, t.resistant, t.glowBonus).joinToString(",")
            })
        }
        state.runnersUp.forEachIndexed { i, word -> add("runner$i=${word.word}:${word.damage}:${word.details}") }
        add("belt=" + state.belt.joinToString(",") { it.name })
        state.bestWord?.let { add("details=${it.details}") }
        add("inventory=${state.inventory.encode()}")
        add("board=${encodeBoard(state.board)}")
        add("snapshot=${snapshot(state.board)}")
        add("enhanced=${state.enhancedCharmSlots}")
        state.companion?.let { add("companion=${it.name}") }
        add("temporary=${state.temporaryDewdrop}")
        add("broochUsed=${state.broochUsed}")
        add("anchorUsed=${state.anchorUsed}")
        add("expandedRoute=${state.expandedRoute}")
        add("bonusEmber=${state.bonusEmber}")
        add("bonusDewdrops=${state.bonusDewdrops}")
        state.longestCast?.let { add("longest=${it.word}:${it.damage}") }
        state.expeditionStats?.let { add("expeditionStats=${it.encode()}") }
        add("charms=${state.charms.joinToString(",") { it.name }}")
        add("auroraLetters=${state.auroraLetters.entries.joinToString(",") { "${it.key}:${it.value}" }}")
        add("selection=${state.selection.joinToString(",")}")
        add("moveIndex=${state.moveIndex}")
        add("archive=${state.archive.joinToString(",")}")
        add("stormCharge=${state.stormCharge}")
        add("mirrorVolley=${state.mirrorVolley}")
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
        add("echoDelayed=${state.echoDelayed}")
        add("antlerInterrupted=${state.antlerInterrupted}")
        add("weakened=${state.weakened}")
        add("stolen=${state.stolen.joinToString(",") { it.name }}")
        add("celestialBurnTurns=${state.celestialBurnTurns}")
        add("bleedPower=${state.bleedPower}")
        add("bleedTurns=${state.bleedTurns}")
        add("ledgerReady=${state.ledgerReady}")
        add("mentorReady=${state.mentorReady}")
        add("guardianGear=${state.guardianGear}")
        add("foxForm=${state.foxForm}")
        add("celestialBurn=${state.celestialBurn}")
        add("starPoisonTurns=${state.starPoisonTurns}")
        add("moonTurns=${state.moonTurns}")
        add("frozen=${state.frozen}")
        add("haloProtection=${state.haloProtection}")
        add("enemyScorch=${state.enemyScorch}")
        add("familiar=${state.familiarCharge}")
        add("escaped=${state.escaped}")
        add("stage2=${state.stage2}")
        add("stage=${state.stage}")
        add("lastWord=${state.lastWord}")
        add("muted=${state.muted}")
        add("barbs=${state.barbs}:${state.barbTurns}")
        add("venom=${state.venom}:${state.venomTurns}")
        add("wound=${state.wound}:${state.woundTurns}")
        add("hex=${state.hex}:${state.hexTurns}")
        add("reflect=${state.panes}:${state.paneDamage}")
        add("stasis=${state.stasis}")
        add("control=${state.stunned}:${state.steady}:${state.petrified}")
        add("hushed=${state.hushed}")
        add("highTide=${state.highTide}")
        add("lastLight=${state.lastLightUsed}")
        add("takenStars=${state.stolenStars.joinToString("") { Board.STAR_CODES.getValue(it).toString() }}")
    }.joinToString("\n")

    /** Saves from before the celestial tiles were renamed listed stolen ones by name; COMET and MOON meant other kinds. */
    private val OLD_STAR_NAMES = mapOf(
        "LIT" to StarKind.STAR, "MOON" to StarKind.HALO, "TIDE" to StarKind.MOON, "COMET" to StarKind.METEOR,
        "KINDLED" to StarKind.FLARE, "FROST" to StarKind.COMET, "DEW" to StarKind.NEBULA,
    )

    /** Reads a saved battle; [enemyById] finds the enemy. Returns null for anything unreadable. */
    fun decode(text: String?, enemyById: (String) -> EnemyDef?): BattleState? {
        if (text.isNullOrBlank()) return null
        val m = text.lines().mapNotNull { line -> line.split("=", limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap()
        fun int(k: String) = m[k]?.toIntOrNull()
        val enemy = m["enemy"]?.let(enemyById) ?: return null
        fun pair(k: String) = m[k].orEmpty().split(':').mapNotNull { it.toIntOrNull()?.coerceAtLeast(0) }.let { (it.getOrNull(0) ?: 0) to (it.getOrNull(1) ?: 0) }
        fun faces(index: Int) = m["faces$index"].orEmpty().split(';').mapNotNull { row ->
            val f = row.split(',')
            if (f.size != 9) return@mapNotNull null
            Tile(f[0].toLongOrNull() ?: return@mapNotNull null, f[1].singleOrNull() ?: return@mapNotNull null,
                StarKind.entries.find { it.name == f[2] }, Hazard.entries.find { it.name == f[3] },
                f[4].toIntOrNull() ?: 0, f[5].toBoolean(), f[6].toBoolean(), f[7].toBoolean(), f[8].toIntOrNull() ?: 0)
        }
        val board = if (m["snapshot"]?.substringBefore(',') == m["board"] && "snapshot" in m) restoreBoard(m.getValue("snapshot")) ?: return null
            else m["board"]?.let(::decodeBoard) ?: return null
        val heroMaxHp = int("heroMaxHp") ?: return null
        val phase = Phase.entries.firstOrNull { it.name == m["phase"] } ?: return null
        val selection = m["selection"].orEmpty().split(",").mapNotNull { it.toIntOrNull() }
            .filter { it in board.tiles.indices }.distinct()
        return BattleState(
            enemy = enemy,
            enemyHp = (int("enemyHp") ?: return null).coerceIn(0, enemy.maxHp),
            heroHp = (int("heroHp") ?: return null).coerceIn(0, heroMaxHp),
            heroMaxHp = heroMaxHp,
            lowestBeforeHeal = int("lowestBeforeHeal")?.coerceIn(0, heroMaxHp) ?: heroMaxHp,
            damageBonusFifths = int("damageBonusFifths")?.coerceIn(0, AdaptiveDamage.MAX_BONUS) ?: 0,
            belt = m["belt"]?.split(",")?.mapNotNull { n -> Item.entries.find { it.name == n } } ?: Item.entries.take(3),
            inventory = Inventory.decode(m["inventory"]) ?: Inventory(),
            board = board,
            enhancedCharmSlots = int("enhanced") ?: 0,
            companion = Charm.entries.find { it.name == m["companion"] && it.familiar },
            temporaryDewdrop = m["temporary"] == "true",
            expandedRoute = m["expandedRoute"] == "true",
            bonusDewdrops = m["bonusDewdrops"]?.toInt() ?: 0, bonusEmber = m["bonusEmber"] == "true",
            broochUsed = m["broochUsed"] == "true", anchorUsed = m["anchorUsed"] == "true",
            longestCast = m["longest"]?.let { WordRecord(it.substringBefore(':'), it.substringAfter(':').toIntOrNull() ?: return null) },
            expeditionStats = m["expeditionStats"]?.let(Stats::decode),
            charms = m["charms"].orEmpty().split(",").mapNotNull { n -> Charm.entries.firstOrNull { it.name == n } },
            selection = selection,
            auroraLetters = m["auroraLetters"].orEmpty().split(',').mapNotNull { entry ->
                val position = entry.substringBefore(':').toIntOrNull() ?: return@mapNotNull null
                val letter = entry.substringAfter(':', "").singleOrNull() ?: return@mapNotNull null
                if (position in selection && letter in 'A'..'Z') position to letter else null
            }.toMap(),
            moveIndex = int("moveIndex") ?: 0,
            archive = m["archive"].orEmpty().split(',').filter { it.isNotEmpty() },
            stormCharge = int("stormCharge") ?: 0,
            mirrorVolley = m["mirrorVolley"] == "true",
            brace = int("brace") ?: 0,
            emberReady = m["ember"] == "true",
            ward = int("ward") ?: 0,
            phase = phase,
            turn = int("turn") ?: 1,
            message = m["message"].orEmpty(),
            plainStreak = int("streak") ?: 0,
            wordsCast = int("wordsCast") ?: 0,
            runnersUp = (0..1).mapNotNull { i ->
                val fields = m["runner$i"]?.split(":", limit = 3) ?: return@mapNotNull null
                if (fields.size != 3) return@mapNotNull null
                BestWord(fields[0], fields[1].toIntOrNull() ?: return@mapNotNull null, fields[2], faces(i + 1))
            },
            bestWord = m["best"]?.split(":")?.takeIf { it.size == 2 }?.let { (w, d) -> d.toIntOrNull()?.let { BestWord(w, it, m["details"].orEmpty(), faces(0)) } },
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
            echoDelayed = m["echoDelayed"] == "true",
            antlerInterrupted = m["antlerInterrupted"] == "true",
            weakened = m["weakened"] == "true",
            stolen = m["stolen"].orEmpty().split(",").mapNotNull { n -> Item.entries.firstOrNull { it.name == n } },
            celestialBurnTurns = int("celestialBurnTurns") ?: 0,
            bleedPower = int("bleedPower") ?: 0,
            bleedTurns = int("bleedTurns") ?: 0,
            ledgerReady = m["ledgerReady"] == "true",
            mentorReady = m["mentorReady"] == "true",
            guardianGear = m["guardianGear"] == "true",
            foxForm = FoxForm.entries.firstOrNull { it.name == m["foxForm"] },
            celestialBurn = int("celestialBurn") ?: 0,
            starPoisonTurns = int("starPoisonTurns") ?: 0,
            frozen = m["frozen"] == "true",
            moonTurns = int("moonTurns") ?: int("cometTurns") ?: 0,
            haloProtection = m["haloProtection"] == "true",
            enemyScorch = int("enemyScorch") ?: 0,
            familiarCharge = int("familiar") ?: 0,
            escaped = m["escaped"] == "true",
            // Saves from before stages only knew whether a finale was in its second phase.
            stage = (int("stage") ?: if (m["stage2"] == "true") 1 else 0).coerceIn(0, enemy.phases.size),
            lastWord = m["lastWord"].orEmpty().filter { it in 'A'..'Z' },
            muted = int("muted") ?: 0,
            barbs = m["barbs"]?.substringBefore(":")?.toIntOrNull() ?: 0,
            barbTurns = m["barbs"]?.substringAfter(":", "")?.toIntOrNull() ?: 0,
            venom = pair("venom").first, venomTurns = pair("venom").second,
            wound = pair("wound").first, woundTurns = pair("wound").second,
            hex = pair("hex").first, hexTurns = pair("hex").second,
            panes = pair("reflect").first, paneDamage = pair("reflect").second,
            stasis = int("stasis")?.coerceAtLeast(0) ?: 0,
            stunned = pair("control").first, steady = pair("control").second, petrified = m["control"].orEmpty().endsWith(":true"),
            hushed = m["hushed"] == "true",
            highTide = m["highTide"]?.let { it == "true" } ?: enemy.traits.tideRhythm,
            lastLightUsed = m["lastLight"] == "true",
            stolenStars = m["takenStars"]?.mapNotNull(Board::starOf) ?: m["stolenStars"].orEmpty().split(",").mapNotNull { OLD_STAR_NAMES[it] },
        )
    }
}
