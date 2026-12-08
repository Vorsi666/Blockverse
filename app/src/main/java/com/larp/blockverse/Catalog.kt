package com.larp.blockverse

import java.net.URLEncoder

// Semua endpoint publik Roblox, tanpa login.
object Catalog {
    private val QUERIES = listOf(
        "dominus", "valkyrie helm", "sparkle time", "fedora", "crown", "wings",
        "sword", "headphones", "horns", "jetpack", "mask"
    )

    fun load(): List<Item> {
        val seen = HashSet<Long>()
        val out = ArrayList<Item>()
        for (k in QUERIES) {
            try {
                val a = Api.call(
                    "https://catalog.roblox.com/v1/search/items/details?Keyword=" +
                        URLEncoder.encode(k, "UTF-8") + "&Limit=30&SortType=2"
                ).optJSONArray("data")
                if (a != null) {
                    for (i in 0 until a.length()) {
                        val o = a.getJSONObject(i)
                        var p = o.optLong("price", 0L)
                        if (p <= 0L) p = o.optLong("lowestPrice", 0L)
                        val id = o.optLong("id")
                        if (o.optString("itemType") == "Asset" && p > 0L && seen.add(id)) {
                            out.add(
                                Item(
                                    id,
                                    o.optString("name").replace("|", " ").replace("\n", " "),
                                    p.coerceAtMost(MAX_ROBUX.toLong()).toInt()
                                )
                            )
                        }
                    }
                }
            } catch (e: Exception) {
                // lewati query yang gagal (misal kena rate limit)
            }
            Thread.sleep(150)
        }
        if (out.isEmpty()) throw RuntimeException("Katalog Roblox gagal dimuat")
        return out
    }

    fun details(id: Long): Item {
        val o = Api.call("https://economy.roblox.com/v2/assets/$id/details")
        val name = o.optString("Name").ifBlank { throw RuntimeException("Item tidak ditemukan") }
        val p = o.optLong("PriceInRobux", 0L).coerceIn(0L, MAX_ROBUX.toLong()).toInt()
        return Item(id, name.replace("|", " ").replace("\n", " "), p)
    }

    fun thumbs(ids: List<Long>): Map<Long, String> {
        val m = HashMap<Long, String>()
        for (chunk in ids.chunked(100)) {
            try {
                val d = Api.call(
                    "https://thumbnails.roblox.com/v1/assets?assetIds=${chunk.joinToString(",")}" +
                        "&returnPolicy=PlaceHolder&size=420x420&format=Png&isCircular=false"
                ).optJSONArray("data")
                if (d != null) {
                    for (i in 0 until d.length()) {
                        val o = d.getJSONObject(i)
                        val u = o.optString("imageUrl")
                        if (u.isNotBlank()) m[o.optLong("targetId")] = u
                    }
                }
            } catch (e: Exception) {
                // thumbnail gagal, tampil placeholder
            }
        }
        return m
    }
}
