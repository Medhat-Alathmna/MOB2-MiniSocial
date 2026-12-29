package edu.mob2.minisocial.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import edu.mob2.minisocial.MiniSocialApp
import edu.mob2.minisocial.model.Account
import kotlinx.coroutines.tasks.await

class Session private constructor(val account: Account, private val generation: Long) {
    val active: Boolean get() = this === current && generation == epoch &&
        FirebaseAuth.getInstance().currentUser?.uid == account.uid
    fun requireActive() = check(active) { "Session ended" }

    companion object {
        @Volatile private var current: Session? = null
        @Volatile private var epoch = 0L
        fun current() = checkNotNull(current).also { it.requireActive() }
        fun begin(account: Account): Session {
            val previous = current
            if (previous != null && previous.active && previous.account == account) return previous
            return Session(account, ++epoch).also { current = it }
        }
        fun end() {
            current = null
            epoch++
            PhotoRepository.cancel()
            MiniSocialApp.database.purgeOutstandingWrites()
        }
    }
}

object AuthRepository {
    val client get() = FirebaseAuth.getInstance()
    fun invalid(error: Exception) = error is FirebaseAuthInvalidUserException

    suspend fun authenticate(email: String, password: String, register: Boolean) {
        if (register) client.createUserWithEmailAndPassword(email, password).await()
        else client.signInWithEmailAndPassword(email, password).await()
    }

    suspend fun restore(): Account {
        val user = checkNotNull(client.currentUser)
        user.getIdToken(true).await()
        check(user.uid == client.currentUser?.uid)
        return Account(user.uid, user.email.orEmpty())
    }

    fun logout() {
        Session.end()
        client.signOut()
    }
}
