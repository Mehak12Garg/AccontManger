
package com.mykhata.app

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mykhata.app.data.Kind
import com.mykhata.app.ui.AuthScreen
import com.mykhata.app.ui.BackupScreen
import com.mykhata.app.ui.CustomerFormScreen
import com.mykhata.app.ui.DashboardScreen
import com.mykhata.app.ui.HistoryScreen
import com.mykhata.app.ui.KhataScreen
import com.mykhata.app.ui.KhataGreen
import com.mykhata.app.ui.KhataMuted
import com.mykhata.app.ui.MyKhataTheme
import com.mykhata.app.ui.PartyListScreen
import com.mykhata.app.ui.ProfileScreen
import com.mykhata.app.ui.SettingsScreen
import com.mykhata.app.ui.THEME_SYSTEM
import com.mykhata.app.ui.TransactionEntryScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val vm: MainViewModel by lazy {
        androidx.lifecycle.ViewModelProvider(this)[MainViewModel::class.java]
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Keep existing automatic Firebase sync.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                vm.runSyncLoop()
            }
        }

        val preferences =
            getSharedPreferences("mykhata_settings", MODE_PRIVATE)

        setContent {
            var themeMode by rememberSaveable {
                mutableStateOf(
                    preferences.getString("theme_mode", THEME_SYSTEM)
                        ?: THEME_SYSTEM
                )
            }

            MyKhataTheme(themeMode = themeMode) {
                AppNav(
                    vm = vm,
                    themeMode = themeMode,
                    onThemeChange = { selected ->
                        themeMode = selected
                        preferences.edit()
                            .putString("theme_mode", selected)
                            .apply()
                    }
                )
            }
        }
    }
}

private data class Tab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val TABS = listOf(
    Tab("home", "Home", Icons.Default.Home),
    Tab("customers", "Customers", Icons.Default.People),
    Tab("suppliers", "Suppliers", Icons.Default.LocalShipping)
)

@Composable
fun AppNav(
    vm: MainViewModel,
    themeMode: String,
    onThemeChange: (String) -> Unit
) {
    val ctx = LocalContext.current

    LaunchedEffect(Unit) {
        vm.messages.collect {
            Toast.makeText(ctx, it, Toast.LENGTH_LONG).show()
        }
    }

    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()

    val user by vm.user.collectAsState()

    var skipLogin by rememberSaveable {
        mutableStateOf(false)
    }

    var wantLogin by rememberSaveable {
        mutableStateOf(false)
    }

    var partySearchMode by rememberSaveable {
        mutableStateOf(false)
    }

    if (vm.auth.configured && user == null && (!skipLogin || wantLogin)) {
        AuthScreen(
            vm,
            onSkip = {
                skipLogin = true
                wantLogin = false
            }
        )
        return
    }

    if (user != null && wantLogin) {
        wantLogin = false
    }

    val route = backStack?.destination?.route

    LaunchedEffect(route) {
        if (route != "customers" && route != "suppliers") {
            partySearchMode = false
        }
    }

    val showBar =
        (route == "home" || route == "customers" || route == "suppliers") &&
            !(partySearchMode &&
                (route == "customers" || route == "suppliers"))

    val idArg = navArgument("id") {
        type = NavType.StringType
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    TABS.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                nav.navigate(tab.route) {
                                    popUpTo(
                                        nav.graph.findStartDestination().id
                                    ) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    tab.icon,
                                    contentDescription = tab.label
                                )
                            },
                            label = {
                                Text(tab.label)
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor =
                                    MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = KhataGreen,
                                indicatorColor = KhataGreen,
                                unselectedIconColor = KhataMuted,
                                unselectedTextColor = KhataMuted
                            )
                        )
                    }
                }
            }
        }
    ) { inner ->

        NavHost(
            navController = nav,
            startDestination = "customers",
            modifier = Modifier.padding(inner)
        ) {

            composable("home") {
                DashboardScreen(
                    vm,
                    onOpenCustomer = {
                        nav.navigate("khata/$it")
                    },
                    onSettings = {
                        nav.navigate("settings")
                    }
                )
            }

            composable("customers") {
                PartyListScreen(
                    vm,
                    Kind.CUSTOMER,
                    onAdd = {
                        nav.navigate("party/new/${Kind.CUSTOMER}")
                    },
                    onOpen = {
                        nav.navigate("khata/$it")
                    },
                    onSettings = {
                        nav.navigate("settings")
                    },
                    onSearchModeChange = {
                        partySearchMode = it
                    }
                )
            }

            composable("suppliers") {
                PartyListScreen(
                    vm,
                    Kind.SUPPLIER,
                    onAdd = {
                        nav.navigate("party/new/${Kind.SUPPLIER}")
                    },
                    onOpen = {
                        nav.navigate("khata/$it")
                    },
                    onSettings = {
                        nav.navigate("settings")
                    },
                    onSearchModeChange = {
                        partySearchMode = it
                    }
                )
            }

            composable(
                "party/new/{kind}",
                arguments = listOf(
                    navArgument("kind") {
                        type = NavType.StringType
                    }
                )
            ) { e ->
                val kind =
                    e.arguments?.getString("kind") ?: Kind.CUSTOMER

                CustomerFormScreen(
                    vm,
                    kind,
                    null,
                    onBack = {
                        nav.popBackStack()
                    },
                    onSaved = {
                        nav.popBackStack()
                    }
                )
            }

            composable(
                "party/edit/{id}/{kind}",
                arguments = listOf(
                    idArg,
                    navArgument("kind") {
                        type = NavType.StringType
                    }
                )
            ) { e ->
                val kind =
                    e.arguments?.getString("kind") ?: Kind.CUSTOMER

                CustomerFormScreen(
                    vm,
                    kind,
                    e.arguments?.getString("id"),
                    onBack = {
                        nav.popBackStack()
                    },
                    onSaved = {
                        nav.popBackStack()
                    }
                )
            }

            composable(
                "khata/{id}",
                arguments = listOf(idArg)
            ) { e ->
                val id = e.arguments?.getString("id")
                    ?: return@composable

                KhataScreen(
                    vm,
                    id,
                    onBack = {
                        nav.popBackStack()
                    },
                    onProfile = {
                        nav.navigate("profile/$id")
                    },
                    onHistory = {
                        nav.navigate("history/$id")
                    },
                    onEntry = { type, txId ->
                        nav.navigate(
                            "entry/$id/$type/${txId ?: "new"}"
                        )
                    }
                )
            }

            composable(
                "entry/{id}/{type}/{txId}",
                arguments = listOf(
                    idArg,
                    navArgument("type") {
                        type = NavType.StringType
                    },
                    navArgument("txId") {
                        type = NavType.StringType
                    }
                )
            ) { e ->
                val id = e.arguments?.getString("id")
                    ?: return@composable

                val type = e.arguments?.getString("type")
                    ?: return@composable

                val txId = e.arguments?.getString("txId")
                    ?.takeIf { it != "new" }

                TransactionEntryScreen(
                    vm,
                    id,
                    type,
                    txId,
                    onBack = {
                        nav.popBackStack()
                    }
                )
            }

            composable(
                "profile/{id}",
                arguments = listOf(idArg)
            ) { e ->
                val id = e.arguments?.getString("id")
                    ?: return@composable

                ProfileScreen(
                    vm,
                    id,
                    onBack = {
                        nav.popBackStack()
                    },
                    onEdit = { kind ->
                        nav.navigate("party/edit/$id/$kind")
                    },
                    onDeleted = {
                        if (
                            !nav.popBackStack(
                                "customers",
                                inclusive = false
                            ) &&
                            !nav.popBackStack(
                                "suppliers",
                                inclusive = false
                            )
                        ) {
                            nav.popBackStack(
                                "home",
                                inclusive = false
                            )
                        }
                    }
                )
            }

            composable(
                "history/{id}",
                arguments = listOf(idArg)
            ) { e ->
                val id = e.arguments?.getString("id")
                    ?: return@composable

                HistoryScreen(
                    vm,
                    id,
                    onBack = {
                        nav.popBackStack()
                    }
                )
            }

            composable("settings") {
                SettingsScreen(
                    vm = vm,
                    onBack = {
                        nav.popBackStack()
                    },
                    onBackup = {
                        nav.navigate("backup")
                    },
                    onLogin = {
                        wantLogin = true
                    },
                    themeMode = themeMode,
                    onThemeChange = onThemeChange
                )
            }

            composable("backup") {
                BackupScreen(
                    vm,
                    onBack = {
                        nav.popBackStack()
                    }
                )
            }
        }
    }
}
