package com.larp.blockverse

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val DAY_MS = 86_400_000L
const val MAX_ROBUX = 999_999_999

class AppState(ctx: Context) {
    private val sp = ctx.getSharedPreferences("larp", Context.MODE_PRIVATE)

    private fun load(key: String): List<String> =
        (sp.getString(key, "") ?: "").split("\n").filter { it.isNotBlank() }

    var userId by mutableLongStateOf(sp.getLong("uid", 0L))
    var username by mutableStateOf(sp.getString("username", "Guest") ?: "Guest")
    var display by mutableStateOf(sp.getString("display", "Guest") ?: "Guest")
    var robux by mutableIntStateOf(sp.getInt("robux", 1000))
    var head by mutableStateOf<String?>(null)
    var body by mutableStateOf<String?>(null)

    var premium by mutableStateOf(sp.getBoolean("premium", false))
    var verified by mutableStateOf(sp.getBoolean("verified", false))
    var fakeFriends by mutableIntStateOf(sp.getInt("ff", 0))
    var fakeFollowers by mutableIntStateOf(sp.getInt("fo", 0))
    var lastClaim by mutableLongStateOf(sp.getLong("claim", 0L))
    var streak by mutableIntStateOf(sp.getInt("streak", 0))

    val owned = mutableStateListOf<String>().apply { addAll(load("owned")) }
    val history = mutableStateListOf<String>().apply { addAll(load("history")) }
    val equipped = mutableStateListOf<String>().apply { addAll(load("equipped")) }

    fun save() {
        sp.edit()
            .putLong("uid", userId)
            .putString("username", username)
            .putString("display", display)
            .putInt("robux", robux)
            .putBoolean("premium", premium)
            .putBoolean("verified", verified)
            .putInt("ff", fakeFriends)
            .putInt("fo", fakeFollowers)
            .putLong("claim", lastClaim)
            .putInt("streak", streak)
            .putString("owned", owned.joinToString("\n"))
            .putString("history", history.joinToString("\n"))
            .putString("equipped", equipped.joinToString("\n"))
            .apply()
    }

    private fun log(text: String) {
        history.add(0, text.replace("\n", " "))
        while (history.size > 50) history.removeAt(history.size - 1)
    }

    fun setRobux(n: Int, label: String = "Saldo diatur") {
        robux = n.coerceIn(0, MAX_ROBUX)
        log("$label → R$ ${"%,d".format(robux)}")
        save()
    }

    fun addRobux(delta: Int, label: String) {
        robux = (robux.toLong() + delta).coerceIn(0L, MAX_ROBUX.toLong()).toInt()
        log("${if (delta >= 0) "+" else "-"}R$ ${"%,d".format(kotlin.math.abs(delta))} · $label")
        save()
    }

    fun buy(entry: String, name: String, price: Int): Boolean {
        if (robux < price) return false
        robux -= price
        owned.add(entry)
        log("-R$ ${"%,d".format(price)} · Beli $name")
        save()
        return true
    }

    fun grant(entry: String, name: String) {
        owned.add(entry)
        log("Item gratis · $name")
        save()
    }

    fun sell(entry: String, name: String, refund: Int) {
        if (!owned.remove(entry)) return
        equipped.remove(entry)
        robux = (robux.toLong() + refund).coerceAtMost(MAX_ROBUX.toLong()).toInt()
        log("+R$ ${"%,d".format(refund)} · Jual $name")
        save()
    }

    // true kalau berhasil (pakai atau lepas), false kalau sudah penuh (maks 8)
    fun toggleEquip(entry: String): Boolean {
        if (equipped.remove(entry)) {
            save()
            return true
        }
        if (equipped.size >= 8) return false
        equipped.add(entry)
        save()
        return true
    }

    fun claimRemainingMs(): Long {
        if (lastClaim == 0L) return 0L
        return (lastClaim + DAY_MS - System.currentTimeMillis()).coerceAtLeast(0L)
    }

    fun claimDaily(): Int {
        if (claimRemainingMs() > 0) return -1
        val now = System.currentTimeMillis()
        streak = if (lastClaim != 0L && now - lastClaim < 2 * DAY_MS) minOf(streak + 1, 7) else 1
        lastClaim = now
        val reward = 100 * streak * (if (premium) 2 else 1)
        addRobux(reward, "Hadiah harian (streak $streak)")
        return reward
    }

    fun clearHistory() {
        history.clear()
        save()
    }

    fun resetAll() {
        robux = 1000
        owned.clear()
        equipped.clear()
        history.clear()
        premium = false
        verified = false
        fakeFriends = 0
        fakeFollowers = 0
        lastClaim = 0L
        streak = 0
        save()
    }

    suspend fun refresh() {
        if (userId == 0L) return
        head = runCatching { withContext(Dispatchers.IO) { Api.headshot(userId) } }.getOrNull()
        body = runCatching { withContext(Dispatchers.IO) { Api.avatar(userId) } }.getOrNull()
    }
}
