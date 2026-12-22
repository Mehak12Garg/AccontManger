package com.mykhata.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mykhata.app.MainViewModel
import com.mykhata.app.util.Labels
import com.mykhata.app.util.Money

/** Add / edit a customer or supplier. Only name and phone are shown up front; the rest is under "More details". */
@Composable
fun CustomerFormScreen(
    vm: MainViewModel,
    kind: String,
    customerId: String?,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf("") }
    var mobile by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var opening by rememberSaveable { mutableStateOf("") }
    var showMore by rememberSaveable { mutableStateOf(false) }
    var prefilled by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }
    val person = Labels.person(kind)

    LaunchedEffect(customerId) {
        if (customerId != null && !prefilled) {
            vm.getCustomer(customerId)?.let {
                name = it.name
                mobile = it.mobile
                address = it.address
                notes = it.notes
                opening = if (it.openingBalance == 0L) "" else Money.field(it.openingBalance)
                if (address.isNotBlank() || notes.isNotBlank() || opening.isNotBlank()) showMore = true
            }
            prefilled = true
        }
    }

    fun save() {
        if (name.isBlank()) { error = "$person name is required"; return }
        val digits = mobile.count { it.isDigit() }
        if (mobile.isNotBlank() && digits !in 7..15) { error = "Enter a valid phone number"; return }
        val open = if (opening.isBlank()) 0L else Money.parse(opening)
        if (open == null) { error = "Enter a valid opening balance"; return }
        saving = true
        vm.saveCustomerForm(customerId, kind, name, mobile, address, notes, open) { err ->
            saving = false
            if (err == null) onSaved() else error = err
        }
    }

    Scaffold(
        topBar = { KhataTopBar(if (customerId == null) "Add " + person.lowercase() else "Edit " + person.lowercase(), onBack) }
    ) { pad ->
        Column(
            Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = name, onValueChange = { name = it; error = null },
                label = { Text("$person name *") }, singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = mobile, onValueChange = { mobile = it; error = null },
                label = { Text("Phone number") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )
            TextButton(onClick = { showMore = !showMore }) {
                Text(if (showMore) "Hide more details" else "More details (address, notes, opening balance)")
            }
            if (showMore) {
                OutlinedTextField(
                    value = address, onValueChange = { address = it },
                    label = { Text("Address (optional)") }, modifier = Modifier.fillMaxWidth(), minLines = 2
                )
                OutlinedTextField(
                    value = notes, onValueChange = { notes = it },
                    label = { Text("Notes (optional)") }, modifier = Modifier.fillMaxWidth(), minLines = 2
                )
                OutlinedTextField(
                    value = opening,
                    onValueChange = { v -> opening = v.filter { it.isDigit() || it == '.' }.take(12); error = null },
                    label = { Text("Opening balance (optional)") },
                    prefix = { Text("\u20B9 ") },
                    supportingText = {
                        Text(
                            if (Labels.isSupplier(kind)) "Amount you already owed this supplier"
                            else "Amount this customer already owed you"
                        )
                    },
                    singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
            }
            if (error != null) Text(error!!, color = KhataRed)
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = { save() },
                enabled = !saving,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = KhataGreen, contentColor = Color.Black)
            ) { Text("Save " + person.lowercase(), fontSize = 17.sp, fontWeight = FontWeight.Bold) }
        }
    }
}
