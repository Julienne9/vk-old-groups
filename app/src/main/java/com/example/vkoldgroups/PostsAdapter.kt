package com.example.vkoldgroups

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.vkoldgroups.databinding.ItemPostBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PostsAdapter : ListAdapter<PostItem, PostsAdapter.VH>(DIFF) {

    class VH(val b: ItemPostBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemPostBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val post = getItem(position)
        
        // Форматируем дату
        val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
        holder.b.tvPostDate.text = dateFormat.format(Date(post.date * 1000))
        
        holder.b.tvPostText.text = post.text.ifBlank { "(Без текста)" }
        holder.b.tvPostStats.text = "❤️ ${post.likes?.count ?: 0}  💬 ${post.comments?.count ?: 0}"
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<PostItem>() {
            override fun areItemsTheSame(a: PostItem, b: PostItem) = a.id == b.id && a.owner_id == b.owner_id
            override fun areContentsTheSame(a: PostItem, b: PostItem) = a == b
        }
    }
}
