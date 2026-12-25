package com.starwright.game.logic

import java.io.StringReader
import java.io.StringWriter
import java.util.Properties

/** One versioned value, so a result cannot be saved separately from the rewards it settled. */
object ExpeditionSave {
    const val KEY = "expedition_v1"

    fun encode(save: CampaignSave): String {
        val fields = Properties()
        fun put(key: String, value: Any?) {
            if (value != null) fields.setProperty(key, value.toString())
        }
        fun setup(prefix: String, gear: ExpeditionSetup) {
            put(prefix, gear.charms.joinToString(","))
            put("$prefix.belt", gear.belt.joinToString(","))
            put("$prefix.companion", gear.companion)
            put("$prefix.enhanced", gear.enhancedSlots)
        }
        fun word(key: String, value: WordRecord?) {
            value?.let { put(key, "${it.word}:${it.damage}") }
        }
        put("version", 1)
        val profile = when (save) {
            is CampaignSave.MapState -> {
                put("kind", "map")
                save
            }
            is CampaignSave.Legacy -> {
                put("kind", "legacy")
                put("live", BattleSave.encode(save.battle))
                put("meta", save.metadata)
                put("settled", save.settled)
                put("previouslySpent", save.previouslySpent)
                save.profile
            }
            is CampaignSave.Active -> {
                val run = save.run
                put("kind", "active")
                put("paused", save.paused)
                save.rewards?.let {
                    put("reward.xp", it.xp)
                    put("reward.from", it.levelFrom)
                    put("reward.to", it.levelTo)
                    put("reward.gear", it.equipment.joinToString(","))
                    put("reward.badges", Achievement.encode(it.achievements))
                }
                put("live", save.battle?.let(BattleSave::encode))
                put("area", run.area)
                put("routeVersion", 3)
                put("originalRoute", run.originalRoute)
                put("enemy", run.enemyId)
                put("stage", run.stage)
                run.setup?.let { setup("locked", it) }
                put("opening", run.start?.let(BattleSave::encode))
                put("carry", run.carriedBoard?.let(BattleSave::snapshot))
                put("temporary", run.temporaryDewdrop)
                put("bonusDewdrops", run.bonusDewdrops)
                put("bonusEmber", run.bonusEmber)
                put("retries", run.retriesLeft)
                put("elite", run.eliteWon)
                put("redraw", run.usedNewLetters)
                put("turns", run.records.turns)
                put("damage", run.records.damageTaken)
                put("items", run.records.itemsUsed)
                word("longest", run.records.longest)
                word("strongest", run.records.strongest)
                CampaignSave.MapState(run.history, run.inventory, run.luck, save.lastSetup)
            }
        }
        setup("last", profile.lastSetup)
        put("stock", profile.inventory.encode())
        put("luck", profile.luck.encode())
        val h = profile.history
        put("xp", h.xp)
        put("recentHealth", h.adaptive.recent.joinToString(","))
        put("damageBonusFifths", h.adaptive.bonusFifths)
        if (!h.adaptive.enabled) put("adaptiveOff", true)
        put("stats", h.stats.encode())
        put("achievements", Achievement.encode(h.achievements))
        put("heard", h.heard.joinToString(","))
        put("discovered", h.discovered.joinToString(","))
        put("owned", h.owned.joinToString(","))
        put("relit", h.progress.relit.joinToString(","))
        put("guardianGear", h.progress.guardianGear)
        put("mastered", h.progress.mastered.joinToString(","))
        h.eliteClaims.forEach { (id, charm) -> put("claim.$id", charm) }
        h.areas.forEach { (area, record) ->
            val key = "record.$area"
            put(key, record.completions)
            put("$key.turns", record.fewestTurns)
            put("$key.flawless", record.flawless)
            put("$key.unaided", record.unaided)
            word("$key.longest", record.longest)
            word("$key.strongest", record.strongest)
        }
        val writer = StringWriter()
        fields.store(writer, null)
        return writer.toString()
    }

    fun decode(text: String): CampaignSave {
        val fields = Properties().apply { load(StringReader(text)) }
        fun get(key: String) = fields.getProperty(key)
        fun required(key: String) = requireNotNull(get(key)) { "Missing save field $key" }
        fun flag(key: String) = required(key).toBooleanStrict()
        fun list(key: String) = required(key).split(',').filter(String::isNotEmpty)
        // Upgrade both the locked kit and battle snapshots before checking their agreement.
        val automatic = get("guardianGear") == "true" && required("kind") == "active"
        fun setup(key: String) = ExpeditionSetup(
            list(key).map(Charm::valueOf), if (automatic) Items.campaignItems else list("$key.belt").map(Item::valueOf),
            get("$key.companion")?.let(Charm::valueOf), required("$key.enhanced").toInt(),
        )
        fun word(key: String) = get(key)?.let { WordRecord(it.substringBefore(':'), it.substringAfter(':').toInt()) }
        val originalRoute = (get("originalRoute")?.toBooleanStrict() ?: true) ||
            (get("routeVersion") == null && (get("area")?.toIntOrNull() ?: 0) in 11..20)
        fun battle(key: String) = get(key)?.let { text ->
            requireNotNull(BattleSave.decode(text) { id ->
                if (originalRoute) Campaign.originalEnemy(id) else Campaign.byId(id)
            }).let { if (automatic) it.copy(belt = Items.campaignItems) else it }
        }

        require(required("version") == "1") { "Unsupported expedition save" }
        val records = Campaign.chapters.mapNotNull { chapter ->
            val key = "record.${chapter.number}"
            val count = get(key)?.toInt() ?: return@mapNotNull null
            chapter.number to AreaRecords(count, get("$key.turns")?.toInt(),
                word("$key.longest"), word("$key.strongest"), flag("$key.flawless"), flag("$key.unaided"))
        }.toMap()
        val claims = fields.stringPropertyNames().filter { it.startsWith("claim.") }
            .associate { it.removePrefix("claim.") to Charm.valueOf(required(it)) }
        val history = ExpeditionHistory(
            required("xp").toInt(), Stats.decode(required("stats")), Achievement.decode(required("achievements")),
            list("owned").map(Charm::valueOf).toSet(),
            ExpeditionProgress(list("relit").map(String::toInt).toSet(), list("mastered").map(String::toInt).toSet(),
                get("guardianGear") == "true"),
            records, claims,
            get("discovered")?.split(',')?.filter { it.isNotEmpty() }?.map(Item::valueOf)?.toSet()
                ?: (Inventory.STARTING.counts.keys + requireNotNull(Inventory.decode(required("stock"))).counts.filterValues { it > 0 }.keys),
            adaptive = AdaptiveDamage(
                get("recentHealth").orEmpty().split(',').filter(String::isNotEmpty).map(String::toInt),
                get("damageBonusFifths")?.toInt() ?: 0,
                enabled = get("adaptiveOff") != "true",
            ),
            heard = get("heard").orEmpty().split(',').filter(String::isNotEmpty).toSet(),
        ).let { if (it.progress.guardianGear) it.backfillCampaignGear() else it.claimPastElites() }
        val profile = CampaignSave.MapState(history, requireNotNull(Inventory.decode(required("stock"))),
            Luck.decode(required("luck")), setup("last"))
        return when (required("kind")) {
            "map" -> profile
            "legacy" -> CampaignSave.Legacy(profile, requireNotNull(battle("live")), required("meta"), flag("settled"),
                required("previouslySpent").toInt())
            "active" -> {
                val run = Expedition.restore(
                    required("area").toInt(), required("enemy"), ExpeditionStage.valueOf(required("stage")),
                    get("locked")?.let { setup("locked") }, battle("opening"),
                    get("carry")?.let { requireNotNull(BattleSave.restoreBoard(it)) },
                    profile, flag("temporary"), required("retries").toInt(), flag("elite"), flag("redraw"),
                    ExpeditionRecords(required("turns").toInt(), required("damage").toInt(), required("items").toInt(),
                        word("longest"), word("strongest")),
                    get("bonusDewdrops")?.toInt() ?: 0, get("bonusEmber") == "true", originalRoute,
                )
                val rewards = get("reward.xp")?.let {
                    PendingRewards(it.toInt(), required("reward.from").toInt(), required("reward.to").toInt(),
                        list("reward.gear").map(Charm::valueOf).toSet(), Achievement.decode(required("reward.badges")))
                }
                CampaignSave.Active(run, battle("live"), flag("paused"), profile.lastSetup, rewards)
            }
            else -> error("Unknown campaign checkpoint")
        }
    }
}
