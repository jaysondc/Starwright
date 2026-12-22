package com.starwright.game.logic

val BattleState.wordShieldTurns: Int get() =
    if (enemy.id == "index_golem") (4 - turn).coerceAtLeast(0) else 0

val BattleState.namedLetter: Char get() {
    val available = board.tiles.filter { it.selectable && it.shining != StarKind.AURORA }
    return if (available.isEmpty()) 'A' else available[wordsCast % available.size].letter
}

internal val BattleState.wordArmor: Int get() = when (enemy.id) {
    "astronomer_engine" -> if (namedLetter in word) 0 else 12
    "glass_mammoth" -> if (selectedTiles.any { it.hazard == Hazard.RIMED }) 0 else 8
    "falling_star" -> maxOf(0, 18 - 6 * wordsCast)
    else -> brace
}

internal fun BattleState.guardAmount(base: Int) = base + when (enemy.id) {
    "spore_queen" -> 4 * board.tiles.count { it.hazard == Hazard.BLIGHTED }
    "gilded_burrower" -> 6 * stolenStars.size
    "debt_collector" -> 5 * (stolenStars.size + stolen.size)
    else -> 0
}

internal val BattleState.lateHitBonus: Int get() = when (enemy.id) {
    "storm_shepherd" -> stormCharge
    "orchard_pyre" -> 3 * board.tiles.count { it.hazard == Hazard.SMOULDERING }
    "silver_double" -> 3 * activeCharms.count { !it.familiar }
    "redactor" -> 5 * board.tiles.count { it.hazard == Hazard.SHADOWED && Letters.power(it.letter) + it.glowBonus >= 2 }
    else -> 0
}

/** Live text for the intent badge and both combat inspection surfaces. */
val BattleState.signature: String? get() = when (enemy.id) {
    "index_golem" -> if (wordShieldTurns > 0) "Only 5+ letters deal direct damage · $wordShieldTurns turns" else null
    "fractured_saint" -> if (stage == 0) "Clears poison, bleed and burns at half health" else null
    "astronomer_engine" -> "Use $namedLetter · +10"
    "glass_mammoth" -> if (wordArmor > 0) "Ice 8" else "Ice pierced"
    "falling_star" -> if (wordArmor > 0) "Armor $wordArmor" else "Core +10"
    "pale_cantor" -> traits.deafTo?.let { "Resists ${it.plural}" } ?: "Open"
    "storm_shepherd" -> "Charge $stormCharge"
    "orchard_pyre" -> (if (moveIndex % 2 == 0) "Odd" else "Even") + " · +$lateHitBonus"
    "silver_double", "redactor" -> "Hit +$lateHitBonus"
    "unwritten" -> "Repeat −${25 * archive.count { it == word }.coerceAtMost(3)}%"
    "hollow_wren" -> if (mirrorVolley) "Long echo" else "Short echo"
    "spore_queen", "gilded_burrower", "debt_collector" ->
        (nextMove as? EnemyMove.Brace)?.let { "Guard ${guardAmount(it.amount)}" }
    else -> null
}
