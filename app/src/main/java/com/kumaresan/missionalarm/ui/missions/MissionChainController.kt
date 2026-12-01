package com.kumaresan.missionalarm.ui.missions

import com.kumaresan.missionalarm.alarm.AlarmDutyLog
import com.kumaresan.missionalarm.domain.mission.MathDifficulty
import com.kumaresan.missionalarm.domain.mission.MissionConfig
import com.kumaresan.missionalarm.domain.mission.MissionEngine
import com.kumaresan.missionalarm.domain.mission.TypingMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable
enum class MemoryGridPhase {
    READY,
    MEMORIZING,
    RECALL,
    ERROR
}

@Serializable
enum class StroopColorOption(val label: String) {
    RED("RED"),
    BLUE("BLUE"),
    GREEN("GREEN"),
    YELLOW("YELLOW")
}

@Serializable
sealed interface MissionSlotState {
    val stepDone: Int
    val stepTotal: Int

    @Serializable
    @SerialName("math_state")
    data class MathState(
        val problemCount: Int,
        val difficulty: MathDifficulty,
        val solvedCount: Int,
        val expression: String,
        val expectedAnswer: Int,
        val input: String = "",
        val isError: Boolean = false,
        val shakeNonce: Int = 0
    ) : MissionSlotState {
        override val stepDone: Int get() = solvedCount
        override val stepTotal: Int get() = problemCount
    }

    @Serializable
    @SerialName("memory_grid_state")
    data class MemoryGridState(
        val gridSize: Int,
        val totalRounds: Int,
        val currentRound: Int,
        val pattern: List<Int>,
        val phase: MemoryGridPhase = MemoryGridPhase.READY,
        val selectedTiles: List<Int> = emptyList(),
        val highlightedTile: Int? = null,
        val errorTile: Int? = null,
        val feedbackMessage: String? = null,
        val memorizeRemainingMs: Long = 0L,
        val memorizeTotalMs: Long = 0L,
        val shakeNonce: Int = 0
    ) : MissionSlotState {
        override val stepDone: Int get() = currentRound
        override val stepTotal: Int get() = totalRounds
    }

    @Serializable
    @SerialName("typing_state")
    data class TypingState(
        val mode: TypingMode,
        val targetText: String,
        val typedText: String = "",
        val pasteBlockedWarning: Boolean = false,
        val shakeNonce: Int = 0
    ) : MissionSlotState {
        override val stepDone: Int get() = typedText.commonPrefixWith(targetText).length
        override val stepTotal: Int get() = targetText.length.coerceAtLeast(1)
    }

    @Serializable
    @SerialName("stroop_state")
    data class StroopState(
        val targetRounds: Int,
        val score: Int = 0,
        val writtenWord: StroopColorOption,
        val inkColor: StroopColorOption,
        val wrongFeedback: Boolean = false,
        val shakeNonce: Int = 0
    ) : MissionSlotState {
        override val stepDone: Int get() = score
        override val stepTotal: Int get() = targetRounds
    }
}

@Serializable
data class MissionChainUiState(
    val sessionId: String = "",
    val configs: List<MissionConfig> = emptyList(),
    val slots: List<MissionSlotState> = emptyList(),
    val currentMissionIndex: Int = 0,
    val isAllCompleted: Boolean = false,
    val initializationError: String? = null
) {
    val totalMissions: Int get() = slots.size.coerceAtLeast(1)
    val currentSlot: MissionSlotState? get() = slots.getOrNull(currentMissionIndex)
    val currentStepDone: Int get() = currentSlot?.stepDone ?: 0
    val currentStepTotal: Int get() = currentSlot?.stepTotal ?: 1
}

/**
 * Lifecycle-safe mission state holder shared by both live ringing alarms and the editor sandbox preview.
 * Keeps all puzzle state, Memory Grid patterns, timers, and chain progress independent of Compose recomposition.
 */
class MissionChainController(
    private val scope: CoroutineScope,
    private val onInteraction: () -> Unit = {},
    private val onAllCompleted: () -> Unit = {},
    private val onStatePersisted: ((MissionChainUiState) -> Unit)? = null
) {
    private val _state = MutableStateFlow(MissionChainUiState())
    val state: StateFlow<MissionChainUiState> = _state.asStateFlow()

    private var memoryGridJob: Job? = null
    private var memoryErrorJob: Job? = null
    private var mathErrorJob: Job? = null
    private var stroopErrorJob: Job? = null
    private var tilePulseJob: Job? = null
    private var initializedKey: String? = null
    private var initializedSessionId: String? = null

    fun isInitializedForSession(sessionId: String): Boolean =
        initializedSessionId == sessionId && _state.value.slots.isNotEmpty()

    fun initializeIfNeeded(
        sessionId: String,
        missions: List<MissionConfig>,
        restored: MissionChainUiState? = null
    ) {
        val safeConfigs = MissionEngine.sanitizeChain(missions)
        val key = safeConfigs.joinToString("|") { "${it.missionKey}:${MissionEngine.summaryOf(it)}" }

        // Never overwrite active in-memory mission state when the service emits volume/ducking updates
        if (initializedSessionId == sessionId &&
            initializedKey == key &&
            _state.value.slots.isNotEmpty()
        ) {
            return
        }

        if (restored != null &&
            restored.slots.isNotEmpty() &&
            restored.sessionId == sessionId &&
            restored.configs == safeConfigs
        ) {
            val sanitizedSlots = restored.slots.mapIndexed { idx, slot ->
                validateOrRecoverSlot(safeConfigs.getOrElse(idx) { MissionConfig.MathMission() }, slot)
            }
            val safeIndex = restored.currentMissionIndex.coerceIn(0, (sanitizedSlots.size - 1).coerceAtLeast(0))
            _state.value = restored.copy(
                sessionId = sessionId,
                configs = safeConfigs,
                slots = sanitizedSlots,
                currentMissionIndex = safeIndex
            )
            initializedKey = key
            initializedSessionId = sessionId
            AlarmDutyLog.i(
                "MissionChainController initialized from saved snapshot: sessionId=$sessionId, index=$safeIndex, slots=${sanitizedSlots.size}"
            )
            return
        }

        cancelTransientJobs()
        var initError: String? = null
        val slots = safeConfigs.mapIndexed { index, config ->
            AlarmDutyLog.i(
                "Individual mission initialization started: sessionId=$sessionId, index=$index, type=${config.missionKey}"
            )
            runCatching {
                val created = createInitialSlotState(config)
                validateOrRecoverSlot(config, created)
            }.onSuccess {
                AlarmDutyLog.i(
                    "Individual mission initialization completed: sessionId=$sessionId, index=$index, type=${config.missionKey}"
                )
            }.onFailure { error ->
                AlarmDutyLog.e(
                    "Individual mission initialization failed: sessionId=$sessionId, index=$index, config=$config",
                    error
                )
                initError = "Failed to initialize ${MissionEngine.titleOf(config)}. Tap Retry or use Fallback."
            }.getOrElse {
                createInitialSlotState(MissionConfig.MathMission())
            }
        }

        initializedKey = key
        initializedSessionId = sessionId
        val nextState = MissionChainUiState(
            sessionId = sessionId,
            configs = safeConfigs,
            slots = slots,
            currentMissionIndex = 0,
            isAllCompleted = false,
            initializationError = initError
        )
        _state.value = nextState
        persistState(nextState)
        AlarmDutyLog.i(
            "MissionChainController initialized: sessionId=$sessionId, count=${slots.size}, types=[${safeConfigs.joinToString(" -> ") { MissionEngine.shortNameOf(it) }}]"
        )
    }

    fun retryCurrentConfiguration() {
        val current = _state.value
        val configs = current.configs.ifEmpty { listOf(MissionConfig.MathMission()) }
        val sessionId = current.sessionId.ifBlank { "retry-${System.currentTimeMillis()}" }
        initializedKey = null
        initializedSessionId = null
        initializeIfNeeded(sessionId = sessionId, missions = configs, restored = null)
    }

    fun recoverWithFallbackMission() {
        cancelTransientJobs()
        val sessionId = _state.value.sessionId.ifBlank { "fallback-${System.currentTimeMillis()}" }
        val fallbackConfig = MissionConfig.MathMission()
        val nextState = MissionChainUiState(
            sessionId = sessionId,
            configs = listOf(fallbackConfig),
            slots = listOf(createInitialSlotState(fallbackConfig)),
            currentMissionIndex = 0,
            isAllCompleted = false,
            initializationError = null
        )
        initializedKey = "${fallbackConfig.missionKey}:${MissionEngine.summaryOf(fallbackConfig)}"
        initializedSessionId = sessionId
        _state.value = nextState
        persistState(nextState)
        AlarmDutyLog.i("Recovered mission chain with fallback Math mission: sessionId=$sessionId")
    }

    private fun validateOrRecoverSlot(config: MissionConfig, slot: MissionSlotState): MissionSlotState {
        return when (slot) {
            is MissionSlotState.MathState -> {
                if (slot.problemCount <= 0 || slot.expression.isBlank()) {
                    createInitialSlotState(config)
                } else {
                    slot.copy(isError = false)
                }
            }
            is MissionSlotState.MemoryGridState -> {
                val safeGrid = slot.gridSize.coerceIn(3, 4)
                val totalTiles = safeGrid * safeGrid
                val validPattern = slot.pattern.isNotEmpty() && slot.pattern.all { it in 0 until totalTiles }
                if (!validPattern || slot.totalRounds <= 0) {
                    createInitialSlotState(config)
                } else {
                    val safePhase = if (slot.phase == MemoryGridPhase.MEMORIZING || slot.phase == MemoryGridPhase.ERROR) {
                        MemoryGridPhase.READY
                    } else {
                        slot.phase
                    }
                    slot.copy(
                        gridSize = safeGrid,
                        phase = safePhase,
                        highlightedTile = null,
                        errorTile = null,
                        memorizeRemainingMs = 0L
                    )
                }
            }
            is MissionSlotState.TypingState -> {
                if (slot.targetText.isBlank()) {
                    createInitialSlotState(config)
                } else {
                    slot
                }
            }
            is MissionSlotState.StroopState -> {
                if (slot.targetRounds <= 0 || slot.writtenWord == slot.inkColor) {
                    createInitialSlotState(config)
                } else {
                    slot.copy(wrongFeedback = false)
                }
            }
        }
    }

    // --- Math Mission ---

    fun onMathKeyPress(key: String) {
        onInteraction()
        updateCurrentSlot<MissionSlotState.MathState> { slot ->
            val updatedInput = when (key) {
                "CLR" -> ""
                "⌫" -> if (slot.input.isNotEmpty()) slot.input.dropLast(1) else ""
                else -> if (slot.input.length < 5) slot.input + key else slot.input
            }
            slot.copy(input = updatedInput, isError = false)
        }
    }

    fun onMathSubmit(): Boolean {
        onInteraction()
        val slot = _state.value.currentSlot as? MissionSlotState.MathState ?: return false
        val parsed = slot.input.toIntOrNull()
        if (parsed != null && parsed == slot.expectedAnswer) {
            val nextSolved = slot.solvedCount + 1
            if (nextSolved >= slot.problemCount) {
                updateCurrentSlot<MissionSlotState.MathState> {
                    it.copy(solvedCount = it.problemCount, isError = false)
                }
                advanceOrCompleteCurrentMission()
            } else {
                val nextProblem = generateMathProblem(slot.difficulty)
                updateCurrentSlot<MissionSlotState.MathState> {
                    it.copy(
                        solvedCount = nextSolved,
                        expression = nextProblem.first,
                        expectedAnswer = nextProblem.second,
                        input = "",
                        isError = false
                    )
                }
            }
            return true
        } else {
            updateCurrentSlot<MissionSlotState.MathState> {
                it.copy(
                    input = "",
                    isError = true,
                    shakeNonce = it.shakeNonce + 1
                )
            }
            mathErrorJob?.cancel()
            mathErrorJob = scope.launch {
                delay(420L)
                updateCurrentSlot<MissionSlotState.MathState> { it.copy(isError = false) }
            }
            return false
        }
    }

    // --- Memory Grid Mission ---

    fun onMemoryGridShowPattern() {
        val currentIdx = _state.value.currentMissionIndex
        val slot = _state.value.currentSlot as? MissionSlotState.MemoryGridState ?: return
        if (slot.phase == MemoryGridPhase.MEMORIZING) {
            // Prevent overlapping animations and timers when already displaying pattern
            return
        }
        onInteraction()
        startMemoryGridPlayback(slotIndex = currentIdx, isReplay = slot.phase != MemoryGridPhase.READY)
    }

    fun onMemoryGridShowAgain() {
        val currentIdx = _state.value.currentMissionIndex
        val slot = _state.value.currentSlot as? MissionSlotState.MemoryGridState ?: return
        if (slot.phase == MemoryGridPhase.MEMORIZING) {
            // Disable repeated presses while a pattern is already being displayed
            return
        }
        onInteraction()
        startMemoryGridPlayback(slotIndex = currentIdx, isReplay = true)
    }

    private fun startMemoryGridPlayback(slotIndex: Int, isReplay: Boolean) {
        val currentSlot = _state.value.slots.getOrNull(slotIndex) as? MissionSlotState.MemoryGridState ?: return
        memoryErrorJob?.cancel()
        tilePulseJob?.cancel()
        memoryGridJob?.cancel()

        val safeGridSize = currentSlot.gridSize.coerceIn(3, 4)
        val totalTiles = safeGridSize * safeGridSize
        val pattern = if (currentSlot.pattern.isNotEmpty() && currentSlot.pattern.all { it in 0 until totalTiles }) {
            currentSlot.pattern
        } else {
            AlarmDutyLog.w("MemoryGrid pattern was empty/invalid during playback; regenerating for round=${currentSlot.currentRound}")
            generateTileSequence(totalTiles, length = 4 + currentSlot.currentRound)
        }
        val leadInMs = 220L
        val tileLitMs = 460L
        val tileGapMs = 180L
        val stepPeriodMs = tileLitMs + tileGapMs
        val totalMs = (leadInMs + pattern.size * tileLitMs + (pattern.size - 1).coerceAtLeast(0) * tileGapMs)
            .coerceAtLeast(600L)

        updateSlotAt<MissionSlotState.MemoryGridState>(slotIndex, persist = false) {
            it.copy(
                gridSize = safeGridSize,
                pattern = pattern,
                phase = MemoryGridPhase.MEMORIZING,
                selectedTiles = emptyList(),
                highlightedTile = null,
                errorTile = null,
                feedbackMessage = null,
                memorizeRemainingMs = totalMs,
                memorizeTotalMs = totalMs
            )
        }
        AlarmDutyLog.d(
            "MemoryGrid ${if (isReplay) "replay" else "start"}: round=${currentSlot.currentRound + 1}/${currentSlot.totalRounds}, patternSize=${pattern.size}"
        )

        memoryGridJob = scope.launch {
            var elapsed = 0L
            val tickMs = 40L
            while (elapsed < totalMs) {
                val litTile = if (elapsed < leadInMs) {
                    null
                } else {
                    val inPatternMs = elapsed - leadInMs
                    val stepIndex = (inPatternMs / stepPeriodMs).toInt()
                    val offsetInStep = inPatternMs % stepPeriodMs
                    if (stepIndex in pattern.indices && offsetInStep < tileLitMs) {
                        pattern[stepIndex]
                    } else {
                        null
                    }
                }
                val remaining = (totalMs - elapsed).coerceAtLeast(0L)
                updateSlotAt<MissionSlotState.MemoryGridState>(slotIndex, persist = false) {
                    it.copy(
                        highlightedTile = litTile,
                        memorizeRemainingMs = remaining
                    )
                }
                delay(tickMs)
                elapsed += tickMs
            }

            updateSlotAt<MissionSlotState.MemoryGridState>(slotIndex, persist = true) {
                it.copy(
                    phase = MemoryGridPhase.RECALL,
                    highlightedTile = null,
                    memorizeRemainingMs = 0L
                )
            }
        }
    }

    fun onMemoryGridTileTap(tileIndex: Int): Boolean? {
        val currentIdx = _state.value.currentMissionIndex
        val slot = _state.value.currentSlot as? MissionSlotState.MemoryGridState ?: return null
        if (slot.phase != MemoryGridPhase.RECALL && slot.phase != MemoryGridPhase.ERROR) {
            return null
        }

        onInteraction()
        val expected = slot.pattern.getOrNull(slot.selectedTiles.size)
        if (tileIndex == expected) {
            val updatedSelections = slot.selectedTiles + tileIndex
            if (updatedSelections.size >= slot.pattern.size) {
                val nextRound = slot.currentRound + 1
                if (nextRound >= slot.totalRounds) {
                    updateSlotAt<MissionSlotState.MemoryGridState>(currentIdx, persist = true) {
                        it.copy(
                            currentRound = slot.totalRounds,
                            selectedTiles = updatedSelections,
                            highlightedTile = null,
                            errorTile = null,
                            feedbackMessage = null
                        )
                    }
                    advanceOrCompleteCurrentMission()
                } else {
                    val totalTiles = slot.gridSize * slot.gridSize
                    val nextPattern = generateTileSequence(totalTiles, length = 4 + nextRound)
                    updateSlotAt<MissionSlotState.MemoryGridState>(currentIdx, persist = true) {
                        it.copy(
                            currentRound = nextRound,
                            pattern = nextPattern,
                            phase = MemoryGridPhase.READY,
                            selectedTiles = emptyList(),
                            highlightedTile = null,
                            errorTile = null,
                            feedbackMessage = null,
                            memorizeRemainingMs = 0L,
                            memorizeTotalMs = 0L
                        )
                    }
                }
            } else {
                updateSlotAt<MissionSlotState.MemoryGridState>(currentIdx, persist = true) {
                    it.copy(
                        phase = MemoryGridPhase.RECALL,
                        selectedTiles = updatedSelections,
                        highlightedTile = tileIndex,
                        errorTile = null,
                        feedbackMessage = null
                    )
                }
                tilePulseJob?.cancel()
                tilePulseJob = scope.launch {
                    delay(170L)
                    updateSlotAt<MissionSlotState.MemoryGridState>(currentIdx, persist = false) {
                        if (it.phase == MemoryGridPhase.RECALL && it.highlightedTile == tileIndex) {
                            it.copy(highlightedTile = null)
                        } else {
                            it
                        }
                    }
                }
            }
            return true
        } else {
            // Preserve completed rounds and exact same pattern; show clear error and allow replay
            updateSlotAt<MissionSlotState.MemoryGridState>(currentIdx, persist = true) {
                it.copy(
                    phase = MemoryGridPhase.ERROR,
                    selectedTiles = emptyList(),
                    highlightedTile = null,
                    errorTile = tileIndex,
                    feedbackMessage = "Incorrect pattern. Try again.",
                    shakeNonce = it.shakeNonce + 1
                )
            }
            memoryErrorJob?.cancel()
            memoryErrorJob = scope.launch {
                delay(460L)
                updateSlotAt<MissionSlotState.MemoryGridState>(currentIdx, persist = true) {
                    if (it.phase == MemoryGridPhase.ERROR) {
                        it.copy(
                            phase = MemoryGridPhase.RECALL,
                            errorTile = null
                        )
                    } else {
                        it
                    }
                }
            }
            return false
        }
    }

    // --- Typing Mission ---

    fun onTypingInputChanged(incomingText: String): Boolean {
        onInteraction()
        val slot = _state.value.currentSlot as? MissionSlotState.TypingState ?: return true
        val delta = incomingText.length - slot.typedText.length
        if (delta > 1) {
            updateCurrentSlot<MissionSlotState.TypingState> {
                it.copy(
                    pasteBlockedWarning = true,
                    shakeNonce = it.shakeNonce + 1
                )
            }
            return false
        }

        updateCurrentSlot<MissionSlotState.TypingState> {
            it.copy(
                typedText = incomingText,
                pasteBlockedWarning = false
            )
        }
        if (incomingText == slot.targetText) {
            advanceOrCompleteCurrentMission()
        }
        return true
    }

    fun onTypingDonePressed() {
        onInteraction()
        val slot = _state.value.currentSlot as? MissionSlotState.TypingState ?: return
        if (slot.typedText == slot.targetText) {
            advanceOrCompleteCurrentMission()
        }
    }

    // --- Stroop Mission ---

    fun onStroopOptionSelected(option: StroopColorOption): Boolean {
        onInteraction()
        val slot = _state.value.currentSlot as? MissionSlotState.StroopState ?: return false
        if (option == slot.inkColor) {
            val nextScore = slot.score + 1
            if (nextScore >= slot.targetRounds) {
                updateCurrentSlot<MissionSlotState.StroopState> {
                    it.copy(score = slot.targetRounds, wrongFeedback = false)
                }
                advanceOrCompleteCurrentMission()
            } else {
                val (nextWord, nextInk) = nextStroopPrompt()
                updateCurrentSlot<MissionSlotState.StroopState> {
                    it.copy(
                        score = nextScore,
                        writtenWord = nextWord,
                        inkColor = nextInk,
                        wrongFeedback = false
                    )
                }
            }
            return true
        } else {
            val (nextWord, nextInk) = nextStroopPrompt()
            updateCurrentSlot<MissionSlotState.StroopState> {
                it.copy(
                    score = (it.score - 1).coerceAtLeast(0),
                    writtenWord = nextWord,
                    inkColor = nextInk,
                    wrongFeedback = true,
                    shakeNonce = it.shakeNonce + 1
                )
            }
            stroopErrorJob?.cancel()
            stroopErrorJob = scope.launch {
                delay(420L)
                updateCurrentSlot<MissionSlotState.StroopState> { it.copy(wrongFeedback = false) }
            }
            return false
        }
    }

    private fun advanceOrCompleteCurrentMission() {
        cancelTransientJobs()
        val current = _state.value
        val nextIndex = current.currentMissionIndex + 1
        if (nextIndex >= current.slots.size) {
            val finished = current.copy(isAllCompleted = true)
            _state.value = finished
            persistState(finished)
            onAllCompleted()
        } else {
            val advanced = current.copy(currentMissionIndex = nextIndex)
            _state.value = advanced
            persistState(advanced)
            AlarmDutyLog.i("Advanced to chained mission ${nextIndex + 1} of ${current.slots.size}")
        }
    }

    private inline fun <reified T : MissionSlotState> updateCurrentSlot(
        persist: Boolean = true,
        transform: (T) -> T
    ) {
        updateSlotAt(_state.value.currentMissionIndex, persist, transform)
    }

    private inline fun <reified T : MissionSlotState> updateSlotAt(
        index: Int,
        persist: Boolean = true,
        transform: (T) -> T
    ) {
        var updatedSnapshot: MissionChainUiState? = null
        _state.update { state ->
            val currentSlot = state.slots.getOrNull(index) as? T ?: return@update state
            val updatedSlots = state.slots.toMutableList()
            updatedSlots[index] = transform(currentSlot)
            state.copy(slots = updatedSlots).also { updatedSnapshot = it }
        }
        if (persist) {
            updatedSnapshot?.let(::persistState)
        }
    }

    private fun persistState(state: MissionChainUiState) {
        onStatePersisted?.invoke(state)
    }

    fun cancelTransientJobs() {
        memoryGridJob?.cancel()
        memoryGridJob = null
        memoryErrorJob?.cancel()
        memoryErrorJob = null
        mathErrorJob?.cancel()
        mathErrorJob = null
        stroopErrorJob?.cancel()
        stroopErrorJob = null
        tilePulseJob?.cancel()
        tilePulseJob = null
    }

    fun reset() {
        cancelTransientJobs()
        initializedKey = null
        initializedSessionId = null
        _state.value = MissionChainUiState()
    }

    companion object {
        private val MOTIVATIONAL_PHRASES = listOf(
            "I am awake and ready to win today",
            "Focus starts the second I get up",
            "Discipline beats comfort every morning",
            "Rise early and own the entire day",
            "Clear mind strong start zero snooze"
        )
        private const val ALPHANUMERIC_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789"

        fun createInitialSlotState(config: MissionConfig): MissionSlotState = when (val safe = MissionEngine.sanitize(config)) {
            is MissionConfig.MathMission -> {
                val (expr, ans) = generateMathProblem(safe.difficulty)
                MissionSlotState.MathState(
                    problemCount = safe.problemCount,
                    difficulty = safe.difficulty,
                    solvedCount = 0,
                    expression = expr,
                    expectedAnswer = ans
                )
            }
            is MissionConfig.MemoryGridMission -> {
                val totalTiles = safe.gridSize * safe.gridSize
                MissionSlotState.MemoryGridState(
                    gridSize = safe.gridSize,
                    totalRounds = safe.roundCount,
                    currentRound = 0,
                    pattern = generateTileSequence(totalTiles, length = 4),
                    phase = MemoryGridPhase.READY
                )
            }
            is MissionConfig.TypingMission -> {
                MissionSlotState.TypingState(
                    mode = safe.mode,
                    targetText = generateTargetText(safe.mode)
                )
            }
            is MissionConfig.StroopMission -> {
                val (word, ink) = nextStroopPrompt()
                MissionSlotState.StroopState(
                    targetRounds = safe.roundCount,
                    score = 0,
                    writtenWord = word,
                    inkColor = ink
                )
            }
        }

        private fun generateMathProblem(difficulty: MathDifficulty): Pair<String, Int> = when (difficulty) {
            MathDifficulty.EASY -> {
                if (Random.nextBoolean()) {
                    val a = Random.nextInt(14, 79)
                    val b = Random.nextInt(12, 68)
                    "$a + $b" to (a + b)
                } else {
                    val a = Random.nextInt(42, 99)
                    val b = Random.nextInt(11, a - 9)
                    "$a - $b" to (a - b)
                }
            }
            MathDifficulty.MEDIUM -> {
                val a = Random.nextInt(6, 18)
                val b = Random.nextInt(3, 9)
                val c = Random.nextInt(11, 39)
                if (Random.nextBoolean()) {
                    "($a × $b) + $c" to ((a * b) + c)
                } else {
                    val prod = a * b
                    val sub = Random.nextInt(5, (prod - 4).coerceAtLeast(6))
                    "($a × $b) - $sub" to (prod - sub)
                }
            }
            MathDifficulty.HARD -> {
                val a = Random.nextInt(13, 29)
                val b = Random.nextInt(4, 9)
                val prod = a * b
                val c = Random.nextInt(15, (prod / 2).coerceAtLeast(16))
                val d = Random.nextInt(11, 45)
                if (Random.nextBoolean()) {
                    "($a × $b) - $c" to (prod - c)
                } else {
                    "($a × $b) - $c + $d" to (prod - c + d)
                }
            }
        }

        private fun generateTileSequence(totalTiles: Int, length: Int): List<Int> {
            val result = mutableListOf<Int>()
            while (result.size < length) {
                val next = Random.nextInt(totalTiles)
                if (result.lastOrNull() != next) {
                    result.add(next)
                }
            }
            return result
        }

        private fun generateTargetText(mode: TypingMode): String = when (mode) {
            TypingMode.ALPHANUMERIC -> buildString {
                repeat(8) {
                    append(ALPHANUMERIC_CHARS[Random.nextInt(ALPHANUMERIC_CHARS.length)])
                }
            }
            TypingMode.MOTIVATIONAL -> MOTIVATIONAL_PHRASES[Random.nextInt(MOTIVATIONAL_PHRASES.size)]
        }

        private fun nextStroopPrompt(): Pair<StroopColorOption, StroopColorOption> {
            val all = StroopColorOption.entries
            val word = all[Random.nextInt(all.size)]
            val conflictingInks = all.filter { it != word }
            val ink = conflictingInks[Random.nextInt(conflictingInks.size)]
            return word to ink
        }
    }
}
