package dev.ramondantas.habitus.ui.theme

import dev.ramondantas.habitus.domain.model.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitusStringsTest {

    @Test
    fun `stringsFor loads PT-BR and EN without exceeding JVM or DEX constructor limits`() {
        val pt = stringsFor(AppLanguage.PT_BR)
        val en = stringsFor(AppLanguage.EN)

        assertEquals("Hábitos", pt.tabTracker)
        assertEquals("Tracker", en.tabTracker)
        assertEquals("Todo dia 15", pt.repeatDayOfMonthLabel(15))
        assertEquals("Day 15 of month", en.repeatDayOfMonthLabel(15))

        val maxDexConstructorParams = 254 // 255 register limit minus `this`
        listOf(HabitusStrings::class.java, pt::class.java, en::class.java).forEach { clazz ->
            clazz.declaredConstructors.forEach { ctor ->
                assertTrue(
                    "${clazz.simpleName} constructor has ${ctor.parameterCount} params (DEX max is $maxDexConstructorParams)",
                    ctor.parameterCount <= maxDexConstructorParams
                )
            }
        }
    }
}
