package com.example.vkoldgroups

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.vkoldgroups.databinding.ActivityMainBinding
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val groupsAdapter = GroupsAdapter()
    private val postsAdapter = PostsAdapter()
    private val usersAdapter = UsersAdapter()
    private val idsAdapter = GroupsAdapter()
    private val prefs by lazy { getSharedPreferences("vk", MODE_PRIVATE) }

    // Переменные для пагинации (листания) в правом меню
    private var currentStartId: Long = 0L
    private var currentCount: Int = 100

    private val years = (2007..2024).map { it.toString() }.toMutableList().apply { add(0, "Любой") }
    private val yearToMaxId = mapOf(
        "2007" to 3_000_000L, "2008" to 7_000_000L, "2009" to 15_000_000L,
        "2010" to 30_000_000L, "2011" to 50_000_000L, "2012" to 70_000_000L,
        "2013" to 90_000_000L, "2014" to 110_000_000L, "2015" to 130_000_000L,
        "2016" to 150_000_000L, "2017" to 170_000_000L, "2018" to 190_000_000L,
        "2019" to 210_000_000L, "2020" to 230_000_000L, "2021" to 250_000_000L,
        "2022" to 270_000_000L, "2023" to 290_000_000L, "2024" to Long.MAX_VALUE
    )

    private val sortOptions = listOf(
        "По релевантности (0)", "По скорости роста (1)", "По кол-ву участников (2)",
        "Сначала новые (3)", "Сначала старые (4)"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // --- НАСТРОЙКА ПРАВОГО МЕНЮ (ПОИСК ПО ID) ---
        binding.btnOpenIdSearch.setOnClickListener {
            binding.drawerLayout.openDrawer(GravityCompat.END)
        }
        binding.rvIdsResults.layoutManager = LinearLayoutManager(this)
        binding.rvIdsResults.adapter = idsAdapter
        
        // Спиннер для фильтра типов в меню ID
        binding.spIdType.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, listOf("Все типы", "Группы", "События"))
        
        binding.btnSearchByIds.setOnClickListener { 
            // При новом поиске сбрасываем ID на начальный
            currentStartId = binding.etStartId.text.toString().toLongOrNull() ?: 997L
            currentCount = binding.etCountIds.text.toString().toIntOrNull() ?: 100
            searchByIds() 
        }
        
        binding.btnNextIds.setOnClickListener { 
            currentStartId += currentCount
            searchByIds() 
        }
        
        binding.btnPrevIds.setOnClickListener { 
            currentStartId -= currentCount
            if (currentStartId < 0) currentStartId = 0
            searchByIds() 
        }

        // --- НАСТРОЙКА ОСНОВНОГО ЭКРАНА ---
        binding.etToken.setText(prefs.getString("token", ""))
        
        binding.spType.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item,
            listOf("Все типы", "Группы", "Страницы", "События", "Пользователи (Люди)")
        )
        
        val yearAdapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, years)
        binding.spYearFrom.adapter = yearAdapter
        binding.spYearTo.adapter = yearAdapter
        binding.spYearFrom.setSelection(0)
        binding.spYearTo.setSelection(0)

        binding.spSort.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, sortOptions)
        binding.spSort.setSelection(0)

        binding.rvResults.layoutManager = LinearLayoutManager(this)
        binding.rvResults.adapter = groupsAdapter

        binding.btnSearch.setOnClickListener { search() }
    }

    private fun searchByIds() {
        val token = binding.etToken.text.toString().trim()
        
        if (token.isEmpty()) {
            binding.tvError.text = "Введите токен на главном экране!"
            return
        }

        lifecycleScope.launch {
            binding.progressIds.visibility = View.VISIBLE
            binding.tvError.text = ""
            try {
                // Генерируем список ID от текущего до текущего + количество
                val idList = (currentStartId until currentStartId + currentCount).toList()
                val repo = VkRepository(RetrofitClient.api, token)
                var groups = repo.getGroupsByIds(idList)

                // ФИЛЬТР УДАЛЕННЫХ (Проверяем и deactivated, и название "DELETED")
                if (binding.swIdExcludeDead.isChecked) {
                    groups = groups.filter { 
                        it.deactivated == null && it.name.uppercase() != "DELETED" 
                    }
                }
                
                // ФИЛЬТР ЗАКРЫТЫХ
                if (binding.swIdExcludeClosed.isChecked) {
                    groups = groups.filter { it.is_closed == 0 }
                }
                
                // ФИЛЬТР ПО ТИПУ (Группы/События)
                when (binding.spIdType.selectedItemPosition) {
                    1 -> groups = groups.filter { it.type == "group" }
                    2 -> groups = groups.filter { it.type == "event" }
                }

                idsAdapter.submitList(groups)
                
            } catch (e: Exception) {
                binding.tvError.text = "Ошибка ID: ${e.message}"
            } finally {
                binding.progressIds.visibility = View.GONE
            }
        }
    }

    private fun search() {
        val token = binding.etToken.text.toString().trim()
        val query = binding.etQuery.text.toString().trim()
        prefs.edit().putString("token", token).apply()

        if (token.isEmpty() || query.isEmpty()) {
            binding.tvError.text = "Введите токен и ключевые слова"
            return
        }

        val searchPosts = binding.swSearchPosts.isChecked
        val fromYear = years[binding.spYearFrom.selectedItemPosition]
        val toYear = years[binding.spYearTo.selectedItemPosition]

        val minId = if (fromYear == "Любой") 0L else {
            val prevYear = (fromYear.toInt() - 1).toString()
            yearToMaxId[prevYear] ?: 0L
        }
        val maxId = if (toYear == "Любой") Long.MAX_VALUE else {
            yearToMaxId[toYear] ?: Long.MAX_VALUE
        }

        val startTime = if (fromYear != "Любой") getStartOfYearUnix(fromYear.toInt()) else null
        val endTime = if (toYear != "Любой") getEndOfYearUnix(toYear.toInt()) else null
        val selectedSort = binding.spSort.selectedItemPosition
        val isUserSearch = binding.spType.selectedItemPosition == 4

        val filters = SearchFilters(
            query = query,
            cityId = binding.etCity.text.toString().toIntOrNull(),
            type = when (binding.spType.selectedItemPosition) {
                1 -> GroupType.GROUP; 2 -> GroupType.PAGE; 3 -> GroupType.EVENT; 4 -> GroupType.USER; else -> GroupType.ALL
            },
            sort = selectedSort,
            minGroupId = minId,
            maxGroupId = maxId,
            minMembers = binding.etMinMembers.text.toString().toIntOrNull() ?: 0,
            excludeClosed = binding.swExcludeClosed.isChecked,
            excludeDead = binding.swExcludeDead.isChecked,
            searchPosts = searchPosts,
            startTime = startTime,
            endTime = endTime,
            searchInDescription = binding.swSearchInDesc.isChecked,
            searchUsers = isUserSearch
        )

        lifecycleScope.launch {
            setLoading(true)
            binding.tvError.text = ""
            try {
                val repo = VkRepository(RetrofitClient.api, token)
                
                if (isUserSearch) {
                    binding.rvResults.adapter = usersAdapter
                    val users = repo.searchUsers(filters)
                    usersAdapter.submitList(users)
                } else if (searchPosts) {
                    binding.rvResults.adapter = postsAdapter
                    val posts = repo.searchPosts(filters)
                    postsAdapter.submitList(posts)
                    if (posts.isEmpty()) binding.tvError.text = "Постов за этот период не найдено."
                } else {
                    binding.rvResults.adapter = groupsAdapter
                    val groups = repo.searchOldGroups(filters)
                    groupsAdapter.submitList(groups)
                    if (groups.isEmpty()) binding.tvError.text = "Групп не найдено."
                }
            } catch (e: Exception) {
                binding.tvError.text = "Ошибка: ${e.message}"
            } finally {
                setLoading(false)
            }
        }
    }

    private fun getStartOfYearUnix(year: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.set(year, Calendar.JANUARY, 1, 0, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis / 1000
    }

    private fun getEndOfYearUnix(year: Int): Long {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.set(year, Calendar.DECEMBER, 31, 23, 59, 59)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis / 1000
    }

    private fun setLoading(on: Boolean) {
        binding.progress.visibility = if (on) View.VISIBLE else View.GONE
        binding.btnSearch.isEnabled = !on
    }
}
