package com.larp.blockverse

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

sealed class Nav {
    object Tabs : Nav()
    data class Detail(val g: Game) : Nav()
    data class Play(val g: Game) : Nav()
    data class Player(val u: User) : Nav()
    data class Search(val players: Boolean) : Nav()
    object Profile : Nav()
    data class Editor(val market: Boolean) : Nav()
    object Settings : Nav()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = cAccent, background = cBg, surface = cCard,
                    onBackground = Color.White, onSurface = Color.White
                )
            ) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val st = remember { AppState(applicationContext) }
                    App(st)
                }
            }
        }
    }
}

@Composable
fun App(st: AppState) {
    val ctx = LocalContext.current
    var nav by remember { mutableStateOf<Nav>(Nav.Tabs) }
    var tab by remember { mutableIntStateOf(0) }
    var drawer by remember { mutableStateOf(false) }
    var last by remember { mutableStateOf<Game?>(null) }

    fun toast(s: String) { Toast.makeText(ctx, s, Toast.LENGTH_SHORT).show() }

    fun share() {
        if (st.userId == 0L) {
            toast("Hubungkan username Roblox dulu di Edit profil")
            nav = Nav.Settings
            return
        }
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "https://www.roblox.com/users/${st.userId}/profile")
        }
        ctx.startActivity(Intent.createChooser(i, "Bagikan profil"))
    }

    fun go(k: String) {
        drawer = false
        when (k) {
            "resume" -> {
                val g = last
                if (g != null) nav = Nav.Play(g) else toast("Belum ada game yang dimainkan")
            }
            "friends" -> nav = Nav.Search(true)
            "inventory" -> nav = Nav.Editor(false)
            "plus", "settings" -> nav = Nav.Settings
            else -> toast("Belum tersedia di simulator")
        }
    }

    LaunchedEffect(st.userId) { st.refresh() }
    LaunchedEffect(st.owned.size) { loadThumbs(st.owned.mapNotNull { itemOf(it) }.map { it.assetId }) }
    BackHandler(drawer) { drawer = false }
    BackHandler(nav !is Nav.Tabs && !drawer) { nav = Nav.Tabs }

    when (val n = nav) {
        Nav.Tabs -> {
            val bg = if (tab == 3) cTeal else cBg
            Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().background(bg)) {
                    Box(Modifier.weight(1f)) {
                        when (tab) {
                            0 -> HomeV3(
                                st,
                                onMenu = { drawer = true },
                                onSearch = { nav = Nav.Search(false) },
                                onWallet = { nav = Nav.Settings },
                                onBell = { toast(st.history.firstOrNull() ?: "Tidak ada notifikasi") },
                                openGame = { nav = Nav.Detail(it) },
                                openProfile = { nav = Nav.Profile },
                                openMarket = { nav = Nav.Editor(true) },
                                addFriend = { nav = Nav.Search(true) },
                                share = { share() }
                            )
                            1 -> TeratasScreen(
                                st,
                                onMenu = { drawer = true },
                                onSearch = { nav = Nav.Search(false) },
                                onWallet = { nav = Nav.Settings },
                                onBell = { toast(st.history.firstOrNull() ?: "Tidak ada notifikasi") },
                                openGame = { nav = Nav.Detail(it) }
                            )
                            else -> ChatScreen(
                                st,
                                onMenu = { drawer = true },
                                onSearch = { nav = Nav.Search(true) },
                                onAddFriend = { nav = Nav.Search(true) }
                            )
                        }
                    }
                    BottomBar(tab, bg, st, { tab = it }, { nav = Nav.Editor(false) })
                }
                if (drawer) {
                    Box(
                        Modifier.fillMaxSize().background(Color(0x99000000)).clickable(
                            indication = null, interactionSource = remember { MutableInteractionSource() }
                        ) { drawer = false }
                    )
                    DrawerPanel(st, Modifier.align(Alignment.CenterStart)) { k -> go(k) }
                }
            }
        }
        is Nav.Detail -> DetailScreen(
            n.g, back = { nav = Nav.Tabs },
            play = { last = n.g; nav = Nav.Play(n.g) }
        )
        is Nav.Play -> PlayScreen(n.g, st, leave = { nav = Nav.Detail(n.g) })
        is Nav.Player -> UserScreen(n.u, back = { nav = Nav.Tabs })
        is Nav.Search -> Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(4.dp)) {
                IconButton(onClick = { nav = Nav.Tabs }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
            }
            Box(Modifier.weight(1f)) {
                SearchScreen({ nav = Nav.Detail(it) }, { nav = Nav.Player(it) }, n.players)
            }
        }
        Nav.Profile -> ProfileV3(
            st,
            close = { nav = Nav.Tabs },
            editLook = { nav = Nav.Editor(false) },
            editProfile = { nav = Nav.Settings },
            share = { share() },
            addFriend = { nav = Nav.Search(true) }
        )
        is Nav.Editor -> AvatarEditor(
            st, n.market,
            back = { nav = Nav.Tabs },
            openWallet = { nav = Nav.Settings },
            openProfile = { nav = Nav.Profile }
        )
        Nav.Settings -> Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { nav = Nav.Tabs }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
                Text("Edit profil, dompet, dan status", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.weight(1f)) { ProfileScreenV2(st) }
        }
    }
}
