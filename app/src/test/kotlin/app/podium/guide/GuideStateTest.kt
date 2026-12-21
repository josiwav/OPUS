package app.podium.guide

import android.content.SharedPreferences
import java.lang.reflect.Proxy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GuideStateTest {
    @Test
    fun demonstrationCannotSatisfyPracticeAndEachSuccessAdvancesOnce() {
        val guide = GuideState(GuideStore(preferences()))
        guide.offer()
        guide.begin()
        val completed = mutableListOf<GuideStep>()
        while (guide.step != null) {
            val step = requireNotNull(guide.step)
            guide.pass(step)
            guide.next(step)
            assertEquals(LessonPhase.Demonstration, guide.phase)
            assertEquals(step, guide.step)
            guide.finishDemonstration(step)
            assertEquals(LessonPhase.Practice, guide.phase)
            guide.next(step)
            assertEquals(step, guide.step)
            guide.pass(step)
            guide.pass(step)
            assertEquals(LessonPhase.Success, guide.phase)
            guide.next(step)
            val next = guide.step
            guide.next(step)
            assertEquals(next, guide.step)
            completed += step
        }
        assertEquals(GuideStep.entries.filter(GuideStep::isCheckpoint), completed)
        assertEquals(8, completed.size)
    }

    @Test
    fun oldDisplayCheckpointKeepsItsPlaceAndAnOptOutSurvivesUpgrade() {
        val old = GuideStore(preferences(mapOf("version" to 2, "step" to "DISPLAY_OFF")))
        assertEquals(GuideStep.PINCH, old.initialStep())
        assertEquals(GuideStep.PINCH, GuideStore(preferences(mapOf("version" to 2, "step" to "DESIGN"))).initialStep())
        val skipped = GuideStore(preferences(mapOf("version" to 2, "seen" to true, "result" to "skipped")))
        assertNull(skipped.initialStep())
    }

    @Test
    fun nextSkipsOnlyTheCurrentPracticeAndFinishesTheLastStep() {
        val guide = GuideState(GuideStore(preferences(mapOf("version" to 2, "step" to "CONTEXT"))))
        guide.offer()
        guide.skipPractice(GuideStep.CONTEXT)
        assertEquals(GuideStep.CONTEXT, guide.step)
        guide.finishDemonstration(GuideStep.CONTEXT)
        guide.skipPractice(GuideStep.CONTEXT)
        guide.skipPractice(GuideStep.CONTEXT)
        assertEquals(GuideStep.PINCH, guide.step)
        assertEquals(LessonPhase.Demonstration, guide.phase)
        guide.finishDemonstration(GuideStep.PINCH)
        guide.pass(GuideStep.PINCH)
        guide.skipPractice(GuideStep.PINCH)
        assertEquals(LessonPhase.Success, guide.phase)
        guide.next(GuideStep.PINCH)
        guide.finishDemonstration(GuideStep.STICKERS)
        guide.skipPractice(GuideStep.STICKERS)
        assertEquals(GuideStep.INTERFACES, guide.step)
        guide.finishDemonstration(GuideStep.INTERFACES)
        guide.skipPractice(GuideStep.INTERFACES)
        assertNull(guide.step)
    }

    private fun preferences(initial: Map<String, Any> = emptyMap()): SharedPreferences {
        val data = initial.toMutableMap()
        val editor = Proxy.newProxyInstance(
            javaClass.classLoader, arrayOf(SharedPreferences.Editor::class.java)
        ) { proxy, method, args ->
            when (method.name) {
                "putString", "putInt", "putBoolean" -> {
                    val key = args[0] as String
                    val value = args[1]
                    if (value == null) data.remove(key) else data[key] = value
                    proxy
                }
                "remove" -> {
                    data.remove(args[0])
                    proxy
                }
                "apply" -> null
                else -> error(method.name)
            }
        }
        return Proxy.newProxyInstance(javaClass.classLoader, arrayOf(SharedPreferences::class.java)) { _, method, args ->
            when (method.name) {
                "getString", "getInt", "getBoolean" -> data[args[0]] ?: args[1]
                "edit" -> editor
                else -> error(method.name)
            }
        } as SharedPreferences
    }
}
