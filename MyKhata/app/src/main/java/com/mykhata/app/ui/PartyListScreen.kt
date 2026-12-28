
package com.mykhata.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.ui.draw.clip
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartyListScreen(
    vm: MainViewModel,
    kind: String,
    onAdd: () -> Unit,
    onOpen: (String) -> Unit,
    onSettings: () -> Unit,
    onSearchModeChange: (Boolean) -> Unit = {}
) {
    val all by (
        if (kind == Kind.SUPPLIER) vm.supplierSummaries
        else vm.customerSummaries
    ).collectAsState()

    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var searchActive by rememberSaveable { mutableStateOf(false) }

    // Selected alphabet letter. All means no alphabet filtering.
    var alphabetFilter by rememberSaveable {
        mutableStateOf("All")
    }

    val alphabet = ('A'..'Z').map { it.toString() }

    val focusRequester = androidx.compose.runtime.remember {
        FocusRequester()
    }

    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(searchActive) {
        onSearchModeChange(searchActive)

        if (searchActive) {
            focusRequester.requestFocus()
            keyboard?.show()
        } else {
            keyboard?.hide()
        }
    }

    BackHandler(enabled = searchActive) {
        query = ""
        searchActive = false
        onSearchModeChange(false)
        focusManager.clearFocus()
    }

    val supplier = Labels.isSupplier(kind)
    val total = all.sumOf { maxOf(it.balance, 0L) }
    val q = query.trim()

    // Filtering preserves the original latest-activity order.
    val shown = all.filter { summary ->
        val name = summary.customer.name.trim()

        val matchesSearch = q.isEmpty() ||
            name.contains(q, ignoreCase = true) ||
            summary.customer.mobile.contains(
                q.replace(" ", ""),
                ignoreCase = true
            )

        val matchesStatus = when (filter) {
            1 -> summary.balance > 0
            2 -> summary.balance <= 0 && summary.lastDate != null
            else -> true
        }

        val matchesAlphabet = alphabetFilter == "All" ||
            name.startsWith(alphabetFilter, ignoreCase = true)

        matchesSearch && matchesStatus && matchesAlphabet
    }

    Scaffold(
        topBar = {
            if (searchActive) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 4.dp,
                            end = 12.dp,
                            top = 8.dp,
                            bottom = 8.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            query = ""
                            searchActive = false
                            onSearchModeChange(false)
                            focusManager.clearFocus()
                        }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Close search",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(focusRequester),
                        placeholder = {
                            Text(
                                "Search ${Labels.plural(kind).lowercase()}",
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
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
                        textStyle = MaterialTheme.typography.bodyLarge,
                        shape = RoundedCornerShape(24.dp)
                    )
                }
            } else {
                KhataTopBar(Labels.plural(kind), null) {
                    IconButton(onClick = onSettings) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (!searchActive) {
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
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { pad ->

        Row(
            modifier = Modifier
                .padding(pad)
                .fillMaxSize()
        ) {

            // Main customer/supplier list.
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 6.dp,
                    top = if (searchActive) 4.dp else 8.dp,
                    bottom = if (searchActive) 20.dp else 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {

                if (!searchActive) {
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
                                        if (supplier) {
                                            "Total payable to suppliers"
                                        } else {
                                            "Total customer outstanding"
                                        },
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
                                        if (all.size == 1) {
                                            Labels.person(kind).lowercase()
                                        } else {
                                            Labels.plural(kind).lowercase()
                                        }
                                    }",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { state ->
                                    if (state.isFocused && !searchActive) {
                                        searchActive = true
                                    }
                                },
                            placeholder = {
                                Text(
                                    "Search name or mobile number",
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = 14.sp,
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
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp)
                        )
                    }

                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("All", "Pending", "Cleared")
                                .forEachIndexed { index, label ->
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
                }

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
                                .padding(top = 40.dp)
                        )
                    }
                }

                items(
                    items = shown,
                    key = { it.customer.id }
                ) { summary ->
                    PartyCard(
                        summary = summary,
                        kind = kind,
                        vm = vm,
                        onClick = {
                            query = ""
                            filter = 0
                            alphabetFilter = "All"
                            searchActive = false
                            onSearchModeChange(false)
                            focusManager.clearFocus()
                            onOpen(summary.customer.id)
                        }
                    )
                }
            }

            // Right-side alphabet quick filter.
            // Hidden during full-screen search.
            if (!searchActive) {
                Column(
                    modifier = Modifier
                        .width(32.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            top = 8.dp,
                            bottom = 90.dp,
                            end = 3.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {

                    // All option.
                    Text(
                        text = "All",
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (alphabetFilter == "All") {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            )
                            .clickable {
                                alphabetFilter = "All"
                            }
                            .padding(
                                horizontal = 4.dp,
                                vertical = 4.dp
                            ),
                        color = if (alphabetFilter == "All") {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )

                    alphabet.forEach { letter ->
                        val selected = alphabetFilter == letter

                        Text(
                            text = letter,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.background
                                    }
                                )
                                .clickable {
                                    alphabetFilter = letter
                                }
                                .padding(
                                    horizontal = 6.dp,
                                    vertical = 2.dp
                                ),
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            fontSize = 11.sp,
                            fontWeight = if (selected) {
                                FontWeight.Bold
                            } else {
                                FontWeight.Medium
                            },
                            textAlign = TextAlign.Center
                        )
                    }
                }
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

    val transactions by vm.transactions(customer.id)
        .collectAsState(initial = emptyList())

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

            Column(modifier = Modifier.weight(1f)) {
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
                        customer.mobile,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }

                if (latestTransaction != null) {
                    Text(
                        text = "${Labels.forType(kind, latestTransaction.type)}: ${
                            Money.format(latestTransaction.amount)
                        }",
                        color = if (latestTransaction.type == "GIVEN") {
                            KhataOrange
                        } else {
                            KhataGreen
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        DateUtil.dateTime(latestTransaction.date),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                } else {
                    Text(
                        "No transactions yet",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = Money.format(kotlin.math.abs(balance)),
                    color = balanceColor(balance),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )

                Text(
                    Labels.balanceCaption(kind, balance),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )

                if (customer.dueDate != null && balance > 0) {
                    Text(
                        text = "Due ${DateUtil.date(customer.dueDate)}",
                        color = if (overdue) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontSize = 11.sp,
                        fontWeight = if (overdue) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Normal
                        }
                    )
                }
            }
        }
    }
}
