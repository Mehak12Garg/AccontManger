package com.mykhata.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

private const val SUMMARY_SELECT =
    "SELECT c.*, " +
        "COALESCE(SUM(CASE WHEN t.type = 'GIVEN' THEN t.amount ELSE 0 END), 0) AS totalGiven, " +
        "COALESCE(SUM(CASE WHEN t.type = 'RECEIVED' THEN t.amount ELSE 0 END), 0) AS totalReceived, " +
        "MAX(t.date) AS lastDate " +
        "FROM customers c LEFT JOIN transactions t ON t.customerId = c.id AND t.deleted = 0"

@Dao
abstract class KhataDao {

    // ---------- live queries (never include soft-deleted rows) ----------

    @Query(SUMMARY_SELECT + " WHERE c.deleted = 0 AND c.kind = :kind GROUP BY c.id ORDER BY COALESCE(MAX(t.date), c.createdAt) DESC")
    abstract fun observeSummaries(kind: String): Flow<List<CustomerSummary>>

    @Query(SUMMARY_SELECT + " WHERE c.id = :id AND c.deleted = 0 GROUP BY c.id")
    abstract fun observeSummary(id: String): Flow<CustomerSummary?>

    @Query("SELECT * FROM transactions WHERE customerId = :customerId AND deleted = 0 ORDER BY date ASC, createdAt ASC")
    abstract fun observeTransactions(customerId: String): Flow<List<KhataTransaction>>

    /** Customer (not supplier) transactions in [from, to) for the Home dashboard. */
    @Query(
        "SELECT t.*, c.name AS customerName FROM transactions t JOIN customers c ON c.id = t.customerId " +
            "WHERE t.deleted = 0 AND c.deleted = 0 AND c.kind = 'CUSTOMER' AND t.date >= :from AND t.date < :to " +
            "ORDER BY t.date DESC, t.createdAt DESC"
    )
    abstract fun observeCustomerTxInRange(from: Long, to: Long): Flow<List<TxWithName>>

    @Query("SELECT * FROM customers WHERE id = :id AND deleted = 0")
    abstract suspend fun getCustomer(id: String): Customer?

    @Query("SELECT * FROM customers WHERE deleted = 0")
    abstract suspend fun getLiveCustomers(): List<Customer>

    @Query("SELECT t.* FROM transactions t JOIN customers c ON c.id = t.customerId WHERE t.deleted = 0 AND c.deleted = 0")
    abstract suspend fun getLiveTransactions(): List<KhataTransaction>

    // ---------- including soft-deleted rows (restore + sync) ----------

    @Query("SELECT * FROM customers WHERE id = :id")
    abstract suspend fun getCustomerAny(id: String): Customer?

    @Query("SELECT * FROM transactions WHERE id = :id")
    abstract suspend fun getTransactionAny(id: String): KhataTransaction?

    @Query("SELECT * FROM customers WHERE synced = 0")
    abstract suspend fun getDirtyCustomers(): List<Customer>

    @Query("SELECT * FROM transactions WHERE synced = 0")
    abstract suspend fun getDirtyTransactions(): List<KhataTransaction>

    /** Only marks synced if the row was not edited again while uploading. */
    @Query("UPDATE customers SET synced = 1 WHERE id = :id AND updatedAt = :updatedAt")
    abstract suspend fun markCustomerSynced(id: String, updatedAt: Long)

    @Query("UPDATE transactions SET synced = 1 WHERE id = :id AND updatedAt = :updatedAt")
    abstract suspend fun markTransactionSynced(id: String, updatedAt: Long)

    // ---------- writes ----------
    // NOTE: never use REPLACE here: it would delete + re-insert the customer and cascade-delete transactions.

    @Insert abstract suspend fun insertCustomer(c: Customer)
    @Update abstract suspend fun updateCustomer(c: Customer)
    @Insert abstract suspend fun insertTransaction(t: KhataTransaction)
    @Update abstract suspend fun updateTransaction(t: KhataTransaction)

    @Query("UPDATE customers SET deleted = 1, synced = 0, updatedAt = :now WHERE id = :id")
    abstract suspend fun softDeleteCustomer(id: String, now: Long)

    @Query("UPDATE transactions SET deleted = 1, synced = 0, updatedAt = :now WHERE customerId = :customerId AND deleted = 0")
    abstract suspend fun softDeleteTransactionsOfCustomer(customerId: String, now: Long)

    @Query("UPDATE transactions SET deleted = 1, synced = 0, updatedAt = :now WHERE id = :id")
    abstract suspend fun softDeleteTransaction(id: String, now: Long)

    @Query("UPDATE customers SET dueDate = :due, synced = 0, updatedAt = :now WHERE id = :id")
    abstract suspend fun setDueDate(id: String, due: Long?, now: Long)
}
