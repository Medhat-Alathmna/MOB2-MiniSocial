package edu.mob2.minisocial

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.platform.app.InstrumentationRegistry
import org.hamcrest.Matchers.allOf
import androidx.test.filters.SdkSuppress
import edu.mob2.minisocial.data.ChatRepository
import kotlinx.coroutines.flow.first
import org.junit.Test
import java.io.File

class SubmissionFlowTest : FirebaseTestAccounts() {
    @SdkSuppress(minSdkVersion = 30)
    @Test fun chatKeepsSpaceForMessagesWhileTyping() = checkLocal {
        val uid = createUser()
        edu.mob2.minisocial.data.ProfileRepository.complete(uid, "Sam")
        ActivityScenario.launch(MainActivity::class.java).use { screen ->
            tap("Chat")
            waitFor(withText(R.string.chat_notice))
            screen.onActivity { activity ->
                val root = activity.findViewById<View>(R.id.container)
                val messages = root.findViewById<View>(R.id.messages)
                val banner = root.findViewById<View>(R.id.notice)
                root.findViewById<View>(R.id.messageText).requestFocus()
                val current = ViewCompat.getRootWindowInsets(root)!!
                val keyboard = WindowInsetsCompat.Builder(current)
                    .setVisible(WindowInsetsCompat.Type.ime(), true)
                    .build()
                ViewCompat.dispatchApplyWindowInsets(root, keyboard)
                assertTrue(messages.isShown)
                assertFalse(root.findViewById<View>(R.id.brandTitle).isShown)
                assertFalse(banner.isShown)
                ViewCompat.dispatchApplyWindowInsets(root, current)
            }
            waitFor(withText(R.string.chat_notice))
        }
    }

    @SdkSuppress(minSdkVersion = 26)
    @Test fun accountToSignOut() = checkLocal {
        val mixed = "موعد MOB2 الساعة 10 · " + java.util.UUID.randomUUID().toString().take(6)
        val runner = InstrumentationRegistry.getInstrumentation()
        ActivityScenario.launch(MainActivity::class.java).use {
            tap("Create account")
            type(R.id.displayName, "Sam")
            type(R.id.email, email)
            type(R.id.password, password)
            tap("Sign up")
            tap("Profile")
            tap("Logout")
            waitFor(withId(R.id.email))
            type(R.id.email, email)
            type(R.id.password, password)
            tap("Log in")
            tap("Add Post")
            type(R.id.postText, mixed)
            tap("Publish")
            waitFor(withText("Post published"))
            tap("Home")
            waitFor(allOf(withId(R.id.body), withText(mixed)))
            tap("Chat")
            waitFor(withText(R.string.chat_notice))
            waitFor(withId(R.id.messageText))
            type(R.id.messageText, mixed)
            waitFor(isCompletelyDisplayedAndReady())
            kotlinx.coroutines.withTimeout(18000) { ChatRepository.connection().first { it } }
            tap("Send")
            waitFor(allOf(withId(R.id.receipt), withText("Sent")))
            waitFor(allOf(withId(R.id.body), withText(mixed)))
            tap("Profile")
            waitFor(withText(email))
            val file = File(runner.targetContext.cacheDir, "fixture.jpg")
            file.outputStream().use { output ->
                Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
                    .compress(Bitmap.CompressFormat.JPEG, 90, output)
            }
            val monitor = object : Instrumentation.ActivityMonitor() {
                override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult =
                    Instrumentation.ActivityResult(Activity.RESULT_OK, Intent().setData(Uri.fromFile(file)))
            }
            runner.addMonitor(monitor)
            try {
                tap("Change photo")
                waitFor(withText(R.string.preview))
                type(R.id.bio, mixed)
                onView(withId(R.id.save)).perform(scrollTo(), click())
                waitFor(withText("Profile updated"))
            } finally {
                runner.removeMonitor(monitor)
                file.delete()
            }
            onView(withId(R.id.logout)).perform(scrollTo(), click())
            waitFor(withId(R.id.email))
        }
    }

    private fun isCompletelyDisplayedAndReady() =
        allOf(withId(R.id.send), isEnabled(), isCompletelyDisplayed())
}
