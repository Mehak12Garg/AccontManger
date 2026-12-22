package com.mykhata.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mykhata.app.MainViewModel

/** Email + password login / registration. Your own phone data is never touched by logging in. */
@Composable
fun AuthScreen(vm: MainViewModel, onSkip: () -> Unit) {
    var register by rememberSaveable { mutableStateOf(false) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun submit() {
        error = null; info = null
        if (!email.contains("@") || email.trim().length < 5) { error = "Enter a valid email address"; return }
        if (password.length < 6) { error = "Password must be at least 6 characters"; return }
        if (register && password != confirm) { error = "Passwords do not match"; return }
        busy = true
        val done: (String?) -> Unit = { err ->
            busy = false
            error = err // on success the screen disappears automatically
        }
        if (register) vm.register(email, password, done) else vm.signIn(email, password, done)
    }

    Column(
        Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        Text("MyKhata", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = KhataGreen)
        Text(
            if (register) "Create your personal account" else "Log in to sync your khata on all your phones",
            color = KhataMuted
        )
        OutlinedTextField(
            value = email, onValueChange = { email = it },
            label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
        )
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            label = { Text("Password") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
        )
        if (register) {
            OutlinedTextField(
                value = confirm, onValueChange = { confirm = it },
                label = { Text("Confirm password") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
        }
        if (error != null) Text(error!!, color = KhataRed)
        if (info != null) Text(info!!, color = KhataGreen)

        Button(
            onClick = { submit() },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(27.dp),
            colors = ButtonDefaults.buttonColors(containerColor = KhataGreen, contentColor = Color.Black)
        ) { Text(if (busy) "Please wait..." else if (register) "Register" else "Log in", fontWeight = FontWeight.Bold) }

        TextButton(onClick = { register = !register; error = null; info = null }, modifier = Modifier.fillMaxWidth()) {
            Text(if (register) "I already have an account - Log in" else "First time? Create account")
        }
        if (!register) {
            TextButton(
                onClick = {
                    if (!email.contains("@")) { error = "Type your email above first"; return@TextButton }
                    vm.resetPassword(email) { err ->
                        if (err == null) { info = "Password reset email sent. Check your inbox."; error = null } else error = err
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Forgot password?") }
        }
        TextButton(onClick = onSkip, modifier = Modifier.fillMaxWidth()) {
            Text("Skip for now (use on this phone only)", color = KhataMuted)
        }
        Text(
            "Your data always stays on this phone first. Login only adds backup and sync between your phones.",
            color = KhataMuted, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
        )
    }
}
