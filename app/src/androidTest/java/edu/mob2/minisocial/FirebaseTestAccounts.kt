package edu.mob2.minisocial

import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.ServerValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import java.util.UUID

abstract class FirebaseTestAccounts {
    protected val auth get() = FirebaseAuth.getInstance()
    protected val db get() = FirebaseFirestore.getInstance()
    protected val realtime get() = MiniSocialApp.database
    protected val storage get() = FirebaseStorage.getInstance()
    protected val email = "test-${UUID.randomUUID()}@example.org"
    protected val password = UUID.randomUUID().toString()

    protected fun checkLocal(block: suspend () -> Unit) {
        check(BuildConfig.DEBUG && FirebaseApp.getInstance().options.projectId == "demo-minisocial")
        auth.signOut()
        try {
            runBlocking { withTimeout(90000) { block() } }
        } finally {
            realtime.purgeOutstandingWrites()
            auth.signOut()
        }
    }

    protected suspend fun createUser(address: String = email): String =
        auth.createUserWithEmailAndPassword(address, password).await().user!!.uid

    protected fun message(uid: String, text: String = "Hi") =
        mapOf("senderId" to uid, "text" to text, "sentAt" to ServerValue.TIMESTAMP)

    protected suspend fun firestoreDenied(block: suspend () -> Any?) {
        val error = runCatching { withTimeout(10000) { block() } }.exceptionOrNull()
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED,
            (error as? FirebaseFirestoreException)?.code)
    }

    protected suspend fun databaseDenied(block: suspend () -> Any?) {
        val error = runCatching { withTimeout(10000) { block() } }.exceptionOrNull()
        assertTrue("Expected a Realtime Database permission denial",
            error?.message?.contains("permission denied", ignoreCase = true) == true)
    }

    protected suspend fun storageDenied(block: suspend () -> Any?) {
        val error = runCatching { withTimeout(12000) { block() } }.exceptionOrNull()
        assertTrue((error as? StorageException)?.errorCode in
            setOf(StorageException.ERROR_NOT_AUTHENTICATED, StorageException.ERROR_NOT_AUTHORIZED))
    }
}
