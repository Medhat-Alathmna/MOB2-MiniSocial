package edu.mob2.minisocial.auth

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.matcher.ViewMatchers.*
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.FirebaseNetworkException
import edu.mob2.minisocial.*
import edu.mob2.minisocial.data.AuthRepository
import edu.mob2.minisocial.data.Session
import kotlinx.coroutines.tasks.await
import org.junit.Assert.*
import org.junit.Test

class SessionRecoveryTest : FirebaseTestAccounts() {
    @Test fun recoverExistingIdentity() = checkLocal {
        val uid = createUser()
        firestoreDenied { db.document("displayNames/$uid").set(mapOf("displayName" to "Alone")).await() }
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor(withText("Finish profile"))
            onView(withId(R.id.pager)).check(doesNotExist())
            type(R.id.displayName, "Taylor")
            tap("Continue")
            waitFor(withId(R.id.pager))
            assertEquals(uid, auth.currentUser?.uid)
            val session = Session.current()
            tap("Profile")
            tap("Logout")
            waitFor(withId(R.id.email))
            auth.signInWithEmailAndPassword(email, password).await()
            assertFalse(session.active)
        }
    }

    @Test fun networkFailureIsNotRevocation() {
        assertFalse(AuthRepository.invalid(FirebaseNetworkException("No connection")))
        assertTrue(AuthRepository.invalid(FirebaseAuthInvalidUserException("ERROR_USER_DISABLED", "Disabled")))
    }
}
