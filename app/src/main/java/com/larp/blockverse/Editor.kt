package com.larp.blockverse

import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
private fun Seg(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color(0xFF3A3D45) else Color.Transparent)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(label, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = if (selected) Color.White else cMuted)
    }
}

@Composable
private fun SheetTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier.clickable(onClick = onClick).padding(horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            label, fontSize = 18.sp, fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else cMuted, modifier = Modifier.padding(vertical = 12.dp)
        )
        Box(Modifier.width(40.dp).height(3.dp).background(if (selected) Color.White else Color.Transparent))
    }
}

@Composable
private fun MarketGrid(st: AppState, tab: Int, onTile: (Item) -> Unit, onPlus: (Item) -> Unit) {
    val scope = rememberCoroutineScope()
    val n = Market.items.size
    val list = remember(n, tab) {
        when (tab) {
            1 -> Market.items.sortedByDescending { it.price }
            2 -> Market.items.sortedBy { it.price }
            else -> Market.items.toList()
        }
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(3), modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (tab == 0) {
            item(span = { GridItemSpan(maxLineSpan) }) { PlusDaysSection(st, onPlus) }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text("Jelajahi Gaya", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (list.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    if (Market.loading) {
                        CircularProgressIndicator()
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Error: ${Market.error ?: "katalog kosong"}", color = Color(0xFFFF6B6B))
                            Button(onClick = { scope.launch { Market.ensure(true) } }) { Text("Coba lagi") }
                        }
                    }
                }
            }
        }
        items(list) { i -> MarketTile(i, priceFor(i, st), ownedEntry(st, i) != null, false) { onTile(i) } }
    }
}

@Composable
private fun WardrobeGrid(st: AppState, mine: List<Item>, onTile: (Item) -> Unit, goMarket: () -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3), modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Text("Koleksi (${mine.size})", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Tap item untuk pakai, lepas, atau jual. Maksimal 8 item dipakai.", color = cMuted, fontSize = 14.sp)
            }
        }
        if (mine.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Belum punya item.", color = cMuted)
                    Button(onClick = goMarket) { Text("Buka Marketplace") }
                }
            }
        }
        items(mine) { i ->
            val e = ownedEntry(st, i)
            MarketTile(i, i.price, false, e != null && st.equipped.contains(e)) { onTile(i) }
        }
    }
}

@Composable
fun AvatarEditor(
    st: AppState, startMarket: Boolean, back: () -> Unit,
    openWallet: () -> Unit, openProfile: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var seg by remember { mutableIntStateOf(if (startMarket) 0 else 1) }
    var tab by remember { mutableIntStateOf(0) }
    var confirm by remember { mutableStateOf<Item?>(null) }
    var manage by remember { mutableStateOf<Item?>(null) }
    var idDialog by remember { mutableStateOf(false) }
    fun toast(s: String) { Toast.makeText(ctx, s, Toast.LENGTH_SHORT).show() }

    LaunchedEffect(Unit) { Market.ensure() }
    val mine = st.owned.mapNotNull { itemOf(it) }
    val worn = st.equipped.mapNotNull { itemOf(it) }
    LaunchedEffect(st.owned.size) { loadThumbs(mine.map { it.assetId }) }

    Column(Modifier.fillMaxSize().background(Color(0xFF4F4D58))) {
        Box(
            Modifier.fillMaxWidth().weight(0.45f)
                .background(Brush.verticalGradient(listOf(Color(0xFF2B3232), Color(0xFF4F4D58))))
        ) {
            AvatarPreview(st, Modifier.fillMaxSize().padding(top = 68.dp, bottom = 10.dp))
            Row(
                Modifier.fillMaxWidth().align(Alignment.TopCenter).padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, Modifier.size(30.dp)) }
                Spacer(Modifier.weight(1f))
                Surface(shape = RoundedCornerShape(14.dp), color = Color(0x66000000)) {
                    Row(Modifier.padding(4.dp)) {
                        Seg("Marketplace", seg == 0) { seg = 0 }
                        Seg("Kustomisasi", seg == 1) { seg = 1 }
                    }
                }
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { idDialog = true }) { Icon(Icons.Filled.Search, null, Modifier.size(30.dp)) }
            }
            Surface(
                Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 72.dp),
                shape = RoundedCornerShape(30.dp), color = Color(0xCC000000)
            ) {
                Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.clickable(onClick = openProfile)) { Headshot(st, 48.dp, 3.dp) }
                    Spacer(Modifier.height(10.dp))
                    Icon(Icons.Filled.Settings, null, Modifier.size(28.dp).clickable(onClick = openWallet))
                    Spacer(Modifier.height(4.dp))
                }
            }
            Surface(
                Modifier.align(Alignment.TopEnd).padding(end = 16.dp, top = 72.dp).clickable(onClick = openWallet),
                shape = RoundedCornerShape(30.dp), color = Color(0xCC000000)
            ) {
                Box(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) { Robux(st.robux, 18.sp, bold = true) }
            }
            Column(
                Modifier.align(Alignment.TopEnd).padding(top = 130.dp, end = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                worn.take(3).forEach { i ->
                    Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xCC000000))) {
                        AsyncImage(
                            model = thumbs[i.assetId], contentDescription = null,
                            contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(3.dp)
                        )
                    }
                }
            }
        }

        Surface(
            Modifier.fillMaxWidth().weight(0.55f),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), color = cBg
        ) {
            Column {
                Box(Modifier.fillMaxWidth().padding(top = 10.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.width(48.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF55575C)))
                }
                if (seg == 0) {
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
                        SheetTab("Semua", tab == 0) { tab = 0 }
                        SheetTab("Termahal", tab == 1) { tab = 1 }
                        SheetTab("Termurah", tab == 2) { tab = 2 }
                        SheetTab("+ Asset ID", false) { idDialog = true }
                    }
                    HorizontalDivider(color = Color(0xFF2A2C31))
                    MarketGrid(
                        st, tab,
                        onTile = { i -> if (ownedEntry(st, i) != null) manage = i else confirm = i },
                        onPlus = { i -> if (ownedEntry(st, i) != null) manage = i else confirm = i }
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                    WardrobeGrid(st, mine, onTile = { manage = it }, goMarket = { seg = 0 })
                }
            }
        }
    }

    confirm?.let { item ->
        val p = priceFor(item, st)
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Beli ${item.name}?") },
            text = { Text("Harga ${money(p)}\nSaldo kamu ${money(st.robux)}") },
            confirmButton = {
                TextButton(onClick = {
                    val e = entryOf(item)
                    if (st.buy(e, item.name, p)) {
                        st.toggleEquip(e)
                        toast("Berhasil membeli ${item.name}")
                    } else {
                        toast("Saldo kurang ${money(p - st.robux)}. Atur saldo di pengaturan.")
                    }
                    confirm = null
                }) { Text("Beli") }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Batal") } }
        )
    }

    manage?.let { item ->
        val e = ownedEntry(st, item)
        val on = e != null && st.equipped.contains(e)
        AlertDialog(
            onDismissRequest = { manage = null },
            title = { Text(item.name) },
            text = { Text("Nilai jual ${money(item.price / 2)}") },
            confirmButton = {
                TextButton(onClick = {
                    if (e != null && !st.toggleEquip(e)) toast("Maksimal 8 item dipakai")
                    manage = null
                }) { Text(if (on) "Lepas" else "Pakai") }
            },
            dismissButton = {
                TextButton(onClick = {
                    if (e != null) {
                        st.sell(e, item.name, item.price / 2)
                        toast("Terjual: ${item.name}")
                    }
                    manage = null
                }) { Text("Jual") }
            }
        )
    }

    if (idDialog) {
        var idText by remember { mutableStateOf("") }
        var found by remember { mutableStateOf<Item?>(null) }
        var status by remember { mutableStateOf<String?>(null) }
        var busy by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { idDialog = false },
            title = { Text("Tambah item via Asset ID") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = idText,
                        onValueChange = { idText = it.filter(Char::isDigit).take(15); found = null },
                        label = { Text("Asset ID Roblox") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Button(
                        enabled = idText.isNotEmpty() && !busy,
                        onClick = {
                            busy = true
                            status = null
                            scope.launch {
                                try {
                                    val id = idText.toLong()
                                    val d = withContext(Dispatchers.IO) { Catalog.details(id) }
                                    loadThumbs(listOf(id))
                                    found = d
                                } catch (e: Exception) {
                                    status = "Gagal: ${e.message}"
                                }
                                busy = false
                            }
                        }
                    ) { Text(if (busy) "Mencari…" else "Cari item") }
                    found?.let { f ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = thumbs[f.assetId], contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(72.dp).clip(RoundedCornerShape(10.dp)).background(cCard)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(f.name, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                                Robux(f.price, 13.sp, cMuted)
                            }
                        }
                    }
                    status?.let { Text(it, color = cMuted, fontSize = 12.sp) }
                }
            },
            confirmButton = {
                Row {
                    TextButton(onClick = { idDialog = false }) { Text("Batal") }
                    TextButton(enabled = found != null, onClick = {
                        val f = found!!
                        if (ownedEntry(st, f) != null) toast("${f.name} sudah dimiliki")
                        else {
                            st.grant(entryOf(f), f.name)
                            toast("${f.name} ditambahkan gratis")
                        }
                        idDialog = false
                    }) { Text("Gratis") }
                    TextButton(enabled = found != null, onClick = {
                        val f = found!!
                        if (ownedEntry(st, f) != null) toast("${f.name} sudah dimiliki")
                        else if (st.buy(entryOf(f), f.name, f.price)) toast("Berhasil membeli ${f.name}")
                        else toast("Saldo kurang ${money(f.price - st.robux)}")
                        idDialog = false
                    }) { Text("Beli") }
                }
            }
        )
    }
}
