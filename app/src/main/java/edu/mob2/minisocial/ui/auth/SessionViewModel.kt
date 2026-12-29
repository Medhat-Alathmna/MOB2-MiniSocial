package edu.mob2.minisocial.ui.auth

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import edu.mob2.minisocial.R
import edu.mob2.minisocial.data.AuthRepository
import edu.mob2.minisocial.data.ProfileRepository
import edu.mob2.minisocial.data.Session
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

enum class Stage { LOGIN, REGISTER, FINISH, CHECK, READY }
data class Gate(val stage: Stage, val busy: Boolean = false, @param:StringRes val error: Int = 0)

class SessionViewModel : ViewModel() {
    private val repo = AuthRepository
    val state = MutableStateFlow(Gate(Stage.CHECK, true))
    private var action: Job? = null
    private var ticket = 0L
    private var identity = repo.client.currentUser?.uid
    private val listener = FirebaseAuth.AuthStateListener { auth ->
        if (identity != auth.currentUser?.uid && !state.value.busy) {
            Session.end()
            resume()
        }
    }
    var notice: Int? = null
        private set

    init {
        resume()
        repo.client.addAuthStateListener(listener)
    }

    fun consumeNotice(): Int? = notice.also { notice = null }

    fun resume() {
        identity = repo.client.currentUser?.uid
        if (identity == null) state.value = Gate(Stage.LOGIN)
        else {
            state.value = Gate(Stage.CHECK)
            submit()
        }
    }

    fun switchForm() {
        if (state.value.busy) return
        state.value = Gate(if (state.value.stage == Stage.LOGIN) Stage.REGISTER else Stage.LOGIN)
    }

    fun submit(email: String = "", password: String = "", name: String = "") {
        val form = state.value
        if (form.busy || form.stage == Stage.READY) return
        state.value = form.copy(busy = true, error = 0)
        val attempt = ++ticket
        action = viewModelScope.launch {
            var checkingProfile = false
            try {
                if (form.stage == Stage.LOGIN || form.stage == Stage.REGISTER) {
                    repo.authenticate(email, password, form.stage == Stage.REGISTER)
                }
                val account = repo.restore()
                identity = account.uid
                checkingProfile = true
                val profile = ProfileRepository.complete(account.uid, name.takeIf { it.isNotBlank() })
                if (attempt != ticket) return@launch
                if (profile == null) {
                    state.value = Gate(Stage.FINISH)
                } else {
                    Session.begin(account)
                    notice = when (form.stage) {
                        Stage.REGISTER, Stage.FINISH -> R.string.registered
                        Stage.LOGIN -> R.string.signed_in
                        else -> null
                    }
                    state.value = Gate(Stage.READY)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (attempt != ticket) return@launch
                identity = repo.client.currentUser?.uid
                when {
                    // An unknown email at sign-in is a rejected login, even when Firebase
                    // reports the same invalid-user exception as a revoked session.
                    form.stage == Stage.LOGIN && identity == null ->
                        state.value = form.copy(error = R.string.login_failed)
                    repo.invalid(e) -> logout()
                    identity == null -> state.value = form.copy(error =
                        if (form.stage == Stage.REGISTER) R.string.signup_failed else R.string.login_failed)
                    checkingProfile && (form.stage == Stage.FINISH || form.stage == Stage.REGISTER) ->
                        state.value = Gate(Stage.FINISH, error = R.string.finish_error)
                    else -> state.value = Gate(Stage.CHECK, error = R.string.load_error)
                }
            }
        }
    }

    fun logout() {
        ticket++
        action?.cancel()
        identity = null
        notice = null
        repo.logout()
        state.value = Gate(Stage.LOGIN)
    }

    override fun onCleared() {
        repo.client.removeAuthStateListener(listener)
    }
}
