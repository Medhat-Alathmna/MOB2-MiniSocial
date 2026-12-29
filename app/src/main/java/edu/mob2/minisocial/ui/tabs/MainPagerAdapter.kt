@file:Suppress("DEPRECATION")

package edu.mob2.minisocial.ui.tabs

import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentPagerAdapter
import edu.mob2.minisocial.ui.chat.ChatFragment
import edu.mob2.minisocial.ui.posts.AddPostFragment
import edu.mob2.minisocial.ui.posts.HomeFragment
import edu.mob2.minisocial.ui.profile.ProfileFragment

// The course requires the original ViewPager and Fragment API.
class MainPagerAdapter(manager: FragmentManager, private val titles: List<String>) :
    FragmentPagerAdapter(manager, BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT) {
    override fun getCount() = titles.size
    override fun getPageTitle(position: Int) = titles[position]
    override fun getItem(position: Int) = when (position) {
        0 -> HomeFragment()
        1 -> AddPostFragment()
        2 -> ChatFragment()
        3 -> ProfileFragment()
        else -> error("Unknown page")
    }
}
