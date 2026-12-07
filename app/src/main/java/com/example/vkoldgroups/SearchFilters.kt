package com.example.vkoldgroups

enum class GroupType(val apiValue: String?) {
    ALL(null),
    GROUP("group"),
    PAGE("page"),
    EVENT("event"),
    USER(null) // <-- Новый тип для людей
}

data class SearchFilters(
    val query: String,
    val cityId: Int?,
    val type: GroupType,
    val sort: Int,
    val minGroupId: Long,
    val maxGroupId: Long,
    val minMembers: Int,
    val excludeClosed: Boolean,
    val excludeDead: Boolean,
    val searchPosts: Boolean = false,
    val startTime: Long? = null,
    val endTime: Long? = null,
    val searchInDescription: Boolean = false,
    val searchUsers: Boolean = false // <-- Новый флаг
)
