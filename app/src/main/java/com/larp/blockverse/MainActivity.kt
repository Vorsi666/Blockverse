package com.larp.blockverse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

sealed class Nav {
    object Tabs : Nav()
    data class Detail(val g: Game) : Nav()
    data class Play(val g: Game) : Nav()
    data class Player(val u: User) : Nav()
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
    var nav by remember { mutableStateOf<Nav>(Nav.Tabs) }
    var tab by remember { mutableIntStateOf(0) }

    LaunchedEffect(st.userId) { st.refresh() }
    BackHandler(nav !is Nav.Tabs) { nav = Nav.Tabs }

    val tabs = listOf(
        "Beranda" to Icons.Filled.Home,
        "Cari" to Icons.Filled.Search,
        "Toko" to Icons.Filled.ShoppingCart,
        "Avatar" to Icons.Filled.AccountCircle,
        "Profil" to Icons.Filled.Person
    )

    when (val n = nav) {
        Nav.Tabs -> Scaffold(
            containerColor = cBg,
            bottomBar = {
                NavigationBar(containerColor = cCard) {
                    tabs.forEachIndexed { i, t ->
                        NavigationBarItem(
                            selected = tab == i, onClick = { tab = i },
                            icon = { Icon(t.second, null) }, label = { Text(t.first) }
                        )
                    }
                }
            }
        ) { pad ->
            Box(Modifier.padding(pad).fillMaxSize()) {
                when (tab) {
                    0 -> HomeScreen(st) { nav = Nav.Detail(it) }
                    1 -> SearchScreen({ nav = Nav.Detail(it) }, { nav = Nav.Player(it) })
                    2 -> ShopScreen(st)
                    3 -> AvatarScreen(st)
                    else -> ProfileScreenV2(st)
                }
            }
        }
        is Nav.Detail -> DetailScreen(n.g, back = { nav = Nav.Tabs }, play = { nav = Nav.Play(n.g) })
        is Nav.Play -> PlayScreen(n.g, st, leave = { nav = Nav.Detail(n.g) })
        is Nav.Player -> UserScreen(n.u, back = { nav = Nav.Tabs })
    }
}
