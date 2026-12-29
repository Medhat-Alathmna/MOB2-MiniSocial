package edu.mob2.minisocial.profile

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.matcher.ViewMatchers.*
import com.google.firebase.firestore.Source
import edu.mob2.minisocial.*
import edu.mob2.minisocial.data.ProfileRepository
import edu.mob2.minisocial.model.Avatar
import edu.mob2.minisocial.model.ProfilePhoto
import kotlinx.coroutines.tasks.await
import org.junit.Assert.*
import org.junit.Test

class AvatarTest : FirebaseTestAccounts() {
    @Test fun avatarIsPrivateAndRestrictedToBuiltInChoices() = checkLocal {
        val uid = createUser()
        ProfileRepository.complete(uid, "Nora")
        val profile = db.document("profiles/$uid")
        val publicName = db.document("displayNames/$uid")
        val original = profile.get(Source.SERVER).await()
        assertNull(original.getString("avatarId"))
        firestoreDenied { profile.update("avatarId", "cat").await() }
        firestoreDenied { profile.update("avatarId", "other", "revision", 2).await() }
        firestoreDenied { profile.update("avatarId", "https://example.org", "revision", 2).await() }
        firestoreDenied { profile.update("avatarId", 1, "revision", 2).await() }
        firestoreDenied { publicName.update("avatarId", "cat").await() }
        profile.update("avatarId", "cat", "revision", 2).await()
        firestoreDenied { profile.update("avatarId", "cat", "revision", 3).await() }
        firestoreDenied {
            profile.update("revision", 3, "photoDownloadUrl",
                ProfilePhoto.newUrl(storage.reference.bucket, uid)).await()
        }
        createUser("other-$email")
        assertEquals(mapOf("displayName" to "Nora"), publicName.get(Source.SERVER).await().data)
        firestoreDenied { profile.get(Source.SERVER).await() }
        firestoreDenied { profile.update("avatarId", "bear", "revision", 3).await() }
    }

    @Test fun everyBuiltInAvatarRoundTripsByStableId() = checkLocal {
        val uid = createUser()
        ProfileRepository.complete(uid, "Nora")
        val profile = db.document("profiles/$uid")
        for ((index, avatar) in Avatar.entries.withIndex()) {
            profile.update("avatarId", avatar.id, "revision", index + 2).await()
            assertEquals(avatar, ProfileRepository.complete(uid)?.avatar)
        }
    }

    @Test fun previewDiscardAndSaveAcrossSessions() = checkLocal {
        val uid = createUser()
        ProfileRepository.complete(uid, "Nora")
        val profile = db.document("profiles/$uid")
        ActivityScenario.launch(MainActivity::class.java).use { screen ->
            tap("Profile")
            waitFor(withContentDescription("Fox avatar"))
            tap("Change avatar")
            tap("Cancel")
            waitFor(withContentDescription("Fox avatar"))
            tap("Change avatar")
            visible(withContentDescription("Panda avatar")).perform(click())
            waitFor(withText(R.string.preview))
            screen.recreate()
            waitFor(withContentDescription("Panda avatar"))
            tap("Discard preview")
            waitFor(withContentDescription("Fox avatar"))
            assertNull(profile.get(Source.SERVER).await().getString("avatarId"))
            tap("Change avatar")
            visible(withContentDescription("Frog avatar")).perform(click())
            onView(withId(R.id.save)).perform(scrollTo(), click())
            waitFor(withText(R.string.profile_saved))
            val saved = profile.get(Source.SERVER).await()
            assertEquals("frog", saved.getString("avatarId"))
            assertEquals(2L, saved.getLong("revision"))
            assertNull(saved.getString("photoDownloadUrl"))
            onView(withId(R.id.logout)).perform(scrollTo(), click())
            waitFor(withId(R.id.email))
            type(R.id.email, email)
            type(R.id.password, password)
            tap("Log in")
            tap("Profile")
            waitFor(withContentDescription("Frog avatar"))
            type(R.id.bio, "Student")
            onView(withId(R.id.save)).perform(scrollTo(), click())
            waitFor(withText(R.string.profile_saved))
            assertEquals("frog", profile.get(Source.SERVER).await().getString("avatarId"))
        }
    }
}
