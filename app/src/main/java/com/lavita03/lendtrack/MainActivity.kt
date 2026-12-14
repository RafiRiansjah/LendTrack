package com.lavita03.lendtrack

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.lavita03.lendtrack.data.LoanViewModel
import com.lavita03.lendtrack.reminder.ReminderWorker
import com.lavita03.lendtrack.ui.DetailScreen
import com.lavita03.lendtrack.ui.FormScreen
import com.lavita03.lendtrack.ui.HomeScreen
import com.lavita03.lendtrack.ui.LendTrackTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ReminderWorker.schedule(this) // jadwalkan pengingat harian

        setContent {
            LendTrackTheme {
                RequestNotificationPermission()
                LendTrackNavHost()
            }
        }
    }
}

/** Android 13+ wajib meminta izin notifikasi ke pengguna. */
@Composable
private fun RequestNotificationPermission() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* diizinkan atau tidak, aplikasi tetap jalan */ }
    LaunchedEffect(Unit) { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
}

/**
 * Navigasi antar layar:
 *  home          -> halaman utama
 *  form/{id}     -> tambah (id = 0) atau ubah (id > 0)
 *  detail/{id}   -> detail satu pinjaman
 */
@Composable
private fun LendTrackNavHost() {
    val nav = rememberNavController()
    val vm: LoanViewModel = viewModel() // satu ViewModel dipakai bersama semua layar

    NavHost(navController = nav, startDestination = "home") {
        composable("home") {
            HomeScreen(
                vm = vm,
                onAdd = { nav.navigate("form/0") },
                onOpen = { id -> nav.navigate("detail/$id") }
            )
        }

        composable(
            "form/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            FormScreen(vm = vm, id = id, onBack = { nav.popBackStack() })
        }

        composable(
            "detail/{id}",
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { entry ->
            val id = entry.arguments?.getLong("id") ?: 0L
            DetailScreen(
                vm = vm,
                id = id,
                onBack = { nav.popBackStack() },
                onEdit = { nav.navigate("form/$id") }
            )
        }
    }
}
