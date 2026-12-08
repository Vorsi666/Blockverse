package com.larp.blockverse

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class Game(
    val universeId: Long,
    val placeId: Long,
    val name: String,
    val players: Int,
    val up: Int,
    val down: Int,
    val icon: String?
)

data class User(val id: Long, val name: String, val display: String, val head: String? = null)

data class GameInfo(
    val desc: String,
    val playing: Long,
    val visits: Long,
    val fav: Long,
    val maxPlayers: Int,
    val creator: String,
    val genre: String
)

data class UserInfo(
    val desc: String,
    val created: String,
    val friends: Long,
    val followers: Long,
    val following: Long
)

// Semua endpoint = API publik Roblox (tanpa login). Panggil dari thread IO.
object Api {
    fun call(url: String, body: String? = null): JSONObject {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 15000
        c.setRequestProperty("Accept", "application/json")
        c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 13) Blockverse/1.0")
        if (body != null) {
            c.requestMethod = "POST"
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json")
            c.outputStream.use { it.write(body.toByteArray()) }
        }
        val code = c.responseCode
        if (code !in 200..299) throw RuntimeException("HTTP $code")
        return JSONObject(c.inputStream.bufferedReader().use { it.readText() })
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun parseGames(j: JSONObject): List<Game> {
        val a = j.optJSONArray("games") ?: return emptyList()
        return (0 until a.length()).map {
            val o = a.getJSONObject(it)
            Game(
                o.optLong("universeId"), o.optLong("placeId"), o.optString("name"),
                o.optInt("playerCount"), o.optInt("totalUpVotes"), o.optInt("totalDownVotes"), null
            )
        }
    }

    private fun withIcons(list: List<Game>): List<Game> {
        if (list.isEmpty()) return list
        val ids = list.map { it.universeId }.distinct().take(100).joinToString(",")
        val map = HashMap<Long, String>()
        runCatching {
            val d = call(
                "https://thumbnails.roblox.com/v1/games/icons?universeIds=$ids" +
                    "&returnPolicy=PlaceHolder&size=256x256&format=Png&isCircular=false"
            ).optJSONArray("data")
            if (d != null) for (i in 0 until d.length()) {
                val o = d.getJSONObject(i)
                map[o.optLong("targetId")] = o.optString("imageUrl")
            }
        }
        return list.map { it.copy(icon = map[it.universeId]) }
    }

    private fun heads(ids: List<Long>): Map<Long, String> {
        val map = HashMap<Long, String>()
        if (ids.isEmpty()) return map
        runCatching {
            val d = call(
                "https://thumbnails.roblox.com/v1/users/avatar-headshot?userIds=${ids.joinToString(",")}" +
                    "&size=150x150&format=Png&isCircular=false"
            ).optJSONArray("data")
            if (d != null) for (i in 0 until d.length()) {
                val o = d.getJSONObject(i)
                map[o.optLong("targetId")] = o.optString("imageUrl")
            }
        }
        return map
    }

    fun homeRows(): List<Pair<String, List<Game>>> {
        val rows = ArrayList<Pair<String, List<Game>>>()
        runCatching {
            val a = call("https://games.roblox.com/v1/games/sorts?model.gameSortsContext=GamesDefaultSorts")
                .optJSONArray("sorts")
            if (a != null) for (i in 0 until a.length()) {
                if (rows.size >= 5) break
                val o = a.getJSONObject(i)
                val t = o.optString("token")
                if (t.isEmpty()) continue
                val g = parseGames(
                    call("https://games.roblox.com/v1/games/list?model.sortToken=${enc(t)}&model.startRows=0&model.maxRows=15")
                )
                val title = o.optString("displayName").ifEmpty { o.optString("name") }
                if (g.isNotEmpty()) rows.add(title to g)
            }
        }
        if (rows.isEmpty()) {
            for (k in listOf("obby", "tycoon", "simulator", "horror", "anime")) {
                runCatching {
                    val g = parseGames(
                        call("https://games.roblox.com/v1/games/list?model.keyword=${enc(k)}&model.startRows=0&model.maxRows=15")
                    )
                    if (g.isNotEmpty()) rows.add(k.replaceFirstChar { it.uppercase() } to g)
                }
            }
        }
        if (rows.isEmpty()) throw RuntimeException("Gagal memuat data dari Roblox")
        val all = withIcons(rows.flatMap { it.second }).associateBy { it.universeId }
        return rows.map { r -> r.first to r.second.map { all[it.universeId] ?: it } }
    }

    fun searchGames(q: String): List<Game> = withIcons(
        parseGames(call("https://games.roblox.com/v1/games/list?model.keyword=${enc(q)}&model.startRows=0&model.maxRows=30"))
    )

    fun searchUsers(q: String): List<User> {
        val a = call("https://users.roblox.com/v1/users/search?keyword=${enc(q)}&limit=10")
            .optJSONArray("data") ?: return emptyList()
        val l = (0 until a.length()).map {
            val o = a.getJSONObject(it)
            User(o.optLong("id"), o.optString("name"), o.optString("displayName"))
        }
        val h = heads(l.map { it.id })
        return l.map { it.copy(head = h[it.id]) }
    }

    fun resolve(name: String): User? {
        val body = JSONObject()
            .put("usernames", JSONArray().put(name))
            .put("excludeBannedUsers", true)
            .toString()
        val a = call("https://users.roblox.com/v1/usernames/users", body).optJSONArray("data") ?: return null
        if (a.length() == 0) return null
        val o = a.getJSONObject(0)
        return User(o.optLong("id"), o.optString("name"), o.optString("displayName"))
    }

    fun headshot(id: Long): String? = heads(listOf(id))[id]

    fun avatar(id: Long): String? = runCatching {
        call("https://thumbnails.roblox.com/v1/users/avatar?userIds=$id&size=420x420&format=Png&isCircular=false")
            .optJSONArray("data")?.getJSONObject(0)?.optString("imageUrl")
    }.getOrNull()

    fun gameInfo(uid: Long): GameInfo {
        val o = call("https://games.roblox.com/v1/games?universeIds=$uid").getJSONArray("data").getJSONObject(0)
        return GameInfo(
            o.optString("description"), o.optLong("playing"), o.optLong("visits"),
            o.optLong("favoritedCount"), o.optInt("maxPlayers"),
            o.optJSONObject("creator")?.optString("name") ?: "-", o.optString("genre")
        )
    }

    fun userInfo(id: Long): UserInfo {
        val o = call("https://users.roblox.com/v1/users/$id")
        fun cnt(p: String): Long =
            runCatching { call("https://friends.roblox.com/v1/users/$id/$p/count").optLong("count") }.getOrDefault(0L)
        return UserInfo(o.optString("description"), o.optString("created").take(10), cnt("friends"), cnt("followers"), cnt("followings"))
    }
}
