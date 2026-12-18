package com.kisnediya.app

import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import com.kisnediya.app.data.ShareHelper
import com.kisnediya.app.security.AppLock
import com.kisnediya.app.ui.KisneApp
import com.kisnediya.app.ui.KisneViewModel
import com.kisnediya.app.ui.theme.KisneTheme

/** FragmentActivity because BiometricPrompt needs it. */
class MainActivity : FragmentActivity() {
    private val vm: KisneViewModel by viewModels()
    private lateinit var appLock: AppLock
    private var leftAt = 0L
    private var lockError by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setSecure(vm.settings.blockScreenshots)       // set before anything is drawn
        appLock = AppLock(this)
        ShareHelper.clearShared(this)                  // leftovers from a previous share

        setContent {
            KisneTheme {
                LaunchedEffect(vm.settings.blockScreenshots) { setSecure(vm.settings.blockScreenshots) }
                KisneApp(
                    vm = vm,
                    deviceLockAvailable = appLock.available(),
                    lockError = lockError,
                    authenticate = ::authenticate,
                )
            }
        }
    }

    private fun authenticate(title: String, onSuccess: () -> Unit) {
        vm.authInProgress = true
        appLock.prompt(
            title,
            onSuccess = { vm.authInProgress = false; lockError = null; onSuccess() },
            onError = { msg -> vm.authInProgress = false; lockError = msg },
        )
    }

    /** FLAG_SECURE: blank screenshots, screen recordings and the recent-apps thumbnail. */
    private fun setSecure(on: Boolean) {
        if (on) window.setFlags(WindowManager.LayoutParams.FLAG_SECURE, WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    override fun onStop() {
        super.onStop()
        // The PIN screen of the lock prompt also stops us; that must not count as leaving.
        if (!vm.authInProgress) leftAt = SystemClock.elapsedRealtime()
        if (isFinishing) vm.discardDraft()
    }

    override fun onStart() {
        super.onStart()
        if (leftAt > 0 && !vm.authInProgress) {
            val away = SystemClock.elapsedRealtime() - leftAt
            if (away >= vm.settings.lockAfterSeconds * 1000L) {
                vm.lock()
                vm.discardDraft()          // an unfinished scan is never kept while locked
            }
            leftAt = 0
        }
    }
}
