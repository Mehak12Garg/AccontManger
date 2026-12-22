package com.mykhata.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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

/** One screen for BOTH tabs. Customers and suppliers use separate lists (separate [kind]); they are never mixed. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartyListScreen(
    vm: MainViewModel,
    kind: String,
    onAdd: () -> Unit,
    onOpen: (String) -> Unit,
    onSettings: () -> Unit
) {
    val all by (if (kind == Kind.SUPPLIER) vm.supplierSummaries else vm.customerSummaries).collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableIntStateOf(0) } // 0 all, 1 pending, 2 cleared
    val supplier = Labels.isSupplier(kind)

    val total = all.sumOf { maxOf(it.balance, 0L) }
    val q = query.trim()
    val shown = all.filter { s ->
        val matches = q.isEmpty() ||
            s.customer.name.contains(q, ignoreCase = true) ||
            s.customer.mobile.contains(q.replace(" ", ""))
        val ok = when (filter) {
            1 -> s.balance > 0
            2 -> s.balance <= 0 && s.lastDate != null
            else -> true
        }
        matches && ok
    }

    Scaffold(
        topBar = {
            KhataTopBar(Labels.plural(kind), null) {
                IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "Settings") }
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd, containerColor = KhataGreen, contentColor = Color.Black) {
                Icon(Icons.Default.Add, "Add " + Labels.person(kind).lowercase())
            }
        }
    ) { pad ->
        LazyColumn(
            Modifier.padding(pad).fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Card(
                    Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = KhataCard)
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (supplier) "Total payable to suppliers" else "Total outstanding",
                                color = KhataMuted, fontSize = 13.sp
                            )
                            Text(
                                Money.format(total), color = KhataOrange, fontSize = 30.sp,
                                fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false
                            )
                        }
                        Text(
                            all.size.toString() + " " + (if (all.size == 1) Labels.person(kind).lowercase() else Labels.plural(kind).lowercase()),
                            color = KhataMuted, fontSize = 13.sp
                        )
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search name or mobile number") },
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) { Icon(Icons.Default.Close, "Clear") }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp)
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Pending", "Cleared").forEachIndexed { i, label ->
                        FilterChip(
                            selected = filter == i,
                            onClick = { filter = i },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KhataGreen,
                                selectedLabelColor = Color.Black
                            )
                        )
                    }
                }
            }
            if (shown.isEmpty()) {
                item {
                    Text(
                        if (all.isEmpty()) "No " + Labels.plural(kind).lowercase() + " yet.\nTap + to add one."
                        else "No match found.",
                        color = KhataMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 48.dp)
                    )
                }
            }
            items(shown, key = { it.customer.id }) { s ->
                PartyCard(s, kind) { onOpen(s.customer.id) }
            }
        }
    }
}

@Composable
private fun PartyCard(s: CustomerSummary, kind: String, onClick: () -> Unit) {
    val c = s.customer
    val bal = s.balance
    val overdue = c.dueDate != null && bal > 0 && c.dueDate < DateUtil.startOfToday()
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = KhataCard)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Avatar(c.name)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(c.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (c.mobile.isNotBlank()) Text(c.mobile, color = KhataMuted, fontSize = 13.sp)
                Text(
                    if (s.lastDate != null) "Last: " + DateUtil.dateTime(s.lastDate) else "No transactions yet",
                    color = KhataMuted, fontSize = 12.sp
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    Money.format(Math.abs(bal)),
                    color = balanceColor(bal),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(Labels.balanceCaption(kind, bal), color = KhataMuted, fontSize = 12.sp)
                if (c.dueDate != null && bal > 0) {
                    Text(
                        "Due " + DateUtil.date(c.dueDate),
                        color = if (overdue) KhataRed else KhataMuted,
                        fontSize = 12.sp,
                        fontWeight = if (overdue) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}
