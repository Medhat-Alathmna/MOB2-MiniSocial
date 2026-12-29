package edu.mob2.minisocial.ui.auth

import android.os.Bundle
import android.util.Patterns
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import edu.mob2.minisocial.R
import edu.mob2.minisocial.databinding.FragmentAuthBinding
import edu.mob2.minisocial.model.TextField
import kotlinx.coroutines.launch

class AuthFragment : Fragment(R.layout.fragment_auth) {
    private val session by activityViewModels<SessionViewModel>()
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentAuthBinding.bind(view)
        b.alternate.setOnClickListener {
            b.password.text?.clear()
            b.displayName.text?.clear()
            b.email.error = null
            b.password.error = null
            if (b.email.isVisible) session.switchForm() else session.logout()
        }
        b.submit.setOnClickListener {
            val name = b.displayName.text.toString().trim()
            val email = b.email.text.toString().trim()
            val pass = b.password.text.toString()
            when {
                b.displayName.isVisible && TextField.NAME.error(name) != null ->
                    b.displayName.error = TextField.NAME.error(name)
                b.email.isVisible && !Patterns.EMAIL_ADDRESS.matcher(email).matches() ->
                    b.email.error = getString(R.string.email_error)
                b.password.isVisible && pass.isEmpty() ->
                    b.password.error = getString(R.string.password_error)
                else -> session.submit(email, pass, if (b.displayName.isVisible) name else "")
            }
        }
        viewLifecycleOwner.lifecycleScope.launch {
            session.state.collect { gate ->
                if (gate.stage == Stage.READY) return@collect
                val register = gate.stage == Stage.REGISTER
                val check = gate.stage == Stage.CHECK
                val finish = gate.stage == Stage.FINISH
                b.title.setText(when (gate.stage) {
                    Stage.CHECK -> R.string.checking
                    Stage.FINISH -> R.string.finish
                    Stage.REGISTER -> R.string.start
                    else -> R.string.welcome
                })
                b.subtitle.isVisible = !check
                b.subtitle.setText(when {
                    finish -> R.string.finish_subtitle
                    register -> R.string.new_subtitle
                    else -> R.string.subtitle
                })
                b.displayName.isVisible = register || finish
                b.email.isVisible = !check && !finish
                b.password.isVisible = b.email.isVisible
                if (!b.email.isVisible) {
                    b.password.text?.clear()
                    b.email.text?.clear()
                }
                b.progress.isVisible = gate.busy
                b.error.isVisible = gate.error != 0
                if (gate.error != 0) b.error.setText(gate.error)
                b.submit.setText(when {
                    register -> R.string.signup
                    check -> R.string.retry
                    finish -> R.string.next
                    else -> R.string.login
                })
                b.alternate.setText(when {
                    check || finish -> R.string.logout
                    register -> R.string.login
                    else -> R.string.create
                })
                b.submit.isVisible = !check || !gate.busy
                b.alternate.isVisible = b.submit.isVisible
                listOf(b.submit, b.alternate, b.displayName, b.email, b.password)
                    .forEach { it.isEnabled = !gate.busy }
            }
        }
    }
}
