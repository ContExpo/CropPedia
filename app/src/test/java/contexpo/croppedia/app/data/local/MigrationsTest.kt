package contexpo.croppedia.app.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class MigrationsTest {

    @Test
    fun planNormalizedNames_normalizesEachName() {
        val plan = planNormalizedNames(listOf(1L to "  Pomodoro Cuore di Bue ", 2L to "Cipolla di Tròpea"))
        assertEquals(mapOf(1L to "pomodoro cuore di bue", 2L to "cipolla di tropea"), plan)
    }

    @Test
    fun planNormalizedNames_keepsDuplicatesUniqueWithoutDroppingAny() {
        val plan = planNormalizedNames(listOf(1L to "Basilico", 2L to "basilico", 3L to "BASILICO"))
        assertEquals(mapOf(1L to "basilico", 2L to "basilico#2", 3L to "basilico#3"), plan)
        assertEquals(3, plan.values.toSet().size)
    }
}
