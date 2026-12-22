package com.mykhata.app.data

import androidx.room.withTransaction
import com.mykhata.app.util.Phone

data class RestoreResult(val added: Int, val transactionsAdded: Int, val alreadyExisted: Int, val matchedByMobile: Int)

class Repository(private val db: AppDatabase) {
    private val dao = db.dao()

    fun summaries(kind: String) = dao.observeSummaries(kind)
    fun summary(id: String) = dao.observeSummary(id)
    fun transactions(customerId: String) = dao.observeTransactions(customerId)
    fun customerTxInRange(from: Long, to: Long) = dao.observeCustomerTxInRange(from, to)
    suspend fun getCustomer(id: String) = dao.getCustomer(id)

    private fun now() = System.currentTimeMillis()

    /** Returns an error message, or null when saved. Duplicate check (same kind) + write = one DB transaction. */
    suspend fun saveCustomer(c: Customer, isNew: Boolean): String? = db.withTransaction {
        if (c.mobile.isNotEmpty()) {
            val key = Phone.key(c.mobile)
            val clash = dao.getLiveCustomers().any {
                it.id != c.id && it.kind == c.kind && it.mobile.isNotEmpty() && Phone.key(it.mobile) == key
            }
            if (clash) return@withTransaction "Someone with this mobile number already exists in this list"
        }
        val stamped = c.copy(updatedAt = now(), synced = false, deleted = false)
        if (isNew) dao.insertCustomer(stamped) else dao.updateCustomer(stamped)
        null
    }

    suspend fun deleteCustomer(id: String) = db.withTransaction {
        val t = now()
        dao.softDeleteTransactionsOfCustomer(id, t)
        dao.softDeleteCustomer(id, t)
    }

    suspend fun setDueDate(id: String, due: Long?) = dao.setDueDate(id, due, now())

    suspend fun addTransaction(t: KhataTransaction) =
        db.withTransaction { dao.insertTransaction(t.copy(updatedAt = now(), synced = false, deleted = false)) }

    suspend fun updateTransaction(t: KhataTransaction) =
        db.withTransaction { dao.updateTransaction(t.copy(updatedAt = now(), synced = false, deleted = false)) }

    suspend fun deleteTransaction(id: String) = db.withTransaction { dao.softDeleteTransaction(id, now()) }

    /** Everything that is alive (customers, suppliers, transactions) for export. */
    suspend fun snapshot(): BackupFormat.Data = db.withTransaction {
        BackupFormat.Data(dao.getLiveCustomers(), dao.getLiveTransactions())
    }

    /**
     * MERGE restore (never wipes anything):
     *  - record id already exists and is alive      -> left untouched (no duplicates)
     *  - record id does not exist / was deleted     -> added back
     *  - same kind + same mobile as a live record   -> not duplicated; its transactions go to the existing record
     */
    suspend fun restore(data: BackupFormat.Data): RestoreResult = db.withTransaction {
        val t0 = now()
        var added = 0; var txAdded = 0; var existed = 0; var matched = 0
        val idMap = HashMap<String, String>()
        val live = dao.getLiveCustomers().toMutableList()

        for (c in data.customers.distinctBy { it.id }) {
            val local = dao.getCustomerAny(c.id)
            if (local != null && !local.deleted) {
                idMap[c.id] = c.id; existed++; continue
            }
            if (c.mobile.isNotEmpty()) {
                val key = Phone.key(c.mobile)
                val twin = live.firstOrNull { it.kind == c.kind && it.mobile.isNotEmpty() && Phone.key(it.mobile) == key }
                if (twin != null) {
                    idMap[c.id] = twin.id; matched++; continue
                }
            }
            val fresh = c.copy(updatedAt = t0, deleted = false, synced = false)
            if (local == null) dao.insertCustomer(fresh) else dao.updateCustomer(fresh)
            live.add(fresh)
            idMap[c.id] = c.id
            added++
        }
        for (t in data.transactions.distinctBy { it.id }) {
            val targetId = idMap[t.customerId] ?: t.customerId
            val parent = dao.getCustomerAny(targetId)
            if (parent == null || parent.deleted) continue
            val local = dao.getTransactionAny(t.id)
            if (local != null && !local.deleted) { existed++; continue }
            val fresh = t.copy(customerId = targetId, updatedAt = t0, deleted = false, synced = false)
            if (local == null) dao.insertTransaction(fresh) else dao.updateTransaction(fresh)
            txAdded++
        }
        RestoreResult(added, txAdded, existed, matched)
    }
}
