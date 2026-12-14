@file:OptIn(ExperimentalMaterial3Api::class)

package com.lavita03.lendtrack.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lavita03.lendtrack.data.Loan
import com.lavita03.lendtrack.data.LoanStatus
import com.lavita03.lendtrack.data.LoanType
import com.lavita03.lendtrack.data.todayEpochDay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// ===================== FORMAT TANGGAL =====================

private val formatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("id-ID"))

/** Mengubah epochDay (Long) menjadi teks, contoh: "14 Des 2026". */
fun Long.toDateText(): String = LocalDate.ofEpochDay(this).format(formatter)

fun statusColor(status: LoanStatus): Color = when (status) {
    LoanStatus.ACTIVE -> StatusActive
    LoanStatus.OVERDUE -> StatusOverdue
    LoanStatus.RETURNED -> StatusReturned
}

/**
 * [Fitur 1] Keterangan sisa waktu yang mudah dibaca, contoh:
 * "3 hari lagi", "Jatuh tempo besok", "Terlambat 2 hari".
 */
fun dueInfo(loan: Loan, today: Long = todayEpochDay()): String =
    when (loan.status(today)) {
        LoanStatus.RETURNED -> "Dikembalikan ${loan.returnedDate?.toDateText() ?: ""}"
        LoanStatus.OVERDUE -> "Terlambat ${today - loan.dueDate} hari"
        LoanStatus.ACTIVE -> when (val sisa = loan.dueDate - today) {
            0L -> "Jatuh tempo hari ini"
            1L -> "Jatuh tempo besok"
            else -> "$sisa hari lagi"
        }
    }

// ===================== KOMPONEN =====================

/** Label kecil berwarna sesuai status. */
@Composable
fun StatusChip(status: LoanStatus) {
    val color = statusColor(status)
    Surface(shape = RoundedCornerShape(50), color = color.copy(alpha = 0.15f)) {
        Text(
            text = status.label,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/**
 * Tiga kartu ringkasan: jumlah Dipinjam, Terlambat, Dikembalikan.
 * [Fitur 3] Kartu bisa diklik untuk memfilter. Kartu yang aktif diberi garis tepi.
 */
@Composable
fun SummaryRow(
    summary: Map<LoanStatus, Int>,
    selected: LoanStatus?,
    onSelect: (LoanStatus) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        LoanStatus.entries.forEach { status ->
            val color = statusColor(status)
            Card(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelect(status) },
                border = if (selected == status) BorderStroke(2.dp, color) else null
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(
                        text = (summary[status] ?: 0).toString(),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = color
                    )
                    Text(status.label, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

/** Deretan chip filter: Semua, Dipinjam, Terlambat, Dikembalikan. */
@Composable
fun StatusFilterRow(selected: LoanStatus?, onSelect: (LoanStatus?) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text("Semua") }
        )
        LoanStatus.entries.forEach { status ->
            FilterChip(
                selected = selected == status,
                onClick = { onSelect(if (selected == status) null else status) },
                label = { Text(status.label) }
            )
        }
    }
}

/** Kartu satu pinjaman di daftar halaman utama. */
@Composable
fun LoanCard(loan: Loan, onClick: () -> Unit) {
    val status = loan.status()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(loan.itemName, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = if (loan.type == LoanType.LENT) "Dipinjamkan ke ${loan.personName}"
                    else "Dipinjam dari ${loan.personName}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Jatuh tempo: ${loan.dueDate.toDateText()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                // [Fitur 1] sisa hari, warnanya mengikuti status
                Text(
                    text = dueInfo(loan),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor(status)
                )
            }
            StatusChip(status)
        }
    }
}

/** Baris informasi di halaman detail: label kecil di atas, isi di bawah. */
@Composable
fun InfoRow(label: String, value: String) {
    Column {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}
