package com.example.vkoldgroups

import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.vkoldgroups.databinding.ItemUserBinding

class UsersAdapter : ListAdapter<UserItem, UsersAdapter.VH>(DIFF) {

    class VH(val b: ItemUserBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemUserBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val user = getItem(position)
        val fullName = "${user.first_name} ${user.last_name}"
        
        holder.b.tvName.text = fullName
        holder.b.tvInfo.text = "ID: ${user.id} · ${user.city?.title ?: "Город не указан"}"
        holder.b.tvStatus.text = user.status ?: ""
        
        if (user.photo_100 != null) {
            holder.b.ivPhoto.load(user.photo_100) {
                placeholder(android.R.drawable.ic_menu_report_image)
            }
        } else {
            holder.b.ivPhoto.setImageResource(android.R.drawable.ic_menu_report_image)
        }

        holder.b.root.setOnClickListener {
            it.context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://vk.com/id${user.id}")))
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<UserItem>() {
            override fun areItemsTheSame(a: UserItem, b: UserItem) = a.id == b.id
            override fun areContentsTheSame(a: UserItem, b: UserItem) = a == b
        }
    }
}
