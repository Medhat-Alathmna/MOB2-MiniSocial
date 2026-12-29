package edu.mob2.minisocial.model

import com.google.firebase.Timestamp

data class Post(
    val id: String,
    val authorId: String,
    val authorName: String,
    val text: String,
    val createdAt: Timestamp
)
