```kotlin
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.MaterialTheme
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    vm: MainViewModel,
    onOpenCustomer: (String) -> Unit,
    onSettings: () -> Unit
) {
    val ctx = LocalContext.current

    val customers by vm.customerSummaries.collectAsState()
    val suppliers by vm.supplierSummaries.collectAsState()

    val customerOutstanding = customers.sumOf {
        maxOf(it.balance, 0L)
    }

    val supplierPayable = suppliers.sumOf {
        maxOf(it.balance, 0L)
    }

    var rangeIdx by rememberSaveable {
        mutableIntStateOf(0)
    }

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

    val todayGiven = todayTx
        .filter { it.tx.type == TxType.GIVEN }
        .sumOf { it.tx.amount }

    val todayReceived = todayTx
        .filter { it.tx.type == TxType.RECEIVED }
        .sumOf { it.tx.amount }

    val (from, to) = rangeBounds(
        rangeIdx,
        customFrom,
        customTo
    )

    val rangeTx by remember(from, to) {
        vm.customerTxInRange(from, to)
    }.collectAsState(initial = emptyList())

    val rangeGiven = rangeTx
        .filter { it.tx.type == TxType.GIVEN }
        .sumOf { it.tx.amount }

    val rangeReceived = rangeTx
        .filter { it.tx.type == TxType.RECEIVED }
        .sumOf { it.tx.amount }

    val byDay = rangeTx.groupBy {
        DateUtil.date(it.tx.date)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            KhataTopBar("MyKhata", null) {
                IconButton(onClick = onSettings) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    ) { pad ->

        LazyColumn(
            modifier = Modifier
                .padding(pad)
                .fillMaxSize(),

            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 28.dp
            ),

            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF176B43)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "TOTAL CUSTOMER OUTSTANDING",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            Money.format(customerOutstanding),
                            color = Color.White,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false
                        )

                        Text(
                            "Amount customers currently owe you",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 12.sp
                        )
                    }
                }
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryCard(
                        title = "Supplier payable",
                        amount = Money.format(supplierPayable),
                        subtitle = "You need to pay",
                        color = KhataOrange,
                        modifier = Modifier.weight(1f)
                    )

                    SummaryCard(
                        title = "Today's sales",
                        amount = Money.format(todayGiven),
                        subtitle = "Customer given",
                        color = KhataGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                SummaryCard(
                    title = "Received today",
                    amount = Money.format(todayReceived),
                    subtitle = "Payments collected today",
                    color = KhataGreen,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Text(
                    "Transaction activity",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(
                        rememberScrollState()
                    ),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RANGE_LABELS.forEachIndexed { index, label ->

                        FilterChip(
                            selected = rangeIdx == index,
                            onClick = {
                                if (index == 4) {
                                    showDatePicker(ctx, customFrom) { f ->
                                        showDatePicker(ctx, customTo) { t ->
                                            customFrom = f
                                            customTo = t
                                            rangeIdx = 4
                                        }
                                    }
                                } else {
                                    rangeIdx = index
                                }
                            },
                            label = {
                                Text(label)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                labelColor = MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val periodTitle =
                            if (rangeIdx == 4) {
                                DateUtil.date(minOf(customFrom, customTo)) +
                                    " - " +
                                    DateUtil.date(maxOf(customFrom, customTo))
                            } else {
                                RANGE_LABELS[rangeIdx]
                            }

                        Text(
                            periodTitle,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    "Given",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp
                                )
                                Text(
                                    Money.format(rangeGiven),
                                    color = KhataOrange,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.End
                            ) {
                                Text(
                                    "Received",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp
                                )
                                Text(
                                    Money.format(rangeReceived),
                                    color = KhataGreen,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    "Recent transactions",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (rangeTx.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Text(
                            "No customer transactions in this period.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp)
                        )
                    }
                }
            }

            byDay.forEach { (day, rows) ->

                item(key = "day_$day") {
                    val given = rows
                        .filter { it.tx.type == TxType.GIVEN }
                        .sumOf { it.tx.amount }

                    val received = rows
                        .filter { it.tx.type == TxType.RECEIVED }
                        .sumOf { it.tx.amount }

                    Column(
                        modifier = Modifier.padding(
                            top = 4.dp,
                            bottom = 2.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            day,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )

                        Text(
                            "Given ${Money.format(given)}  |  Received ${Money.format(received)}",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun SummaryCard(
    title: String,
    amount: String,
    subtitle: String,
    color: Color,
    modifier: Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                title,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )

            Text(
                amount,
                color = color,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                softWrap = false
            )

            Text(
                subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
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
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 1.dp
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (given) {
                        Icons.Default.ArrowUpward
                    } else {
                        Icons.Default.ArrowDownward
                    },
                    contentDescription = null,
                    tint = color
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    row.customerName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Text(
                    tx.description.ifBlank {
                        Labels.defaultDescription(
                            Kind.CUSTOMER,
                            tx.type
                        )
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    SimpleDateFormat(
                        "dd MMM yyyy, hh:mm a",
                        Locale.getDefault()
                    ).format(Date(tx.date)),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }

            Spacer(Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    Money.format(tx.amount),
                    color = color,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Text(
                    if (given) "Given" else "Received",
                    color = color,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
```
