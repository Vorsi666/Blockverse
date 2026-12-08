package com.larp.blockverse

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class Item(val assetId: Long, val name: String, val price: Int)

val RARITY = listOf("Umum", "Langka", "Epik", "Legendaris", "Mitos")
val RARITY_COLOR = listOf(
    Color(0xFF9AA0A6), Color(0xFF3B9CFF), Color(0xFFA855F7), Color(0xFFFFB020), Color(0xFFFF4D6D)
)

fun rarityOf(p: Int) = when {
    p < 1_000 -> 0
    p < 10_000 -> 1
    p < 100_000 -> 2
    p < 1_000_000 -> 3
    else -> 4
}

val thumbs = mutableStateMapOf<Long, String>()

suspend fun loadThumbs(ids: Collection<Long>) {
    val need = ids.filter { !thumbs.containsKey(it) }.distinct()
    if (need.isEmpty()) return
    val m = withContext(Dispatchers.IO) { Catalog.thumbs(need) }
    thumbs.putAll(m)
}

fun entryOf(i: Item) = "a|${i.assetId}|${i.name.replace("|", " ").replace("\n", " ").take(40)}|${i.price}"

fun itemOf(entry: String): Item? {
    val p = entry.split("|")
    if (p.size < 4 || p[0] != "a") return null
    val id = p[1].toLongOrNull() ?: return null
    return Item(id, p[2], p[3].toIntOrNull() ?: 0)
}

fun ownedEntry(st: AppState, i: Item): String? = st.owned.firstOrNull { it.startsWith("a|${i.assetId}|") }

fun priceFor(i: Item, st: AppState): Int = if (st.premium) (i.price * 0.9).toInt() else i.price

fun money(n: Int) = "R$ ${"%,d".format(n)}"

@Composable
fun Robux(n: Int, size: TextUnit = 13.sp, color: Color = Color.Unspecified, bold: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painterResource(R.drawable.ic_robux), contentDescription = null,
            tint = Color.Unspecified, modifier = Modifier.size(size.value.dp + 3.dp)
        )
        Spacer(Modifier.width(3.dp))
        Text(
            "%,d".format(n), fontSize = size, color = color,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
fun ItemCard(item: Item, price: Int, sellMode: Boolean, owned: Boolean, onClick: () -> Unit) {
    val col = RARITY_COLOR[rarityOf(item.price)]
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(cCard).padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(10.dp))
                .background(col.copy(alpha = 0.18f))
        ) {
            AsyncImage(
                model = thumbs[item.assetId], contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(4.dp)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            item.name, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis,
            fontWeight = FontWeight.SemiBold, fontSize = 13.sp, textAlign = TextAlign.Center
        )
        Text(RARITY[rarityOf(item.price)], color = col, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Robux(price, 13.sp, cMuted)
        Spacer(Modifier.height(6.dp))
        Button(
            onClick = onClick, enabled = sellMode || !owned,
            modifier = Modifier.fillMaxWidth().height(36.dp),
            contentPadding = PaddingValues(0.dp),
            colors = ButtonDefaults.buttonColors(containerColor = if (sellMode) Color(0xFFD64545) else cGreen)
        ) { Text(if (sellMode) "Jual 50%" else if (owned) "Dimiliki" else "Beli", fontSize = 13.sp) }
    }
}

@Composable
fun ShopScreen(st: AppState) {
    var tab by remember { mutableIntStateOf(0) }
    var desc by remember { mutableStateOf(true) }
    var catalog by remember { mutableStateOf<List<Item>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var err by remember { mutableStateOf<String?>(null) }
    var tick by remember { mutableIntStateOf(0) }
    var confirm by remember { mutableStateOf<Item?>(null) }
    var msg by remember { mutableStateOf<String?>(null) }
    var custom by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        st.owned.removeAll { !it.startsWith("a|") }
        st.save()
    }
    LaunchedEffect(tick) {
        loading = true
        err = null
        try {
            catalog = withContext(Dispatchers.IO) { Catalog.load() }
            loading = false
            loadThumbs(catalog.map { it.assetId })
        } catch (e: Exception) {
            err = e.message
        }
        loading = false
    }
    val ownedItems = st.owned.mapNotNull { itemOf(it) }
    LaunchedEffect(st.owned.size) { loadThumbs(ownedItems.map { it.assetId }) }

    val shown: List<Item> = if (tab == 0) {
        if (desc) catalog.sortedByDescending { it.price } else catalog.sortedBy { it.price }
    } else ownedItems

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 16.dp)) {
            HeaderPlus(st)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Katalog") })
                FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("Koleksi (${ownedItems.size})") })
                if (tab == 0) FilterChip(
                    selected = false, onClick = { desc = !desc },
                    label = { Text(if (desc) "Termahal" else "Termurah") }
                )
                Spacer(Modifier.weight(1f))
                TextButton(onClick = { custom = true }) { Text("+ Item") }
            }
            if (st.premium) Text("Premium aktif: diskon 10% semua item", color = Color(0xFFFFB020), fontSize = 12.sp)
            msg?.let { Text(it, color = cMuted, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp)) }
        }
        if (tab == 0 && loading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        } else if (tab == 0 && err != null) {
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
                Text("Error: $err", color = Color(0xFFFF6B6B))
                Button(onClick = { tick++ }) { Text("Coba lagi") }
            }
        } else if (tab == 1 && shown.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Koleksi masih kosong. Belanja dulu di Katalog.", color = cMuted)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(shown) { item ->
                    ItemCard(
                        item = item,
                        price = if (tab == 1) item.price / 2 else priceFor(item, st),
                        sellMode = tab == 1,
                        owned = ownedEntry(st, item) != null
                    ) {
                        if (tab == 1) {
                            val e = ownedEntry(st, item)
                            if (e != null) {
                                st.sell(e, item.name, item.price / 2)
                                msg = "Terjual: ${item.name} (+${money(item.price / 2)})"
                            }
                        } else confirm = item
                    }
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
                    msg = if (st.buy(entryOf(item), item.name, p)) "Berhasil membeli ${item.name}"
                    else "Saldo kurang ${money(p - st.robux)}. Atur saldo di tab Profil."
                    confirm = null
                }) { Text("Beli") }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Batal") } }
        )
    }

    if (custom) {
        var idText by remember { mutableStateOf("") }
        var found by remember { mutableStateOf<Item?>(null) }
        var status by remember { mutableStateOf<String?>(null) }
        var busy by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { custom = false },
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
                    TextButton(onClick = { custom = false }) { Text("Batal") }
                    TextButton(enabled = found != null, onClick = {
                        val f = found!!
                        if (ownedEntry(st, f) != null) msg = "${f.name} sudah dimiliki"
                        else {
                            st.grant(entryOf(f), f.name)
                            msg = "${f.name} ditambahkan gratis ke koleksi"
                        }
                        custom = false
                    }) { Text("Gratis") }
                    TextButton(enabled = found != null, onClick = {
                        val f = found!!
                        msg = if (ownedEntry(st, f) != null) "${f.name} sudah dimiliki"
                        else if (st.buy(entryOf(f), f.name, f.price)) "Berhasil membeli ${f.name}"
                        else "Saldo kurang ${money(f.price - st.robux)}"
                        custom = false
                    }) { Text("Beli") }
                }
            }
        )
    }
}
