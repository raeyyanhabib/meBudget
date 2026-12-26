package com.mebudget.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.mebudget.app.ui.home.HomeScreen
import com.mebudget.app.ui.theme.MeBudgetTheme

/**
 * Single-activity Compose host.
 * Extends AppCompatActivity (a FragmentActivity) for BiometricPrompt and per-app locale support.
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // TODO: Observe settingsDataStore.settingsFlow for appLockEnabled and invoke:
        // AppLockManager.authenticate(this, getString(R.string.app_lock_title), getString(R.string.app_lock_subtitle), ...)

        setContent {
            MeBudgetTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    HomeScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}
