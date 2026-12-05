package com.example.vkoldgroups

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.vkoldgroups.databinding.ActivityMainBinding
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val adapter = GroupsAdapter()
    private val prefs by lazy { getSharedPreferences("vk", MODE_PRIVATE) }

    // Пороги возраста ≈ диапазонам ID. Чем меньше ID, тем старше сообщество.
    private val agePresets = listOf(
        "Возраст не важен" to Long.MAX_VALUE,
        "Совсем старые — ID до 10 000 (≈2007–2008)" to 10_000L,
        "Старые — ID до 100 000 (≈2010)" to 100_000L,
        "ID до 1 000 000 (≈2012)" to 1_000_000L,
        "ID до 50 000 000 (≈2015)" to 50_000_000L
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.etToken.setText(prefs.getString("token", ""))

        binding.spType.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item,
            listOf("Все типы", "Группы", "Страницы", "События")
        )
        binding.spAge.adapter = ArrayAdapter(
            this, android.R.layout.simple_spinner_dropdown_item,
            agePresets.map { it.first }
        )

        binding.rvResults.layoutManager = LinearLayoutManager(this)
        binding.rvResults.adapter = adapter

        binding.btnSearch.setOnClickListener { search() }
    }

    private fun search() {
        val token = binding.etToken.text.toString().trim()
        val query = binding.etQuery.text.toString().trim()
        prefs.edit().putString("token", token).apply()

        if (token.isEmpty() || query.isEmpty()) {
            binding.tvError.text = "Введите токен и ключевые слова"
            return
        }

        val filters = SearchFilters(
            query = query,
            cityId = binding.etCity.text.toString().toIntOrNull(),
            type = when (binding.spType.selectedItemPosition) {
                1 -> GroupType.GROUP; 2 -> GroupType.PAGE; 3 -> GroupType.EVENT
                else -> GroupType.ALL
            },
            maxGroupId = agePresets[binding.spAge.selectedItemPosition].second,
            minMembers = binding.etMinMembers.text.toString().toIntOrNull() ?: 0,
            excludeClosed = binding.swExcludeClosed.isChecked,
            excludeDead = binding.swExcludeDead.isChecked
        )

        lifecycleScope.launch {
            setLoading(true)
            binding.tvError.text = ""
            try {
                val groups = VkRepository(RetrofitClient.api, token).searchOldGroups(filters)
                adapter.submitList(groups)
                if (groups.isEmpty()) {
                    binding.tvError.text =
                        "Ничего не найдено. Учтите: VK отдаёт максимум ~1000 результатов на запрос — попробуйте более точные слова или город."
                }
            } catch (e: Exception) {
                binding.tvError.text = e.message ?: "Ошибка запроса"
            }
            setLoading(false)
        }
    }

    private fun setLoading(loading: Boolean) {
        binding.progress.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnSearch.isEnabled = !loading
    }
}
