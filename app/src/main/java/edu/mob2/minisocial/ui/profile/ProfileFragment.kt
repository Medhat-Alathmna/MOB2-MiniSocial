package edu.mob2.minisocial.ui.profile

import android.os.Bundle
import android.view.View
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import edu.mob2.minisocial.BuildConfig
import edu.mob2.minisocial.R
import edu.mob2.minisocial.data.isOnline
import edu.mob2.minisocial.databinding.FragmentProfileBinding
import edu.mob2.minisocial.model.TextField
import edu.mob2.minisocial.ui.auth.SessionViewModel
import kotlinx.coroutines.launch

class ProfileFragment : Fragment(R.layout.fragment_profile) {
    private val session by activityViewModels<SessionViewModel>()
    private val model by viewModels<ProfileViewModel>()
    private val picker = registerForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) model.select(requireContext().applicationContext.contentResolver, uri)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentProfileBinding.bind(view)
        b.logout.setOnClickListener { session.logout() }
        b.retry.setOnClickListener { model.load() }
        b.chooseAvatar.setOnClickListener {
            AvatarDialog().show(childFragmentManager, "avatar")
        }
        b.choosePhoto.isVisible = BuildConfig.PHOTO_UPLOADS
        b.choosePhoto.setOnClickListener { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
        b.discard.setOnClickListener { model.discardPreview() }
        b.emailAddress.text = model.email
        b.name.doAfterTextChanged { model.name = it.toString() }
        b.bio.doAfterTextChanged { model.bio = it.toString() }
        b.save.setOnClickListener {
            val nameError = TextField.NAME.error(model.name)
            val bioError = TextField.BIO.error(model.bio)
            when {
                nameError != null -> b.name.error = nameError
                bioError != null -> b.bio.error = bioError
                !requireContext().isOnline() -> {
                    b.status.isVisible = true
                    b.status.setText(R.string.offline)
                }
                else -> model.save()
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            model.state.collect { state ->
                b.progress.isVisible = state.busy
                b.retry.isVisible = !state.busy && state.message == R.string.load_error
                b.status.isVisible = state.message != 0
                if (state.message != 0) b.status.setText(state.message)
                b.details.isVisible = state.saved != null
                val avatar = state.visibleAvatar
                if (avatar != null) {
                    b.portrait.setImageResource(avatar.icon)
                    b.portrait.contentDescription = requireContext().avatarLabel(avatar)
                } else {
                    b.portrait.setImageBitmap(state.preview ?: state.image)
                    b.portrait.contentDescription = getString(R.string.image_desc)
                }
                val preview = state.preview != null || state.avatarPreview != null
                val noPhoto = BuildConfig.PHOTO_UPLOADS && state.saved?.avatar == null && state.image == null
                b.photoStatus.isVisible = preview || noPhoto
                b.photoStatus.setText(if (preview) R.string.preview else R.string.no_photo)
                b.discard.isVisible = preview
                if (b.name.text.toString() != model.name) b.name.setText(model.name)
                if (b.bio.text.toString() != model.bio) b.bio.setText(model.bio)
                listOf(b.save, b.name, b.bio, b.chooseAvatar, b.choosePhoto, b.discard).forEach { it.isEnabled = !state.busy }
            }
        }
    }
}
