
package com.mykhata.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mykhata.app.MainViewModel

@Composable
fun SettingsScreen(
    vm: MainViewModel,
    onBack: () -> Unit,
    onBackup: () -> Unit,
    onLogin: () -> Unit,
    themeMode: String,
    onThemeChange: (String) -> Unit
) {
    val user by vm.user.collectAsState()
    val sync by vm.syncState.collectAsState()

    var confirmLogout by remember { mutableStateOf(false) }

    if (confirmLogout) {
        ConfirmDialog(
            title = "Log out?",
            message = "You will be logged out. Your data stays safe on this phone and will sync again when you log in.",
            confirmText = "Log out",
            onConfirm = {
                confirmLogout = false
                vm.signOut()
            },
            onDismiss = {
                confirmLogout = false
            }
        )
    }

    Scaffold(
        topBar = {
            KhataTopBar("Settings", onBack)
        }
    ) { pad ->

        Column(
            modifier = Modifier
                .padding(pad)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // Appearance settings
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = KhataCard
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 2.dp
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Appearance",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Choose how MyKhata looks on your phone.",
                        color = KhataMuted,
                        fontSize = 13.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeOption(
                            title = "System",
                            selected = themeMode == THEME_SYSTEM,
                            modifier = Modifier.weight(1f),
                            onClick = { onThemeChange(THEME_SYSTEM) }
                        )

                        ThemeOption(
                            title = "Light",
                            selected = themeMode == THEME_LIGHT,
                            modifier = Modifier.weight(1f),
                            onClick = { onThemeChange(THEME_LIGHT) }
                        )

                        ThemeOption(
                            title = "Dark",
                            selected = themeMode == THEME_DARK,
                            modifier = Modifier.weight(1f),
                            onClick = { onThemeChange(THEME_DARK) }
                        )
                    }

                    Text(
                        when (themeMode) {
                            THEME_LIGHT -> "Light mode is enabled."
                            THEME_DARK -> "Dark mode is enabled."
                            else -> "MyKhata follows your phone's theme."
                        },
                        color = KhataMuted,
                        fontSize = 12.sp
                    )
                }
            }

            // Account and sync
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = KhataCard
                ),
                elevation = CardDefaults.cardElevation(
                    defaultElevation = 2.dp
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Account and sync",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )

                    val currentUser = user

                    Text(
                        if (currentUser != null) {
                            "Logged in as ${currentUser.email}"
                        } else {
                            "Not logged in"
                        },
                        color = KhataMuted,
                        fontSize = 14.sp
                    )

                    Text(
                        sync.message,
                        color = if (sync.isError) KhataRed else KhataGreen,
                        fontSize = 13.sp
                    )

                    if (currentUser != null) {

                        OutlinedButton(
                            onClick = {
                                vm.requestSync()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Text("Sync now")
                        }

                        OutlinedButton(
                            onClick = {
                                confirmLogout = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Text(
                                "Log out",
                                color = KhataRed
                            )
                        }

                    } else if (vm.auth.configured) {

                        Button(
                            onClick = onLogin,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(25.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KhataGreen,
                                contentColor = Color.Black
                            )
                        ) {
                            Text(
                                "Log in / Register",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Backup and restore
            Button(
                onClick = onBackup,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(27.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KhataOrange,
                    contentColor = Color.Black
                )
            ) {
                Text(
                    "Backup and restore",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            // Cloud sync information
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = KhataCard
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "About cloud sync",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "MyKhata uses Google Firebase for cloud sync. " +
                            "Your entries are stored locally and synced with your account. " +
                            "The app continues to work offline and syncs when a connection " +
                            "is available. Firebase's free plan has usage limits, so sync " +
                            "is not unlimited. The app will never upgrade to a paid plan by itself.",
                        color = KhataMuted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ThemeOption(
    title: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    if (selected) {
        Button(
            onClick = onClick,
            modifier = modifier.height(44.dp),
            shape = RoundedCornerShape(12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                horizontal = 4.dp,
                vertical = 4.dp
            ),
            colors = ButtonDefaults.buttonColors(
                containerColor = KhataGreen,
                contentColor = Color.Black
            )
        ) {
            Text(
                title,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.height(44.dp),
            shape = RoundedCornerShape(12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                horizontal = 4.dp,
                vertical = 4.dp
            )
        ) {
            Text(
                title,
                fontSize = 12.sp
            )
        }
    }
}
