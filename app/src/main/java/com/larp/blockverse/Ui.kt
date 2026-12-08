package com.larp.blockverse

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

val cTeal = Color(0xFF08271F)
val cTealCard = Color(0xFF1B3E34)

@Composable
fun Wordmark() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(24.dp).clip(RoundedCornerShape(6.dp)).background(cAccent),
            contentAlignment = Alignment.Center
        ) { Box(Modifier.size(10.dp).clip(RoundedCornerShape(2.dp)).background(Color.White)) }
        Spacer(Modifier.width(8.dp))
        Text("BLOCKVERSE", fontSize = 22.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
fun BlockyAvatar(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val u = minOf(size.width / 4.6f, size.height / 5.7f)
        val cx = size.width / 2f
        val top = (size.height - 5.5f * u) / 2f
        val skin = Color(0xFFEDEDED)
        val shirt = Color(0xFFE0B50C)
        val shorts = Color(0xFF9A9A9A)
        val dark = Color(0xFF222222)
        val r = CornerRadius(u * 0.1f, u * 0.1f)
        fun box(x: Float, y: Float, w: Float, h: Float, c: Color) {
            drawRoundRect(c, Offset(cx + x * u, top + y * u), Size(w * u, h * u), r)
        }
        box(-0.65f, 0f, 1.3f, 1.2f, skin)
        box(-1f, 1.3f, 2f, 2f, shirt)
        box(-2.1f, 1.3f, 1f, 2f, skin)
        box(1.1f, 1.3f, 1f, 2f, skin)
        box(-1f, 3.35f, 1f, 2.1f, skin)
        box(0f, 3.35f, 1f, 2.1f, skin)
        box(-1f, 3.35f, 2f, 0.7f, shorts)
        box(-0.3f, 0.4f, 0.12f, 0.22f, dark)
        box(0.18f, 0.4f, 0.12f, 0.22f, dark)
        drawArc(
            dark, 20f, 140f, false,
            Offset(cx - 0.35f * u, top + 0.5f * u), Size(0.7f * u, 0.45f * u),
            style = Stroke(width = u * 0.07f)
        )
    }
}

@Composable
fun AvatarPreview(st: AppState, modifier: Modifier = Modifier) {
    val b = st.body
    if (b != null) {
        AsyncImage(model = b, contentDescription = null, contentScale = ContentScale.Fit, modifier = modifier)
    } else {
        BlockyAvatar(modifier)
    }
}

@Composable
fun Headshot(st: AppState, size: Dp, ring: Dp = 0.dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(cTealCard)
            .then(if (ring > 0.dp) Modifier.border(ring, Color(0xFF9AA0A6), CircleShape) else Modifier)
    ) {
        val h = st.head
        if (h != null) {
            AsyncImage(
                model = h, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                Modifier.align(Alignment.Center).fillMaxSize(0.55f)
                    .clip(RoundedCornerShape(30)).background(Color(0xFFF2F2F2))
            )
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.2f)
                    .background(Color(0xFFD4A90A))
            )
        }
    }
}

@Composable
fun TopBar(title: String?, onMenu: () -> Unit, actions: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(36.dp).clickable(onClick = onMenu), contentAlignment = Alignment.CenterStart) {
            Icon(Icons.Filled.Menu, null, Modifier.size(30.dp))
            Box(
                Modifier.align(Alignment.TopEnd).padding(top = 2.dp).size(9.dp)
                    .clip(CircleShape).background(cAccent)
            )
        }
        Spacer(Modifier.width(12.dp))
        if (title == null) Wordmark() else Text(title, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        actions()
    }
}

@Composable
fun RowScope.StdActions(st: AppState, onSearch: () -> Unit, onWallet: () -> Unit, onBell: () -> Unit) {
    IconButton(onClick = onSearch) { Icon(Icons.Filled.Search, null, Modifier.size(30.dp)) }
    IconButton(onClick = onWallet) {
        Icon(painterResource(R.drawable.ic_robux), null, Modifier.size(30.dp), tint = Color.Unspecified)
    }
    Box {
        IconButton(onClick = onBell) { Icon(Icons.Filled.Notifications, null, Modifier.size(30.dp)) }
        val n = minOf(st.history.size, 99)
        if (n > 0) {
            Surface(Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 2.dp), shape = CircleShape, color = cAccent) {
                Text(
                    "$n", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
fun RowScope.NavItem(label: String, selected: Boolean, onClick: () -> Unit, icon: @Composable (Color) -> Unit) {
    val c = if (selected) Color.White else Color(0xFFBDBEBE)
    Column(
        Modifier.weight(1f).clickable(onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) { icon(c) }
        Text(label, fontSize = 13.sp, color = c, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
fun BottomBar(tab: Int, bg: Color, st: AppState, onTab: (Int) -> Unit, onAvatar: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(bg).padding(vertical = 6.dp)) {
        NavItem("Beranda", tab == 0, { onTab(0) }) { c -> Icon(Icons.Filled.Home, null, Modifier.size(28.dp), tint = c) }
        NavItem("Teratas", tab == 1, { onTab(1) }) { c ->
            Icon(painterResource(R.drawable.ic_bars), null, Modifier.size(28.dp), tint = c)
        }
        NavItem("Avatar", false, onAvatar) { _ -> Headshot(st, 32.dp, 2.dp) }
        NavItem("Chat", tab == 3, { onTab(3) }) { c ->
            Icon(painterResource(R.drawable.ic_chat), null, Modifier.size(28.dp), tint = c)
        }
    }
}

@Composable
fun SectionTitle(title: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            title, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
        )
        Text("  ›", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        Icon(Icons.Filled.Info, null, tint = cMuted, modifier = Modifier.size(26.dp))
    }
}

@Composable
fun StatsLine(g: Game) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.ThumbUp, null, tint = cMuted, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(4.dp))
        Text(pct(g), color = cMuted, fontSize = 13.sp)
        Spacer(Modifier.width(10.dp))
        Icon(Icons.Filled.Person, null, tint = cMuted, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(2.dp))
        Text(fmt(g.players.toLong()), color = cMuted, fontSize = 13.sp)
    }
}

@Composable
fun GameTile(g: Game, width: Dp, onClick: () -> Unit) {
    Column(Modifier.width(width).clickable(onClick = onClick)) {
        Img(g.icon, Modifier.fillMaxWidth().aspectRatio(1f), 14.dp)
        Spacer(Modifier.height(8.dp))
        Text(
            g.name, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis,
            fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp
        )
        Spacer(Modifier.height(2.dp))
        StatsLine(g)
    }
}

@Composable
fun BigGameCard(g: Game, width: Dp, onClick: () -> Unit) {
    Column(Modifier.width(width).clickable(onClick = onClick)) {
        AsyncImage(
            model = Feed.wide[g.universeId] ?: g.icon, contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(16.dp)).background(cCard)
        )
        Spacer(Modifier.height(8.dp))
        Text(g.name, fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        StatsLine(g)
    }
}

fun plusItems(): List<Item> =
    Market.items.toList().shuffled(kotlin.random.Random(System.currentTimeMillis() / 86_400_000L)).take(3)

fun hoursToPlus(): Long {
    val day = 86_400_000L
    val t = 18L * 3_600_000L
    val m = System.currentTimeMillis() % day
    val left = if (m < t) t - m else t + day - m
    return left / 3_600_000L
}

@Composable
fun MarketTile(
    item: Item, price: Int, owned: Boolean, equipped: Boolean,
    modifier: Modifier = Modifier, onClick: () -> Unit
) {
    Column(modifier.clickable(onClick = onClick)) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF2A2C31))
                .then(if (equipped) Modifier.border(2.dp, cAccent, RoundedCornerShape(14.dp)) else Modifier)
        ) {
            AsyncImage(
                model = thumbs[item.assetId], contentDescription = null,
                contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(6.dp)
            )
            if (owned) {
                Icon(
                    Icons.Filled.CheckCircle, null, tint = cGreen,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp).size(20.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(item.name, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Robux(price, 14.sp, cMuted)
    }
}

@Composable
fun PlusDaysSection(st: AppState, onItem: (Item) -> Unit) {
    val n = Market.items.size
    val list = remember(n) { plusItems() }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(shape = RoundedCornerShape(50), color = Color.White) {
            Text(
                "${hoursToPlus()} jam lagi", color = Color.Black, fontSize = 15.sp,
                fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
        Text("Plus Days sudah tersedia", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text(
            "3 item baru dirilis setiap hari pukul 10.00 Waktu Pasifik, hanya tersedia selama 24 jam.",
            color = cMuted, fontSize = 15.sp
        )
        if (list.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                if (Market.loading) CircularProgressIndicator()
                else Text(Market.error ?: "Katalog kosong", color = cMuted)
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                list.forEach { i ->
                    MarketTile(i, priceFor(i, st), ownedEntry(st, i) != null, false, Modifier.weight(1f)) { onItem(i) }
                }
            }
        }
    }
}
