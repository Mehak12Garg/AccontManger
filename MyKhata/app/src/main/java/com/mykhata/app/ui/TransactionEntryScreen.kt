
package com.mykhata.app.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mykhata.app.MainViewModel
import com.mykhata.app.data.KhataTransaction
import com.mykhata.app.data.TxType
import com.mykhata.app.data.effect
import com.mykhata.app.util.Actions
import com.mykhata.app.util.DateUtil
import com.mykhata.app.util.Labels
import com.mykhata.app.util.Money
import com.mykhata.app.util.ShareMessages
import kotlinx.coroutines.delay
import java.util.UUID

/**
 * Simple entry screen for Given / Received.
 * Amount is required, description optional, date/time automatic.
 */
@Composable
fun TransactionEntryScreen(
    vm: MainViewModel,
    customerId: String,
    type: String,
    txId: String?,
    onBack: () -> Unit
) {
    val summary by remember(customerId) {
        vm.summary(customerId)
    }.collectAsState(initial = null)

    val txs by remember(customerId) {
        vm.transactions(customerId)
    }.collectAsState(initial = emptyList())

    val s = summary
    val existing = if (txId != null) txs.firstOrNull { it.id == txId } else null

    if (s == null || (txId != null && existing == null)) {
        Box(Modifier.fillMaxSize())
        return
    }

    val ctx = LocalContext.current
    val kind = s.customer.kind
    val up = type == TxType.GIVEN
    val color = if (up) KhataOrange else KhataGreen

    var amountText by rememberSaveable { mutableStateOf("") }
    var desc by rememberSaveable { mutableStateOf("") }
    var date by rememberSaveable {
        mutableLongStateOf(System.currentTimeMillis())
    }
    var prefilled by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<KhataTransaction?>(null) }
    var shareMessage by remember { mutableStateOf<String?>(null) }

    if (existing != null && !prefilled) {
        amountText = Money.field(existing.amount)
        desc = existing.description
        date = existing.date
        prefilled = true
    }

    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        delay(200)
        try {
            focus.requestFocus()
            keyboard?.show()
        } catch (e: Exception) {
            // Keyboard can still be opened by tapping the field.
        }
    }

    val oldEffect = existing?.effect() ?: 0L

    fun commit(tx: KhataTransaction) {
        vm.saveTransaction(tx, isNew = existing == null)

        val newBalance = s.balance - oldEffect + tx.effect()

        val isAdvancePayment =
            newBalance < 0 ||
            tx.description.trim().equals("Advance payment", ignoreCase = true)

        // Only normal NEW customer entries offer WhatsApp sharing.
        // Advance payments never show the WhatsApp popup.
        if (
            existing == null &&
            !Labels.isSupplier(kind) &&
            !isAdvancePayment
        ) {
            shareMessage = ShareMessages.entry(
                tx.type,
                tx.amount,
                newBalance,
                tx.date
            )
        } else {
            onBack()
        }
    }

    fun trySave() {
        val amt = Money.parse(amountText)

        if (amt == null || amt <= 0L) {
            error = "Please enter an amount"
            return
        }

        val tx = KhataTransaction(
            id = existing?.id ?: UUID.randomUUID().toString(),
            customerId = customerId,
            type = type,
            amount = amt,
            description = desc.trim(),
            date = date,
            createdAt = existing?.createdAt ?: System.currentTimeMillis()
        )

        val newBalance = s.balance - oldEffect + tx.effect()

        // Ask before the balance goes (more) negative.
        if (newBalance < 0 && newBalance < s.balance) {
            pending = tx
        } else {
            commit(tx)
        }
    }

    pending?.let { p ->
        val nb = s.balance - oldEffect + p.effect()

        ConfirmDialog(
            title = "Balance will be negative",
            message = "After this entry the balance becomes ${Money.format(nb)} " +
                "(${Money.format(-nb)} paid in advance). Save anyway?",
            confirmText = "Save anyway",
            onConfirm = {
                pending = null
                commit(p)
            },
            onDismiss = {
                pending = null
            }
        )
    }

    shareMessage?.let { msg ->
        AlertDialog(
            onDismissRequest = {
                shareMessage = null
                onBack()
            },
            title = { Text("Entry saved") },
            text = {
                Text("Share this on WhatsApp?\n\n\"$msg\"")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        Actions.whatsapp(ctx, s.customer.mobile, msg)
                        shareMessage = null
                        onBack()
                    }
                ) {
                    Text("Share", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        shareMessage = null
                        onBack()
                    }
                ) {
                    Text("No thanks")
                }
            }
        )
    }

    val title =
        (if (existing != null) "Edit " else "") +
            Labels.forType(kind, type) + " - " + s.customer.name

    Scaffold(
        topBar = {
            KhataTopBar(title, onBack)
        }
    ) { pad ->
        Column(
            Modifier
                .padding(pad)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = amountText,
                onValueChange = { v ->
                    amountText = v.filter {
                        it.isDigit() || it == '.'
                    }.take(12)
                    error = null
                },
                label = { Text("Amount *") },
                prefix = {
                    Text("\u20B9 ", fontSize = 32.sp, color = color)
                },
                textStyle = TextStyle(
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = color
                ),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focus)
            )

            if (error != null) {
                Text(error!!, color = KhataRed)
            }

            OutlinedTextField(
                value = desc,
                onValueChange = { desc = it },
                label = { Text("Description (optional)") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Labels.suggestions(kind, type).forEach { sug ->
                    SuggestionPill(sug) {
                        desc = sug
                    }
                }
            }

            Row(
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Text(
                    "Date: " + DateUtil.dateTime(date) +
                        (if (existing == null) " (automatic)" else ""),
                    color = KhataMuted,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f)
                )

                TextButton(
                    onClick = {
                        showDatePicker(ctx, date) { date = it }
                    }
                ) {
                    Text("Change")
                }
            }

            Spacer(Modifier.height(4.dp))

            Button(
                onClick = { trySave() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(29.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = color,
                    contentColor = Color.Black
                )
            ) {
                Text(
                    "Save",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
