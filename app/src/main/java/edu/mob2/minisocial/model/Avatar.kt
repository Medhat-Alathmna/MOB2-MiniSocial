package edu.mob2.minisocial.model

import androidx.annotation.DrawableRes
import edu.mob2.minisocial.R

// Persist the stable key, never the generated Android resource ID.
enum class Avatar(val id: String, @param:DrawableRes val icon: Int) {
    FOX("fox", R.drawable.avatar_fox),
    CAT("cat", R.drawable.avatar_cat),
    PANDA("panda", R.drawable.avatar_panda),
    FROG("frog", R.drawable.avatar_frog),
    BUNNY("bunny", R.drawable.avatar_bunny),
    BEAR("bear", R.drawable.avatar_bear);

    companion object {
        fun fromId(id: String?) = entries.firstOrNull { it.id == id }
    }
}
