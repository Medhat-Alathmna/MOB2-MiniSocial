package edu.mob2.minisocial.model

import java.util.UUID

object ProfilePhoto {
    const val MAX = 2 * 1024 * 1024
    const val SIDE = 1024

    private fun prefix(bucket: String, uid: String) =
        "https://firebasestorage.googleapis.com/v0/b/$bucket/o/profilePhotos%2F$uid%2F"

    fun newUrl(bucket: String, uid: String) = prefix(bucket, uid) + UUID.randomUUID() + ".jpg?alt=media"

    fun valid(link: String, bucket: String, uid: String): Boolean {
        if (!bucket.matches(Regex("[A-Za-z0-9.-]+")) || !uid.matches(Regex("[A-Za-z0-9_-]+"))) return false
        val path = prefix(bucket, uid)
        val suffix = ".jpg?alt=media"
        if (!link.startsWith(path) || !link.endsWith(suffix)) return false
        val key = link.removePrefix(path).removeSuffix(suffix)
        return runCatching { UUID.fromString(key).toString() == key }.getOrDefault(false)
    }
}
