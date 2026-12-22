package com.mykhata.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
fun SettingsScreen(vm: MainViewModel, onBack: () -> Unit, onBackup: () -> Unit, onLogin: () -> Unit) {
    val user by vm.user.collectAsState()
    val sync by vm.syncState.collectAsState()
    var confirmLogout by remember { mutableStateOf(false) }

    if (confirmLogout) {
        ConfirmDialog(
            title = "Log out?",
            message = "You will be logged out. All your data stays safe on this phone and will sync again when you log in.",
            confirmText = "Log out",
            onConfirm = { confirmLogout = false; vm.signOut() },
            onDismiss = { confirmLogout = false }
        )
    }

    Scaffold(topBar = { KhataTopBar("Settings", onBack) }) { pad ->
        Column(
            Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = KhataCard)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Account and sync", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    val u = user
                    Text(if (u != null) "Logged in as " + u.email else "Not logged in", color = KhataMuted)
                    Text(sync.message, color = if (sync.isError) KhataRed else KhataGreen, fontSize = 14.sp)
                    if (u != null) {
                        OutlinedButton(
                            onClick = { vm.requestSync() },
                            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)
                        ) { Text("Sync now") }
                        OutlinedButton(
                            onClick = { confirmLogout = true },
                            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)
                        ) { Text("Log out", color = KhataRed) }
                    } else if (vm.auth.configured) {
                        Button(
                            onClick = onLogin,
                            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = KhataGreen, contentColor = Color.Black)
                        ) { Text("Log in / Register", fontWeight = FontWeight.Bold) }
                    }
                }
            }

            Button(
                onClick = onBackup,
                modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(27.dp),
                colors = ButtonDefaults.buttonColors(containerColor = KhataOrange, contentColor = Color.Black)
            ) { Text("Backup and restore", fontWeight = FontWeight.Bold) }

            Card(
                Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = KhataCard)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("About free cloud sync", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Cloud sync uses Google Firebase's free Spark plan. It has daily limits (about 20,000 writes and " +
                            "50,000 reads per day, and 1 GB storage), which is far more than normal personal use, but it is " +
                            "not unlimited. If a limit is ever reached, the app keeps working fully offline on this phone " +
                            "and syncs automatically when the limit resets. The app never upgrades to a paid plan by itself.",
                        color = KhataMuted, fontSize = 13.sp
                    )
                }
            }
        }
    }
}
