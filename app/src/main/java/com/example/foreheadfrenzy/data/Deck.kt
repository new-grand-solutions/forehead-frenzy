package com.example.foreheadfrenzy.data

import org.json.JSONArray
import org.json.JSONObject

enum class Level(val label: String, val key: String) {
    Easy("Easy", "easy"),
    Medium("Medium", "medium"),
    Hard("Hard", "hard"),
}

data class Deck(
    val id: String,
    val name: String,
    val emoji: String,
    val words: List<String>,
    /** Optional difficulty split. Decks without it use all their words for every level. */
    val levels: Map<Level, List<String>> = emptyMap(),
) {
    fun wordsFor(level: Level): List<String> = levels[level]?.takeIf { it.isNotEmpty() } ?: words
}

/**
 * Accepts either
 *   { "version": 1, "decks": [ {id, name, emoji?, words: [...]}, ... ] }
 * or a bare array of decks. Throws on anything unusable so callers never cache bad data.
 */
object DeckParser {
    fun parse(json: String): List<Deck> {
        val trimmed = json.trim()
        val array = if (trimmed.startsWith("[")) JSONArray(trimmed)
        else JSONObject(trimmed).getJSONArray("decks")

        val decks = buildList {
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                val wordsJson = o.getJSONArray("words")
                val words = buildList {
                    for (j in 0 until wordsJson.length()) {
                        val w = wordsJson.optString(j).trim()
                        if (w.isNotEmpty()) add(w)
                    }
                }.distinct()
                if (words.isEmpty()) continue
                val name = o.getString("name")
                val levels = buildMap<Level, List<String>> {
                    val lv = o.optJSONObject("levels")
                    if (lv != null) {
                        for (level in Level.entries) {
                            val arr = lv.optJSONArray(level.key) ?: continue
                            val list = buildList {
                                for (j in 0 until arr.length()) {
                                    val w = arr.optString(j).trim()
                                    if (w.isNotEmpty()) add(w)
                                }
                            }.distinct()
                            if (list.isNotEmpty()) put(level, list)
                        }
                    }
                }
                add(
                    Deck(
                        id = o.optString("id", name),
                        name = name,
                        emoji = o.optString("emoji", "🎲"),
                        words = words,
                        levels = levels,
                    )
                )
            }
        }
        require(decks.isNotEmpty()) { "No decks in JSON" }
        return decks
    }
}
