package com.example.vkoldgroups

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class VkApiException(msg: String) : Exception(msg)

class VkRepository(private val api: VkApi, private val token: String) {

    suspend fun searchOldGroups(f: SearchFilters): List<GroupFull> = withContext(Dispatchers.IO) {
        val ids = LinkedHashSet<Long>()
        var offset = 0
        val pageSize = 100
        val queryWords = f.query.lowercase().split(" ").filter { it.isNotBlank() }

        while (offset < 1000) {
            val resp = withRetrySearch {
                api.searchGroups(
                    q = f.query, 
                    type = f.type.apiValue, 
                    cityId = f.cityId, 
                    sort = f.sort, 
                    count = pageSize, 
                    offset = offset, 
                    token = token
                )
            }
            val items = resp.response?.items ?: break
            items.forEach { ids.add(it.id) }
            if (items.size < pageSize) break
            offset += pageSize
            delay(350)
        }

        val result = mutableListOf<GroupFull>()
        ids.chunked(400).forEach { chunk ->
            delay(350)
            val resp = withRetryGetById { api.getGroupsById(ids = chunk.joinToString(","), token = token) }
            
            resp.response?.forEach { g ->
                val groupName = g.name.lowercase()
                val searchSpace = if (f.searchInDescription) "$groupName ${g.description?.lowercase() ?: ""}" else groupName
                if (!queryWords.all { searchSpace.contains(it) }) return@forEach

                if (f.type == GroupType.PAGE && g.type != "page") return@forEach
                if (f.type == GroupType.GROUP && g.type != "group") return@forEach

                if (g.id < f.minGroupId || g.id > f.maxGroupId) return@forEach
                if (f.excludeClosed && g.is_closed != 0) return@forEach
                if (f.excludeDead && g.deactivated != null) return@forEach
                if ((g.members_count ?: 0) < f.minMembers) return@forEach
                
                result.add(g)
            }
        }
        result.sortedBy { it.id }
    }

    suspend fun searchPosts(f: SearchFilters): List<PostItem> = withContext(Dispatchers.IO) {
        val result = mutableListOf<PostItem>()
        var startFrom: String? = null
        val queryWords = f.query.lowercase().split(" ").filter { it.isNotBlank() }
        
        repeat(3) { 
            delay(350)
            val resp = withRetryPosts { 
                api.searchPosts(
                    q = f.query, startTime = f.startTime, endTime = f.endTime,
                    count = 100, startFrom = startFrom, token = token
                ) 
            }
            
            resp.response?.let { data ->
                val filteredPosts = data.items.filter { post ->
                    val postText = post.text.lowercase()
                    queryWords.all { word -> postText.contains(word) }
                }
                result.addAll(filteredPosts)
                startFrom = data.next_from 
            }
            if (startFrom == null) return@repeat 
        }
        result
    }

    // ПОИСК ЛЮДЕЙ С ВЫВОДОМ ОШИБКИ
    suspend fun searchUsers(f: SearchFilters): List<UserItem> = withContext(Dispatchers.IO) {
        delay(350)
        val resp = withRetryUsers { 
            api.searchUsers(q = f.query, count = 100, token = token) 
        }
        
        if (resp.error != null) {
            throw VkApiException("Ошибка ВК: ${resp.error.error_msg}")
        }
        
        resp.items ?: emptyList()
    }

    private suspend fun withRetrySearch(block: suspend () -> VkResponse<GroupSearchItem>): VkResponse<GroupSearchItem> {
        repeat(6) { attempt ->
            val r = block()
            if (r.error == null) return r
            if (r.error.error_code == 6) delay(400L * (attempt + 1)) else throw VkApiException("Ошибка VK: ${r.error.error_msg}")
        }
        throw VkApiException("Слишком много запросов (лимит VK)")
    }

    private suspend fun withRetryGetById(block: suspend () -> GroupsGetByIdResponse): GroupsGetByIdResponse {
        repeat(6) { attempt ->
            val r = block()
            if (r.error == null) return r
            if (r.error.error_code == 6) delay(400L * (attempt + 1)) else return GroupsGetByIdResponse(response = null, error = r.error)
        }
        throw VkApiException("Слишком много запросов (лимит VK)")
    }

    private suspend fun withRetryPosts(block: suspend () -> VkPostsResponse): VkPostsResponse {
        repeat(6) { attempt ->
            val r = block()
            if (r.error == null) return r
            if (r.error.error_code == 6) delay(400L * (attempt + 1)) else throw VkApiException("Ошибка постов VK: ${r.error.error_msg}")
        }
        throw VkApiException("Слишком много запросов (лимит VK)")
    }

    private suspend fun withRetryUsers(block: suspend () -> VkUsersResponse): VkUsersResponse {
        repeat(6) { attempt ->
            val r = block()
            if (r.error == null) return r
            if (r.error.error_code == 6) delay(400L * (attempt + 1)) else throw VkApiException("Ошибка людей VK: ${r.error.error_msg}")
        }
        throw VkApiException("Слишком много запросов (лимит VK)")
    }
}
