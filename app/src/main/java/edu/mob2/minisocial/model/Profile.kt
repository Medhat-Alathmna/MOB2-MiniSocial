package edu.mob2.minisocial.model

data class Profile(
    val displayName: String,
    val bio: String = "",
    val photoDownloadUrl: String? = null,
    val revision: Int = 1,
    val avatar: Avatar? = null
)
