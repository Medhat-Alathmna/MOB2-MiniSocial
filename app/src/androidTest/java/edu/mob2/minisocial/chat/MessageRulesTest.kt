package edu.mob2.minisocial.chat

import edu.mob2.minisocial.FirebaseTestAccounts
import kotlinx.coroutines.tasks.await
import org.junit.Assert.*
import org.junit.Test

class MessageRulesTest : FirebaseTestAccounts() {
    @Test fun appendOnly() = checkLocal {
        val uid = createUser()
        val room = realtime.getReference("messages")
        val item = room.push()
        val data = message(uid)
        for (wrong in listOf("senderId" to "another", "text" to "   ", "text" to "M".repeat(1001),
                "sentAt" to 2L, "extra" to true)) {
            databaseDenied { item.setValue(data + wrong).await() }
        }
        item.setValue(data).await()
        assertEquals(uid, item.get().await().child("senderId").value)
        databaseDenied { item.setValue(data).await() }
        databaseDenied { item.removeValue().await() }
    }
}
