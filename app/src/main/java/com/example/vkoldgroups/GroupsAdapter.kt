package com.example.vkoldgroups

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.vkoldgroups.databinding.ItemGroupBinding

class GroupsAdapter : ListAdapter<GroupFull, GroupsAdapter.VH>(DIFF) {

    class VH(val b: ItemGroupBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemGroupBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val g = getItem(position)
        val link = g.screen_name ?: "club${g.id}"
        holder.b.tvName.text = g.name
        holder.b.tvInfo.text = "@$link · ID ${g.id} · участников: ${g.members_count ?: "?"}"
        holder.b.tvType.text = when (g.type) {
            "page" -> "Страница"
            "event" -> "Событие"
            else -> if (g.is_closed == 0) "Группа (открытая)" else "Группа (закрытая)"
        }
        holder.b.ivPhoto.load(g.photo_100) { placeholder(android.R.color.darker_gray) }
        holder.b.root.setOnClickListener {
            it.context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://vk.com/$link")))
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<GroupFull>() {
            override fun areItemsTheSame(a: GroupFull, b: GroupFull) = a.id == b.id
            override fun areContentsTheSame(a: GroupFull, b: GroupFull) = a == b
        }
    }
}
