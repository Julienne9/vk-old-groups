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

        // Разбиваем поисковый запрос на отдельные слова
        val queryWords = f.query.lowercase().split(" ").filter { it.isNotBlank() }

        while (offset < 1000) {
            val resp = withRetrySearch {
                api.searchGroups(
                    q = f.query,
                    type = f.type.apiValue,
                    cityId = f.cityId,
                    count = pageSize,
                    offset = offset,
                    token = token
                )
            }
            val items = resp.response?.items ?: break
            items.forEach { ids.add(it.id) }
            if (items.size < pageSize) break
            offset += pageSize
            delay(350) // Пауза, чтобы не получить бан по лимитам
        }

        val result = mutableListOf<GroupFull>()
        ids.chunked(400).forEach { chunk ->
            delay(350)
            val resp = withRetryGetById {
                api.getGroupsById(ids = chunk.joinToString(","), token = token)
            }
            
            resp.response?.forEach { g ->
                val groupName = g.name.lowercase()
                
                // Главное изменение: проверяем, что ВСЕ слова из запроса есть в названии
                if (!queryWords.all { groupName.contains(it) }) return@forEach

                if (g.id < f.minGroupId || g.id > f.maxGroupId) return@forEach
                if (f.excludeClosed && g.is_closed != 0) return@forEach
                if (f.excludeDead && g.deactivated != null) return@forEach
                if ((g.members_count ?: 0) < f.minMembers) return@forEach
                
                result.add(g)
            }
        }
        result.sortedBy { it.id }
    }

    private suspend fun withRetrySearch(block: suspend () -> VkResponse<GroupSearchItem>): VkResponse<GroupSearchItem> {
        repeat(6) { attempt ->
            val r = block()
            if (r.error == null) return r
            if (r.error.error_code == 6) {
                delay(400L * (attempt + 1))
            } else {
                throw VkApiException("Ошибка VK: ${r.error.error_msg}")
            }
        }
        throw VkApiException("Слишком много запросов (лимит VK)")
    }

    private suspend fun withRetryGetById(block: suspend () -> GroupsGetByIdResponse): GroupsGetByIdResponse {
        repeat(6) { attempt ->
            val r = block()
            if (r.error == null) return r
            if (r.error.error_code == 6) {
                delay(400L * (attempt + 1))
            } else {
                return GroupsGetByIdResponse(response = null, error = r.error)
            }
        }
        throw VkApiException("Слишком много запросов (лимит VK)")
    }
}
