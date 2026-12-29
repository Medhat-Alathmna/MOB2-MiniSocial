package edu.mob2.minisocial.chat

import edu.mob2.minisocial.FirebaseTestAccounts
import edu.mob2.minisocial.data.*
import edu.mob2.minisocial.model.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.tasks.await
import org.junit.Assert.*
import org.junit.Test

class ChatFlowTest : FirebaseTestAccounts() {
    @Test fun sharedHistoryDirectionAndRecovery() = checkLocal {
        val one = createUser()
        withTimeout(16000) { ChatRepository.connection().first { it } }
        val changes = Channel<String?>(Channel.UNLIMITED)
        val sub = ProfileRepository.observeName(one) { changes.trySend(it) }
        assertNull(changes.receive())
        sub.remove()
        ProfileRepository.complete(one, "Sam")
        val retry = ProfileRepository.observeName(one) { changes.trySend(it) }
        assertEquals("Sam", changes.receive())
        db.batch().update(db.document("displayNames/$one"), "displayName", "Alex")
            .update(db.document("profiles/$one"), "revision", 2).commit().await()
        assertEquals("Alex", changes.receive())
        retry.remove()
        db.batch().update(db.document("displayNames/$one"), "displayName", "Sam")
            .update(db.document("profiles/$one"), "revision", 3).commit().await()
        val room = realtime.getReference("messages")
        val keys = (1..2).map {
            val child = room.push()
            child.setValue(message(one, "Hello $it")).await()
            child.key!!
        }
        val two = createUser("second-$email")
        ProfileRepository.complete(two, "Sam")
        val reply = room.push()
        reply.setValue(message(two, "Reply")).await()
        val three = createUser("third-$email")
        ProfileRepository.complete(three, "Pat")
        val rows = ChatRepository.history().first { list -> list.any { it.id == reply.key } }
        val old = rows.filter { it.id in keys }
        assertEquals(2, old.size)
        assertTrue(old.all { it.present(one, null, NameResult.Unavailable).outgoing })
        assertTrue(old.none { it.present(two, null, NameResult.Found("Sam")).outgoing })
        assertTrue(old.all { it.present(three, null, NameResult.Unavailable).retry })
        assertEquals(listOf("Alex","Alex"), old.map {
            it.present(three, null, NameResult.Found("Alex")).label
        })
    }
}
