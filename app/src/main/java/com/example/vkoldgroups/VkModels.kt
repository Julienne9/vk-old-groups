package com.example.vkoldgroups

data class VkError(val error_code: Int, val error_msg: String)

data class VkListResponse<T>(val count: Int, val items: List<T>)

data class VkResponse<T>(val response: VkListResponse<T>?, val error: VkError? = null)

data class GroupSearchItem(
    val id: Long, // <-- ВК отдает id, а не gid
    val name: String,
    val screen_name: String?,
    val is_closed: Int,
    val type: String?,
    val photo_100: String?
)

data class GroupFull(
    val id: Long,
    val name: String,
    val screen_name: String?,
    val is_closed: Int,
    val deactivated: String?,
    val type: String?,
    val photo_100: String?,
    val members_count: Int?,
    val activity: String?,
    val description: String?,
    val status: String?
)

// ВК теперь оборачивает список групп в объект "groups"
data class VkGroupsWrapper(val groups: List<GroupFull>)

data class GroupsGetByIdResponse(
    val response: VkGroupsWrapper?, 
    val error: VkError? = null
)
