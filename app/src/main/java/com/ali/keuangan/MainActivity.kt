package com.ali.keuangan

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ali.keuangan.ui.screens.FormTransaksiScreen
import com.ali.keuangan.ui.screens.InvestasiScreen
import com.ali.keuangan.ui.screens.KategoriScreen
import com.ali.keuangan.ui.screens.LockScreen
import com.ali.keuangan.ui.screens.PengeluaranWajibScreen
import com.ali.keuangan.ui.screens.RingkasanScreen
import com.ali.keuangan.ui.screens.TransaksiScreen
import com.ali.keuangan.ui.theme.KeuanganPribadiTheme
import com.ali.keuangan.viewmodel.KeuanganViewModel

/**
 * [FragmentActivity] (bukan cuma ComponentActivity) karena BiometricPrompt butuh host
 * bertipe FragmentActivity untuk kunci aplikasi (PIN/pola/sidik jari/wajah).
 */
class MainActivity : FragmentActivity() {
    private var isUnlocked by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KeuanganPribadiTheme {
                Surface(color = MaterialTheme.colorScheme.background) {
                    if (isUnlocked) {
                        KeuanganApp()
                    } else {
                        LockScreen(onUnlockClick = ::showBiometricPrompt)
                        LaunchedEffect(Unit) {
                            if (isAppLockAvailable()) {
                                showBiometricPrompt()
                            } else {
                                // HP tidak punya PIN/pola/biometrik sama sekali — tidak bisa
                                // dikunci, biarkan masuk supaya pengguna tidak terjebak.
                                isUnlocked = true
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Kunci lagi setiap aplikasi ke background, supaya aman kalau HP dipegang orang lain.
        isUnlocked = false
    }

    private fun isAppLockAvailable(): Boolean {
        val allowed = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        return BiometricManager.from(this).canAuthenticate(allowed) == BiometricManager.BIOMETRIC_SUCCESS
    }

    private fun showBiometricPrompt() {
        val allowed = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Buka Keuangan Pribadi")
            .setSubtitle("Verifikasi untuk melihat data keuangan Anda")
            .setAllowedAuthenticators(allowed)
            .build()

        val prompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(this),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    isUnlocked = true
                }
            }
        )
        prompt.authenticate(promptInfo)
    }
}

private data class BottomTab(val route: String, val label: String)

private val bottomTabs = listOf(
    BottomTab("transaksi", "Transaksi"),
    BottomTab("wajib", "Wajib"),
    BottomTab("ringkasan", "Ringkasan"),
    BottomTab("investasi", "Investasi"),
    BottomTab("kategori", "Kategori")
)

@Composable
fun KeuanganApp() {
    val navController = rememberNavController()
    val viewModel: KeuanganViewModel = viewModel()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            if (currentRoute == null || bottomTabs.any { it.route == currentRoute }) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = when (tab.route) {
                                        "transaksi" -> Icons.Filled.List
                                        "wajib" -> Icons.Filled.EventRepeat
                                        "ringkasan" -> Icons.Filled.PieChart
                                        "investasi" -> Icons.Filled.ShowChart
                                        else -> Icons.Filled.Sell
                                    },
                                    contentDescription = tab.label
                                )
                            },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "transaksi",
            modifier = androidx.compose.ui.Modifier.padding(innerPadding)
        ) {
            composable("transaksi") {
                TransaksiScreen(
                    viewModel = viewModel,
                    onAddClick = { navController.navigate("form/-1") },
                    onEditClick = { id -> navController.navigate("form/$id") }
                )
            }
            composable(
                route = "form/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType })
            ) { entry ->
                val id = entry.arguments?.getLong("id") ?: -1L
                FormTransaksiScreen(
                    viewModel = viewModel,
                    transactionId = id,
                    onDone = { navController.popBackStack() }
                )
            }
            composable("wajib") {
                PengeluaranWajibScreen(viewModel = viewModel)
            }
            composable("ringkasan") {
                RingkasanScreen(viewModel = viewModel)
            }
            composable("investasi") {
                InvestasiScreen(viewModel = viewModel)
            }
            composable("kategori") {
                KategoriScreen(viewModel = viewModel)
            }
        }
    }
}
