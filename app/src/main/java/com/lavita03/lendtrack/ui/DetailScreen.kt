@file:OptIn(ExperimentalMaterial3Api::class)

package com.lavita03.lendtrack.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lavita03.lendtrack.data.Loan
import com.lavita03.lendtrack.data.LoanStatus
import com.lavita03.lendtrack.data.LoanType
import com.lavita03.lendtrack.data.LoanViewModel
import com.lavita03.lendtrack.data.todayEpochDay

@Composable
fun DetailScreen(
    vm: LoanViewModel,
    id: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit
) {
    // remember: supaya query ke database tidak dibuat ulang setiap layar digambar ulang
    val loanFlow = remember(id) { vm.getLoan(id) }
    val loan by loanFlow.collectAsStateWithLifecycle(initialValue = null)
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detail Pinjaman") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                },
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Ubah")
                    }
                    // [Fitur 5] Langsung hapus, lalu kembali. Halaman utama
                    // menampilkan snackbar "Batalkan" kalau salah hapus.
                    IconButton(onClick = {
                        loan?.let {
                            vm.delete(it)
                            onBack()
                        }
                    }) {
                        Icon(Icons.Default.Delete, contentDescription = "Hapus")
                    }
                }
            )
        }
    ) { padding ->
        val current = loan ?: return@Scaffold // data belum termuat
        val status = current.status()

        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    current.itemName,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f)
                )
                StatusChip(status)
            }

            // [Fitur 1] sisa hari / terlambat berapa hari
            Text(
                dueInfo(current),
                color = statusColor(status),
                fontWeight = FontWeight.Bold
            )

            HorizontalDivider()

            InfoRow("Jenis", current.type.label)
            InfoRow(
                if (current.type == LoanType.LENT) "Dipinjamkan ke" else "Dipinjam dari",
                current.personName
            )
            if (current.phone.isNotBlank()) InfoRow("No. WhatsApp", current.phone)
            InfoRow("Tanggal pinjam", current.loanDate.toDateText())
            InfoRow("Jatuh tempo", current.dueDate.toDateText())
            current.returnedDate?.let { InfoRow("Dikembalikan pada", it.toDateText()) }
            if (current.note.isNotBlank()) InfoRow("Catatan", current.note)

            Spacer(Modifier.height(8.dp))

            // [Fitur 7] Hanya untuk barang yang kita pinjamkan dan belum kembali
            if (current.type == LoanType.LENT && current.returnedDate == null) {
                OutlinedButton(
                    onClick = { sendWhatsAppReminder(context, current) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Ingatkan via WhatsApp")
                }
            }

            if (current.returnedDate == null) {
                Button(
                    onClick = { vm.markReturned(current) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Tandai Sudah Dikembalikan") }
            } else {
                OutlinedButton(
                    onClick = { vm.markNotReturned(current) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Batalkan Status Dikembalikan") }
            }
        }
    }
}

/**
 * Mengubah nomor lokal ke format internasional yang dipakai WhatsApp.
 * Contoh: "0812-3456-7890" -> "6281234567890", "+62 812..." -> "62812..."
 */
private fun toWhatsAppNumber(phone: String): String {
    val digits = phone.filter { it.isDigit() }
    return when {
        digits.startsWith("0") -> "62" + digits.drop(1)
        digits.startsWith("8") -> "62$digits"
        else -> digits // sudah diawali 62
    }
}

/**
 * [Fitur 7] Membuka WhatsApp dengan pesan pengingat yang sudah terisi.
 * - Ada nomor  : langsung membuka chat ke nomor tersebut.
 * - Tanpa nomor: pengguna memilih kontak sendiri di WhatsApp
 *   (kalau WhatsApp tidak terpasang, muncul pilihan aplikasi lain).
 */
private fun sendWhatsAppReminder(context: Context, loan: Loan) {
    val today = todayEpochDay()
    val message = if (loan.status(today) == LoanStatus.OVERDUE) {
        "Halo ${loan.personName}, mau mengingatkan ${loan.itemName} yang dipinjam sejak " +
            "${loan.loanDate.toDateText()}. Jatuh temponya ${loan.dueDate.toDateText()}, " +
            "sudah lewat ${today - loan.dueDate} hari. Boleh dikembalikan ya 🙏"
    } else {
        "Halo ${loan.personName}, mau mengingatkan ${loan.itemName} yang dipinjam sejak " +
            "${loan.loanDate.toDateText()}, jatuh temponya ${loan.dueDate.toDateText()} ya 🙏"
    }

    if (loan.phone.isNotBlank()) {
        // Link resmi WhatsApp: wa.me/<nomor>?text=<pesan>
        val url = "https://wa.me/${toWhatsAppNumber(loan.phone)}?text=${Uri.encode(message)}"
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        return
    }

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, message)
        setPackage("com.whatsapp")
    }
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        intent.setPackage(null)
        context.startActivity(Intent.createChooser(intent, "Kirim pengingat lewat"))
    }
}
