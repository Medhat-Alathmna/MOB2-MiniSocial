package edu.mob2.minisocial.model

import org.junit.Assert.*
import org.junit.Test

class DraftTest {
    @Test fun offlineDoesNotAllocateOrReplay() {
        val draft = Draft(TextField.POST)
        draft.edit("first")
        assertNull(draft.start(false) { error("No key offline") })
        draft.edit("edited")
        assertNull(draft.state.value.pending)
        val attempt = draft.start(true) { "only" }!!
        assertEquals("edited", attempt.text)
        assertNull(draft.start(true) { error("Duplicate") })
        draft.finish(attempt, true)
        assertEquals("", draft.state.value.text)
    }

    @Test fun staleResultsNeverEraseEdits() {
        for (success in listOf(false, true)) {
            val d = Draft(TextField.MESSAGE)
            d.edit("old")
            val old = d.start(true) { "1" }!!
            d.edit("new")
            d.finish(old, success)
            assertEquals("new", d.state.value.text)
            val latest = d.start(true) { "2" }!!
            d.finish(old, true)
            assertEquals(latest, d.state.value.pending)
            d.edit("another")
            d.edit("new")
            d.finish(latest, true)
            assertEquals("new", d.state.value.text)
        }
    }
}
