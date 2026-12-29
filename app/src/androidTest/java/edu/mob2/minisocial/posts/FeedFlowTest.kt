package edu.mob2.minisocial.posts

import edu.mob2.minisocial.FirebaseTestAccounts
import edu.mob2.minisocial.data.*
import edu.mob2.minisocial.model.FeedAnchor
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.CompletableDeferred
import edu.mob2.minisocial.ui.posts.FeedState
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test

class FeedFlowTest : FirebaseTestAccounts() {
    @Test fun automaticFeedAndAuthorSnapshot() = checkLocal {
        val uid = createUser()
        ProfileRepository.complete(uid, "Before")
        val session = Session.begin(edu.mob2.minisocial.model.Account(uid, email))
        val key = PostsRepository.key()
        val rows = coroutineScope {
            val subscribed = CompletableDeferred<Unit>()
            val observed = async {
                PostsRepository.observe().onEach { subscribed.complete(Unit) }
                    .first { items -> items.any { it.id == key } }
            }
            subscribed.await()
            PostsRepository.publish(session, key, "test")
            observed.await()
        }
        db.batch().update(db.document("displayNames/$uid"), "displayName", "After")
            .update(db.document("profiles/$uid"), "revision", 2).commit().await()
        val anchor = FeedAnchor.capture(rows.map { it.id }, 0, -30, false)
        assertEquals(2 to -30, anchor.resolve(listOf("later", "new") + rows.map { it.id }))
        assertEquals("Before", rows.single { it.id == key }.authorName)
        assertEquals("Before", db.document("posts/$key").get(Source.SERVER).await().getString("authorName"))
        assertTrue(FeedState(emptyList()).empty)
        assertFalse(FeedState(emptyList(), failed = true).empty)
    }
}
