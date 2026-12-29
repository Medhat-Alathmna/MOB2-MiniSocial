package edu.mob2.minisocial.ui.posts

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import edu.mob2.minisocial.databinding.ItemPostBinding
import edu.mob2.minisocial.model.Post

class PostsAdapter :
    ListAdapter<Post, PostsAdapter.Row>(object : DiffUtil.ItemCallback<Post>() {
        override fun areItemsTheSame(a: Post, b: Post) = a.id == b.id
        override fun areContentsTheSame(a: Post, b: Post) = a == b
    }) {
    class Row(val binding: ItemPostBinding) : RecyclerView.ViewHolder(binding.root)
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Row(ItemPostBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Row, position: Int) {
        val item = getItem(position)
        val b = holder.binding
        b.author.text = item.authorName
        b.body.text = item.text
    }
}
