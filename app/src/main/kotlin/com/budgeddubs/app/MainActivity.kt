package com.budgeddubs.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.budgeddubs.app.data.model.TransactionType
import com.budgeddubs.app.security.AppLockManager
import com.budgeddubs.app.ui.components.AppLockOverlay
import com.budgeddubs.app.ui.screens.AppShell
import com.budgeddubs.app.ui.state.AppViewModel
import com.budgeddubs.app.ui.theme.BudgedDubsTheme
import com.budgeddubs.app.widget.WidgetIntentContract

class MainActivity : FragmentActivity() {

    private var unlockedInSession by mutableStateOf(false)
    private var lockWasEnabled by mutableStateOf(false)
    private var pendingWidgetQuickEntry by mutableStateOf<TransactionType?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeWidgetIntent(intent)

        val app = application as BudgedDubsApplication
        setContent {
            val vm: AppViewModel = viewModel(factory = AppViewModel.factory(app.repository, applicationContext))
            val uiState by vm.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.settings.lockEnabled) {
                lockWasEnabled = uiState.settings.lockEnabled
                if (!uiState.settings.lockEnabled) {
                    unlockedInSession = true
                }
            }

            BudgedDubsTheme(settings = uiState.settings) {
                val mustLock = !uiState.isLoading && uiState.settings.lockEnabled && !unlockedInSession
                if (mustLock) {
                    AppLockOverlay(
                        pinSalt = uiState.settings.pinSalt,
                        pinHash = uiState.settings.pinHash,
                        biometricEnabled = uiState.settings.biometricEnabled,
                        canUseBiometrics = AppLockManager.canUseBiometrics(this),
                        onRequestBiometric = {
                            AppLockManager.launchBiometricPrompt(
                                activity = this,
                                onSuccess = { unlockedInSession = true },
                                onError = { /* PIN fallback remains visible */ },
                            )
                        },
                        onUnlocked = { unlockedInSession = true },
                    )
                } else {
                    AppShell(
                        viewModel = vm,
                        launchQuickEntryType = pendingWidgetQuickEntry,
                        onConsumeLaunchQuickEntry = { pendingWidgetQuickEntry = null },
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        consumeWidgetIntent(intent)
    }

    private fun consumeWidgetIntent(intent: Intent?) {
        val raw = intent?.getStringExtra(WidgetIntentContract.EXTRA_QUICK_ENTRY_TYPE) ?: return
        pendingWidgetQuickEntry = when (raw) {
            WidgetIntentContract.TYPE_INCOME -> TransactionType.INCOME
            WidgetIntentContract.TYPE_EXPENSE -> TransactionType.EXPENSE
            else -> null
        }
    }

    override fun onStop() {
        super.onStop()
        if (lockWasEnabled) {
            unlockedInSession = false
        }
    }
}
