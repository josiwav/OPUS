package app.podium.guide

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal class GuideStore(
    private val prefs: SharedPreferences,
) {
    constructor(context: Context) : this(
        context.getSharedPreferences("podium_guide", Context.MODE_PRIVATE),
    )

    fun initialStep(): GuideStep? {
        if (prefs.getInt("version", 0) == VERSION) {
            return prefs.getString("step", null)?.let { name ->
                savedStep(name)
            }
        }
        return GuideStep.OFFER
    }

    fun hasReturnedFromModern(): Boolean = prefs.getBoolean("returned_modes", false)

    fun returnedFromModern(): Boolean {
        if (!prefs.getBoolean("tried_modes", false)) return false
        if ((replayStep() ?: initialStep()) != GuideStep.INTERFACES) return false
        prefs.edit().putBoolean("returned_modes", true).apply()
        return true
    }

    fun triedModes(tried: Boolean) {
        prefs.edit().putBoolean("tried_modes", tried).remove("returned_modes").apply()
    }

    fun checkpoint(step: GuideStep) {
        prefs.edit().putInt("version", VERSION).putString("step", step.name).apply()
    }

    fun finish(skipped: Boolean) {
        prefs.edit().putInt("version", VERSION).remove("step")
            .putString("result", if (skipped) "skipped" else "completed").putBoolean("seen", true).apply()
    }

    fun replayStep(): GuideStep? =
        prefs.getString("replay_step", null)?.let(::savedStep)?.takeIf(GuideStep::isCheckpoint)

    private fun savedStep(name: String): GuideStep? = when (name) {
        "LANGUAGE" -> GuideStep.OFFER
        "DISPLAY_OFF", "CONTROLS", "DESIGN" -> GuideStep.PINCH
        else -> GuideStep.entries.firstOrNull { it.name == name }
    }

    fun replay(step: GuideStep?) {
        prefs.edit().putString("replay_step", step?.name).apply()
    }

    fun startReplay() {
        triedModes(false)
        replay(GuideStep.TURN)
    }

    fun markSeen() = finish(skipped = false)

    /** Debug only. */
    fun forget() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val VERSION = 2
    }
}

internal enum class GuideStep(val station: Int) {
    OFFER(0), WELCOME(0), TURN(1), CENTER(2), MENU(3), PLAY(4), CONTEXT(5),
    PINCH(6), STICKERS(7), INTERFACES(8), CONTROLS(-1), DESIGN(-1);

    val isCheckpoint: Boolean get() = station > 0

    companion object {
        val CHECKPOINTS get() = INTERFACES.station
    }
}

internal enum class LessonPhase { Demonstration, Practice, Success }

@Stable
internal class GuideState(
    private val store: GuideStore,
) {
    var step: GuideStep? by mutableStateOf(null)
        private set
    var passed: Set<GuideStep> by mutableStateOf(emptySet())
        private set
    var phase by mutableStateOf(LessonPhase.Demonstration)
        private set
    private var replaying = false

    fun finishDemonstration(step: GuideStep) {
        if (this.step == step && phase == LessonPhase.Demonstration) phase = LessonPhase.Practice
    }

    fun offer() {
        if (step != null) return
        val savedReplay = store.replayStep()
        replaying = savedReplay != null
        step = savedReplay ?: store.initialStep()?.also(store::checkpoint)
        phase = LessonPhase.Demonstration
        if (step == GuideStep.INTERFACES && store.hasReturnedFromModern()) {
            phase = LessonPhase.Practice
            pass(GuideStep.INTERFACES)
        }
    }

    /** A welcome starts onboarding. System and Help open the same tour as a replay. */
    fun begin() {
        replaying = step != GuideStep.WELCOME && step != GuideStep.OFFER
        store.triedModes(false)
        passed = emptySet()
        show(GuideStep.TURN)
    }

    fun next(current: GuideStep) {
        if (step != current || phase != LessonPhase.Success) return
        advance(current)
    }

    fun skipPractice(current: GuideStep) {
        if (step != current || phase != LessonPhase.Practice || !current.isCheckpoint) return
        advance(current)
    }

    private fun advance(current: GuideStep) {
        val next = GuideStep.entries.firstOrNull { it.station == current.station + 1 }
        if (next == null) close(skipped = false) else show(next)
    }

    fun back() {
        val current = step ?: return
        when (current) {
            GuideStep.OFFER -> skip()
            GuideStep.WELCOME -> skip()
            GuideStep.TURN -> if (replaying) skip() else show(GuideStep.WELCOME)
            else -> show(GuideStep.entries[current.ordinal - 1])
        }
    }

    fun pass(current: GuideStep) {
        if (step != current || !current.isCheckpoint || phase != LessonPhase.Practice) return
        passed = passed + current
        phase = LessonPhase.Success
    }

    fun tryModern(onOpen: () -> Unit) {
        if (step != GuideStep.INTERFACES || phase != LessonPhase.Practice) return
        store.triedModes(true)
        onOpen()
    }

    fun skip() = close(skipped = true)

    private fun show(next: GuideStep) {
        passed = passed - next
        phase = LessonPhase.Demonstration
        step = next
        if (replaying) store.replay(next) else store.checkpoint(next)
    }

    private fun close(skipped: Boolean) {
        step = null
        store.triedModes(false)
        if (replaying) store.replay(null) else store.finish(skipped)
        replaying = false
    }
}
