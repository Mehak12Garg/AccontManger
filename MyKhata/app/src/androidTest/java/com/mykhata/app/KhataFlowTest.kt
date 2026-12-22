package com.mykhata.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mykhata.app.data.AppDatabase
import com.mykhata.app.data.BackupFormat
import com.mykhata.app.data.Customer
import com.mykhata.app.data.Kind
import com.mykhata.app.data.KhataTransaction
import com.mykhata.app.data.Repository
import com.mykhata.app.data.TxType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Runs on a real phone/emulator against a real Room database file. */
@RunWith(AndroidJUnit4::class)
class KhataFlowTest {
    private lateinit var ctx: Context
    private val dbName = "khata_flow_test.db"

    @Before fun setUp() {
        ctx = ApplicationProvider.getApplicationContext()
        ctx.deleteDatabase(dbName)
    }

    @After fun tearDown() {
        ctx.deleteDatabase(dbName)
    }

    private fun open() = AppDatabase.build(ctx, dbName)

    private fun tx(c: Customer, type: String, rupees: Long, t: Long) =
        KhataTransaction(customerId = c.id, type = type, amount = rupees * 100, description = "", date = t, createdAt = t)

    @Test fun customersSuppliersBalancesEditDeleteAndPersistence() = runBlocking {
        var db = open()
        var repo = Repository(db)

        val a = Customer(name = "Ravi", mobile = "9000000001")
        val b = Customer(name = "Meena", mobile = "9000000002")
        val sup = Customer(name = "Sharma Traders", mobile = "9000000001", kind = Kind.SUPPLIER) // same number, other list: allowed
        assertNull(repo.saveCustomer(a, true))
        assertNull(repo.saveCustomer(b, true))
        assertNull(repo.saveCustomer(sup, true))
        assertNotNull(repo.saveCustomer(Customer(name = "Dup", mobile = "+91 90000 00001"), true)) // duplicate customer rejected

        // Customer: Given 2000, Received 500 -> 1500
        repo.addTransaction(tx(a, TxType.GIVEN, 2000, 1000))
        val rec = tx(a, TxType.RECEIVED, 500, 2000)
        repo.addTransaction(rec)
        assertEquals(150000L, db.dao().observeSummary(a.id).first()!!.balance)
        // Supplier: Payable 1000, Paid 400 -> 600 (completely separate)
        repo.addTransaction(tx(sup, TxType.GIVEN, 1000, 1500))
        repo.addTransaction(tx(sup, TxType.RECEIVED, 400, 2500))
        assertEquals(60000L, db.dao().observeSummary(sup.id).first()!!.balance)
        assertEquals(2, db.dao().observeSummaries(Kind.CUSTOMER).first().size)
        assertEquals(1, db.dao().observeSummaries(Kind.SUPPLIER).first().size)
        // Dashboard query only ever returns CUSTOMER transactions
        assertEquals(2, db.dao().observeCustomerTxInRange(0, 10_000).first().size)

        // Close and reopen: everything still there
        db.close(); db = open(); repo = Repository(db)
        assertEquals(150000L, db.dao().observeSummary(a.id).first()!!.balance)
        assertEquals(60000L, db.dao().observeSummary(sup.id).first()!!.balance)

        // Edit and delete recalculate the balance
        repo.updateTransaction(rec.copy(amount = 80000))
        assertEquals(120000L, db.dao().observeSummary(a.id).first()!!.balance)
        repo.deleteTransaction(rec.id)
        assertEquals(200000L, db.dao().observeSummary(a.id).first()!!.balance)
        // soft delete: row is kept as a tombstone so the deletion can sync
        assertEquals(true, db.dao().getTransactionAny(rec.id)!!.deleted)
        assertEquals(false, db.dao().getTransactionAny(rec.id)!!.synced)
        db.close()
    }

    @Test fun backupRestoreMergesWithoutDuplicates() = runBlocking {
        val db = open()
        val repo = Repository(db)
        val a = Customer(name = "Ravi", mobile = "9000000001")
        val sup = Customer(name = "Sharma", kind = Kind.SUPPLIER)
        repo.saveCustomer(a, true); repo.saveCustomer(sup, true)
        repo.addTransaction(tx(a, TxType.GIVEN, 300, 1000))
        repo.addTransaction(tx(sup, TxType.GIVEN, 100, 1000))
        val snap = repo.snapshot()

        for (text in listOf(BackupFormat.toJson(snap), BackupFormat.toCsv(snap))) {
            val parsed = if (text.trimStart().startsWith("{")) BackupFormat.fromJson(text) else BackupFormat.fromCsv(text)
            val r = repo.restore(parsed) // restoring onto the same data must change nothing
            assertEquals(0, r.added)
            assertEquals(0, r.transactionsAdded)
            assertEquals(1, db.dao().observeSummaries(Kind.CUSTOMER).first().size)
            assertEquals(30000L, db.dao().observeSummary(a.id).first()!!.balance)
        }

        // Delete a customer, then restore: it comes back with its transactions
        repo.deleteCustomer(a.id)
        assertEquals(0, db.dao().observeSummaries(Kind.CUSTOMER).first().size)
        val r = repo.restore(snap)
        assertEquals(1, r.added)
        assertEquals(1, r.transactionsAdded)
        assertEquals(30000L, db.dao().observeSummary(a.id).first()!!.balance)

        // A backup from another phone with the same mobile number must not create a duplicate customer
        val twin = a.copy(id = "other-phone-id")
        val twinTx = KhataTransaction(id = "other-tx", customerId = twin.id, type = TxType.GIVEN, amount = 5000, date = 5)
        val r2 = repo.restore(BackupFormat.Data(listOf(twin), listOf(twinTx)))
        assertEquals(1, r2.matchedByMobile)
        assertEquals(1, db.dao().observeSummaries(Kind.CUSTOMER).first().size)
        assertEquals(35000L, db.dao().observeSummary(a.id).first()!!.balance)
        db.close()
    }

    @Test fun emptyRestoreNeverWipesData() = runBlocking {
        val db = open()
        val repo = Repository(db)
        val a = Customer(name = "Ravi")
        repo.saveCustomer(a, true)
        repo.addTransaction(tx(a, TxType.GIVEN, 100, 1))
        repo.restore(BackupFormat.Data(emptyList(), emptyList()))
        assertEquals(10000L, db.dao().observeSummary(a.id).first()!!.balance)
        db.close()
    }
}
