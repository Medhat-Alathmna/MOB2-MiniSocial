package edu.mob2.minisocial.model

import org.junit.Assert.*
import org.junit.Test

class MessageTest {
    @Test fun identityAndDeliveryAreIndependentOfNames() {
        val row = Message("a", "one", "test", 5)
        val name = NameResult.Found("Sam")
        val pending = Submission("a", "test", 1)
        assertTrue(row.present("one", pending, name).pending)
        assertFalse(row.present("two", null, name).outgoing)
        assertFalse(row.present("one", null, name).pending)
        assertTrue(row.present("two", null, NameResult.Unavailable).retry)
        assertFalse(row.present("two", null, name).retry)
    }
}
