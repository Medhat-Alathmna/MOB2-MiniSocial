package edu.mob2.minisocial.model

import org.junit.Assert.*
import org.junit.Test

class ProfilePhotoTest {
    @Test fun rejectOtherOwnersAndTokenLinks() {
        val bucket = "demo-minisocial.appspot.com"
        val link = ProfilePhoto.newUrl(bucket, "sam12")
        assertTrue(ProfilePhoto.valid(link, bucket, "sam12"))
        assertFalse(ProfilePhoto.valid(link, bucket, "sam"))
        assertFalse(ProfilePhoto.valid(link, "other", "sam12"))
        for (bad in listOf(link + "&token=secret", link.replace("https:", "http:"),
            link.replace("%2F", "/"), link.replace("googleapis.com", "googleapis.com.example"))) {
            assertFalse(ProfilePhoto.valid(bad, bucket, "sam12"))
        }
    }
}
