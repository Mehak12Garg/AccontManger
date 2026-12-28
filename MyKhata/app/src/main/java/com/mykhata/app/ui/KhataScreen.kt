
package com.mykhata.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mykhata.app.MainViewModel
import com.mykhata.app.data.CustomerSummary
import com.mykhata.app.data.KhataTransaction
import com.mykhata.app.data.TxType
import com.mykhata.app.data.effect
import com.mykhata.app.data.runningRows
import com.mykhata.app.util.Actions
import com.mykhata.app.util.DateUtil
import com.mykhata.app.util.Labels
import com.mykhata.app.util.Money

@Composable
fun KhataScreen(
    vm: MainViewModel,
    customerId: String,
    onBack: () -> Unit,
    onProfile: () -> Unit,
    onHistory: () -> Unit,
    onEntry: (type: String, txId: String?) -> Unit
) {
    val summary by remember(customerId) {
        vm.summary(customerId)
    }.collectAsState(initial = null)

    val txs by remember(customerId) {
        vm.transactions(customerId)
    }.collectAsState(initial = emptyList())

    val s = summary

    if (s == null) {
        Box(Modifier.fillMaxSize())
    } else {
        KhataContent(
            vm,
            s,
            txs,
            onBack,
            onProfile,
            onHistory,
            onEntry
        )
    }
}

@Composable
private fun KhataContent(
    vm: MainViewModel,
    s: CustomerSummary,
    txs: List<KhataTransaction>,
    onBack: () -> Unit,
    onProfile: () -> Unit,
    onHistory: () -> Unit,
    onEntry: (String, String?) -> Unit
) {
    val c = s.customer
    val kind = c.kind

    var actionTx by remember {
        mutableStateOf<KhataTransaction?>(null)
    }

    var deleteTx by remember {
        mutableStateOf<KhataTransaction?>(null)
    }

    val rows = remember(txs, c.openingBalance) {
        runningRows(c.openingBalance, txs)
    }

    val hasOpening = c.openingBalance != 0L
    val itemCount = rows.size + (if (hasOpening) 1 else 0)

    val listState = rememberLazyListState()

    LaunchedEffect(itemCount) {
        if (itemCount > 0) {
            listState.scrollToItem(itemCount - 1)
        }
    }

    actionTx?.let { tx ->
        AlertDialog(
            onDismissRequest = {
                actionTx = null
            },
            title = {
                Text(
                    Money.format(tx.amount) + " " +
                        Labels.forType(kind, tx.type)
                )
            },
            text = {
                Text(
                    DateUtil.dateTime(tx.date) +
                        "\n" + tx.description
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEntry(tx.type, tx.id)
                        actionTx = null
                    }
                ) {
                    Text("Edit")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        deleteTx = tx
                        actionTx = null
                    }
                ) {
                    Text(
                        "Delete",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        )
    }

    deleteTx?.let { tx ->
        val after = s.balance - tx.effect()

        ConfirmDialog(
            title = "Delete this entry?",
            message = "${Money.format(tx.amount)} ${Labels.forType(kind, tx.type)} will be removed.\n" +
                "Balance changes from ${Money.format(s.balance)} to ${Money.format(after)}." +
                (
                    if (after < 0) {
                        "\n\nWarning: this leaves a negative (advance) balance."
                    } else {
                        ""
                    }
                ),
            onConfirm = {
                vm.deleteTransaction(tx.id)
                deleteTx = null
            },
            onDismiss = {
                deleteTx = null
            }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        "Back",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Avatar(c.name, 38.dp)

                Column(
                    Modifier
                        .weight(1f)
                        .clickable(onClick = onProfile)
                        .padding(start = 10.dp)
                ) {
                    Text(
                        c.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    if (c.mobile.isNotBlank()) {
                        Text(
                            c.mobile,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                    }
                }

                IconButton(onClick = onHistory) {
                    Icon(
                        Icons.Default.History,
                        "Transaction history",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                IconButton(onClick = onProfile) {
                    Icon(
                        Icons.Default.Person,
                        "View profile",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        bottomBar = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        onEntry(TxType.RECEIVED, null)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp),
                    shape = RoundedCornerShape(29.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KhataGreen,
                        contentColor = Color.Black
                    )
                ) {
                    Icon(Icons.Default.ArrowDownward, null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        Labels.decrease(kind),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Button(
                    onClick = {
                        onEntry(TxType.GIVEN, null)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp),
                    shape = RoundedCornerShape(29.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KhataOrange,
                        contentColor = Color.Black
                    )
                ) {
                    Icon(Icons.Default.ArrowUpward, null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        Labels.increase(kind),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) { pad ->

        Column(
            Modifier
                .padding(pad)
                .fillMaxSize()
        ) {
            BalanceBanner(vm, s)

            if (itemCount == 0) {
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "No entries yet.\nTap ${Labels.increase(kind)} or ${Labels.decrease(kind)} below.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    state = listState,
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (hasOpening) {
                        item {
                            Box(
                                Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Opening balance: " +
                                        Money.format(c.openingBalance),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            MaterialTheme.colorScheme.surface
                                        )
                                        .padding(
                                            horizontal = 14.dp,
                                            vertical = 6.dp
                                        )
                                )
                            }
                        }
                    }

                    items(
                        rows,
                        key = { it.first.id }
                    ) { (tx, bal) ->
                        TxCard(kind, tx, bal) {
                            actionTx = tx
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BalanceBanner(
    vm: MainViewModel,
    s: CustomerSummary
) {
    val ctx = LocalContext.current
    val c = s.customer
    val bal = s.balance

    val overdue =
        c.dueDate != null &&
            bal > 0 &&
            c.dueDate < DateUtil.startOfToday()

    Card(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        Labels.balanceCaption(c.kind, bal),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp
                    )

                    Text(
                        Money.format(kotlin.math.abs(bal)),
                        color = balanceColor(bal),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = {
                            showDatePicker(
                                ctx,
                                c.dueDate ?: System.currentTimeMillis()
                            ) {
                                vm.setDueDate(c.id, it)
                            }
                        }
                    ) {
                        Icon(
                            Icons.Default.DateRange,
                            null,
                            tint = if (overdue) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )

                        Spacer(Modifier.width(4.dp))

                        Text(
                            if (c.dueDate != null) {
                                "Due " + DateUtil.date(c.dueDate)
                            } else {
                                "Set due date"
                            },
                            color = when {
                                overdue ->
                                    MaterialTheme.colorScheme.error

                                c.dueDate != null ->
                                    MaterialTheme.colorScheme.primary

                                else ->
                                    MaterialTheme.colorScheme.primary
                            },
                            fontSize = 13.sp
                        )
                    }

                    if (c.dueDate != null) {
                        IconButton(
                            onClick = {
                                vm.setDueDate(c.id, null)
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Default.Close,
                                "Clear due date",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallAction(
                    "Call",
                    Icons.Default.Call
                ) {
                    Actions.call(ctx, c.mobile)
                }

                SmallAction(
                    "WhatsApp",
                    Icons.Default.Chat
                ) {
                    Actions.whatsapp(ctx, c.mobile)
                }
            }
        }
    }
}

@Composable
fun SmallAction(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(
            horizontal = 14.dp,
            vertical = 6.dp
        )
    ) {
        Icon(
            icon,
            null,
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary
        )

        Spacer(Modifier.width(6.dp))

        Text(
            label,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun TxCard(
    kind: String,
    tx: KhataTransaction,
    balance: Long,
    onClick: () -> Unit
) {
    val up = tx.type == TxType.GIVEN
    val color = if (up) KhataOrange else KhataGreen

    Box(
        Modifier.fillMaxWidth(),
        contentAlignment = if (up) {
            Alignment.CenterEnd
        } else {
            Alignment.CenterStart
        }
    ) {
        Card(
            Modifier
                .fillMaxWidth(0.84f)
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(color.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (up) {
                                Icons.Default.ArrowUpward
                            } else {
                                Icons.Default.ArrowDownward
                            },
                            null,
                            tint = color
                        )
                    }

                    Spacer(Modifier.width(10.dp))

                    Column {
                        Text(
                            Money.format(tx.amount),
                            color = color,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold
                        )

                        Text(
                            Labels.forType(kind, tx.type),
                            color = color,
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                Text(
                    tx.description.ifBlank {
                        Labels.defaultDescription(kind, tx.type)
                    },
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    DateUtil.dateTime(tx.date),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )

                Spacer(Modifier.height(6.dp))

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant
                )

                Spacer(Modifier.height(6.dp))

                Text(
                    "Balance: " + Money.format(balance),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
            }
        }
    }
}
