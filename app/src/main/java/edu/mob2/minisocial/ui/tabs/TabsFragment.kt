package edu.mob2.minisocial.ui.tabs

import android.os.Bundle
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import edu.mob2.minisocial.R
import edu.mob2.minisocial.databinding.FragmentTabsBinding

class TabsFragment : Fragment(R.layout.fragment_tabs) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val b = FragmentTabsBinding.bind(view)
        ViewCompat.setOnApplyWindowInsetsListener(view) { _, insets ->
            b.brandTitle.isVisible = !insets.isVisible(WindowInsetsCompat.Type.ime())
            insets
        }
        b.pager.adapter = MainPagerAdapter(childFragmentManager,
            listOf(R.string.home, R.string.add_post, R.string.chat, R.string.profile).map { getString(it) })
        b.tabs.setupWithViewPager(b.pager)
    }
}
