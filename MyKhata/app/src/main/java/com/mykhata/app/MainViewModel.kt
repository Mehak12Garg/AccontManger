package com.mykhata.app

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mykhata.app.data.AppDatabase
import com.mykhata.app.data.AuthManager
import com.mykhata.app.data.BackupFormat
import com.mykhata.app.data.Customer
import com.mykhata.app.data.CustomerSummary
import com.mykhata.app.data.Kind
import com.mykhata.app.data.KhataTransaction
import com.mykhata.app.data.Repository
import com.mykhata.app.data.SyncManager
import com.mykhata.app.util.Phone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    private val repo = Repository(db)

    val auth = AuthManager(app)
    private val sync = SyncManager(app, db, auth)
    val syncState = sync.state
    val user = auth.user

    val customerSummaries: StateFlow<List<CustomerSummary>> =
        repo.summaries(Kind.CUSTOMER).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val supplierSummaries: StateFlow<List<CustomerSummary>> =
        repo.summaries(Kind.SUPPLIER).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val messages = _messages.asSharedFlow()

    private val syncTrigger = Channel<Unit>(Channel.CONFLATED)

    init {
        // Sync as soon as the user signs in (or the signed-in state is restored at startup).
        viewModelScope.launch {
            auth.user.collect {
                sync.refreshIdleState()
                requestSync()
            }
        }
    }

    fun summary(id: String) = repo.summary(id)
    fun transactions(id: String) = repo.transactions(id)
    fun customerTxInRange(from: Long, to: Long) = repo.customerTxInRange(from, to)
    suspend fun getCustomer(id: String) = repo.getCustomer(id)

    private fun say(msg: String) {
        _messages.tryEmit(msg)
    }

    // ---------------- sync ----------------

    fun requestSync() {
        syncTrigger.trySend(Unit)
    }

    /** Runs while the app is on screen: syncs now, after every change, and every 45 seconds. */
    suspend fun runSyncLoop() {
        while (true) {
            sync.syncOnce()
            withTimeoutOrNull(45_000L) { syncTrigger.receive() }
        }
    }

    // ---------------- account ----------------

    fun signIn(email: String, password: String, onResult: (String?) -> Unit) {
        viewModelScope.launch { onResult(auth.signIn(email, password)) }
    }

    fun register(email: String, password: String, onResult: (String?) -> Unit) {
        viewModelScope.launch { onResult(auth.register(email, password)) }
    }

    fun resetPassword(email: String, onResult: (String?) -> Unit) {
        viewModelScope.launch { onResult(auth.resetPassword(email)) }
    }

    fun signOut() {
        auth.signOut()
        say("Logged out. Your data stays on this phone.")
    }

    // ---------------- customers / suppliers ----------------

    /** [onResult] gets an error message, or null on success. */
    fun saveCustomerForm(
        id: String?, kind: String, name: String, mobile: String, address: String, notes: String,
        opening: Long, onResult: (String?) -> Unit
    ) {
        viewModelScope.launch {
            val existing = if (id != null) repo.getCustomer(id) else null
            val base = existing ?: Customer(name = name.trim(), kind = kind)
            val c = base.copy(
                name = name.trim(),
                mobile = Phone.clean(mobile),
                address = address.trim(),
                notes = notes.trim(),
                openingBalance = opening
            )
            val err = repo.saveCustomer(c, isNew = existing == null)
            if (err == null) requestSync()
            onResult(err)
        }
    }

    fun deleteCustomer(id: String, onDone: () -> Unit) {
        viewModelScope.launch {
            repo.deleteCustomer(id)
            requestSync()
            say("Deleted")
            onDone()
        }
    }

    fun setDueDate(id: String, due: Long?) {
        viewModelScope.launch {
            repo.setDueDate(id, due)
            requestSync()
        }
    }

    // ---------------- transactions ----------------

    fun saveTransaction(tx: KhataTransaction, isNew: Boolean) {
        viewModelScope.launch {
            if (isNew) repo.addTransaction(tx) else repo.updateTransaction(tx)
            requestSync()
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            repo.deleteTransaction(id)
            requestSync()
            say("Transaction deleted")
        }
    }

    // ---------------- backup / restore ----------------

    private suspend fun writeText(uri: Uri, text: String) = withContext(Dispatchers.IO) {
        val out = getApplication<Application>().contentResolver.openOutputStream(uri, "wt")
            ?: throw IllegalStateException("Cannot write to the chosen location")
        out.use { it.write(text.toByteArray(Charsets.UTF_8)) }
    }

    private suspend fun readText(uri: Uri): String = withContext(Dispatchers.IO) {
        val input = getApplication<Application>().contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Cannot read the chosen file")
        input.use { String(it.readBytes(), Charsets.UTF_8) }
    }

    fun exportJson(uri: Uri) = export(uri, "JSON backup") { BackupFormat.toJson(it) }
    fun exportCsv(uri: Uri) = export(uri, "CSV export") { BackupFormat.toCsv(it) }

    private fun export(uri: Uri, label: String, build: (BackupFormat.Data) -> String) {
        viewModelScope.launch {
            try {
                val data = repo.snapshot()
                writeText(uri, build(data))
                say("$label saved: ${data.customers.size} customers/suppliers, ${data.transactions.size} transactions")
            } catch (e: Exception) {
                say("Export failed: ${e.message}")
            }
        }
    }

    fun restoreJson(uri: Uri) = restore(uri) { BackupFormat.fromJson(it) }
    fun restoreCsv(uri: Uri) = restore(uri) { BackupFormat.fromCsv(it) }

    private fun restore(uri: Uri, parse: (String) -> BackupFormat.Data) {
        viewModelScope.launch {
            try {
                val r = repo.restore(parse(readText(uri)))
                requestSync()
                say(
                    "Restore done: ${r.added} added, ${r.transactionsAdded} transactions added, " +
                        "${r.alreadyExisted} already existed" +
                        (if (r.matchedByMobile > 0) ", ${r.matchedByMobile} matched by mobile number" else "")
                )
            } catch (e: Exception) {
                say("Restore failed, your existing data was not changed. ${e.message}")
            }
        }
    }
}
