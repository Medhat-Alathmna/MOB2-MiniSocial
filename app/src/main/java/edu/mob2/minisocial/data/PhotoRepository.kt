package edu.mob2.minisocial.data

import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.storage.UploadTask
import edu.mob2.minisocial.model.ProfilePhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object PhotoRepository {
    private val storage get() = FirebaseStorage.getInstance()
    private var uploadTask: UploadTask? = null

    fun cancel() { uploadTask?.cancel() }

    private fun ref(session: Session, url: String): com.google.firebase.storage.StorageReference {
        session.requireActive()
        require(ProfilePhoto.valid(url, storage.reference.bucket, session.account.uid))
        return storage.getReferenceFromUrl(url)
    }

    suspend fun load(session: Session, url: String) = withContext(Dispatchers.IO) {
        val data = ref(session, url).getBytes(ProfilePhoto.MAX.toLong()).await()
        session.requireActive()
        ProfileImageProcessor.decode(data)
    }

    suspend fun upload(session: Session, bytes: ByteArray): String {
        require(bytes.size in 1..ProfilePhoto.MAX)
        val url = ProfilePhoto.newUrl(storage.reference.bucket, session.account.uid)
        val meta = StorageMetadata.Builder().setContentType("image/jpeg").build()
        val task = ref(session, url).putBytes(bytes, meta)
        uploadTask = task
        try {
            task.await()
            session.requireActive()
            load(session, url).recycle()
            return url
        } finally {
            if (task === uploadTask) uploadTask = null
        }
    }

    suspend fun deleteIfUnused(session: Session, url: String) {
        session.requireActive()
        val saved = ProfileRepository.complete(session.account.uid) ?: return
        if (saved.photoDownloadUrl != url) ref(session, url).delete().await()
    }
}
