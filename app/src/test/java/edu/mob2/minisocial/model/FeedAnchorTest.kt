package edu.mob2.minisocial.model

import org.junit.Assert.*
import org.junit.Test

class FeedAnchorTest {
    @Test fun prependKeepsReadingLine() {
        val old = listOf("d", "c", "b", "a")
        val snapshot = FeedAnchor.capture(old, 2, -71, false)
        assertEquals(4 to -71, snapshot.resolve(listOf("f", "e") + old))
        assertEquals(5 to -71, snapshot.resolve(listOf("g", "f", "e") + old))
        assertEquals(0 to 0, FeedAnchor.capture(old, 0, 0, true).resolve(listOf("e") + old))
        assertNull(snapshot.resolve(emptyList()))
    }
}
