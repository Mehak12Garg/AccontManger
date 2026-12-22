package com.mykhata.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mykhata.app.MainViewModel
import com.mykhata.app.data.CustomerSummary
import com.mykhata.app.data.KhataTransaction
import com.mykhata.app.data.TxType
import com.mykhata.app.data.runningRows
import com.mykhata.app.util.Actions
import com.mykhata.app.util.Labels
import com.mykhata.app.util.ShareMessages
import com.mykhata.app.util.DateUtil
import com.mykhata.app.util.Money

fun LazyListScope.statementItems(kind: String, opening: Long, rows: List<Pair<KhataTransaction, Long>>) {
    if (opening != 0L) {
        item {
            Column {
                StatementLine("Opening balance", "", "", Money.format(opening), KhataMuted)
                HorizontalDivider(color = Color(0xFF2A2A2A))
            }
        }
    }
    if (rows.isEmpty()) {
        item { Text("No entries yet.", color = KhataMuted, modifier = Modifier.padding(vertical = 12.dp)) }
    }
    items(rows, key = { it.first.id }) { (tx, bal) ->
        val given = tx.type == TxType.GIVEN
        Column {
            StatementLine(
                tx.description.ifBlank { Labels.defaultDescription(kind, tx.type) },
                DateUtil.dateTime(tx.date),
                (if (given) "+ " else "- ") + Money.format(tx.amount),
                Money.format(bal),
                if (given) KhataOrange else KhataGreen
            )
            HorizontalDivider(color = Color(0xFF2A2A2A))
        }
    }
}

@Composable
private fun StatementLine(title: String, sub: String, amount: String, balance: String, color: Color) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp)
            if (sub.isNotEmpty()) Text(sub, color = KhataMuted, fontSize = 12.sp)
        }
        Column(horizontalAlignment = Alignment.End) {
            if (amount.isNotEmpty()) Text(amount, color = color, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text("Bal " + balance, color = KhataMuted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun TotalCard(label: String, value: String, color: Color, modifier: Modifier) {
    Card(modifier, shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = KhataCard)) {
        Column(Modifier.padding(12.dp)) {
            Text(label, color = KhataMuted, fontSize = 12.sp)
            Text(value, color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
fun ProfileScreen(
    vm: MainViewModel,
    customerId: String,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onDeleted: () -> Unit
) {
    val ctx = LocalContext.current
    val summary by remember(customerId) { vm.summary(customerId) }.collectAsState(initial = null)
    val txs by remember(customerId) { vm.transactions(customerId) }.collectAsState(initial = emptyList())
    var confirmDelete by remember { mutableStateOf(false) }
    val s = summary

    if (confirmDelete && s != null) {
        ConfirmDialog(
            title = "Delete customer?",
            message = "${s.customer.name} and all ${txs.size} of their entries will be deleted. " +
                "This cannot be undone (unless you have a backup).",
            onConfirm = {
                confirmDelete = false
                vm.deleteCustomer(customerId) { onDeleted() }
            },
            onDismiss = { confirmDelete = false }
        )
    }

    Scaffold(topBar = {
        KhataTopBar((s?.customer?.kind?.let { Labels.person(it) } ?: "Profile") + " profile", onBack) {
            IconButton(onClick = { s?.let { onEdit(it.customer.kind) } }) { Icon(Icons.Default.Edit, "Edit customer") }
            IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Default.Delete, "Delete customer", tint = KhataRed) }
        }
    }) { pad ->
        if (s == null) {
            Box(Modifier.padding(pad).fillMaxSize())
        } else {
            val c = s.customer
            val rows = remember(txs, c.openingBalance) { runningRows(c.openingBalance, txs) }
            LazyColumn(
                Modifier.padding(pad).fillMaxSize(),
                contentPadding = PaddingValues(16.dp)
            ) {
                item {
                    Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(c.name, 60.dp)
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(c.name, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text(if (c.mobile.isBlank()) "No mobile number" else c.mobile, color = KhataMuted)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    if (c.address.isNotBlank()) Text("Address: " + c.address, color = KhataMuted)
                    if (c.notes.isNotBlank()) Text("Notes: " + c.notes, color = KhataMuted)
                    if (c.dueDate != null) Text("Due date: " + DateUtil.date(c.dueDate), color = KhataMuted)
                    Text("Customer since " + DateUtil.date(c.createdAt), color = KhataMuted, fontSize = 12.sp)
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TotalCard("Total " + Labels.increase(c.kind).lowercase(), Money.format(s.totalGiven), KhataOrange, Modifier.weight(1f))
                        TotalCard("Total " + Labels.decrease(c.kind).lowercase(), Money.format(s.totalReceived), KhataGreen, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (c.openingBalance != 0L) {
                            TotalCard("Opening balance", Money.format(c.openingBalance), Color.White, Modifier.weight(1f))
                        }
                        TotalCard(
                            Labels.balanceCaption(c.kind, s.balance),
                            Money.format(Math.abs(s.balance)), balanceColor(s.balance), Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SmallAction("Call", Icons.Default.Call) { Actions.call(ctx, c.mobile) }
                        SmallAction("WhatsApp", Icons.Default.Chat) { Actions.whatsapp(ctx, c.mobile) }
                        if (!Labels.isSupplier(c.kind)) {
                            SmallAction("Share balance", Icons.Default.Share) {
                                Actions.whatsapp(ctx, c.mobile, ShareMessages.pendingBalance(s.balance))
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Text("History", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    HorizontalDivider(Modifier.padding(top = 8.dp), color = Color(0xFF2A2A2A))
                                    }
                }
                statementItems(c.kind, c.openingBalance, rows)
            }
        }
    }
}

@Composable
fun HistoryScreen(vm: MainViewModel, customerId: String, onBack: () -> Unit) {
    val summary by remember(customerId) { vm.summary(customerId) }.collectAsState(initial = null)
    val txs by remember(customerId) { vm.transactions(customerId) }.collectAsState(initial = emptyList())
    val s = summary
    Scaffold(topBar = { KhataTopBar("Transaction history", onBack) }) { pad ->
        if (s == null) {
            Box(Modifier.padding(pad).fillMaxSize())
        } else {
            val rows = remember(txs, s.customer.openingBalance) { runningRows(s.customer.openingBalance, txs) }
            LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
                item {
                    Column {
                    Text(s.customer.name, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Current balance: " + Money.format(s.balance),
                        color = balanceColor(s.balance), fontSize = 18.sp, fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        Labels.increase(s.customer.kind) + " " + Money.format(s.totalGiven) + "  |  " + Labels.decrease(s.customer.kind) + " " + Money.format(s.totalReceived),
                        color = KhataMuted, fontSize = 13.sp
                    )
                    HorizontalDivider(Modifier.padding(top = 12.dp), color = Color(0xFF2A2A2A))
                                    }
                }
                statementItems(s.customer.kind, s.customer.openingBalance, rows)
            }
        }
    }
}
