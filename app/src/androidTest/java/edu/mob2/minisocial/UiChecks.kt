package edu.mob2.minisocial

import android.view.View
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.NoMatchingViewException
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import org.hamcrest.Matcher
import org.hamcrest.Matchers.allOf

fun visible(matcher: Matcher<View>) = onView(allOf(matcher, isDisplayed()))

fun waitFor(matcher: Matcher<View>) {
    val deadline = android.os.SystemClock.uptimeMillis() + 15000
    while (true) {
        try {
            visible(matcher).check(matches(isDisplayed()))
            return
        } catch (missing: NoMatchingViewException) {
            if (android.os.SystemClock.uptimeMillis() >= deadline) throw missing
            android.os.SystemClock.sleep(100)
        }
    }
}

fun tap(label: String) {
    waitFor(withText(label))
    visible(withText(label)).perform(click())
}

fun type(id: Int, value: String) {
    val target = onView(withId(id))
    if (id != R.id.messageText) target.perform(scrollTo())
    target.perform(replaceText(value), closeSoftKeyboard())
}
