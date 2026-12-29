package edu.mob2.minisocial.ui.chat

import android.view.Gravity
import android.widget.LinearLayout
import androidx.core.view.isVisible
import edu.mob2.minisocial.R
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import edu.mob2.minisocial.databinding.ItemMessageBinding
import edu.mob2.minisocial.model.Bubble

class MessagesAdapter(private val retry: (String) -> Unit) :
    ListAdapter<Bubble, MessagesAdapter.Row>(object : DiffUtil.ItemCallback<Bubble>() {
        override fun areItemsTheSame(a: Bubble, b: Bubble) = a.id == b.id
        override fun areContentsTheSame(a: Bubble, b: Bubble) = a == b
    }) {
    class Row(val binding: ItemMessageBinding) : RecyclerView.ViewHolder(binding.root)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Row(ItemMessageBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Row, position: Int) {
        val item = getItem(position)
        val b = holder.binding
        val params = b.bubble.layoutParams as LinearLayout.LayoutParams
        params.gravity = if (item.outgoing) Gravity.END else Gravity.START
        b.bubble.layoutParams = params
        b.bubble.setBackgroundResource(if (item.outgoing) R.drawable.outgoing else R.drawable.incoming)
        b.author.text = item.label ?: b.root.context.getString(
            if (item.retry) R.string.no_name else R.string.loading)
        b.nameRetry.isVisible = item.retry
        b.nameRetry.setOnClickListener { retry(item.senderId) }
        b.body.text = item.text
        b.info.isVisible = item.outgoing
        b.delivery.setText(if (item.pending) R.string.pending else R.string.sent)
    }
}
