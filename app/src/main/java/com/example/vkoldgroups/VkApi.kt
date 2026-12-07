package com.example.vkoldgroups

import retrofit2.http.GET
import retrofit2.http.Query

interface VkApi {

    @GET("groups.search")
    suspend fun searchGroups(
        @Query("q") q: String,
        @Query("type") type: String?,
        @Query("city_id") cityId: Int?,
        @Query("sort") sort: Int,
        @Query("count") count: Int,
        @Query("offset") offset: Int,
        @Query("fields") fields: String = "photo_100",
        @Query("access_token") token: String,
        @Query("v") version: String = "5.131"
    ): VkResponse<GroupSearchItem>

    @GET("groups.getById")
    suspend fun getGroupsById(
        @Query("group_ids") ids: String,
        @Query("fields") fields: String = "photo_100,members_count,activity,description,status",
        @Query("access_token") token: String,
        @Query("v") version: String = "5.131"
    ): GroupsGetByIdResponse

    @GET("newsfeed.search")
    suspend fun searchPosts(
        @Query("q") q: String,
        @Query("start_time") startTime: Long? = null,
        @Query("end_time") endTime: Long? = null,
        @Query("count") count: Int = 100,
        @Query("start_from") startFrom: String? = null,
        @Query("access_token") token: String,
        @Query("v") version: String = "5.131"
    ): VkPostsResponse

    @GET("users.search")
    suspend fun searchUsers(
        @Query("q") q: String,
        @Query("count") count: Int = 100,
        @Query("fields") fields: String = "photo_100,city,status",
        @Query("from_list") fromList: String = "all", // <-- ВОТ ОН, ПОИСК ПО НИКАМ
        @Query("access_token") token: String,
        @Query("v") version: String = "5.131"
    ): VkUsersResponse
}
