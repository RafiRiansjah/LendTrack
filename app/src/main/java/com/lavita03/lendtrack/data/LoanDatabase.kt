package com.lavita03.lendtrack.data

import android.content.Context
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

// ===================== MODEL =====================

/** Jenis pinjaman: kita meminjamkan barang, atau kita yang meminjam. */
enum class LoanType(val label: String) {
    LENT("Dipinjamkan"),
    BORROWED("Meminjam")
}

/** Status pinjaman. Tidak disimpan di database, tapi dihitung dari tanggal. */
enum class LoanStatus(val label: String) {
    ACTIVE("Dipinjam"),
    OVERDUE("Terlambat"),
    RETURNED("Dikembalikan")
}

/** Fungsi bantu: tanggal hari ini dalam bentuk angka (jumlah hari sejak 1-1-1970). */
fun todayEpochDay(): Long = LocalDate.now().toEpochDay()

// ===================== TABEL =====================

/**
 * Satu baris di tabel "loans".
 * Tanggal disimpan sebagai epochDay (Long) supaya mudah dibandingkan.
 */
@Entity(tableName = "loans")
data class Loan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemName: String,
    val personName: String,
    @ColumnInfo(defaultValue = "") val phone: String = "", // No. WhatsApp, boleh kosong
    val type: LoanType,
    val loanDate: Long,
    val dueDate: Long,
    val returnedDate: Long? = null,
    val note: String = ""
) {
    /** Logika status otomatis. */
    fun status(today: Long = todayEpochDay()): LoanStatus = when {
        returnedDate != null -> LoanStatus.RETURNED
        today > dueDate -> LoanStatus.OVERDUE
        else -> LoanStatus.ACTIVE
    }
}

// ===================== QUERY (DAO) =====================

@Dao
interface LoanDao {
    // Yang belum dikembalikan tampil di atas, diurutkan dari jatuh tempo terdekat
    @Query("SELECT * FROM loans ORDER BY (returnedDate IS NOT NULL), dueDate ASC")
    fun getAll(): Flow<List<Loan>>

    @Query("SELECT * FROM loans WHERE id = :id")
    fun getById(id: Long): Flow<Loan?>

    // Dipakai pengingat: semua pinjaman yang belum dikembalikan
    @Query("SELECT * FROM loans WHERE returnedDate IS NULL")
    suspend fun getActive(): List<Loan>

    @Insert
    suspend fun insert(loan: Loan)

    @Update
    suspend fun update(loan: Loan)

    @Delete
    suspend fun delete(loan: Loan)
}

// ===================== DATABASE =====================

@Database(entities = [Loan::class], version = 2, exportSchema = false)
abstract class LoanDatabase : RoomDatabase() {
    abstract fun loanDao(): LoanDao

    companion object {
        /**
         * Versi 1 -> 2: menambah kolom "phone".
         * Migration ini menjaga data lama supaya tidak hilang saat aplikasi diperbarui.
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE loans ADD COLUMN phone TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile
        private var instance: LoanDatabase? = null

        /** Mengambil database (dibuat sekali saja untuk seluruh aplikasi). */
        fun get(context: Context): LoanDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LoanDatabase::class.java,
                    "lendtrack.db"
                ).addMigrations(MIGRATION_1_2)
                    .build().also { instance = it }
            }
    }
}
