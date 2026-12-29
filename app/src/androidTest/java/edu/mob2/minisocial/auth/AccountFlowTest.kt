package edu.mob2.minisocial.auth

import android.view.View
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.pressBackUnconditionally
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.matcher.ViewMatchers.*
import edu.mob2.minisocial.*
import org.junit.Assert.*
import org.junit.Test

class AccountFlowTest : FirebaseTestAccounts() {
    @Test fun unknownAccountShowsLoginError() = checkLocal {
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor(withId(R.id.email))
            type(R.id.email, email)
            type(R.id.password, password)
            tap("Log in")
            waitFor(withText(R.string.login_failed))
            onView(withId(R.id.pager)).check(doesNotExist())
        }
    }

    @Test fun languageAndDirection() = checkLocal {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            waitFor(withText("Log in"))
            scenario.onActivity { activity ->
                for (locale in listOf(java.util.Locale.ENGLISH, java.util.Locale.forLanguageTag("ar"))) {
                    val config = android.content.res.Configuration(activity.resources.configuration)
                    config.setLocale(locale)
                    val localized = activity.createConfigurationContext(config)
                    assertEquals("Home", localized.getString(R.string.home))
                    assertEquals("Add Post", localized.getString(R.string.add_post))
                    assertEquals("Chat", localized.getString(R.string.chat))
                    assertEquals("Profile", localized.getString(R.string.profile))
                    val root = android.view.LayoutInflater.from(activity)
                        .cloneInContext(android.view.ContextThemeWrapper(localized, R.style.Theme_MiniSocial)).inflate(R.layout.fragment_tabs, null)
                    assertEquals(View.LAYOUT_DIRECTION_LTR, root.layoutDirection)
                }
            }
        }
    }

    @Test fun signupSwipeRestoreSignOutAndSignIn() = checkLocal {
        ActivityScenario.launch(MainActivity::class.java).use { screen ->
            waitFor(withId(R.id.email))
            onView(withId(R.id.pager)).check(doesNotExist())
            tap("Create account")
            type(R.id.displayName, "Test name")
            type(R.id.email, email)
            type(R.id.password, password)
            tap("Sign up")
            waitFor(withId(R.id.pager))
            screen.onActivity { assertEquals(View.LAYOUT_DIRECTION_LTR, it.findViewById<View>(R.id.pager).layoutDirection) }
            onView(withId(R.id.pager)).perform(swipeLeft())
            tap("Chat")
            tap("Profile")
            screen.recreate()
            waitFor(withText("Logout"))
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor(withId(R.id.pager))
            tap("Profile")
            tap("Logout")
            waitFor(withId(R.id.email))
            pressBackUnconditionally()
        }
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor(withId(R.id.email))
            type(R.id.email, email)
            type(R.id.password, "incorrect")
            tap("Log in")
            waitFor(withText(R.string.login_failed))
            onView(withId(R.id.pager)).check(doesNotExist())
            type(R.id.password, password)
            tap("Log in")
            waitFor(withId(R.id.pager))
        }
    }
}
