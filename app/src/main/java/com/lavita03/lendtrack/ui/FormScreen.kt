@file:OptIn(ExperimentalMaterial3Api::class)

package com.lavita03.lendtrack.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.lavita03.lendtrack.data.Loan
import com.lavita03.lendtrack.data.LoanType
import com.lavita03.lendtrack.data.LoanViewModel
import com.lavita03.lendtrack.data.todayEpochDay
import kotlinx.coroutines.flow.first

private const val DAY_MS = 86_400_000L // 1 hari dalam milidetik

/** [Fitur 6] Pilihan cepat lama pinjam: jumlah hari -> label. */
private val quickDurations = listOf(3L to "3 hari", 7L to "1 minggu", 14L to "2 minggu")

/** Satu layar untuk tambah (id = 0) dan ubah (id > 0). */
@Composable
fun FormScreen(vm: LoanViewModel, id: Long, onBack: () -> Unit) {
    val today = todayEpochDay()

    var itemName by rememberSaveable { mutableStateOf("") }
    var personName by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf(LoanType.LENT) }
    var loanDate by rememberSaveable { mutableStateOf(today) }
    var dueDate by rememberSaveable { mutableStateOf(today + 7) } // default: seminggu
    var note by rememberSaveable { mutableStateOf("") }
    var returnedDate by rememberSaveable { mutableStateOf<Long?>(null) }
    var loaded by rememberSaveable { mutableStateOf(id == 0L) }
    var error by remember { mutableStateOf<String?>(null) }

    // Mode ubah: isi form dengan data lama (hanya sekali)
    LaunchedEffect(id) {
        if (!loaded) {
            vm.getLoan(id).first()?.let {
                itemName = it.itemName
                personName = it.personName
                phone = it.phone
                type = it.type
                loanDate = it.loanDate
                dueDate = it.dueDate
                note = it.note
                returnedDate = it.returnedDate
            }
            loaded = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (id == 0L) "Tambah Pinjaman" else "Ubah Pinjaman") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Jenis pinjaman", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LoanType.entries.forEach { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = { type = t },
                        label = { Text(t.label) }
                    )
                }
            }

            OutlinedTextField(
                value = itemName,
                onValueChange = { itemName = it },
                label = { Text("Nama barang") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = personName,
                onValueChange = { personName = it },
                label = { Text(if (type == LoanType.LENT) "Dipinjamkan ke" else "Dipinjam dari") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // No. WhatsApp (opsional), dipakai tombol "Ingatkan via WhatsApp"
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("No. WhatsApp (opsional)") },
                placeholder = { Text("contoh: 081234567890") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )

            DateField("Tanggal pinjam", loanDate) { loanDate = it }
            DateField("Jatuh tempo", dueDate) { dueDate = it }

            // [Fitur 6] Chip pilihan cepat jatuh tempo (dihitung dari tanggal pinjam)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickDurations.forEach { (days, label) ->
                    FilterChip(
                        selected = dueDate - loanDate == days,
                        onClick = { dueDate = loanDate + days },
                        label = { Text(label) }
                    )
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Catatan (opsional)") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            Button(
                onClick = {
                    // Validasi input
                    error = when {
                        itemName.isBlank() -> "Nama barang wajib diisi."
                        personName.isBlank() -> "Nama orang wajib diisi."
                        phone.isNotBlank() && phone.count { it.isDigit() } < 9 ->
                            "No. WhatsApp terlalu pendek."
                        dueDate < loanDate -> "Jatuh tempo tidak boleh sebelum tanggal pinjam."
                        else -> null
                    }
                    if (error == null) {
                        vm.save(
                            Loan(
                                id = id,
                                itemName = itemName.trim(),
                                personName = personName.trim(),
                                phone = phone.trim(),
                                type = type,
                                loanDate = loanDate,
                                dueDate = dueDate,
                                returnedDate = returnedDate,
                                note = note.trim()
                            )
                        )
                        onBack()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Simpan")
            }
        }
    }
}

/** Kolom tanggal: tekan ikon kalender untuk membuka pemilih tanggal. */
@Composable
private fun DateField(label: String, epochDay: Long, onChange: (Long) -> Unit) {
    var showPicker by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = epochDay.toDateText(),
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        trailingIcon = {
            IconButton(onClick = { showPicker = true }) {
                Icon(Icons.Default.DateRange, contentDescription = "Pilih tanggal")
            }
        },
        modifier = Modifier.fillMaxWidth()
    )

    if (showPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = epochDay * DAY_MS)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(it / DAY_MS) }
                    showPicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = state)
        }
    }
}
