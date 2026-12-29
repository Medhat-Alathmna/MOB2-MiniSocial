package edu.mob2.minisocial

import com.google.firebase.firestore.Source
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.tasks.await
import org.junit.Assert.*
import org.junit.Test
import java.net.InetSocketAddress
import java.net.Socket

class EmulatorContractTest : FirebaseTestAccounts() {
    private fun probe(port: Int) {
        Socket().use { it.connect(InetSocketAddress("10.0.2.2", port), 3000) }
    }

    @Test fun servicesReachableAndMissingPortFails() = checkLocal {
        listOf(9099, 8080, 9000, 9199).forEach(::probe)
        assertTrue(runCatching { probe(0) }.isFailure)
        val configured = realtime
        check(configured.reference.toString().startsWith("http://10.0.2.2:9000"))
        assertSame(configured, realtime)
        createUser()
        auth.signOut()
    }

    @Test fun anonymousAccessDeniedByEachService() = checkLocal {
        auth.signOut()
        val doc = db.document("displayNames/guest")
        firestoreDenied { doc.get(Source.SERVER).await() }
        firestoreDenied { doc.set(mapOf("displayName" to "Guest")).await() }
        val room = realtime.getReference("messages")
        databaseDenied { room.get().await() }
        databaseDenied { room.push().setValue(message("guest")).await() }
        val file = storage.reference.child("profilePhotos/guest/00000000-0000-4000-8000-000000000001.jpg")
        storageDenied { file.getBytes(256).await() }
        storageDenied { file.putBytes(byteArrayOf(1), StorageMetadata.Builder().setContentType("image/jpeg").build()).await() }
    }
}
