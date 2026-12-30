package com.mebudget.app.domain.parser

import com.mebudget.app.data.local.CategoryEntity
import java.util.Locale

/**
 * Precomputed, normalized keyword lookup built once per category list update
 * so typing never re-splits or re-lowercases keywords on each keystroke.
 */
data class CategoryKeywordIndex(
    val entries: List<IndexedCategoryKeywords>,
    val exactKeywordToCategoryId: Map<String, Int>
) {
    data class IndexedCategoryKeywords(
        val categoryId: Int,
        val keywords: List<String>
    )

    companion object {
        fun from(categories: List<CategoryEntity>): CategoryKeywordIndex {
            val entries = ArrayList<IndexedCategoryKeywords>(categories.size)
            val exactMap = LinkedHashMap<String, Int>()
            for (cat in categories) {
                val keywords = cat.keywords
                    .split(',')
                    .mapNotNull { raw ->
                        raw.trim().lowercase(Locale.ROOT).takeIf { it.isNotEmpty() }
                    }
                entries.add(IndexedCategoryKeywords(cat.id, keywords))
                for (kw in keywords) {
                    exactMap.putIfAbsent(kw, cat.id)
                }
            }
            return CategoryKeywordIndex(entries, exactMap)
        }
    }
}
