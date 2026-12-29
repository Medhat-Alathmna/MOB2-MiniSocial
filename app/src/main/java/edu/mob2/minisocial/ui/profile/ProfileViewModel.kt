package edu.mob2.minisocial.ui.profile

import android.content.ContentResolver
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import edu.mob2.minisocial.R
import edu.mob2.minisocial.data.*
import edu.mob2.minisocial.model.Avatar
import edu.mob2.minisocial.model.Profile
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow

data class ProfileState(
    val saved: Profile? = null,
    val image: Bitmap? = null,
    val preview: Bitmap? = null,
    val avatarPreview: Avatar? = null,
    val busy: Boolean = true,
    val message: Int = 0
) {
    val visibleAvatar: Avatar?
        get() = when {
            preview != null -> null
            avatarPreview != null -> avatarPreview
            image != null -> null
            else -> saved?.avatar ?: Avatar.FOX
        }
}

class ProfileViewModel : ViewModel() {
    private val session = Session.current()
    val email = session.account.email
    val state = MutableStateFlow(ProfileState())
    var name = ""
    var bio = ""
    private var replacement: ByteArray? = null

    init { load() }

    fun load(notice: Int = 0) {
        if (!session.active) return
        state.value = state.value.copy(busy = true, message = 0)
        viewModelScope.launch {
            try {
                val data = checkNotNull(ProfileRepository.complete(session.account.uid))
                if (!session.active) return@launch
                val bitmap = try {
                    data.photoDownloadUrl?.let { PhotoRepository.load(session, it) }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                if (!session.active) return@launch
                name = data.displayName
                bio = data.bio
                replacement = null
                val missingPhoto = data.photoDownloadUrl != null && bitmap == null
                state.value = ProfileState(data, if (missingPhoto) state.value.image else bitmap,
                    busy = false, message = if (missingPhoto) R.string.load_error else notice)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (session.active) state.value = state.value.copy(busy = false, message = R.string.load_error)
            }
        }
    }

    fun chooseAvatar(avatar: Avatar) {
        val before = state.value
        val saved = before.saved ?: return
        if (before.busy || !session.active) return
        replacement = null
        state.value = before.copy(
            preview = null, avatarPreview = avatar.takeUnless { it == saved.avatar }, message = 0
        )
    }

    fun select(resolver: ContentResolver, uri: Uri) {
        if (state.value.busy || !session.active) return
        state.value = state.value.copy(busy = true, message = 0)
        viewModelScope.launch {
            try {
                val (bytes, preview) = withContext(Dispatchers.IO) {
                    val bytes = ProfileImageProcessor.prepare(resolver, uri)
                    bytes to ProfileImageProcessor.decode(bytes)
                }
                if (!session.active) return@launch
                replacement = bytes
                state.value = state.value.copy(preview = preview, avatarPreview = null, busy = false)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                if (session.active) state.value = state.value.copy(busy = false, message = R.string.bad_photo)
            }
        }
    }

    fun discardPreview() {
        replacement = null
        state.value = state.value.copy(preview = null, avatarPreview = null, message = 0)
    }

    fun save() {
        val before = state.value
        val base = before.saved ?: return
        if (before.busy || !session.active) return
        val photo = replacement
        val edited = base.copy(
            displayName = name.trim(),
            bio = bio.trim(),
            avatar = if (photo == null) before.avatarPreview ?: base.avatar else null,
            photoDownloadUrl = if (before.avatarPreview == null) base.photoDownloadUrl else null
        )
        if (edited == base && photo == null) {
            state.value = before.copy(message = R.string.unchanged)
            return
        }
        state.value = before.copy(busy = true, message = 0)
        viewModelScope.launch {
            var uploaded: String? = null
            try {
                if (photo != null) uploaded = PhotoRepository.upload(session, photo)
                val proposed = edited.copy(photoDownloadUrl = uploaded ?: edited.photoDownloadUrl)
                val saved = try {
                    ProfileRepository.save(session, base, proposed)
                } catch (e: FirebaseFirestoreException) {
                    // A lost response must never cause removal of an adopted photo.
                    session.requireActive()
                    val confirmed = ProfileRepository.complete(session.account.uid)
                    if (confirmed != proposed.copy(revision = base.revision + 1)) throw e
                    confirmed
                }
                if (!session.active) return@launch
                name = saved.displayName
                bio = saved.bio
                replacement = null
                val image = if (saved.photoDownloadUrl != null) before.preview ?: before.image else null
                state.value = ProfileState(saved, image, busy = false, message = R.string.profile_saved)
                if (saved.photoDownloadUrl != base.photoDownloadUrl) cleanup(base.photoDownloadUrl)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!session.active) return@launch
                val conflict = e is ProfileRepository.Conflict
                val denied = e is FirebaseFirestoreException &&
                    e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
                if (conflict || denied) cleanup(uploaded)
                replacement = null
                if (conflict) load(R.string.conflict)
                else state.value = before.copy(preview = null, busy = false, message = R.string.write_error)
            }
        }
    }

    private suspend fun cleanup(url: String?) {
        if (session.active && url != null) {
            try {
                PhotoRepository.deleteIfUnused(session, url)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Cleanup is best effort. A reference we cannot verify stays intact.
            }
        }
    }

    override fun onCleared() {
        replacement = null
        state.value = ProfileState()
    }
}
