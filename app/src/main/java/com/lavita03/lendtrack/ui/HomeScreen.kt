@file:OptIn(ExperimentalMaterial3Api::class)

package com.lavita03.lendtrack.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lavita03.lendtrack.data.LoanViewModel
import com.lavita03.lendtrack.reminder.ReminderWorker

@Composable
fun HomeScreen(
    vm: LoanViewModel,
    onAdd: () -> Unit,
    onOpen: (Long) -> Unit
) {
    val loans by vm.loans.collectAsStateWithLifecycle()
    val summary by vm.summary.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val lastDeleted by vm.lastDeleted.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHost = remember { SnackbarHostState() }

    // [Fitur 5] Setelah data dihapus, tampilkan snackbar dengan tombol "Batalkan"
    LaunchedEffect(lastDeleted) {
        val deleted = lastDeleted ?: return@LaunchedEffect
        val result = snackbarHost.showSnackbar(
            message = "\"${deleted.itemName}\" dihapus",
            actionLabel = "Batalkan",
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) vm.undoDelete() else vm.clearLastDeleted()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("LendTrack") },
                actions = {
                    // Tombol untuk mengecek pengingat sekarang (berguna saat demo)
                    IconButton(onClick = { ReminderWorker.runNow(context) }) {
                        Icon(Icons.Default.Notifications, contentDescription = "Cek pengingat")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd) {
                Icon(Icons.Default.Add, contentDescription = "Tambah pinjaman")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHost) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // [Fitur 3] kartu ringkasan bisa diklik untuk memfilter
            SummaryRow(summary = summary, selected = filter, onSelect = vm::toggleFilter)

            OutlinedTextField(
                value = query,
                onValueChange = vm::setQuery,
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Cari barang atau nama...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { vm.setQuery("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Hapus pencarian")
                        }
                    }
                },
                singleLine = true
            )

            StatusFilterRow(selected = filter, onSelect = vm::setFilter)

            if (loans.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (query.isBlank() && filter == null)
                            "Belum ada catatan.\nTekan + untuk menambah."
                        else "Tidak ada yang cocok.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 88.dp) // supaya tidak tertutup tombol +
                ) {
                    items(loans, key = { it.id }) { loan ->
                        LoanCard(loan, onClick = { onOpen(loan.id) })
                    }
                }
            }
        }
    }
}
