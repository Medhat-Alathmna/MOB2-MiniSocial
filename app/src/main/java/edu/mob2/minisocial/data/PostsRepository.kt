package edu.mob2.minisocial.data

import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import edu.mob2.minisocial.model.Post
import edu.mob2.minisocial.model.TextField
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

object PostsRepository {
    private val db get() = FirebaseFirestore.getInstance()
    private val posts get() = db.collection("posts")
    fun key() = posts.document().id

    suspend fun publish(session: Session, key: String, text: String): Boolean? {
        session.requireActive()
        require(TextField.POST.error(text) == null)
        val uid = session.account.uid
        val ref = posts.document(key)
        return try {
            db.runTransaction { tx ->
                session.requireActive()
                val previous = tx.get(ref)
                val label = tx.get(db.document("displayNames/$uid"))
                if (previous.exists()) {
                    previous.getString("authorId") == uid && previous.getString("text") == text
                } else {
                    tx.set(ref, mapOf("authorId" to uid, "text" to text,
                        "authorName" to checkNotNull(label.getString("displayName")),
                        "createdAt" to FieldValue.serverTimestamp()))
                    true
                }
            }.await()
        } catch (e: FirebaseFirestoreException) {
            if (e.code in setOf(FirebaseFirestoreException.Code.PERMISSION_DENIED,
                    FirebaseFirestoreException.Code.INVALID_ARGUMENT)) false
            else verify(session, key, text)
        }
    }

    suspend fun verify(session: Session, key: String, text: String): Boolean? {
        session.requireActive()
        val doc = try { posts.document(key).get(Source.SERVER).await() }
            catch (_: FirebaseFirestoreException) { return null }
        if (doc.metadata.hasPendingWrites() || doc.metadata.isFromCache) return null
        return doc.exists() && doc.getString("authorId") == session.account.uid &&
            doc.getString("text") == text && doc.getTimestamp("createdAt") != null
    }

    fun observe() = callbackFlow<List<Post>> {
        val registration = posts.orderBy("createdAt", Query.Direction.DESCENDING)
            .orderBy(FieldPath.documentId(), Query.Direction.DESCENDING)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) close(error)
                else if (snapshot != null && !snapshot.metadata.isFromCache) {
                    val rows = snapshot.documents.filterNot { it.metadata.hasPendingWrites() }.mapNotNull {
                        Post(it.id, it.getString("authorId") ?: return@mapNotNull null,
                            it.getString("authorName") ?: return@mapNotNull null,
                            it.getString("text") ?: return@mapNotNull null,
                            it.getTimestamp("createdAt") ?: return@mapNotNull null)
                    }
                    if (rows.isNotEmpty() || !snapshot.metadata.hasPendingWrites()) trySend(rows)
                }
            }
        awaitClose { registration.remove() }
    }
}
