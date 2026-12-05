package com.example.vkoldgroups

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

class VkApiException(msg: String) : Exception(msg)
private class RateLimitException : Exception()

class VkRepository(private val api: VkApi, private val token: String) {

    /**
     * Возвращает подробные данные групп, прошедших фильтры.
     * Сортировка: самые старые (минимальный ID) первыми.
     */
    suspend fun searchOldGroups(f: SearchFilters): List<GroupFull> = withContext(Dispatchers.IO) {
        // 1. Собираем ID через groups.search
        //    (метод отдаёт максимум ~1000 результатов на запрос — это ограничение самого VK API)
        val ids = LinkedHashSet<Long>()
        var offset = 0
        val pageSize = 100
        while (offset < 1000) {
            val resp = withRetry {
                api.searchGroups(
                    q = f.query, type = f.type.apiValue, cityId = f.cityId,
                    count = pageSize, offset = offset, token = token
                )
            }
            val items = resp.response?.items ?: break
            items.forEach { ids.add(it.gid) }
            if (items.size < pageSize) break
            offset += pageSize
        }

        // 2. Запрашиваем детали пачками и фильтруем
        val result = mutableListOf<GroupFull>()
        ids.chunked(400).forEach { chunk ->
            val resp = withRetry {
                api.getGroupsById(ids = chunk.joinToString(","), token = token)
            }
            resp.response?.forEach { g ->
                if (g.id > f.maxGroupId) return@forEach               // фильтр «старости» по ID
                if (f.excludeClosed && g.is_closed != 0) return@forEach
                if (f.excludeDead && g.deactivated != null) return@forEach
                if ((g.members_count ?: 0) < f.minMembers) return@forEach
                result.add(g)
            }
        }
        result.sortedBy { it.id }
    }

    /** Повторные попытки при превышении лимита запросов (error_code = 6) */
    private suspend fun <T : VkResponse<*>> withRetry(block: suspend () -> T): T {
        repeat(6) { attempt ->
            val r = block()
            r.error?.let { e ->
                when (e.error_code) {
                    6 -> { delay(400L * (attempt + 1)); return@let }
                    else -> throw VkApiException("VK ${e.error_code}: ${e.error_msg}")
                }
            } ?: return r
        }
        throw RateLimitException()
    }
}
