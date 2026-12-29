package edu.mob2.minisocial.model

import org.junit.Assert.*
import org.junit.Test

class TextValidationTest {
    @Test fun boundaries() {
        for (kind in TextField.entries) {
            val ok = "a".repeat(kind.limit - 2) + "😊"
            assertEquals(ok, kind.clean(" $ok \t"))
            assertNull(kind.error(ok))
            assertNotNull(kind.error(ok + "a"))
            assertEquals(ok + "a", kind.clean(ok + "a"))
            assertEquals(kind == TextField.BIO, kind.error(" \n\t ") == null)
        }
    }

    @Test fun linesAndMixedText() {
        val text = "موعد MOB2\nالساعة 10 👩🏽‍💻"
        for (kind in listOf(TextField.POST, TextField.MESSAGE, TextField.BIO)) {
            assertEquals(text, kind.clean("  $text \n"))
            assertNull(kind.error(text))
        }
        assertNotNull(TextField.NAME.error(text))
        assertNull(TextField.NAME.error(" زيد "))
        assertEquals(listOf(60, 300, 2000, 1000), TextField.entries.map { it.limit })
    }
}
