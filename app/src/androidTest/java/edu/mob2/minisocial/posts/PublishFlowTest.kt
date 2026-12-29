package edu.mob2.minisocial.posts

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.matcher.ViewMatchers.*
import com.google.firebase.firestore.Source
import edu.mob2.minisocial.*
import edu.mob2.minisocial.data.ProfileRepository
import edu.mob2.minisocial.model.*
import kotlinx.coroutines.tasks.await
import org.junit.Assert.*
import org.junit.Test

class PublishFlowTest : FirebaseTestAccounts() {
    @Test fun manualRetryAndRepeatedClicks() = checkLocal {
        val d = Draft(TextField.POST)
        d.edit("first")
        assertNull(d.start(false) { error("Unexpected request") })
        d.edit("two\nlines")
        val request = d.start(true) { "a" }!!
        assertNull(d.start(true) { "b" })
        d.edit("new text")
        d.finish(request, false)
        assertEquals("new text", d.state.value.text)
        val uid = createUser()
        ProfileRepository.complete(uid, "Lina")
        ActivityScenario.launch(MainActivity::class.java).use { activity ->
            tap("Add Post")
            type(R.id.postText, "two\nlines")
            activity.recreate()
            waitFor(withText("two\nlines"))
            tap("Publish")
            waitFor(withText("Post published"))
            val posts = db.collection("posts").whereEqualTo("authorId", uid).get(Source.SERVER).await()
            assertEquals(1, posts.size())
        }
    }
}
