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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ProfileV3(
    st: AppState, close: () -> Unit, editLook: () -> Unit, editProfile: () -> Unit,
    share: () -> Unit, addFriend: () -> Unit
) {
    val worn = st.equipped.mapNotNull { itemOf(it) }
    LaunchedEffect(st.equipped.size) { loadThumbs(worn.map { it.assetId }) }

    Column(Modifier.fillMaxSize().background(cTeal).verticalScroll(rememberScrollState())) {
        Box(
            Modifier.fillMaxWidth().height(300.dp)
                .background(Brush.verticalGradient(listOf(Color(0xFF16302A), cTeal)))
        ) {
            IconButton(
                onClick = close,
                modifier = Modifier.padding(16.dp).size(46.dp).clip(CircleShape).background(cTealCard)
            ) { Icon(Icons.Filled.Close, null) }
            AvatarPreview(st, Modifier.align(Alignment.Center).fillMaxWidth().height(250.dp))
        }
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Headshot(st, 88.dp, 4.dp)
                Spacer(Modifier.width(16.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            st.display, fontSize = 26.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false)
                        )
                        if (st.verified) {
                            Spacer(Modifier.width(6.dp))
                            Icon(painterResource(R.drawable.ic_verified), null, Modifier.size(20.dp), tint = Color.Unspecified)
                        }
                    }
                    Text("@${st.username}", color = Color(0xFFBFD0C9), fontSize = 17.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(
                    "${fmt(st.fakeFriends.toLong())} Teman",
                    "${fmt(st.fakeFollowers.toLong())} Pengikut",
                    "0 Mengikuti"
                ).forEach { t ->
                    Surface(shape = RoundedCornerShape(50), color = cTealCard) {
                        Text(t, fontSize = 15.sp, color = Color(0xFFBFD0C9), modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = editLook, modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = cAccent, contentColor = Color.White)
                ) { Text("Edit penampilan", fontSize = 16.sp) }
                Button(
                    onClick = editProfile, modifier = Modifier.weight(1f).height(46.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = cTealCard, contentColor = Color.White)
                ) { Text("Edit profil", fontSize = 16.sp) }
                IconButton(
                    onClick = share,
                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)).background(cTealCard)
                ) { Icon(Icons.Filled.Share, null) }
            }
            if (st.fakeFriends == 0) {
                Text("Lengkapi profilmu", fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Surface(
                    shape = RoundedCornerShape(16.dp), color = Color.Transparent,
                    border = BorderStroke(1.dp, cTealCard), modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Main jadi lebih seru bersama teman", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Text("Terhubung dengan pengguna lain untuk bermain, chat, dan menjelajah bersama.", color = Color(0xFFBFD0C9))
                        Button(
                            onClick = addFriend, shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E3FA8), contentColor = Color.White)
                        ) { Text("Tambah teman") }
                    }
                }
            }
            Text("Saat ini Memakai", fontSize = 24.sp, fontWeight = FontWeight.Bold)
            if (worn.isEmpty()) {
                Text("Belum memakai item. Buka Edit penampilan untuk memakai item dari koleksi.", color = Color(0xFFBFD0C9))
            } else {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    worn.forEach { i -> MarketTile(i, i.price, false, false, Modifier.width(104.dp)) { } }
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

private val MENU1 = listOf(
    Triple("fav", "Favorit", Icons.Filled.FavoriteBorder),
    Triple("resume", "Lanjutkan Bermain", Icons.Filled.PlayArrow),
    Triple("friends", "Teman", Icons.Filled.Person),
    Triple("community", "Komunitas", Icons.Filled.AccountBox),
    Triple("inventory", "Inventaris", Icons.Filled.ShoppingCart),
    Triple("trade", "Penukaran", Icons.Filled.Refresh),
    Triple("msg", "Pesan", Icons.Filled.Email),
    Triple("plus", "Blockverse Plus", Icons.Filled.Star),
    Triple("gift", "Beli Gift Card", Icons.Filled.Add),
    Triple("settings", "Pengaturan", Icons.Filled.Settings),
    Triple("help", "Bantuan & Keamanan", Icons.Filled.Lock)
)

private val MENU2 = listOf(
    Triple("learn", "Pelajari", Icons.Filled.Info),
    Triple("create", "Buat", Icons.Filled.Create)
)

@Composable
private fun MenuRow(k: String, label: String, icon: ImageVector, onGo: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onGo(k) }.padding(vertical = 14.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, Modifier.size(28.dp))
        Spacer(Modifier.width(20.dp))
        Text(label, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun DrawerPanel(st: AppState, modifier: Modifier, onGo: (String) -> Unit) {
    Column(
        modifier.fillMaxHeight().fillMaxWidth(0.89f).background(cTeal)
            .verticalScroll(rememberScrollState()).padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Headshot(st, 80.dp, 4.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(st.display, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("@${st.username}", fontSize = 18.sp, color = Color(0xFFBFD0C9))
            }
            Icon(Icons.Filled.KeyboardArrowDown, null, Modifier.size(32.dp))
        }
        Spacer(Modifier.height(16.dp))
        Surface(
            shape = RoundedCornerShape(16.dp), color = Color.Transparent,
            border = BorderStroke(1.dp, cTealCard), modifier = Modifier.fillMaxWidth()
        ) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Robux(st.robux, 24.sp, bold = true)
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { onGo("settings") }, shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = cTealCard, contentColor = Color.White)
                ) { Text("Beli Robux") }
            }
        }
        Spacer(Modifier.height(8.dp))
        MENU1.forEach { (k, label, icon) -> MenuRow(k, label, icon, onGo) }
        HorizontalDivider(Modifier.padding(vertical = 8.dp), color = cTealCard)
        MENU2.forEach { (k, label, icon) -> MenuRow(k, label, icon, onGo) }
    }
}
