package com.example.vkoldgroups

enum class GroupType(val apiValue: String?) {
    ALL(null),
    GROUP("group"),
    PAGE("page"),
    EVENT("event")
}

data class SearchFilters(
    val query: String,
    val cityId: Int?,
    val type: GroupType,
    val minGroupId: Long, // <-- Новое поле (от)
    val maxGroupId: Long, // <-- Существующее (до)
    val minMembers: Int,
    val excludeClosed: Boolean,
    val excludeDead: Boolean
)
