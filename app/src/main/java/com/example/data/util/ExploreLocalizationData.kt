package com.example.data.util

import android.content.Context
import android.util.Log
import com.example.data.model.EmotionItem
import com.example.data.model.NameOfAllah
import com.example.data.model.QuranTranslation
import org.json.JSONObject

data class ResolvedEmotionContent(
    val name: String,
    val title: String,
    val meaning: String,
    val benefit: String?
)

object EmotionLocalizationData {

    private const val ASSET_FILE = "i_am_feeling_roman_urdu.json"
    private const val TAG = "EmotionLocalizationData"

    private data class RomanUrduEntry(
        val name: String?,
        val title: String?,
        val meaning: String?,
        val benefit: String?
    )

    @Volatile
    private var cachedEntries: Map<String, RomanUrduEntry>? = null

    @Synchronized
    private fun ensureLoaded(context: Context): Map<String, RomanUrduEntry> {
        cachedEntries?.let { return it }
        val loaded = try {
            val raw = context.assets.open(ASSET_FILE).bufferedReader().use { it.readText() }
            val root = JSONObject(raw)
            val entries = mutableMapOf<String, RomanUrduEntry>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (key == "format") continue
                val arr = root.optJSONArray(key) ?: continue
                if (arr.length() >= 4) {
                    entries[key] = RomanUrduEntry(
                        name = if (arr.isNull(0)) null else arr.optString(0, "").takeIf { it.isNotEmpty() },
                        title = if (arr.isNull(1)) null else arr.optString(1, "").takeIf { it.isNotEmpty() },
                        meaning = if (arr.isNull(2)) null else arr.optString(2, "").takeIf { it.isNotEmpty() },
                        benefit = if (arr.isNull(3)) null else arr.optString(3, "").takeIf { it.isNotEmpty() }
                    )
                }
            }
            entries
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load $ASSET_FILE", e)
            emptyMap()
        }
        cachedEntries = loaded
        return loaded
    }

    fun resolveEmotion(
        context: Context,
        emotion: EmotionItem,
        translation: QuranTranslation
    ): ResolvedEmotionContent {
        val dua = emotion.duaItem
        if (translation != QuranTranslation.ROMAN_URDU) {
            return ResolvedEmotionContent(
                name = emotion.name,
                title = dua.title,
                meaning = dua.translation,
                benefit = dua.benefitOrNotes
            )
        }
        val entry = ensureLoaded(context)[emotion.id]
        return ResolvedEmotionContent(
            name = entry?.name ?: emotion.name,
            title = entry?.title ?: dua.title,
            meaning = entry?.meaning ?: dua.translation,
            benefit = entry?.benefit ?: dua.benefitOrNotes
        )
    }
}

object NamesOfAllahLocalizationData {

    private const val ASSET_FILE = "names_of_allah_roman_urdu.json"
    private const val TAG = "NamesOfAllahLocData"

    @Volatile
    private var cachedMeanings: Map<Int, String>? = null

    @Synchronized
    private fun ensureLoaded(context: Context): Map<Int, String> {
        cachedMeanings?.let { return it }
        val loaded = try {
            val raw = context.assets.open(ASSET_FILE).bufferedReader().use { it.readText() }
            val root = JSONObject(raw)
            val meanings = mutableMapOf<Int, String>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val number = key.toIntOrNull() ?: continue
                if (!root.isNull(key)) {
                    val value = root.optString(key, "")
                    if (value.isNotEmpty()) meanings[number] = value
                }
            }
            meanings
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load $ASSET_FILE", e)
            emptyMap()
        }
        cachedMeanings = loaded
        return loaded
    }

    fun resolveMeaning(
        context: Context,
        item: NameOfAllah,
        translation: QuranTranslation
    ): String {
        if (translation != QuranTranslation.ROMAN_URDU) return item.englishMeaning
        return ensureLoaded(context)[item.number] ?: item.englishMeaning
    }
}
