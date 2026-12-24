
package com.mykhata.app.ui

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mykhata.app.MainViewModel
import com.mykhata.app.data.Kind
import com.mykhata.app.data.TxType
import com.mykhata.app.data.TxWithName
import com.mykhata.app.util.DateUtil
import com.mykhata.app.util.Labels
import com.mykhata.app.util.Money
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val RANGE_LABELS =
    listOf("Today", "Yesterday", "Last 7 days", "This Month", "Custom")

private fun rangeBounds(
    idx: Int,
    customFrom: Long,
    customTo: Long
): Pair<Long, Long> {
    val today = DateUtil.startOfToday()

    return when (idx) {
        0 -> today to DateUtil.addDays(today, 1)
        1 -> DateUtil.addDays(today, -1) to today
        2 -> DateUtil.addDays(today, -6) to DateUtil.addDays(today, 1)
        3 -> DateUtil.startOfMonth(today) to DateUtil.startOfNextMonth(today)
        else -> DateUtil.startOfDay(minOf(customFrom, customTo)) to
                DateUtil.addDays(maxOf(customFrom, customTo), 1)
    }
}

/** Home tab: customer transactions only. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    vm: MainViewModel,
    onOpenCustomer: (String) -> Unit,
    onSettings: () -> Unit
) {
    val ctx = LocalContext.current

    val customers by vm.customerSummaries.collectAsState()

    // Total positive customer outstanding.
    // Negative balances (advance payments) are excluded.
    val outstanding = customers.sumOf { maxOf(it.balance, 0L) }

    var rangeIdx by rememberSaveable { mutableIntStateOf(0) }

    var customFrom by rememberSaveable {
        mutableLongStateOf(System.currentTimeMillis())
    }

    var customTo by rememberSaveable {
        mutableLongStateOf(System.currentTimeMillis())
    }

    val todayStart = DateUtil.startOfToday()

    val todayTx by remember(todayStart) {
        vm.customerTxInRange(
            todayStart,
            DateUtil.addDays(todayStart, 1)
        )
    }.collectAsState(initial = emptyList())

    val todayGiven =
        todayTx.filter { it.tx.type == TxType.GIVEN }
            .sumOf { it.tx.amount }

    val todayReceived =
        todayTx.filter { it.tx.type == TxType.RECEIVED }
            .sumOf { it.tx.amount }

    val (from, to) = rangeBounds(rangeIdx, customFrom, customTo)

    val rangeTx by remember(from, to) {
        vm.customerTxInRange(from, to)
    }.collectAsState(initial = emptyList())

    val rangeGiven =
        rangeTx.filter { it.tx.type == TxType.GIVEN }
            .sumOf { it.tx.amount }

    val rangeReceived =
        rangeTx.filter { it.tx.type == TxType.RECEIVED }
            .sumOf { it.tx.amount }

    val byDay = rangeTx.groupBy { DateUtil.date(it.tx.date) }

    Scaffold(
        topBar = {
            KhataTopBar("MyKhata", null) {
                IconButton(onClick = onSettings) {
                    Icon(Icons.Default.Settings, "Settings")
                }
            }
        }
    ) { pad ->

        LazyColumn(
            Modifier
                .padding(pad)
                .fillMaxSize(),

            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 24.dp
            ),

            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            // Today's Given and Received
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DashCard(
                        "Today's Given",
                        Money.format(todayGiven),
                        KhataOrange,
                        Modifier.weight(1f)
                    )

                    DashCard(
                        "Today's Received",
                        Money.format(todayReceived),
                        KhataGreen,
                        Modifier.weight(1f)
                    )
                }
            }

            // FIXED: Outstanding amount now uses green text,
            // so it is visible on the white card.
            item {
                DashCard(
                    "Total customer outstanding",
                    Money.format(outstanding),
                    KhataGreen,
                    Modifier.fillMaxWidth(),
                    big = true
                )
            }

            // Date filters
            item {
                Row(
                    Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RANGE_LABELS.forEachIndexed { i, label ->

                        FilterChip(
                            selected = rangeIdx == i,

                            onClick = {
                                if (i == 4) {
                                    showDatePicker(ctx, customFrom) { f ->
                                        showDatePicker(ctx, customTo) { t ->
                                            customFrom = f
                                            customTo = t
                                            rangeIdx = 4
                                        }
                                    }
                                } else {
                                    rangeIdx = i
                                }
                            },

                            label = {
                                Text(label)
                            },

                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KhataGreen,
                                selectedLabelColor = Color.Black
                            )
                        )
                    }
                }
            }

            // Selected period summary
            item {
                val title =
                    if (rangeIdx == 4) {
                        DateUtil.date(minOf(customFrom, customTo)) +
                                " - " +
                                DateUtil.date(maxOf(customFrom, customTo))
                    } else {
                        RANGE_LABELS[rangeIdx]
                    }

                Column {
                    Text(
                        title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "Given ${Money.format(rangeGiven)}   |   " +
                                "Received ${Money.format(rangeReceived)}",
                        color = KhataMuted,
                        fontSize = 13.sp
                    )
                }
            }

            // Empty state
            if (rangeTx.isEmpty()) {
                item {
                    Text(
                        "No customer transactions in this period.",
                        color = KhataMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 24.dp)
                    )
                }
            }

            // Transactions grouped by day
            byDay.forEach { (day, rows) ->

                item(key = "day_$day") {

                    val g = rows
                        .filter { it.tx.type == TxType.GIVEN }
                        .sumOf { it.tx.amount }

                    val r = rows
                        .filter { it.tx.type == TxType.RECEIVED }
                        .sumOf { it.tx.amount }

                    Column(
                        Modifier.padding(top = 6.dp)
                    ) {
                        Text(
                            day,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )

                        Text(
                            "Given ${Money.format(g)}  |  " +
                                    "Received ${Money.format(r)}",
                            color = KhataMuted,
                            fontSize = 12.sp
                        )
                    }
                }

                items(
                    rows,
                    key = { it.tx.id }
                ) { row ->

                    TxRow(row) {
                        onOpenCustomer(row.tx.customerId)
                    }
                }
            }
        }
    }
}

@Composable
private fun DashCard(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier,
    big: Boolean = false
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = KhataCard
        )
    ) {
        Column(
            Modifier.padding(14.dp)
        ) {
            Text(
                label,
                color = KhataMuted,
                fontSize = 13.sp,
                maxLines = 1
            )

            Spacer(Modifier.height(4.dp))

            Text(
                value,
                color = color,
                fontSize = if (big) 30.sp else 22.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun TxRow(
    row: TxWithName,
    onClick: () -> Unit
) {
    val tx = row.tx

    val given = tx.type == TxType.GIVEN

    val color = if (given) KhataOrange else KhataGreen

    Card(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),

        shape = RoundedCornerShape(14.dp),

        colors = CardDefaults.cardColors(
            containerColor = KhataCard
        )
    ) {

        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            Box(
                Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.18f)),

                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (given) Icons.Default.ArrowUpward
                    else Icons.Default.ArrowDownward,
                    null,
                    tint = color
                )
            }

            Spacer(Modifier.width(10.dp))

            Column(
                Modifier.weight(1f)
            ) {

                Text(
                    row.customerName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    tx.description.ifBlank {
                        Labels.defaultDescription(
                            Kind.CUSTOMER,
                            tx.type
                        )
                    },
                    color = KhataMuted,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    SimpleDateFormat(
                        "hh:mm a",
                        Locale.getDefault()
                    ).format(Date(tx.date)),
                    color = KhataMuted,
                    fontSize = 11.sp
                )
            }

            Column(
                horizontalAlignment = Alignment.End
            ) {

                Text(
                    Money.format(tx.amount),
                    color = color,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Text(
                    if (given) "Given" else "Received",
                    color = color,
                    fontSize = 11.sp
                )
            }
        }
    }
}
