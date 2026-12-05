package com.example.vkoldgroups

data class VkError(val error_code: Int, val error_msg: String)

data class VkListResponse<T>(val count: Int, val items: List<T>)

data class VkResponse<T>(val response: VkListResponse<T>?, val error: VkError? = null)

data class GroupSearchItem(
    val id: Long,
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

data class GroupsGetByIdResponse(
    val response: List<GroupFull>?, 
    val error: VkError? = null
)

// --- МОДЕЛИ ДЛЯ ПОИСКА ПОСТОВ ---
data class PostItem(
    val id: Long,
    val owner_id: Long,
    val from_id: Long,
    val date: Long,
    val text: String,
    val likes: LikesInfo?,
    val comments: CommentsInfo?
)

data class LikesInfo(val count: Int)
data class CommentsInfo(val count: Int)

data class NewsfeedSearchResponse(
    val items: List<PostItem>,
    val next_from: String?,
    val count: Int
)

data class VkPostsResponse(
    val response: NewsfeedSearchResponse?,
    val error: VkError? = null
)
