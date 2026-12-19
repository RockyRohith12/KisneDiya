package com.kisnediya.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kisnediya.app.ui.screens.*
import com.kisnediya.app.ui.theme.Bg

/**
 * Top level. Order of gates: phone has a lock -> owner unlocked -> promise accepted -> app.
 * authenticate(title, onSuccess) shows the fingerprint / PIN prompt.
 */
@Composable
fun KisneApp(
    vm: KisneViewModel,
    deviceLockAvailable: Boolean,
    lockError: String?,
    authenticate: (String, () -> Unit) -> Unit,
) {
    when {
        !deviceLockAvailable -> NoDeviceLockScreen()
        !vm.unlocked -> LockScreen(lockError) { authenticate("Unlock KisneDiya") { vm.unlock() } }
        !vm.promiseSeen -> PromiseScreen(onAccept = vm::acceptPromise)
        else -> MainNav(vm, authenticate)
    }
}

private object Routes {
    const val HOME = "home"; const val SCAN = "scan"; const val RECIPIENT = "recipient"; const val HIDE = "hide"
    const val REVIEW = "review"; const val DONE = "done"; const val COPIES = "copies"; const val COPY = "copy/{code}"
    const val TRACE = "trace"; const val RESULT = "result"; const val SECURITY = "security"; const val SETTINGS = "settings"
    const val PROMISE = "promise"; const val TRACE_CAMERA = "trace/camera"
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)
private val TABS = listOf(
    Tab(Routes.HOME, "Home", Icons.Filled.Home),
    Tab(Routes.COPIES, "My copies", Icons.AutoMirrored.Filled.List),
    Tab(Routes.TRACE, "Trace", Icons.Filled.Search),
    Tab(Routes.SECURITY, "Security", Icons.Filled.Lock),
)

@Composable
private fun MainNav(vm: KisneViewModel, authenticate: (String, () -> Unit) -> Unit) {
    val nav = rememberNavController()
    val copies by vm.copies.collectAsState()
    val integrity by vm.integrity.collectAsState()
    val current = nav.currentBackStackEntryAsState().value?.destination?.route

    fun tab(route: String) = nav.navigate(route) {
        popUpTo(Routes.HOME) { saveState = true }; launchSingleTop = true; restoreState = true
    }
    val bottomBar: @Composable () -> Unit = {
        NavigationBar(containerColor = Bg) {
            TABS.forEach { t ->
                NavigationBarItem(
                    selected = current == t.route,
                    onClick = {
                        // Criterion 2: optional second check before the list of who has your ID.
                        if (t.route == Routes.COPIES && vm.settings.fingerprintForCopies && current != Routes.COPIES)
                            authenticate("Show your copies") { tab(t.route) }
                        else tab(t.route)
                    },
                    icon = { Icon(t.icon, null) }, label = { Text(t.label) },
                )
            }
        }
    }
    val lock = { vm.lock() }

    NavHost(nav, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            HomeScreen(copies, bottomBar, lock,
                onProtect = { nav.navigate(Routes.SCAN) }, onTrace = { tab(Routes.TRACE) }, onPromise = { nav.navigate(Routes.PROMISE) })
        }
        composable(Routes.PROMISE) { PromiseScreen(onBack = { nav.popBackStack() }, onAccept = { nav.popBackStack() }) }

        composable(Routes.SCAN) { ScanScreen(vm, onBack = { nav.popBackStack() }, onNext = { nav.navigate(Routes.RECIPIENT) }) }
        composable(Routes.RECIPIENT) { RecipientScreen(vm, onBack = { nav.popBackStack() }, onNext = { nav.navigate(Routes.HIDE) }) }
        composable(Routes.HIDE) { HideFieldsScreen(vm, onBack = { nav.popBackStack() }, onNext = { nav.navigate(Routes.REVIEW) }) }
        composable(Routes.REVIEW) {
            ReviewScreen(vm, onBack = { nav.popBackStack() }, onMade = {
                nav.navigate(Routes.DONE) { popUpTo(Routes.HOME) }      // no way "back" into the erased scan
            })
        }
        composable(Routes.DONE) { DoneScreen(vm, onDone = { nav.popBackStack(Routes.HOME, inclusive = false) }) }

        composable(Routes.COPIES) { CopiesScreen(copies, bottomBar, lock) { code -> nav.navigate("copy/$code") } }
        composable(Routes.COPY) { entry ->
            val code = entry.arguments?.getString("code")
            CopyDetailScreen(copies.find { it.code == code }, onBack = { nav.popBackStack() }) { c ->
                vm.delete(c); nav.popBackStack()
            }
        }

        composable(Routes.TRACE) {
            TraceScreen(bottomBar, lock, onScanPhoto = { nav.navigate(Routes.TRACE_CAMERA) },
                onTyped = vm::traceTyped, onResult = { nav.navigate(Routes.RESULT) })
        }
        composable(Routes.TRACE_CAMERA) {
            TraceCameraScreen(onBack = { nav.popBackStack() }, onFound = { code ->
                vm.traceCode(code)
                nav.navigate(Routes.RESULT) { popUpTo(Routes.TRACE) }
            })
        }
        composable(Routes.RESULT) { TraceResultScreen(vm.lastResult, onBack = { nav.popBackStack() }) }

        composable(Routes.SECURITY) {
            SecurityScreen(vm.settings, integrity, bottomBar, lock, onRecheck = { vm.recheckLog() }) { nav.navigate(Routes.SETTINGS) }
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(vm.settings, vm::updateSettings, onBack = { nav.popBackStack() },
                onPromise = { nav.navigate(Routes.PROMISE) },
                onWipe = { vm.deleteAll(); nav.popBackStack(Routes.HOME, inclusive = false) },
                onSimulateTamper = { vm.simulateTampering(); nav.navigate(Routes.SECURITY) { popUpTo(Routes.HOME) } })
        }
    }
}
