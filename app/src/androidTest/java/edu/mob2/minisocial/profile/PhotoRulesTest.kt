package edu.mob2.minisocial.profile

import com.google.firebase.storage.StorageMetadata
import edu.mob2.minisocial.FirebaseTestAccounts
import edu.mob2.minisocial.data.ProfileRepository
import edu.mob2.minisocial.model.ProfilePhoto
import kotlinx.coroutines.tasks.await
import org.junit.Assert.*
import org.junit.Test

class PhotoRulesTest : FirebaseTestAccounts() {
    @Test fun privateBoundedCreateOnly() = checkLocal {
        val uid = createUser()
        ProfileRepository.complete(uid, "Lina")
        val bucket = storage.reference.bucket
        val url = ProfilePhoto.newUrl(bucket, uid)
        val file = storage.getReferenceFromUrl(url)
        val jpeg = StorageMetadata.Builder().setContentType("image/jpeg").build()
        val other = StorageMetadata.Builder().setContentType("text/plain").build()
        storageDenied { file.putBytes(byteArrayOf(1), other).await() }
        storageDenied { file.putBytes(byteArrayOf(), jpeg).await() }
        storageDenied { file.putBytes(ByteArray(ProfilePhoto.MAX + 1), jpeg).await() }
        file.putBytes(ByteArray(ProfilePhoto.MAX), jpeg).await()
        assertEquals(ProfilePhoto.MAX, file.getBytes(ProfilePhoto.MAX.toLong()).await().size)
        storageDenied { file.putBytes(byteArrayOf(2), jpeg).await() }
        storageDenied { file.parent!!.listAll().await() }
        firestoreDenied { db.document("profiles/$uid").update("revision", 2,
            "photoDownloadUrl", ProfilePhoto.newUrl(bucket, "another")).await() }
        createUser("other-$email")
        storageDenied { storage.getReferenceFromUrl(url).getBytes(ProfilePhoto.MAX.toLong()).await() }
        storageDenied { file.delete().await() }
        auth.signOut()
        storageDenied { file.getBytes(ProfilePhoto.MAX.toLong()).await() }
    }
}
