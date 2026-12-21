package com.cachesweep.cleaner

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.cachesweep.cleaner.ui.CacheSweepRoot
import com.cachesweep.cleaner.ui.MainViewModel
import com.cachesweep.cleaner.ui.theme.CacheSweepTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        setContent {
            CacheSweepTheme {
                CacheSweepRoot(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissionsAndMaybeScan()
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_SESSION_FINISHED, false) == true) {
            viewModel.onReturnedFromCleaning()
            intent.removeExtra(EXTRA_SESSION_FINISHED)
        }
    }

    companion object {
        const val EXTRA_SESSION_FINISHED = "extra_session_finished"
    }
}
