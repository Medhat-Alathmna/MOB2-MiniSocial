package edu.mob2.minisocial.ui.chat

import android.os.Bundle
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import edu.mob2.minisocial.R
import edu.mob2.minisocial.data.isOnline
import edu.mob2.minisocial.databinding.FragmentChatBinding
import edu.mob2.minisocial.model.TextField
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class ChatFragment : Fragment(R.layout.fragment_chat) {
    private val model by viewModels<ChatViewModel>()
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentChatBinding.bind(view)
        // Keep the disclosure visible on entry and free space for the thread while typing.
        ViewCompat.setOnApplyWindowInsetsListener(view) { _, insets ->
            b.notice.isVisible = !b.messageText.hasFocus() || !insets.isVisible(WindowInsetsCompat.Type.ime())
            insets
        }
        b.messageText.setOnFocusChangeListener { _, _ -> ViewCompat.requestApplyInsets(view) }
        val adapter = MessagesAdapter(model::retryName)
        b.messages.layoutManager = LinearLayoutManager(requireContext()).apply { stackFromEnd = true }
        b.messages.adapter = adapter
        b.retry.setOnClickListener { model.start() }
        b.messageText.setText(model.draft.state.value.text)
        b.messageText.doAfterTextChanged { model.draft.edit(it.toString()) }
        b.send.setOnClickListener {
            val error = TextField.MESSAGE.error(b.messageText.text.toString())
            val online = requireContext().isOnline() && model.connected.value
            when {
                error != null -> b.messageText.error = error
                !online -> {
                    b.receipt.isVisible = true
                    b.receipt.setText(R.string.offline)
                }
                else -> model.send(online)
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                launch {
                    combine(model.rows, model.failed, model.connected) { rows, error, active -> Triple(rows, error, active) }.collect { (rows, failed, connected) ->
                        b.retry.isVisible = failed || !connected
                        b.status.isVisible = failed || !connected || rows.isNullOrEmpty()
                        b.status.setText(when {
                            failed -> R.string.load_error
                            !connected -> R.string.waiting_chat
                            rows == null -> R.string.loading
                            else -> R.string.empty_chat
                        })
                        if (rows != null) {
                            val last = rows.lastOrNull()
                            val scroll = adapter.itemCount == 0 || !b.messages.canScrollVertically(1) ||
                                (last?.outgoing == true && last.id != adapter.currentList.lastOrNull()?.id)
                            adapter.submitList(rows) {
                                if (scroll && rows.isNotEmpty()) b.messages.scrollToPosition(rows.lastIndex)
                            }
                        }
                    }
                }
                launch {
                    model.draft.state.collect { s ->
                        if (b.messageText.text.toString() != s.text) b.messageText.setText(s.text)
                        b.send.isEnabled = s.pending == null
                        b.receipt.isVisible = s.pending != null || s.result != null
                        b.receipt.setText(when {
                            s.pending != null -> R.string.pending
                            s.result == true -> R.string.sent
                            else -> R.string.write_error
                        })
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        model.start()
    }

    override fun onPause() {
        model.stop()
        super.onPause()
    }
}
