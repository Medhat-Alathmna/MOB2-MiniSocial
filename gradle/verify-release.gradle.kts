import groovy.json.JsonSlurper

val verifyFirebaseConfig = tasks.register("verifyFirebaseConfig") {
    group = "verification"
    description = "Check Firebase release settings without requiring signing credentials."
    doLast {
        val config = project.file("src/release/google-services.json")
        check(config.isFile) { "Release Firebase configuration is missing" }
        val json = JsonSlurper().parse(config) as Map<*, *>
        val info = json["project_info"] as? Map<*, *> ?: error("Invalid Firebase configuration")
        val projectId = info["project_id"] as? String ?: error("Missing Firebase project ID")
        val host = info["firebase_url"] as? String ?: ""
        val bucket = info["storage_bucket"] as? String ?: ""
        check(projectId.isNotBlank() && !projectId.startsWith("demo-")) { "Invalid release project ID" }
        check(host.isNotBlank()) {
            "Missing project_info.firebase_url. Set up Realtime Database, then download the updated Android google-services.json."
        }
        check(host.matches(Regex("https://[a-z0-9.-]+[.](firebaseio[.]com|firebasedatabase[.]app)/?")) &&
            !host.contains("demo-") && !host.contains("10.0.2.2")) { "Invalid release Realtime Database URL" }
        check(bucket.isNotBlank() && !bucket.startsWith("demo-")) { "Invalid release Storage bucket" }
        val clients = json["client"] as? List<*> ?: emptyList<Any>()
        check(clients.any { entry ->
            val client = (entry as? Map<*, *>)?.get("client_info") as? Map<*, *>
            val android = client?.get("android_client_info") as? Map<*, *>
            android?.get("package_name") == "edu.mob2.minisocial"
        }) { "Release package mismatch" }
    }
}

tasks.register("verifyRelease") {
    group = "verification"
    description = "Validate Firebase settings and the external signing configuration."
    dependsOn(verifyFirebaseConfig)
    doLast {
        val store = System.getenv("MINISOCIAL_STORE_FILE")?.let { File(it).canonicalFile }
        check(store != null && store.isAbsolute && store.isFile &&
            !store.toPath().startsWith(rootDir.canonicalFile.toPath()) &&
            listOf("STORE_PASSWORD", "KEY_ALIAS", "KEY_PASSWORD").all {
                !System.getenv("MINISOCIAL_$it").isNullOrBlank()
            }) { "Release signing is not configured outside the repository" }
    }
}
