package com.mykhata.app.util

import com.mykhata.app.data.Kind
import com.mykhata.app.data.TxType

/** Wording differs for customers and suppliers; the maths is identical. */
object Labels {
    fun isSupplier(kind: String) = kind == Kind.SUPPLIER
    fun person(kind: String) = if (isSupplier(kind)) "Supplier" else "Customer"
    fun plural(kind: String) = if (isSupplier(kind)) "Suppliers" else "Customers"

    /** Button/label for the entry that INCREASES the balance. */
    fun increase(kind: String) = if (isSupplier(kind)) "Payable" else "Given"
    /** Button/label for the entry that DECREASES the balance. */
    fun decrease(kind: String) = if (isSupplier(kind)) "Paid" else "Received"
    fun forType(kind: String, type: String) = if (type == TxType.GIVEN) increase(kind) else decrease(kind)

    fun defaultDescription(kind: String, type: String): String = when {
        isSupplier(kind) && type == TxType.GIVEN -> "Goods purchased"
        isSupplier(kind) -> "Payment made"
        type == TxType.GIVEN -> "Items on credit"
        else -> "Cash paid"
    }

    fun suggestions(kind: String, type: String): List<String> = when {
        isSupplier(kind) && type == TxType.GIVEN -> listOf("Goods purchased", "Previous balance", "Other")
        isSupplier(kind) -> listOf("Cash", "UPI", "Bank transfer", "Other")
        type == TxType.GIVEN -> listOf("Goods purchased", "Advance payment", "Personal loan", "Previous balance", "Other")
        else -> listOf("Cash", "UPI", "Bank transfer", "Other")
    }

    fun balanceCaption(kind: String, balance: Long): String = when {
        balance > 0 -> if (isSupplier(kind)) "You owe (payable)" else "Balance due"
        balance < 0 -> if (isSupplier(kind)) "Paid in advance" else "Advance (paid extra)"
        else -> "All settled"
    }
}

/** Plain, minimal text for the Android share sheet / WhatsApp. Nothing is ever sent automatically. */
object ShareMessages {
    fun pendingBalance(balance: Long): String =
        if (balance < 0) "Your advance balance: " + Money.format(-balance)
        else "Your pending balance: " + Money.format(balance)

    fun entry(type: String, amount: Long, newBalance: Long, entryDate: Long): String {
        val word = if (type == TxType.GIVEN) "Given" else "Received"
        val sameDay = DateUtil.date(entryDate) == DateUtil.date(System.currentTimeMillis())
        val prefix = if (sameDay) "Today's entry: " else "Entry on " + DateUtil.date(entryDate) + ": "
        val balText = if (newBalance < 0) "Advance balance: " + Money.format(-newBalance)
        else "Total pending balance: " + Money.format(newBalance)
        return prefix + Money.format(amount) + " " + word + ". " + balText + "."
    }
}
