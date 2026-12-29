package edu.mob2.minisocial.auth

import com.google.firebase.firestore.Source
import edu.mob2.minisocial.FirebaseTestAccounts
import kotlinx.coroutines.tasks.await
import org.junit.Assert.*
import org.junit.Test

class AccountRulesTest : FirebaseTestAccounts() {
    @Test fun atomicOwnershipAndRevision() = checkLocal {
        val uid = createUser()
        val name = db.document("displayNames/$uid")
        val profile = db.document("profiles/$uid")
        val start = mapOf("bio" to "", "revision" to 1, "photoDownloadUrl" to null)
        val label = mapOf("displayName" to "Sam")
        firestoreDenied { name.set(label).await() }
        firestoreDenied { profile.set(start).await() }
        firestoreDenied { db.batch().set(name, label).set(profile, start + ("extra" to 2)).commit().await() }
        db.batch().set(name, label).set(profile, start).commit().await()
        firestoreDenied { name.update("displayName", "Another").await() }
        firestoreDenied { profile.update("bio", "Change").await() }
        firestoreDenied { profile.update("revision", 2).await() }
        firestoreDenied { profile.update("revision", 3, "bio", "Change").await() }
        profile.update("revision", 2, "bio", "Change").await()
        assertEquals(2L, profile.get(Source.SERVER).await().getLong("revision"))
        createUser("other-$email")
        assertEquals("Sam", name.get(Source.SERVER).await().getString("displayName"))
        firestoreDenied { db.collection("displayNames").get(Source.SERVER).await() }
        firestoreDenied { db.collection("profiles").get(Source.SERVER).await() }
        firestoreDenied { profile.get(Source.SERVER).await() }
        firestoreDenied { name.update("displayName", "My name").await() }
        auth.signOut()
        firestoreDenied { name.get(Source.SERVER).await() }
    }
}
