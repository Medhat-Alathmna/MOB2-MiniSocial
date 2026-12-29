package edu.mob2.minisocial.ui.profile

import android.app.Dialog
import android.content.Context
import android.os.Bundle
import android.widget.GridLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.ScrollView
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.viewModels
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import edu.mob2.minisocial.R
import edu.mob2.minisocial.model.Avatar
import kotlin.math.roundToInt

internal fun Context.avatarLabel(avatar: Avatar): String =
    getString(R.string.avatar_label, avatar.id.replaceFirstChar { it.uppercaseChar() })

class AvatarDialog : DialogFragment() {
    private val model by viewModels<ProfileViewModel>({ requireParentFragment() })

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val context = requireContext()
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density).roundToInt()
        val grid = GridLayout(context).apply {
            columnCount = 3
            setPadding(dp(12), dp(12), dp(12), 0)
        }
        val selected = model.state.value.visibleAvatar
        for (avatar in Avatar.entries) {
            val button = ImageButton(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                setBackgroundResource(R.drawable.avatar_choice)
                setPadding(dp(7), dp(7), dp(7), dp(7))
                setImageResource(avatar.icon)
                contentDescription = context.avatarLabel(avatar)
                isSelected = selected == avatar
                setOnClickListener {
                    model.chooseAvatar(avatar)
                    dismiss()
                }
            }
            grid.addView(button, GridLayout.LayoutParams().apply {
                width = 0
                height = dp(84)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(3), dp(3), dp(3), dp(3))
            })
        }
        return MaterialAlertDialogBuilder(context)
            .setTitle(R.string.choose_avatar)
            .setView(ScrollView(context).apply { addView(grid) })
            .setNegativeButton(R.string.cancel, null)
            .create()
    }
}
