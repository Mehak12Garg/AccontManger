package com.mykhata.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private class PendingRestore(val uri: Uri, val isCsv: Boolean)

@Composable
fun BackupScreen(vm: MainViewModel, onBack: () -> Unit) {
    var pending by remember { mutableStateOf<PendingRestore?>(null) }
    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())

    val exportJson = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) vm.exportJson(uri)
    }
    val exportCsv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) vm.exportCsv(uri)
    }
    val pickJson = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pending = PendingRestore(uri, false)
    }
    val pickCsv = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pending = PendingRestore(uri, true)
    }

    pending?.let { p ->
        ConfirmDialog(
            title = "Restore from this file?",
            message = "Restoring MERGES the file into your current data. Nothing is deleted or overwritten; " +
                "records that already exist are skipped, so no duplicates are created. If the file is invalid, nothing changes.",
            confirmText = "Restore",
            onConfirm = {
                pending = null
                if (p.isCsv) vm.restoreCsv(p.uri) else vm.restoreJson(p.uri)
            },
            onDismiss = { pending = null }
        )
    }

    Scaffold(topBar = { KhataTopBar("Backup and restore", onBack) }) { pad ->
        Column(
            Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Save a backup file now and then and keep a copy in Google Drive or email. It works with or without cloud sync " +
                    "and keeps customers and suppliers separate.",
                color = KhataMuted
            )
            Text("Backup (JSON)", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Button(
                onClick = { exportJson.launch("MyKhata_backup_$stamp.json") },
                modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(27.dp),
                colors = ButtonDefaults.buttonColors(containerColor = KhataGreen, contentColor = Color.Black)
            ) { Text("Save backup file", fontWeight = FontWeight.Bold) }
            OutlinedButton(
                onClick = { pickJson.launch(arrayOf("*/*")) },
                modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(27.dp)
            ) { Text("Restore from JSON backup") }

            Spacer(Modifier.height(8.dp))
            Text("CSV (Excel / Google Sheets)", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                "One file with all customers and transactions. It can be opened in a spreadsheet and also restored here.",
                color = KhataMuted, fontSize = 13.sp
            )
            Button(
                onClick = { exportCsv.launch("MyKhata_export_$stamp.csv") },
                modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(27.dp),
                colors = ButtonDefaults.buttonColors(containerColor = KhataOrange, contentColor = Color.Black)
            ) { Text("Export CSV", fontWeight = FontWeight.Bold) }
            OutlinedButton(
                onClick = { pickCsv.launch(arrayOf("*/*")) },
                modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(27.dp)
            ) { Text("Restore from CSV") }
        }
    }
}
