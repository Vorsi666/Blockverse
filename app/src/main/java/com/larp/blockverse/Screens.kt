package com.larp.blockverse

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

val cBg = Color(0xFF111215)
val cCard = Color(0xFF1F2125)
val cAccent = Color(0xFF335FFF)
val cGreen = Color(0xFF00B06F)
val cMuted = Color(0xFFBDBEBE)

fun fmt(n: Long): String = when {
    n >= 1_000_000_000 -> "%.1fB".format(n / 1e9)
    n >= 1_000_000 -> "%.1fM".format(n / 1e6)
    n >= 1_000 -> "%.1fK".format(n / 1e3)
    else -> n.toString()
}

fun pct(g: Game): String {
    val t = g.up + g.down
    return if (t == 0) "-" else "${g.up * 100 / t}%"
}

fun stat(g: Game) = "${pct(g)} suka · ${fmt(g.players.toLong())} aktif"

@Composable
fun Img(url: String?, modifier: Modifier, round: Dp = 12.dp) {
    AsyncImage(
        model = url?.ifEmpty { null },
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier.clip(RoundedCornerShape(round)).background(cCard)
    )
}

@Composable
fun Header(st: AppState) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Img(st.head, Modifier.size(48.dp), 24.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Halo, ${st.display}", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text("@${st.username}", color = cMuted, fontSize = 12.sp)
        }
        Surface(shape = RoundedCornerShape(50), color = cCard) {
            Text(
                "R$ ${"%,d".format(st.robux)}",
                Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun GameCard(g: Game, onClick: () -> Unit) {
    Column(Modifier.width(140.dp).clickable(onClick = onClick)) {
        Img(g.icon, Modifier.fillMaxWidth().aspectRatio(1f))
        Spacer(Modifier.height(6.dp))
        Text(
            g.name, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis,
            fontSize = 13.sp, fontWeight = FontWeight.SemiBold
        )
        Text(stat(g), color = cMuted, fontSize = 11.sp)
    }
}

// ---------------- HOME ----------------
@Composable
fun HomeScreen(st: AppState, open: (Game) -> Unit) {
    var rows by remember { mutableStateOf<List<Pair<String, List<Game>>>>(emptyList()) }
    var err by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var tick by remember { mutableIntStateOf(0) }

    LaunchedEffect(tick) {
        loading = true
        err = null
        try {
            rows = withContext(Dispatchers.IO) { Api.homeRows() }
        } catch (e: Exception) {
            err = e.message
        }
        loading = false
    }

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item { HeaderPlus(st) }
        if (loading) item {
            Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
        err?.let { e ->
            item {
                Column {
                    Text("Error: $e", color = Color(0xFFFF6B6B))
                    Button(onClick = { tick++ }) { Text("Coba lagi") }
                }
            }
        }
        items(rows) { r ->
            Column {
                Text(r.first, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(r.second) { g -> GameCard(g) { open(g) } }
                }
            }
        }
    }
}

// ---------------- SEARCH ----------------
@Composable
fun SearchScreen(openGame: (Game) -> Unit, openUser: (User) -> Unit, startPlayers: Boolean = false) {
    var q by remember { mutableStateOf("") }
    var mode by remember { mutableIntStateOf(if (startPlayers) 1 else 0) }
    var games by remember { mutableStateOf<List<Game>>(emptyList()) }
    var users by remember { mutableStateOf<List<User>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun go() {
        if (q.isBlank()) return
        busy = true
        err = null
        scope.launch {
            try {
                if (mode == 0) {
                    games = withContext(Dispatchers.IO) { Api.searchGames(q.trim()) }
                } else {
                    users = withContext(Dispatchers.IO) { Api.searchUsers(q.trim()) }
                }
            } catch (e: Exception) {
                err = e.message
            }
            busy = false
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            value = q, onValueChange = { q = it }, singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Cari game atau pemain…") },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { go() }),
            trailingIcon = { IconButton(onClick = { go() }) { Icon(Icons.Filled.Search, null) } }
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = mode == 0, onClick = { mode = 0 }, label = { Text("Game") })
            FilterChip(selected = mode == 1, onClick = { mode = 1 }, label = { Text("Pemain") })
        }
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp))
        err?.let { Text("Error: $it", color = Color(0xFFFF6B6B)) }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(top = 12.dp)) {
            if (mode == 0) {
                items(games) { g ->
                    Row(Modifier.fillMaxWidth().clickable { openGame(g) }, verticalAlignment = Alignment.CenterVertically) {
                        Img(g.icon, Modifier.size(64.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(g.name, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                            Text(stat(g), color = cMuted, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                items(users) { u ->
                    Row(Modifier.fillMaxWidth().clickable { openUser(u) }, verticalAlignment = Alignment.CenterVertically) {
                        Img(u.head, Modifier.size(56.dp), 28.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(u.display, fontWeight = FontWeight.SemiBold)
                            Text("@${u.name}", color = cMuted, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

// ---------------- GAME DETAIL ----------------
@Composable
fun DetailScreen(g: Game, back: () -> Unit, play: () -> Unit) {
    var info by remember { mutableStateOf<GameInfo?>(null) }
    LaunchedEffect(g.universeId) {
        info = runCatching { withContext(Dispatchers.IO) { Api.gameInfo(g.universeId) } }.getOrNull()
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) }
        Img(g.icon, Modifier.fillMaxWidth().aspectRatio(1f), 16.dp)
        Spacer(Modifier.height(12.dp))
        Text(g.name, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("oleh ${info?.creator ?: "…"}  ·  ${info?.genre ?: ""}", color = cMuted, fontSize = 13.sp)
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = play, modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = cGreen),
            shape = RoundedCornerShape(10.dp)
        ) {
            Icon(Icons.Filled.PlayArrow, null)
            Spacer(Modifier.width(6.dp))
            Text("Main", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            StatBox("Aktif", fmt(info?.playing ?: g.players.toLong()))
            StatBox("Kunjungan", fmt(info?.visits ?: 0))
            StatBox("Favorit", fmt(info?.fav ?: 0))
            StatBox("Suka", pct(g))
        }
        Spacer(Modifier.height(16.dp))
        Text("Deskripsi", fontWeight = FontWeight.Bold)
        Text(info?.desc?.ifBlank { "-" } ?: "Memuat…", color = cMuted, fontSize = 14.sp)
    }
}

@Composable
fun StatBox(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Text(label, color = cMuted, fontSize = 11.sp)
    }
}

// ---------------- PLAY (SIMULASI) ----------------
private val NAMES = listOf("xX_Builder_Xx", "NoobMaster99", "ProGamer_ID", "Siska123", "TheRealBudi", "Lucky_Star", "DarkLord88", "MiawMiaw", "AkuSpeedrun", "KingOfObby")
private val LINES = listOf(
    "ada yang mau trade?", "gg bro", "server ini rame banget", "tolong dong stuck",
    "siapa yang punya gamepass?", "hahaha lucu banget", "ikut aku ke spawn", "lag nih",
    "join grup kita yuk", "wkwkwk", "mantap!", "ini level berapa?"
)

@Composable
fun PlayScreen(g: Game, st: AppState, leave: () -> Unit) {
    var progress by remember { mutableFloatStateOf(0f) }
    var joined by remember { mutableStateOf(false) }
    var secs by remember { mutableIntStateOf(0) }
    var input by remember { mutableStateOf("") }
    val msgs = remember { mutableStateListOf<String>() }
    val ls = rememberLazyListState()
    val crowd = remember { Random.nextInt(8, 28) }

    LaunchedEffect(Unit) {
        while (progress < 1f) {
            delay(40)
            progress += 0.02f
        }
        joined = true
        msgs.add("[Sistem] ${st.display} bergabung ke server.")
        while (true) {
            delay(Random.nextLong(800, 2200))
            msgs.add("${NAMES.random()}: ${LINES.random()}")
            if (msgs.size > 60) msgs.removeAt(0)
        }
    }
    LaunchedEffect(joined) {
        while (joined) {
            delay(1000)
            secs++
        }
    }
    LaunchedEffect(msgs.size) {
        if (msgs.isNotEmpty()) ls.animateScrollToItem(msgs.lastIndex)
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AsyncImage(
            model = g.icon?.ifEmpty { null }, contentDescription = null,
            contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize().alpha(0.25f)
        )
        if (!joined) {
            Column(
                Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
            ) {
                Img(g.icon, Modifier.size(140.dp), 20.dp)
                Spacer(Modifier.height(16.dp))
                Text(g.name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(16.dp))
                LinearProgressIndicator(progress = { progress.coerceAtMost(1f) }, Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Text(
                    when {
                        progress < 0.3f -> "Menghubungkan…"
                        progress < 0.6f -> "Mencari server…"
                        progress < 0.9f -> "Memuat aset…"
                        else -> "Bergabung…"
                    }, color = cMuted
                )
                Spacer(Modifier.height(24.dp))
                OutlinedButton(onClick = leave) { Text("Batal") }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(g.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("$crowd pemain  ·  %02d:%02d".format(secs / 60, secs % 60), color = cMuted, fontSize = 12.sp)
                    }
                    Button(onClick = leave, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD64545))) { Text("Keluar") }
                }
                Spacer(Modifier.weight(1f))
                LazyColumn(
                    state = ls,
                    modifier = Modifier.fillMaxWidth().height(220.dp)
                        .clip(RoundedCornerShape(10.dp)).background(Color(0x99000000)).padding(8.dp)
                ) {
                    items(msgs.toList()) { m -> Text(m, fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp)) }
                }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = input, onValueChange = { input = it }, singleLine = true,
                        modifier = Modifier.weight(1f), placeholder = { Text("Ketik chat…") }
                    )
                    IconButton(onClick = {
                        if (input.isNotBlank()) {
                            msgs.add("${st.display}: ${input.trim()}")
                            input = ""
                        }
                    }) { Icon(Icons.Filled.Send, null) }
                }
            }
        }
    }
}

// ---------------- AVATAR ----------------
@Composable
fun AvatarScreen(st: AppState) {
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        if (st.userId == 0L) {
            Text("Belum ada avatar. Hubungkan username Roblox di tab Profil.", color = cMuted)
        } else {
            Img(st.body, Modifier.size(300.dp), 24.dp)
            Spacer(Modifier.height(12.dp))
            Text(st.display, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("@${st.username}", color = cMuted)
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = { scope.launch { st.refresh() } }) { Text("Muat ulang") }
        }
    }
}

// ---------------- PROFILE (LARP EDITOR) ----------------
@Composable
fun ProfileScreen(st: AppState) {
    var uname by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HeaderPlus(st)
        Text("Hubungkan username Roblox (data publik, tanpa login)", fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = uname, onValueChange = { uname = it }, singleLine = true,
            label = { Text("Username Roblox") }, modifier = Modifier.fillMaxWidth()
        )
        Button(
            enabled = !busy && uname.isNotBlank(),
            onClick = {
                busy = true
                msg = null
                scope.launch {
                    try {
                        val u = withContext(Dispatchers.IO) { Api.resolve(uname.trim()) }
                        if (u == null) {
                            msg = "Username tidak ditemukan"
                        } else {
                            st.userId = u.id
                            st.username = u.name
                            st.display = u.display
                            st.save()
                            msg = "Terhubung ke @${u.name}"
                        }
                    } catch (e: Exception) {
                        msg = "Gagal: ${e.message}"
                    }
                    busy = false
                }
            }
        ) { Text(if (busy) "Memproses…" else "Hubungkan") }
        msg?.let { Text(it, color = cMuted) }

        HorizontalDivider()
        Text("Pengaturan larp", fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = st.display, onValueChange = { st.display = it.take(30); st.save() },
            label = { Text("Nama tampilan") }, singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = st.robux.toString(),
            onValueChange = { st.robux = it.filter(Char::isDigit).take(9).toIntOrNull() ?: 0; st.save() },
            label = { Text("Saldo R$ (palsu)") }, singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        OutlinedButton(onClick = { st.robux += 1000; st.save() }) { Text("+1.000 R$") }
        Text(
            "Ini simulator. Tidak ada login Roblox, saldo palsu, dan app ini tidak berafiliasi dengan Roblox.",
            color = cMuted, fontSize = 12.sp
        )
    }
}

// ---------------- PLAYER PAGE ----------------
@Composable
fun UserScreen(u: User, back: () -> Unit) {
    var info by remember { mutableStateOf<UserInfo?>(null) }
    var body by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(u.id) {
        info = runCatching { withContext(Dispatchers.IO) { Api.userInfo(u.id) } }.getOrNull()
        body = withContext(Dispatchers.IO) { Api.avatar(u.id) }
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth()) { IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } }
        Img(body ?: u.head, Modifier.size(260.dp), 24.dp)
        Spacer(Modifier.height(12.dp))
        Text(u.display, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text("@${u.name}  ·  ID ${u.id}", color = cMuted, fontSize = 12.sp)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            StatBox("Teman", fmt(info?.friends ?: 0))
            StatBox("Pengikut", fmt(info?.followers ?: 0))
            StatBox("Mengikuti", fmt(info?.following ?: 0))
        }
        Spacer(Modifier.height(16.dp))
        Text("Bergabung: ${info?.created ?: "-"}", color = cMuted)
        Spacer(Modifier.height(8.dp))
        Text(info?.desc?.ifBlank { "(tanpa bio)" } ?: "Memuat…", color = cMuted, fontSize = 14.sp)
    }
}
