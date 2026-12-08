package com.larp.blockverse

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.URLEncoder
import java.util.UUID

object Feed {
    var rows by mutableStateOf<List<Pair<String, List<Game>>>>(emptyList())
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var device by mutableStateOf("phone")
    var country by mutableStateOf("ID")
    val wide = mutableStateMapOf<Long, String>()
    private var loadedKey = ""

    suspend fun load(force: Boolean = false) {
        val key = "$device|$country"
        if (!force && loadedKey == key && rows.isNotEmpty()) return
        loading = true
        error = null
        try {
            val r = withContext(Dispatchers.IO) { fetch(device, country) }
            rows = r
            loadedKey = key
            loading = false
            val ids = r.flatMap { row -> row.second.map { it.universeId } }.distinct().take(60)
            wide.putAll(withContext(Dispatchers.IO) { wideThumbs(ids) })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.message ?: "Gagal memuat"
        } finally {
            loading = false
        }
    }

    private fun fetch(device: String, country: String): List<Pair<String, List<Game>>> {
        val rows = ArrayList<Pair<String, List<Game>>>()
        runCatching {
            val a = Api.call(
                "https://apis.roblox.com/explore-api/v1/get-sorts?sessionId=${UUID.randomUUID()}" +
                    "&device=$device&country=$country"
            ).optJSONArray("sorts")
            if (a != null) for (i in 0 until a.length()) {
                val o = a.getJSONObject(i)
                val g = o.optJSONArray("games") ?: continue
                val list = parse(g)
                if (list.isNotEmpty() && rows.size < 8) {
                    val title = o.optString("sortDisplayName").ifBlank { o.optString("sortId") }
                    rows.add(title to list)
                }
            }
        }
        if (rows.isEmpty()) return Api.homeRows()
        val icons = icons(rows.flatMap { r -> r.second.map { it.universeId } }.distinct())
        return rows.map { r -> r.first to r.second.map { g -> g.copy(icon = icons[g.universeId]) } }
    }

    private fun parse(a: JSONArray): List<Game> {
        val out = ArrayList<Game>()
        for (i in 0 until minOf(a.length(), 20)) {
            val o = a.getJSONObject(i)
            val uid = o.optLong("universeId")
            if (uid == 0L) continue
            out.add(
                Game(
                    uid, o.optLong("rootPlaceId"), o.optString("name"),
                    o.optInt("playerCount"), o.optInt("totalUpVotes"), o.optInt("totalDownVotes"), null
                )
            )
        }
        return out
    }

    private fun icons(ids: List<Long>): Map<Long, String> {
        val m = HashMap<Long, String>()
        for (c in ids.chunked(100)) {
            runCatching {
                val d = Api.call(
                    "https://thumbnails.roblox.com/v1/games/icons?universeIds=${c.joinToString(",")}" +
                        "&returnPolicy=PlaceHolder&size=256x256&format=Png&isCircular=false"
                ).optJSONArray("data")
                if (d != null) for (i in 0 until d.length()) {
                    val o = d.getJSONObject(i)
                    val u = o.optString("imageUrl")
                    if (u.isNotBlank()) m[o.optLong("targetId")] = u
                }
            }
        }
        return m
    }

    private fun wideThumbs(ids: List<Long>): Map<Long, String> {
        val out = HashMap<Long, String>()
        if (ids.isEmpty()) return out
        runCatching {
            val d = Api.call(
                "https://thumbnails.roblox.com/v1/games/multiget/thumbnails?universeIds=${ids.joinToString(",")}" +
                    "&countPerUniverse=1&defaults=true&size=768x432&format=Png&isCircular=false"
            ).optJSONArray("data")
            if (d != null) for (i in 0 until d.length()) {
                val o = d.getJSONObject(i)
                val u = o.optJSONArray("thumbnails")?.optJSONObject(0)?.optString("imageUrl")
                if (!u.isNullOrBlank()) out[o.optLong("universeId")] = u
            }
        }
        return out
    }
}

object Market {
    val items = mutableStateListOf<Item>()
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    private val QUERIES = listOf("dominus", "valkyrie", "sparkle time", "fedora", "crown", "wings", "sword", "headphones")

    suspend fun ensure(force: Boolean = false) {
        if (loading) return
        if (!force && items.isNotEmpty()) return
        loading = true
        error = null
        try {
            val all = coroutineScope {
                QUERIES.map { k ->
                    async(Dispatchers.IO) { runCatching { query(k) }.getOrDefault(emptyList()) }
                }.awaitAll()
            }
            val seen = HashSet<Long>()
            val out = ArrayList<Item>()
            for (l in all) for (i in l) if (seen.add(i.assetId)) out.add(i)
            if (out.isEmpty()) throw RuntimeException("Katalog Roblox gagal dimuat")
            items.clear()
            items.addAll(out)
            loading = false
            loadThumbs(out.map { it.assetId })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.message ?: "Gagal memuat"
        } finally {
            loading = false
        }
    }

    private fun query(k: String): List<Item> {
        val a = Api.call(
            "https://catalog.roblox.com/v1/search/items/details?Keyword=" +
                URLEncoder.encode(k, "UTF-8") + "&Limit=30&SortType=2"
        ).optJSONArray("data") ?: return emptyList()
        val out = ArrayList<Item>()
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            var p = o.optLong("price", 0L)
            if (p <= 0L) p = o.optLong("lowestPrice", 0L)
            if (o.optString("itemType") == "Asset" && p > 0L) {
                out.add(
                    Item(
                        o.optLong("id"),
                        o.optString("name").replace("|", " ").replace("\n", " "),
                        p.coerceAtMost(MAX_ROBUX.toLong()).toInt()
                    )
                )
            }
        }
        return out
    }
}
