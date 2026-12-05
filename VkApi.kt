package com.example.vkoldgroups

import retrofit2.http.GET
import retrofit2.http.Query

interface VkApi {

    // https://dev.vk.com/method/groups.search
    @GET("groups.search")
    suspend fun searchGroups(
        @Query("q") q: String,
        @Query("type") type: String?,
        @Query("city_id") cityId: Int?,
        @Query("sort") sort: Int = 0,
        @Query("count") count: Int,
        @Query("offset") offset: Int,
        @Query("access_token") token: String,
        @Query("v") version: String = "5.131"
    ): VkResponse<GroupSearchItem>

    // https://dev.vk.com/method/groups.getById
    @GET("groups.getById")
    suspend fun getGroupsById(
        @Query("group_ids") ids: String,
        @Query("fields") fields: String = "photo_100,members_count,activity,description,status"
        @Query("access_token") token: String,
        @Query("v") version: String = "5.131"
    ): GroupsGetByIdResponse
}
