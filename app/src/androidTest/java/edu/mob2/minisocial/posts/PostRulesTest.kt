package edu.mob2.minisocial.posts

import com.google.firebase.firestore.FieldValue
import edu.mob2.minisocial.FirebaseTestAccounts
import edu.mob2.minisocial.data.ProfileRepository
import kotlinx.coroutines.tasks.await
import org.junit.Test

class PostRulesTest : FirebaseTestAccounts() {
    @Test fun onlyOwnNewTextWithCurrentName() = checkLocal {
        val uid = createUser()
        ProfileRepository.complete(uid, "Rae")
        val posts = db.collection("posts")
        val data = mapOf("authorId" to uid, "authorName" to "Rae",
            "createdAt" to FieldValue.serverTimestamp(), "text" to "Hello")
        for (wrong in listOf("authorId" to "other", "authorName" to "Alex", "createdAt" to 0L,
            "image" to "x", "text" to "  ", "text" to "x".repeat(2001))) {
            firestoreDenied { posts.document().set(data + wrong).await() }
        }
        val doc = posts.document()
        doc.set(data).await()
        firestoreDenied { doc.update("text", "replacement").await() }
        firestoreDenied { doc.delete().await() }
    }
}
