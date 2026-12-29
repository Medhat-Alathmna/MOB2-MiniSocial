package edu.mob2.minisocial.data

import com.google.firebase.database.*
import edu.mob2.minisocial.MiniSocialApp
import edu.mob2.minisocial.model.*
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

object ChatRepository {
    private val db get() = MiniSocialApp.database
    private val room get() = db.getReference("messages")

    private fun Query.changes() = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) { trySend(snapshot) }
            override fun onCancelled(error: DatabaseError) { close(error.toException()) }
        }
        addValueEventListener(listener)
        awaitClose { removeEventListener(listener) }
    }

    fun connection() = db.getReference(".info/connected").changes().map { it.value == true }

    fun history() = room.orderByChild("sentAt").changes().map { snapshot ->
        snapshot.children.mapNotNull { node ->
            Message(node.key ?: return@mapNotNull null,
                node.child("senderId").value as? String ?: return@mapNotNull null,
                node.child("text").value as? String ?: return@mapNotNull null,
                (node.child("sentAt").value as? Number)?.toLong() ?: return@mapNotNull null)
        }.sortedWith(compareBy({ it.sentAt }, { it.id }))
    }

    fun key() = checkNotNull(room.push().key)

    suspend fun send(session: Session, attempt: Submission) {
        session.requireActive()
        require(TextField.MESSAGE.error(attempt.text) == null)
        // Only completion of this write acknowledges the optimistic local event.
        room.child(attempt.key).setValue(mapOf(
            "senderId" to session.account.uid,
            "text" to attempt.text,
            "sentAt" to ServerValue.TIMESTAMP
        )).await()
    }
}
