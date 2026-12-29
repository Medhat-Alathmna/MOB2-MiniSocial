package edu.mob2.minisocial

import android.app.Application
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings
import com.google.firebase.storage.FirebaseStorage

class MiniSocialApp : Application() {
    companion object {
        // useEmulator changes the SDK endpoint. Keep the configured client for every request.
        val database: FirebaseDatabase by lazy { FirebaseDatabase.getInstance() }
    }

    override fun onCreate() {
        super.onCreate()
        val config = FirebaseApp.getInstance().options
        check(!config.projectId.isNullOrBlank())
        if (BuildConfig.DEBUG) {
            check(config.projectId == "demo-minisocial")
        } else {
            check(!config.projectId.orEmpty().startsWith("demo-"))
            check(config.databaseUrl.orEmpty().startsWith("https://"))
        }
        val firestore = FirebaseFirestore.getInstance()
        firestore.firestoreSettings = FirebaseFirestoreSettings.Builder()
            .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
            .build()
        database.setPersistenceEnabled(false)
        if (BuildConfig.DEBUG) {
            val host = "10.0.2.2"
            FirebaseAuth.getInstance().useEmulator(host, 9099)
            firestore.useEmulator(host, 8080)
            database.useEmulator(host, 9000)
            FirebaseStorage.getInstance().useEmulator(host, 9199)
        }
    }
}
