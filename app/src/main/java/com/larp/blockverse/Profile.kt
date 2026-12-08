package com.larp.blockverse

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HeaderPlus(st: AppState) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Img(st.head, Modifier.size(48.dp), 24.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    st.display, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (st.verified) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        painterResource(R.drawable.ic_verified), contentDescription = null,
                        tint = Color.Unspecified, modifier = Modifier.size(16.dp)
                    )
                }
                if (st.premium) {
                    Spacer(Modifier.width(6.dp))
                    Surface(shape = RoundedCornerShape(4.dp), color = Color(0xFFFFB020)) {
                        Text(
                            "PREMIUM", fontSize = 9.sp, color = Color.Black, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            Text("@${st.username}", color = cMuted, fontSize = 12.sp)
        }
        Surface(shape = RoundedCornerShape(50), color = cCard) {
            Box(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                Robux(st.robux, 14.sp, bold = true)
            }
        }
    }
}

@Composable
fun ProfileScreenV2(st: AppState) {
    var uname by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var amt by remember { mutableStateOf("") }
    var wmsg by remember { mutableStateOf<String?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val n = amt.toIntOrNull()
    val presets = listOf(0, 1_000, 10_000, 100_000, 1_000_000, 100_000_000, MAX_ROBUX)

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HeaderPlus(st)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            StatBox("Teman", fmt(st.fakeFriends.toLong()))
            StatBox("Pengikut", fmt(st.fakeFollowers.toLong()))
            StatBox("Koleksi", st.owned.size.toString())
        }

        HorizontalDivider()
        Text("Dompet Robux (palsu)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        OutlinedTextField(
            value = amt, onValueChange = { amt = it.filter(Char::isDigit).take(9) },
            label = { Text("Jumlah Robux") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                enabled = n != null, modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(0.dp),
                onClick = { st.setRobux(n!!); wmsg = "Saldo diatur ke ${money(st.robux)}" }
            ) { Text("Atur") }
            OutlinedButton(
                enabled = n != null, modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(0.dp),
                onClick = { st.addRobux(n!!, "Tambah manual"); wmsg = "Saldo: ${money(st.robux)}" }
            ) { Text("+ Tambah") }
            OutlinedButton(
                enabled = n != null, modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(0.dp),
                onClick = { st.addRobux(-n!!, "Kurang manual"); wmsg = "Saldo: ${money(st.robux)}" }
            ) { Text("− Kurang") }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(presets) { p ->
                FilterChip(
                    selected = st.robux == p,
                    onClick = { st.setRobux(p); wmsg = "Saldo diatur ke ${money(st.robux)}" },
                    label = { Text(if (p == MAX_ROBUX) "MAX" else fmt(p.toLong())) }
                )
            }
        }
        val remain = st.claimRemainingMs()
        Button(
            enabled = remain == 0L, modifier = Modifier.fillMaxWidth(),
            onClick = {
                val r = st.claimDaily()
                wmsg = if (r < 0) "Belum bisa klaim" else "Dapat ${money(r)} (streak ${st.streak})"
            }
        ) {
            Text(
                if (remain == 0L) "Klaim hadiah harian (streak ${st.streak}/7)"
                else "Klaim lagi dalam ${remain / 3_600_000}j ${remain / 60_000 % 60}m"
            )
        }
        if (remain > 0L) TextButton(onClick = { st.lastClaim = 0L; st.save() }) { Text("Reset cooldown hadiah") }
        wmsg?.let { Text(it, color = cMuted, fontSize = 13.sp) }

        HorizontalDivider()
        Text("Status akun (palsu)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Premium (diskon 10%, hadiah harian 2x)", Modifier.weight(1f))
            Switch(checked = st.premium, onCheckedChange = { st.premium = it; st.save() })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Centang verified", Modifier.weight(1f))
            Switch(checked = st.verified, onCheckedChange = { st.verified = it; st.save() })
        }
        OutlinedTextField(
            value = st.fakeFriends.toString(),
            onValueChange = { st.fakeFriends = it.filter(Char::isDigit).take(7).toIntOrNull() ?: 0; st.save() },
            label = { Text("Jumlah teman") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        OutlinedTextField(
            value = st.fakeFollowers.toString(),
            onValueChange = { st.fakeFollowers = it.filter(Char::isDigit).take(9).toIntOrNull() ?: 0; st.save() },
            label = { Text("Jumlah pengikut") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        OutlinedTextField(
            value = st.display, onValueChange = { st.display = it.take(30); st.save() },
            label = { Text("Nama tampilan") }, singleLine = true, modifier = Modifier.fillMaxWidth()
        )

        HorizontalDivider()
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
                        if (u == null) msg = "Username tidak ditemukan"
                        else {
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
        Text("Riwayat transaksi", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        if (st.history.isEmpty()) Text("Belum ada transaksi.", color = cMuted, fontSize = 13.sp)
        st.history.take(10).forEach { Text("• $it", color = cMuted, fontSize = 12.sp) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { st.clearHistory() }) { Text("Hapus riwayat") }
            OutlinedButton(onClick = { confirmReset = true }) { Text("Reset semua") }
        }
        Text(
            "Ini simulator. Tidak ada login Roblox, saldo palsu, dan app ini tidak berafiliasi dengan Roblox.",
            color = cMuted, fontSize = 12.sp
        )
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset semua data larp?") },
            text = { Text("Saldo, koleksi, status, dan riwayat kembali ke awal.") },
            confirmButton = { TextButton(onClick = { st.resetAll(); confirmReset = false }) { Text("Reset") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Batal") } }
        )
    }
}
