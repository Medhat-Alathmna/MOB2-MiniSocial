package edu.mob2.minisocial.ui.posts

import android.os.Bundle
import android.view.View
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import edu.mob2.minisocial.R
import edu.mob2.minisocial.data.isOnline
import edu.mob2.minisocial.databinding.FragmentAddPostBinding
import edu.mob2.minisocial.model.TextField
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class AddPostFragment : Fragment(R.layout.fragment_add_post) {
    private val model by viewModels<AddPostViewModel>()
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentAddPostBinding.bind(view)
        b.postText.setText(model.draft.state.value.text)
        b.postText.doAfterTextChanged { model.draft.edit(it.toString()) }
        b.publish.setOnClickListener {
            val error = TextField.POST.error(b.postText.text.toString())
            val online = requireContext().isOnline()
            when {
                error != null && !model.uncertain.value -> b.postText.error = error
                !online -> b.status.setText(R.string.offline)
                else -> model.publish(online)
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                combine(model.draft.state, model.uncertain) { editor, unknown -> editor to unknown }
                    .collect { (s, unknown) ->
                        if (b.postText.text.toString() != s.text) b.postText.setText(s.text)
                        b.count.text = getString(R.string.post_count, s.text.trim().length)
                        b.publish.isEnabled = s.pending == null || unknown
                        b.publish.setText(if (unknown) R.string.verify_post else R.string.publish)
                        b.status.text = when {
                            unknown -> getString(R.string.post_wait)
                            s.pending != null -> getString(R.string.saving)
                            s.result == true -> getString(R.string.post_success)
                            s.result == false -> getString(R.string.write_error)
                            else -> ""
                        }
                    }
            }
        }
    }

    override fun onPause() {
        model.draft.dismiss()
        super.onPause()
    }
}
