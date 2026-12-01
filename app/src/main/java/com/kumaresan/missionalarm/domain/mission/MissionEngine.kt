package com.kumaresan.missionalarm.domain.mission

/**
 * Strategy contract for pluggable wake-up missions.
 * Designed so future v2 hardware missions (e.g. Barcode Scan, Step Counter)
 * can register into [MissionEngine] without modifying core alarm logic.
 */
interface MissionDescriptor<T : MissionConfig> {
    val key: String
    val title: String
    val shortName: String
    val description: String
    fun createDefault(): T
    fun summarize(config: T): String
}

object MissionEngine {

    private object MathDescriptor : MissionDescriptor<MissionConfig.MathMission> {
        override val key = MissionConfig.MathMission.KEY
        override val title = "Math Equations"
        override val shortName = "MATH"
        override val description = "Solve arithmetic problems on a custom tactile keypad."
        override fun createDefault() = MissionConfig.MathMission()
        override fun summarize(config: MissionConfig.MathMission) =
            "${config.difficulty.label} • ${config.problemCount}x"
    }

    private object MemoryGridDescriptor : MissionDescriptor<MissionConfig.MemoryGridMission> {
        override val key = MissionConfig.MemoryGridMission.KEY
        override val title = "Memory Tile Grid"
        override val shortName = "GRID"
        override val description = "Recall and tap back the flashing electric-lime tile sequence."
        override fun createDefault() = MissionConfig.MemoryGridMission()
        override fun summarize(config: MissionConfig.MemoryGridMission) =
            "${config.gridSize}×${config.gridSize} • ${config.roundCount} rds"
    }

    private object TypingDescriptor : MissionDescriptor<MissionConfig.TypingMission> {
        override val key = MissionConfig.TypingMission.KEY
        override val title = "Exact Phrase Retype"
        override val shortName = "TYPE"
        override val description = "Type an anti-paste code or motivational wake-up sentence."
        override fun createDefault() = MissionConfig.TypingMission()
        override fun summarize(config: MissionConfig.TypingMission) =
            config.mode.label
    }

    private object StroopDescriptor : MissionDescriptor<MissionConfig.StroopMission> {
        override val key = MissionConfig.StroopMission.KEY
        override val title = "Stroop Color"
        override val shortName = "STROOP"
        override val description = "Tap the ink color while ignoring the conflicting color word."
        override fun createDefault() = MissionConfig.StroopMission()
        override fun summarize(config: MissionConfig.StroopMission) =
            "${config.roundCount} rounds"
    }

    private val descriptors: LinkedHashMap<String, MissionDescriptor<out MissionConfig>> = linkedMapOf(
        MathDescriptor.key to MathDescriptor,
        MemoryGridDescriptor.key to MemoryGridDescriptor,
        TypingDescriptor.key to TypingDescriptor,
        StroopDescriptor.key to StroopDescriptor
    )

    fun availableDescriptors(): List<MissionDescriptor<out MissionConfig>> =
        descriptors.values.toList()

    fun registerDescriptor(descriptor: MissionDescriptor<out MissionConfig>) {
        descriptors[descriptor.key] = descriptor
    }

    fun titleOf(config: MissionConfig): String = when (config) {
        is MissionConfig.MathMission -> MathDescriptor.title
        is MissionConfig.MemoryGridMission -> MemoryGridDescriptor.title
        is MissionConfig.TypingMission -> TypingDescriptor.title
        is MissionConfig.StroopMission -> StroopDescriptor.title
    }

    fun shortNameOf(config: MissionConfig): String = when (config) {
        is MissionConfig.MathMission -> MathDescriptor.shortName
        is MissionConfig.MemoryGridMission -> MemoryGridDescriptor.shortName
        is MissionConfig.TypingMission -> TypingDescriptor.shortName
        is MissionConfig.StroopMission -> StroopDescriptor.shortName
    }

    fun summaryOf(config: MissionConfig): String = when (config) {
        is MissionConfig.MathMission -> MathDescriptor.summarize(config)
        is MissionConfig.MemoryGridMission -> MemoryGridDescriptor.summarize(config)
        is MissionConfig.TypingMission -> TypingDescriptor.summarize(config)
        is MissionConfig.StroopMission -> StroopDescriptor.summarize(config)
    }

    fun createDefaultByKey(key: String): MissionConfig =
        descriptors[key]?.createDefault() ?: MissionConfig.MathMission()

    fun sanitize(config: MissionConfig): MissionConfig = when (config) {
        is MissionConfig.MathMission -> config.copy(
            problemCount = config.problemCount.coerceIn(3, 5)
        )
        is MissionConfig.MemoryGridMission -> config.copy(
            gridSize = config.gridSize.coerceIn(3, 4),
            roundCount = config.roundCount.coerceIn(2, 3)
        )
        is MissionConfig.TypingMission -> config
        is MissionConfig.StroopMission -> config.copy(
            roundCount = config.roundCount.coerceIn(5, 8)
        )
    }

    fun sanitizeChain(missions: List<MissionConfig>): List<MissionConfig> {
        if (missions.isEmpty()) return listOf(MissionConfig.MathMission())
        return missions.take(2).map(::sanitize)
    }
}
