package com.example.vkoldgroups

data class VkError(val error_code: Int, val error_msg: String)

/** Обёртка списочных ответов VK (count + items) */
data class VkListResponse<T>(val count: Int, val items: List<T>)

data class VkResponse<T>(val response: VkListResponse<T>?, val error: VkError?)

/** Результат groups.search */
data class GroupSearchItem(
    val gid: Long,
    val name: String,
    val screen_name: String?,
    val is_closed: Int,
    val type: String?,
    val photo: String?
)

/** Результат groups.getById с нужными полями */
data class GroupFull(
    val id: Long,
    val name: String,
    val screen_name: String?,
    val is_closed: Int,        // 0 — открытая, 1 — закрытая, 2 — частная
    val deactivated: String?,    // удалена/заблокирована
    val type: String?,           // group / page / event
    val photo_100: String?,
    val members_count: Int?,
    val activity: String?,
    val description: String?,
    val status: String?
)

data class GroupsGetByIdResponse(val response: List<GroupFull>?)
