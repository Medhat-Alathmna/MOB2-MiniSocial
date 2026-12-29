package edu.mob2.minisocial.profile

import android.graphics.Bitmap
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.matcher.ViewMatchers.*
import edu.mob2.minisocial.*
import edu.mob2.minisocial.data.*
import edu.mob2.minisocial.model.*
import java.io.ByteArrayOutputStream
import org.junit.Assert.*
import org.junit.Test
import kotlinx.coroutines.tasks.await
import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist

class ProfileFlowTest : FirebaseTestAccounts() {
    @Test @SdkSuppress(minSdkVersion = 26)
    fun cancellationAndAccountSwitch() = checkLocal {
        val uid = createUser()
        val base = ProfileRepository.complete(uid, "First")!!
        ActivityScenario.launch(MainActivity::class.java).use {
            tap("Profile")
            waitFor(withText("No photo yet"))
            val runner = InstrumentationRegistry.getInstrumentation()
            val cancel = object : Instrumentation.ActivityMonitor() {
                override fun onStartActivity(intent: Intent) =
                    Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null)
            }
            runner.addMonitor(cancel)
            try { tap("Change photo") } finally { runner.removeMonitor(cancel) }
            assertEquals(base, ProfileRepository.complete(uid))
            type(R.id.name, "Edited")
            type(R.id.bio, "Private biography")
            onView(withId(R.id.save)).perform(scrollTo(), click())
            waitFor(withText(R.string.profile_saved))
            onView(withId(R.id.logout)).perform(scrollTo(), click())
            waitFor(withId(R.id.email))
            tap("Create account")
            type(R.id.displayName, "Second")
            type(R.id.email, "second-$email")
            type(R.id.password, password)
            tap("Sign up")
            tap("Profile")
            waitFor(withText("Second"))
            onView(withText("Private biography")).check(doesNotExist())
        }
    }

    @Test fun failedPhotoDoesNotReplaceProfileOrBlockLogout() = checkLocal {
        val uid = createUser()
        val first = ProfileRepository.complete(uid, "Sam")!!
        val session = Session.begin(Account(uid, email))
        val invalid = storage.getReferenceFromUrl(ProfilePhoto.newUrl(storage.reference.bucket, uid))
        val badType = com.google.firebase.storage.StorageMetadata.Builder()
            .setContentType("image/png").build()
        storageDenied { invalid.putBytes(byteArrayOf(1), badType).await() }
        assertEquals(first, ProfileRepository.complete(uid))
        val unavailable = ProfilePhoto.newUrl(storage.reference.bucket, uid)
        ProfileRepository.save(session, first, first.copy(photoDownloadUrl = unavailable))
        ActivityScenario.launch(MainActivity::class.java).use {
            tap("Profile")
            waitFor(withText(R.string.load_error))
            tap("Logout")
            waitFor(withId(R.id.email))
        }
    }

    @Test fun resizeDecodeAndReplace() = checkLocal {
        val uid = createUser()
        val initial = ProfileRepository.complete(uid, "Sam")!!
        val session = Session.begin(Account(uid, email))
        val raw = ByteArrayOutputStream()
        Bitmap.createBitmap(2048, 1024, Bitmap.Config.ARGB_8888)
            .compress(Bitmap.CompressFormat.PNG, 100, raw)
        val photo = ProfileImageProcessor.process(raw.toByteArray())
        assertEquals(1024, ProfileImageProcessor.decode(photo).width)
        assertTrue(photo.size <= ProfilePhoto.MAX)
        assertTrue(runCatching { ProfileImageProcessor.process(byteArrayOf(0)) }.isFailure)
        val first = PhotoRepository.upload(session, photo)
        val saved = ProfileRepository.save(session, initial, initial.copy(photoDownloadUrl = first))
        raw.reset()
        Bitmap.createBitmap(320, 240, Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.BLUE)
            compress(Bitmap.CompressFormat.PNG, 100, raw)
            recycle()
        }
        val replacement = ProfileImageProcessor.process(raw.toByteArray())
        val second = PhotoRepository.upload(session, replacement)
        assertNotEquals(first, second)
        val last = ProfileRepository.save(session, saved, saved.copy(photoDownloadUrl = second))
        AuthRepository.logout()
        val other = createUser("other-$email")
        val otherProfile = ProfileRepository.complete(other, "Other")!!
        assertNull(otherProfile.photoDownloadUrl)
        storageDenied { storage.getReferenceFromUrl(second).getBytes(ProfilePhoto.MAX.toLong()).await() }
        AuthRepository.logout()
        AuthRepository.authenticate(email, password, false)
        val restored = Session.begin(AuthRepository.restore())
        val current = ProfileRepository.complete(uid)!!
        assertEquals(last, current)
        val link = requireNotNull(current.photoDownloadUrl)
        assertArrayEquals(replacement, storage.getReferenceFromUrl(link).getBytes(ProfilePhoto.MAX.toLong()).await())
        val downloaded = PhotoRepository.load(restored, link)
        assertEquals(320, downloaded.width)
        assertEquals(240, downloaded.height)
        downloaded.recycle()
        ActivityScenario.launch(MainActivity::class.java).use {
            tap("Profile")
            waitFor(withText("Logout"))
            waitFor(withText(email))
        }
    }
}
