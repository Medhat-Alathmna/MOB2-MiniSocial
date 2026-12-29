package edu.mob2.minisocial.chat

import edu.mob2.minisocial.FirebaseTestAccounts
import edu.mob2.minisocial.model.*
import org.junit.Assert.*
import org.junit.Test
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.matcher.ViewMatchers.*
import edu.mob2.minisocial.*
import edu.mob2.minisocial.data.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.produceIn
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeout

class ChatConnectionTest : FirebaseTestAccounts() {
    @Test fun rotateOfflineAndSignOut() = checkLocal {
        val id = createUser()
        ProfileRepository.complete(id, "Taylor")
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            tap("Chat")
            waitFor(withId(R.id.messageText))
            type(R.id.messageText, "private draft")
            scenario.recreate()
            waitFor(withText("private draft"))
            val old = Session.current()
            realtime.goOffline()
            try {
                assertFalse(ChatRepository.connection().first())
                tap("Send")
                waitFor(withText(R.string.offline))
                realtime.goOnline()
                withTimeout(12000) { ChatRepository.connection().first { it } }
                tap("Profile")
                tap("Logout")
                waitFor(withId(R.id.email))
                assertFalse(old.active)
            } finally {
                realtime.goOnline()
            }
        }
    }

    @Test fun disconnectImmediatelyAfterDecision() = checkLocal {
        val uid = createUser()
        ProfileRepository.complete(uid, "Sam")
        val session = Session.begin(Account(uid, email))
        val d = Draft(TextField.MESSAGE)
        d.edit("before interruption")
        withTimeout(12000) { ChatRepository.connection().first { it } }
        coroutineScope {
            val live = ChatRepository.history().produceIn(this)
            // Keep the room subscribed, as the open screen does, before cutting the connection.
            withTimeout(11000) { live.receive() }
            val request = d.start(true, ChatRepository::key)!!
            realtime.goOffline()
            try {
                withTimeout(6000) { ChatRepository.connection().first { !it } }
                val ack = async(start = CoroutineStart.UNDISPATCHED) {
                    ChatRepository.send(session, request)
                    d.finish(request, true)
                }
                val echo = withTimeout(10000) { live.receive() }
                assertFalse(ack.isCompleted)
                assertTrue(echo.single { it.id == request.key }.present(uid, d.state.value.pending, null).pending)
                assertNull(d.start(true, ChatRepository::key))
                d.edit("next")
                realtime.goOnline()
                withTimeout(14000) { ack.await() }
                assertEquals("next", d.state.value.text)
                assertEquals(1, ChatRepository.history().first().count { it.id == request.key })
            } finally {
                realtime.goOnline()
                live.cancel()
            }
        }
    }

    @Test fun echoDoesNotConfirmOrEraseDraft() {
        val draft = Draft(TextField.MESSAGE)
        draft.edit("once")
        assertNull(draft.start(false) { "not allocated" })
        val attempt = draft.start(true) { "key" }!!
        assertNull(draft.start(true) { error("duplicate") })
        val row = Message("key", "a", "once", 1)
        assertTrue(row.present("a", attempt, NameResult.Found("Someone")).pending)
        draft.edit("next")
        draft.finish(attempt, true)
        assertEquals("next", draft.state.value.text)
        assertFalse(row.present("a", draft.state.value.pending, NameResult.Found("Someone")).pending)
        val retry = draft.start(true) { "2" }!!
        draft.edit("after")
        draft.finish(retry, false)
        assertEquals("after", draft.state.value.text)
        assertTrue(Draft(TextField.MESSAGE).state.value.text.isEmpty())
    }
}
