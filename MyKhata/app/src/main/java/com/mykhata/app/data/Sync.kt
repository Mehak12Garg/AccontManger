package com.mykhata.app.data

import android.content.Context
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import androidx.room.withTransaction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SyncState(
    val message: String,
    val syncing: Boolean = false,
    val isError: Boolean = false,
    val lastSuccess: Long? = null
)

/**
 * Local-first sync between Room (source of truth on each phone) and Cloud Firestore (free Spark plan).
 *
 *  - Every change is written to Room first and marked synced=false. The app never waits for the internet.
 *  - PUSH: only records with synced=false are uploaded (an empty local database uploads nothing, so it can
 *    never overwrite or erase cloud data).
 *  - PULL: only records changed since the last pull are downloaded (keeps Firestore reads low).
 *  - Conflicts: per record, the newest updatedAt wins. Balances are always derived from transactions, and
 *    every transaction has its own unique id, so entries made on two phones are all kept (no duplicates).
 *  - Deletes are tombstones (deleted=true) so they reach the other phones.
 *
 * Cloud layout:  users/{uid}/accounts/{id}   (customers AND suppliers, field "kind")
 *                users/{uid}/transactions/{id}
 */
class SyncManager(ctx: Context, private val db: AppDatabase, private val auth: AuthManager) {
    private val prefs = ctx.getSharedPreferences("sync", Context.MODE_PRIVATE)
    private val mutex = Mutex()
    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<SyncState> = _state.asStateFlow()

    private fun initialState() =
        if (!auth.configured) SyncState("Cloud sync is not set up. Data is saved on this phone only.")
        else SyncState("Not signed in. Data is saved on this phone only.")

    fun refreshIdleState() {
        if (!auth.configured || auth.uid == null) _state.value = initialState()
    }

    suspend fun syncOnce() = mutex.withLock {
        val uid = auth.uid
        if (!auth.configured || uid == null) {
            _state.value = initialState()
            return@withLock
        }
        val last = _state.value.lastSuccess
        _state.value = SyncState("Syncing...", syncing = true, lastSuccess = last)
        try {
            val root = FirebaseFirestore.getInstance().collection("users").document(uid)
            push(root)
            pullAccounts(root, uid)
            pullTransactions(root, uid)
            val now = System.currentTimeMillis()
            _state.value = SyncState("Synced at " + SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(now)), lastSuccess = now)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.value = SyncState(describe(e), isError = true, lastSuccess = last)
        }
        Unit
    }

    private fun describe(e: Exception): String {
        if (e is FirebaseFirestoreException) {
            return when (e.code) {
                FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED ->
                    "Free cloud quota reached. Your data is safe on this phone; sync resumes automatically when the quota resets."
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Cloud permission denied. Publish the Firestore rules from the README."
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "Offline. Changes are saved on this phone and will sync when internet is back."
                else -> "Cloud sync problem (" + e.code.name + "). Will retry."
            }
        }
        if (e is IOException) return "Offline. Changes are saved on this phone and will sync when internet is back."
        return "Sync problem: " + (e.message ?: "unknown") + ". Will retry."
    }

    /** Waits for a Firebase task, but gives up after [ms] so an offline phone never hangs. */
    private suspend fun <T> Task<T>.awaitOrThrow(ms: Long = 25_000L): T? {
        var result: T? = null
        val finished = withTimeoutOrNull(ms) {
            result = await()
            true
        }
        if (finished != true) throw IOException("Cloud did not respond")
        return result
    }

    // ---------------- push ----------------

    private suspend fun push(root: DocumentReference) {
        val dao = db.dao()
        val fs = FirebaseFirestore.getInstance()

        for (chunk in dao.getDirtyCustomers().chunked(400)) {
            val batch = fs.batch()
            for (c in chunk) batch.set(root.collection("accounts").document(c.id), accountMap(c))
            batch.commit().awaitOrThrow()
            for (c in chunk) dao.markCustomerSynced(c.id, c.updatedAt)
        }
        for (chunk in dao.getDirtyTransactions().chunked(400)) {
            val batch = fs.batch()
            for (t in chunk) batch.set(root.collection("transactions").document(t.id), txMap(t))
            batch.commit().awaitOrThrow()
            for (t in chunk) dao.markTransactionSynced(t.id, t.updatedAt)
        }
    }

    private fun accountMap(c: Customer): Map<String, Any?> = hashMapOf(
        "id" to c.id, "name" to c.name, "mobile" to c.mobile, "address" to c.address, "notes" to c.notes,
        "openingBalance" to c.openingBalance, "dueDate" to c.dueDate, "createdAt" to c.createdAt,
        "kind" to c.kind, "updatedAt" to c.updatedAt, "deleted" to c.deleted
    )

    private fun txMap(t: KhataTransaction): Map<String, Any?> = hashMapOf(
        "id" to t.id, "accountId" to t.customerId, "type" to t.type, "amount" to t.amount,
        "description" to t.description, "date" to t.date, "createdAt" to t.createdAt,
        "updatedAt" to t.updatedAt, "deleted" to t.deleted
    )

    // ---------------- pull ----------------

    private fun toAccount(d: DocumentSnapshot): Customer? {
        val id = d.getString("id") ?: d.id
        val name = d.getString("name") ?: return null
        val created = d.getLong("createdAt") ?: return null
        return Customer(
            id = id, name = name,
            mobile = d.getString("mobile") ?: "",
            address = d.getString("address") ?: "",
            notes = d.getString("notes") ?: "",
            openingBalance = d.getLong("openingBalance") ?: 0L,
            dueDate = d.getLong("dueDate"),
            createdAt = created,
            kind = if (d.getString("kind") == Kind.SUPPLIER) Kind.SUPPLIER else Kind.CUSTOMER,
            updatedAt = d.getLong("updatedAt") ?: created,
            deleted = d.getBoolean("deleted") ?: false,
            synced = true
        )
    }

    private fun toTx(d: DocumentSnapshot): KhataTransaction? {
        val type = d.getString("type") ?: return null
        val amount = d.getLong("amount") ?: return null
        val accountId = d.getString("accountId") ?: return null
        val date = d.getLong("date") ?: return null
        if ((type != TxType.GIVEN && type != TxType.RECEIVED) || amount <= 0) return null
        val created = d.getLong("createdAt") ?: date
        return KhataTransaction(
            id = d.getString("id") ?: d.id, customerId = accountId, type = type, amount = amount,
            description = d.getString("description") ?: "", date = date, createdAt = created,
            updatedAt = d.getLong("updatedAt") ?: created,
            deleted = d.getBoolean("deleted") ?: false,
            synced = true
        )
    }

    private suspend fun pullAccounts(root: DocumentReference, uid: String) {
        pullPages(root, "accounts", "pull_accounts_$uid") { docs ->
            val items = docs.mapNotNull { toAccount(it) }
            db.withTransaction {
                val dao = db.dao()
                for (r in items) {
                    val local = dao.getCustomerAny(r.id)
                    when {
                        local == null -> dao.insertCustomer(r)
                        r.updatedAt > local.updatedAt -> dao.updateCustomer(r)
                        r.updatedAt == local.updatedAt && !local.synced -> dao.markCustomerSynced(r.id, r.updatedAt)
                        // else: local copy is newer; it stays unsynced and will be pushed next time
                    }
                }
            }
            (items.maxOfOrNull { it.updatedAt } ?: 0L) to true
        }
    }

    private suspend fun pullTransactions(root: DocumentReference, uid: String) {
        pullPages(root, "transactions", "pull_tx_$uid") { docs ->
            val items = docs.mapNotNull { toTx(it) }
            var complete = true
            db.withTransaction {
                val dao = db.dao()
                for (r in items) {
                    if (dao.getCustomerAny(r.customerId) == null) {
                        complete = false // its customer has not arrived yet; retry on the next sync
                        continue
                    }
                    val local = dao.getTransactionAny(r.id)
                    when {
                        local == null -> dao.insertTransaction(r)
                        r.updatedAt > local.updatedAt -> dao.updateTransaction(r)
                        r.updatedAt == local.updatedAt && !local.synced -> dao.markTransactionSynced(r.id, r.updatedAt)
                    }
                }
            }
            (items.maxOfOrNull { it.updatedAt } ?: 0L) to complete
        }
    }

    /**
     * Downloads documents changed since the saved cursor, 500 at a time. [apply] returns the newest updatedAt it
     * saw and whether everything was applied; the cursor only moves forward when everything was applied.
     * A 5 minute overlap protects against small clock differences between phones (merging is idempotent).
     */
    private suspend fun pullPages(
        root: DocumentReference,
        collection: String,
        cursorKey: String,
        apply: suspend (List<DocumentSnapshot>) -> Pair<Long, Boolean>
    ) {
        val cursor = prefs.getLong(cursorKey, 0L)
        val since = if (cursor > OVERLAP_MS) cursor - OVERLAP_MS else 0L
        var maxSeen = cursor
        var allApplied = true
        var last: DocumentSnapshot? = null
        while (true) {
            var q = root.collection(collection).whereGreaterThan("updatedAt", since).orderBy("updatedAt").limit(PAGE.toLong())
            if (last != null) q = q.startAfter(last)
            val snap = q.get().awaitOrThrow() ?: throw IOException("Empty cloud response")
            if (snap.isEmpty) break
            val (newest, ok) = apply(snap.documents)
            if (newest > maxSeen) maxSeen = newest
            if (!ok) allApplied = false
            last = snap.documents.last()
            if (snap.size() < PAGE) break
        }
        if (allApplied) prefs.edit().putLong(cursorKey, maxSeen).apply()
    }

    companion object {
        private const val OVERLAP_MS = 5 * 60 * 1000L
        private const val PAGE = 500
    }
}
