package edu.mob2.minisocial.profile

import edu.mob2.minisocial.FirebaseTestAccounts
import edu.mob2.minisocial.data.*
import edu.mob2.minisocial.model.*
import org.junit.Assert.*
import org.junit.Test
import android.graphics.Bitmap
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.tasks.await

class ProfileSaveTest : FirebaseTestAccounts() {
    @Test fun verifyReferenceAfterLostResponse() = checkLocal {
        val uid = createUser()
        val first = ProfileRepository.complete(uid, "Sam")!!
        val session = Session.begin(Account(uid, email))
        val bytes = ByteArrayOutputStream().apply {
            Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
                .compress(Bitmap.CompressFormat.JPEG, 90, this)
        }.toByteArray()
        val actual = PhotoRepository.upload(session, bytes)
        ProfileRepository.save(session, first, first.copy(photoDownloadUrl = actual))
        // Discard the response and try cleanup without knowing which photo won.
        PhotoRepository.deleteIfUnused(session, actual)
        assertEquals(8, PhotoRepository.load(session, actual).width)
        val rejected = PhotoRepository.upload(session, bytes)
        firestoreDenied {
            db.document("profiles/$uid").update("photoDownloadUrl", rejected, "revision", 20).await()
        }
        PhotoRepository.deleteIfUnused(session, rejected)
        assertEquals(actual, ProfileRepository.complete(uid)?.photoDownloadUrl)
        assertEquals(8, PhotoRepository.load(session, actual).height)
    }

    @Test fun optimisticUpdatesAndOldSession() = checkLocal {
        val uid = createUser()
        val session = Session.begin(Account(uid, email))
        val base = ProfileRepository.complete(uid, "First")!!
        val renamed = ProfileRepository.save(session, base, base.copy(displayName = "Next"))
        assertEquals(2, renamed.revision)
        val bio = ProfileRepository.save(session, renamed, renamed.copy(bio = "Hello"))
        assertEquals(3, bio.revision)
        assertEquals(bio, ProfileRepository.save(session, bio, bio))
        val url = ProfilePhoto.newUrl(storage.reference.bucket, uid)
        val photo = ProfileRepository.save(session, bio, bio.copy(photoDownloadUrl = url))
        assertEquals(4, photo.revision)
        val all = ProfileRepository.save(session, photo, photo.copy(bio = "", displayName = "Last"))
        assertEquals(5, all.revision)
        assertTrue(runCatching { ProfileRepository.save(session, bio, bio.copy(bio = "stale")) }.isFailure)
        assertEquals(all, ProfileRepository.complete(uid))
        assertEquals(url, all.photoDownloadUrl)
        AuthRepository.logout()
        assertFalse(session.active)
        assertTrue(runCatching { ProfileRepository.save(session, all, base) }.isFailure)
    }
}
