package edu.mob2.minisocial.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import edu.mob2.minisocial.model.Avatar
import edu.mob2.minisocial.model.Profile
import edu.mob2.minisocial.model.TextField
import kotlinx.coroutines.tasks.await

object ProfileRepository {
    private val db get() = FirebaseFirestore.getInstance()
    private fun name(uid: String) = db.document("displayNames/$uid")
    private fun profile(uid: String) = db.document("profiles/$uid")

    fun observeName(uid: String, result: (String?) -> Unit) =
        name(uid).addSnapshotListener { snapshot, _ -> result(snapshot?.getString("displayName")) }

    private fun read(label: DocumentSnapshot, doc: DocumentSnapshot) = Profile(
        checkNotNull(label.getString("displayName")),
        checkNotNull(doc.getString("bio")),
        doc.getString("photoDownloadUrl"),
        checkNotNull(doc.getLong("revision")).toInt(),
        Avatar.fromId(doc.getString("avatarId"))
    )

    class Conflict : Exception()

    suspend fun save(session: Session, original: Profile, edited: Profile): Profile {
        session.requireActive()
        require(TextField.NAME.error(edited.displayName) == null && TextField.BIO.error(edited.bio) == null)
        require(edited.avatar == null || edited.photoDownloadUrl == null)
        if (original == edited) return original
        val uid = session.account.uid
        val next = edited.copy(revision = original.revision + 1)
        val result = db.runTransaction { tx ->
            session.requireActive()
            val current = read(tx.get(name(uid)), tx.get(profile(uid)))
            if (current.revision != original.revision) return@runTransaction false
            if (current.displayName != edited.displayName) {
                tx.update(name(uid), "displayName", edited.displayName)
            }
            tx.set(profile(uid), mapOf("bio" to next.bio,
                "photoDownloadUrl" to next.photoDownloadUrl, "avatarId" to next.avatar?.id,
                "revision" to next.revision))
            true
        }.await()
        if (!result) throw Conflict()
        return next
    }

    suspend fun complete(uid: String, proposed: String? = null): Profile? =
        db.runTransaction { tx ->
            check(uid == FirebaseAuth.getInstance().currentUser?.uid)
            val label = tx.get(name(uid))
            val doc = tx.get(profile(uid))
            if (label.exists() && doc.exists()) return@runTransaction read(label, doc)
            val text = label.getString("displayName") ?: proposed ?: return@runTransaction null
            if (!label.exists()) tx.set(name(uid), mapOf("displayName" to text))
            if (!doc.exists()) tx.set(profile(uid), mapOf(
                "bio" to "", "revision" to 1, "photoDownloadUrl" to null
            ))
            Profile(text, doc.getString("bio").orEmpty(), doc.getString("photoDownloadUrl"),
                doc.getLong("revision")?.toInt() ?: 1, Avatar.fromId(doc.getString("avatarId")))
        }.await()
}
