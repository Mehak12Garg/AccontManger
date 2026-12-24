
package com.mykhata.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mykhata.app.MainViewModel
import com.mykhata.app.data.CustomerSummary
import com.mykhata.app.data.Kind
import com.mykhata.app.util.DateUtil
import com.mykhata.app.util.Labels
import com.mykhata.app.util.Money

/** Separate customer and supplier lists. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartyListScreen(
    vm: MainViewModel,
    kind: String,
    onAdd: () -> Unit,
    onOpen: (String) -> Unit,
    onSettings: () -> Unit
) {
    val all by (
        if (kind == Kind.SUPPLIER) vm.supplierSummaries
        else vm.customerSummaries
    ).collectAsState()

    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableIntStateOf(0) }

    val supplier = Labels.isSupplier(kind)
    val total = all.sumOf { maxOf(it.balance, 0L) }
    val q = query.trim()

    val shown = all.filter { summary ->
        val matches = q.isEmpty() ||
            summary.customer.name.contains(q, ignoreCase = true) ||
            summary.customer.mobile.contains(q.replace(" ", ""))

        val filterMatches = when (filter) {
            1 -> summary.balance > 0
            2 -> summary.balance <= 0 && summary.lastDate != null
            else -> true
        }

        matches && filterMatches
    }

    Scaffold(
        topBar = {
            KhataTopBar(Labels.plural(kind), null) {
                IconButton(onClick = onSettings) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAdd,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "Add ${Labels.person(kind)}"
                )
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
                top = 8.dp,
                bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {

            // Outstanding summary card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (supplier) "Total payable to suppliers"
                                else "Total customer outstanding",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp
                            )

                            Text(
                                text = Money.format(total),
                                color = MaterialTheme.colorScheme.secondary,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Text(
                            text = "${all.size} ${
                                if (all.size == 1)
                                    Labels.person(kind).lowercase()
                                else
                                    Labels.plural(kind).lowercase()
                            }",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            // Search bar
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            "Search name or mobile number",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Clear search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
            }

            // Filters
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("All", "Pending", "Cleared").forEachIndexed {
                        index, label ->

                        FilterChip(
                            selected = filter == index,
                            onClick = { filter = index },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor =
                                    MaterialTheme.colorScheme.primary,
                                selectedLabelColor =
                                    MaterialTheme.colorScheme.onPrimary,
                                labelColor =
                                    MaterialTheme.colorScheme.onSurface
                            )
                        )
                    }
                }
            }

            // Empty state
            if (shown.isEmpty()) {
                item {
                    Text(
                        text = if (all.isEmpty()) {
                            "No ${Labels.plural(kind).lowercase()} yet.\nTap + to add one."
                        } else {
                            "No match found."
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 48.dp)
                    )
                }
            }

            // Customer / Supplier cards
            items(
                items = shown,
                key = { it.customer.id }
            ) { summary ->

                PartyCard(
                    summary = summary,
                    kind = kind,
                    vm = vm,
                    onClick = {
                        // WhatsApp-style search reset
                        query = ""
                        filter = 0
                        onOpen(summary.customer.id)
                    }
                )
            }
        }
    }
}

@Composable
private fun PartyCard(
    summary: CustomerSummary,
    kind: String,
    vm: MainViewModel,
    onClick: () -> Unit
) {
    val customer = summary.customer
    val balance = summary.balance

    val transactions by vm.transactions(customer.id).collectAsState(
        initial = emptyList()
    )

    val latestTransaction = transactions.lastOrNull()

    val overdue = customer.dueDate != null &&
        balance > 0 &&
        customer.dueDate < DateUtil.startOfToday()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Avatar(customer.name)

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = customer.name,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (customer.mobile.isNotBlank()) {
                    Text(
                        text = customer.mobile,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }

                if (latestTransaction != null) {
                    Text(
                        text = "${Labels.forType(kind, latestTransaction.type)}: ${
                            Money.format(latestTransaction.amount)
                        }",
                        color = if (latestTransaction.type == "GIVEN")
                            KhataOrange
                        else
                            KhataGreen,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = DateUtil.dateTime(latestTransaction.date),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                } else {
                    Text(
                        text = "No transactions yet",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = Money.format(kotlin.math.abs(balance)),
                    color = balanceColor(balance),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )

                Text(
                    text = Labels.balanceCaption(kind, balance),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )

                if (customer.dueDate != null && balance > 0) {
                    Text(
                        text = "Due ${DateUtil.date(customer.dueDate)}",
                        color = if (overdue)
                            MaterialTheme.colorScheme.error
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = if (overdue)
                            FontWeight.Bold
                        else
                            FontWeight.Normal
                    )
                }
            }
        }
    }
}
