package com.larp.blockverse

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

private val DEVICES = listOf("phone" to "Ponsel Standar", "computer" to "Komputer", "console" to "Konsol")
private val COUNTRIES = listOf(
    "ID" to "Indonesia", "all" to "Semua Negara", "US" to "Amerika Serikat", "BR" to "Brasil", "JP" to "Jepang"
)
private val FAKE = listOf(
    "Budi_Pro", "SitiGamer", "RioBuilder", "NaraStar", "DikaOfficial", "LunaBlox",
    "FajarX", "MayaPlays", "KenzoRBLX", "AyuCute", "TomiVerse", "ZaraSpeed"
)
private val FAKE_MSG = listOf("ayo main!", "gg tadi", "online ga?", "join server aku", "wkwk", "nanti malam ya")

@Composable
fun HomeTab(label: String, selected: Boolean, badge: String?, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                label, fontSize = 18.sp, fontWeight = FontWeight.Medium,
                color = if (selected) Color.White else cMuted
            )
            if (badge != null) {
                Spacer(Modifier.width(8.dp))
                Surface(shape = RoundedCornerShape(50), color = Color(0xFF2A2C31)) {
                    Text(badge, fontSize = 14.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(if (selected) Color.White else Color(0xFF2A2C31)))
    }
}

@Composable
fun CircleAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(Modifier.width(84.dp).clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(76.dp).clip(CircleShape).background(Color(0xFF2A2C31)),
            contentAlignment = Alignment.Center
        ) { Icon(icon, null, Modifier.size(34.dp)) }
        Spacer(Modifier.height(6.dp))
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun HomeV3(
    st: AppState, onMenu: () -> Unit, onSearch: () -> Unit, onWallet: () -> Unit, onBell: () -> Unit,
    openGame: (Game) -> Unit, openProfile: () -> Unit, openMarket: () -> Unit,
    addFriend: () -> Unit, share: () -> Unit
) {
    var sub by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { Feed.load() }
    LaunchedEffect(Unit) { Market.ensure() }
    val screenW = LocalConfiguration.current.screenWidthDp.dp

    Column(Modifier.fillMaxSize()) {
        TopBar(null, onMenu) { StdActions(st, onSearch, onWallet, onBell) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            HomeTab("Untukmu", sub == 0, null, Modifier.weight(1f)) { sub = 0 }
            HomeTab("Plus Days", sub == 1, "Baru", Modifier.weight(1f)) { sub = 1 }
        }
        if (sub == 1) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                PlusDaysSection(st) { openMarket() }
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                item {
                    Row(
                        Modifier.fillMaxWidth().clickable(onClick = openProfile),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Headshot(st, 44.dp, 2.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            st.display, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
                        )
                        if (st.verified) {
                            Spacer(Modifier.width(6.dp))
                            Icon(painterResource(R.drawable.ic_verified), null, Modifier.size(20.dp), tint = Color.Unspecified)
                        }
                        if (st.premium) {
                            Spacer(Modifier.width(8.dp))
                            Surface(shape = RoundedCornerShape(4.dp), color = Color(0xFFFFB020)) {
                                Text(
                                    "PLUS", fontSize = 10.sp, color = Color.Black, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp), color = cCard,
                        modifier = Modifier.fillMaxWidth().clickable(onClick = openMarket)
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(72.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF2A2C31))) {
                                val first = plusItems().firstOrNull()
                                AsyncImage(
                                    model = first?.let { thumbs[it.assetId] }, contentDescription = null,
                                    contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(4.dp)
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text("3 item baru Plus Days", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text("Item baru setiap 24 jam.", fontSize = 15.sp, color = cMuted)
                            }
                            Text("›", fontSize = 30.sp)
                        }
                    }
                }
                if (st.userId == 0L) {
                    item {
                        Surface(shape = RoundedCornerShape(14.dp), color = cCard, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Hubungkan akun Roblox", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text(
                                    "Masukkan username agar avatar dan nama tampil asli (data publik, tanpa login).",
                                    color = cMuted, fontSize = 14.sp
                                )
                                Button(onClick = onWallet) { Text("Hubungkan") }
                            }
                        }
                    }
                }
                if (st.fakeFriends == 0) {
                    item {
                        Row(verticalAlignment = Alignment.Top) {
                            CircleAction(Icons.Filled.Add, "Tambah teman", addFriend)
                            Spacer(Modifier.width(12.dp))
                            CircleAction(Icons.Filled.Share, "Bagikan", share)
                            Spacer(Modifier.width(14.dp))
                            Text(
                                buildAnnotatedString {
                                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Ayo main ") }
                                    append("Mulailah dengan menambahkan teman.")
                                },
                                fontSize = 17.sp, modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                if (Feed.loading && Feed.rows.isEmpty()) {
                    item {
                        Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
                if (Feed.rows.isEmpty() && Feed.error != null) {
                    item {
                        Column {
                            Text("Error: ${Feed.error ?: ""}", color = Color(0xFFFF6B6B))
                            Button(onClick = { scope.launch { Feed.load(true) } }) { Text("Coba lagi") }
                        }
                    }
                }
                val rec = Feed.rows.firstOrNull()?.second ?: emptyList()
                if (rec.isNotEmpty()) {
                    item {
                        Column {
                            Text("Direkomendasikan untukmu", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(12.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(rec.take(10)) { g -> BigGameCard(g, screenW * 0.86f) { openGame(g) } }
                            }
                        }
                    }
                }
                items(Feed.rows.drop(1)) { r ->
                    Column {
                        SectionTitle(r.first)
                        Spacer(Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(r.second) { g -> GameTile(g, 104.dp) { openGame(g) } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FilterPill(label: String, options: List<Pair<String, String>>, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Surface(shape = RoundedCornerShape(50), color = Color.White, modifier = Modifier.clickable { open = true }) {
            Row(Modifier.padding(start = 18.dp, end = 10.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = Color.Black, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                Icon(Icons.Filled.KeyboardArrowDown, null, tint = Color.Black)
            }
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (k, v) ->
                DropdownMenuItem(text = { Text(v) }, onClick = { open = false; onPick(k) })
            }
        }
    }
}

@Composable
fun TeratasScreen(
    st: AppState, onMenu: () -> Unit, onSearch: () -> Unit, onWallet: () -> Unit, onBell: () -> Unit,
    openGame: (Game) -> Unit
) {
    val scope = rememberCoroutineScope()
    LaunchedEffect(Feed.device, Feed.country) { Feed.load() }
    Column(Modifier.fillMaxSize()) {
        TopBar("Teratas", onMenu) { StdActions(st, onSearch, onWallet, onBell) }
        LazyColumn(
            Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterPill(DEVICES.firstOrNull { it.first == Feed.device }?.second ?: "Perangkat", DEVICES) { Feed.device = it }
                    FilterPill(COUNTRIES.firstOrNull { it.first == Feed.country }?.second ?: "Negara", COUNTRIES) { Feed.country = it }
                }
            }
            if (Feed.loading && Feed.rows.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            if (Feed.rows.isEmpty() && Feed.error != null) {
                item {
                    Column {
                        Text("Error: ${Feed.error ?: ""}", color = Color(0xFFFF6B6B))
                        Button(onClick = { scope.launch { Feed.load(true) } }) { Text("Coba lagi") }
                    }
                }
            }
            items(Feed.rows) { r ->
                Column {
                    SectionTitle(r.first)
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(r.second) { g -> GameTile(g, 104.dp) { openGame(g) } }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatScreen(st: AppState, onMenu: () -> Unit, onSearch: () -> Unit, onAddFriend: () -> Unit) {
    val names = remember(st.fakeFriends) {
        (0 until minOf(st.fakeFriends, 20)).map { FAKE[it % FAKE.size] + (if (it >= FAKE.size) "$it" else "") }
    }
    Column(Modifier.fillMaxSize().background(cTeal)) {
        TopBar("Chat", onMenu) {
            IconButton(onClick = onSearch) { Icon(Icons.Filled.Search, null, Modifier.size(30.dp)) }
            IconButton(onClick = onAddFriend) { Icon(Icons.Filled.Edit, null, Modifier.size(28.dp)) }
        }
        if (names.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
            ) {
                Box(
                    Modifier.size(140.dp).rotate(-12f).border(2.dp, Color(0xFFBFD0C9), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Filled.Person, null, Modifier.size(80.dp), tint = Color(0xFFBFD0C9)) }
                Spacer(Modifier.height(40.dp))
                Text("Tambahkan Teman", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(
                    "Kamu belum menambahkan satu teman pun. Untuk memulai, cari dan tambahkan temanmu.",
                    color = Color(0xFFBFD0C9), fontSize = 17.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onAddFriend, modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF7F7F8), contentColor = Color.Black)
                ) { Text("Tambahkan Teman", fontSize = 17.sp) }
            }
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(names.size) { i ->
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(52.dp).clip(CircleShape).background(cTealCard),
                            contentAlignment = Alignment.Center
                        ) { Text(names[i].take(1), fontSize = 20.sp, fontWeight = FontWeight.Bold) }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(names[i], fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text(FAKE_MSG[i % FAKE_MSG.size], color = Color(0xFFBFD0C9), fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}
