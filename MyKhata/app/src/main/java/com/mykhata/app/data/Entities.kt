package com.mykhata.app.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/** Customers and suppliers live in separate lists in the app and are never mixed (see [Kind]). */
object Kind {
    const val CUSTOMER = "CUSTOMER"
    const val SUPPLIER = "SUPPLIER"
}

/**
 * GIVEN    = customer: goods/money given on credit (balance goes UP)
 *            supplier: amount payable to supplier, e.g. goods bought on credit (balance goes UP)
 * RECEIVED = customer: payment received (balance goes DOWN)
 *            supplier: payment made to supplier (balance goes DOWN)
 */
object TxType {
    const val GIVEN = "GIVEN"
    const val RECEIVED = "RECEIVED"
}

/**
 * One row per customer OR supplier ([kind]). Table name kept as "customers" so existing user data survives updates.
 * [deleted] is a soft-delete marker (needed so deletions can sync to other phones).
 * [synced] is false while a change still has to be uploaded to the cloud.
 */
@Entity(tableName = "customers", indices = [Index("mobile")])
data class Customer(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val mobile: String = "",
    val address: String = "",
    val notes: String = "",
    /** Amount already owed at the start (paise). For suppliers: already payable. */
    val openingBalance: Long = 0L,
    val dueDate: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val kind: String = Kind.CUSTOMER,
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
    val synced: Boolean = false
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = Customer::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("customerId")]
)
data class KhataTransaction(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val customerId: String,
    val type: String,
    /** Always positive, in paise. */
    val amount: Long,
    val description: String = "",
    val date: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
    val synced: Boolean = false
)

/** How this transaction changes the balance. */
fun KhataTransaction.effect(): Long = if (type == TxType.GIVEN) amount else -amount

/** A party plus totals computed from the real (non-deleted) transaction rows. Nothing here is stored manually. */
data class CustomerSummary(
    @Embedded val customer: Customer,
    val totalGiven: Long,
    val totalReceived: Long,
    val lastDate: Long?
) {
    /** Balance = Opening + Total Given - Total Received */
    @get:Ignore
    val balance: Long get() = customer.openingBalance + totalGiven - totalReceived
}

/** Transaction with the customer's name, for the Home dashboard list. */
data class TxWithName(
    @Embedded val tx: KhataTransaction,
    val customerName: String
)

fun runningRows(opening: Long, txs: List<KhataTransaction>): List<Pair<KhataTransaction, Long>> {
    var bal = opening
    return txs.map {
        bal += it.effect()
        it to bal
    }
}
