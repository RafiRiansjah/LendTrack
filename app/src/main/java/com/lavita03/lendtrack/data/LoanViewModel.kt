package com.lavita03.lendtrack.data

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Satu ViewModel untuk semua layar.
 * Menyimpan state (kata kunci pencarian, filter) dan menjalankan aksi ke database.
 */
class LoanViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = LoanDatabase.get(app).loanDao()

    // ---------- State pencarian & filter ----------
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _filter = MutableStateFlow<LoanStatus?>(null) // null = semua
    val filter: StateFlow<LoanStatus?> = _filter.asStateFlow()

    fun setQuery(text: String) { _query.value = text }
    fun setFilter(status: LoanStatus?) { _filter.value = status }

    /** [Fitur 3] Klik kartu ringkasan: aktifkan filter, klik lagi untuk mematikan. */
    fun toggleFilter(status: LoanStatus) {
        _filter.value = if (_filter.value == status) null else status
    }

    // ---------- Data untuk halaman utama ----------
    private val allLoans: Flow<List<Loan>> = dao.getAll()

    /** Daftar yang sudah disaring berdasarkan pencarian dan filter status. */
    val loans: StateFlow<List<Loan>> =
        combine(allLoans, _query, _filter) { list, q, f ->
            list.filter { loan ->
                val cocokCari = q.isBlank() ||
                    loan.itemName.contains(q, ignoreCase = true) ||
                    loan.personName.contains(q, ignoreCase = true)
                val cocokFilter = f == null || loan.status() == f
                cocokCari && cocokFilter
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Jumlah pinjaman per status, untuk kartu ringkasan. */
    val summary: StateFlow<Map<LoanStatus, Int>> =
        allLoans.map { list ->
            LoanStatus.entries.associateWith { s -> list.count { it.status() == s } }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    // ---------- [Fitur 5] Hapus dengan "Batalkan" ----------
    /** Data yang baru saja dihapus. Halaman utama memakainya untuk menampilkan snackbar. */
    private val _lastDeleted = MutableStateFlow<Loan?>(null)
    val lastDeleted: StateFlow<Loan?> = _lastDeleted.asStateFlow()

    fun delete(loan: Loan) = viewModelScope.launch {
        dao.delete(loan)
        _lastDeleted.value = loan
    }

    /** Tombol "Batalkan" ditekan: masukkan lagi data yang tadi dihapus. */
    fun undoDelete() {
        val loan = _lastDeleted.value ?: return
        _lastDeleted.value = null
        viewModelScope.launch { dao.insert(loan) }
    }

    /** Snackbar hilang tanpa dibatalkan: lupakan data yang dihapus. */
    fun clearLastDeleted() { _lastDeleted.value = null }

    // ---------- Aksi lain ----------
    fun getLoan(id: Long): Flow<Loan?> = dao.getById(id)

    /** id = 0 berarti data baru (tambah), selain itu berarti ubah. */
    fun save(loan: Loan) = viewModelScope.launch {
        if (loan.id == 0L) dao.insert(loan) else dao.update(loan)
    }

    fun markReturned(loan: Loan) = viewModelScope.launch {
        dao.update(loan.copy(returnedDate = todayEpochDay()))
    }

    fun markNotReturned(loan: Loan) = viewModelScope.launch {
        dao.update(loan.copy(returnedDate = null))
    }
}
