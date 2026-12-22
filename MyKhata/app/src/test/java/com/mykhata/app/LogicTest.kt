package com.mykhata.app

import com.mykhata.app.data.BackupFormat
import com.mykhata.app.data.Customer
import com.mykhata.app.data.Kind
import com.mykhata.app.data.KhataTransaction
import com.mykhata.app.data.TxType
import com.mykhata.app.data.effect
import com.mykhata.app.data.runningRows
import com.mykhata.app.util.Labels
import com.mykhata.app.util.Money
import com.mykhata.app.util.Phone
import com.mykhata.app.util.ShareMessages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LogicTest {

    @Test fun moneyParsingAndFormatting() {
        assertEquals(150000L, Money.parse("1,500"))
        assertEquals(50L, Money.parse("0.5"))
        assertNull(Money.parse("abc"))
        assertNull(Money.parse("1.234"))
        assertEquals("\u20B91,500", Money.format(150000))
        assertEquals("\u20B91,50,000", Money.format(15000000))
        assertEquals("\u20B9250.50", Money.format(25050))
        assertEquals("1500.00", Money.plain(150000))
        assertEquals("1500", Money.field(150000))
    }

    @Test fun balanceExampleFromSpec() {
        fun tx(type: String, rupees: Long, t: Long) =
            KhataTransaction(customerId = "c1", type = type, amount = rupees * 100, date = t, createdAt = t)
        val list = listOf(
            tx(TxType.GIVEN, 2000, 1), tx(TxType.RECEIVED, 500, 2),
            tx(TxType.GIVEN, 300, 3), tx(TxType.RECEIVED, 800, 4)
        )
        assertEquals(listOf(2000L, 1500L, 1800L, 1000L), runningRows(0, list).map { it.second / 100 })
        assertEquals(100000L, list.sumOf { it.effect() })
        assertEquals(150000L, runningRows(50000, list).last().second)
    }

    @Test fun phoneKeysMatchAcrossFormats() {
        assertEquals(Phone.key("9876543210"), Phone.key("+91 98765-43210"))
        assertEquals("919876543210", Phone.forWhatsApp("98765 43210"))
    }

    @Test fun shareMessagesAreSimple() {
        assertEquals("Your pending balance: \u20B95,000", ShareMessages.pendingBalance(500000))
        val now = System.currentTimeMillis()
        assertEquals(
            "Today's entry: \u20B92,000 Given. Total pending balance: \u20B97,000.",
            ShareMessages.entry(TxType.GIVEN, 200000, 700000, now)
        )
    }

    @Test fun supplierWordingDiffers() {
        assertEquals("Payable", Labels.increase(Kind.SUPPLIER))
        assertEquals("Paid", Labels.decrease(Kind.SUPPLIER))
        assertEquals("Given", Labels.increase(Kind.CUSTOMER))
        assertEquals("Received", Labels.decrease(Kind.CUSTOMER))
    }

    @Test fun jsonRoundTripKeepsCustomersAndSuppliersSeparate() {
        val data = sample()
        val text = BackupFormat.toJson(data)
        val back = BackupFormat.fromJson(text)
        assertEquals(data.customers.toSet(), back.customers.toSet())
        assertEquals(data.transactions.toSet(), back.transactions.toSet())
        val root = org.json.JSONObject(text)
        assertEquals(1, root.getJSONArray("customers").length())
        assertEquals(1, root.getJSONArray("suppliers").length())
    }

    @Test fun oldVersion1BackupStillLoads() {
        val v1 = """{"app":"MyKhata","version":1,"customers":[{"id":"a","name":"Old","mobile":"1","address":"","notes":"",
            "openingBalance":0,"dueDate":null,"createdAt":5}],"transactions":[{"id":"t","customerId":"a","type":"GIVEN",
            "amount":100,"description":"x","date":9,"createdAt":9}]}"""
        val d = BackupFormat.fromJson(v1)
        assertEquals(Kind.CUSTOMER, d.customers[0].kind)
        assertEquals(1, d.transactions.size)
    }

    @Test fun csvRoundTripWithCommasQuotesAndNewlines() {
        val data = sample()
        val back = BackupFormat.fromCsv(BackupFormat.toCsv(data))
        assertEquals(data.customers.toSet(), back.customers.toSet())
        assertEquals(data.transactions.toSet(), back.transactions.toSet())
    }

    @Test fun invalidFilesAreRejected() {
        var failed = 0
        try { BackupFormat.fromJson("hello") } catch (e: IllegalArgumentException) { failed++ }
        try { BackupFormat.fromCsv("a,b,c\n1,2,3") } catch (e: IllegalArgumentException) { failed++ }
        assertEquals(2, failed)
    }

    private fun sample(): BackupFormat.Data {
        val a = Customer(id = "a", name = "Ramesh, \"Bhai\"", mobile = "+919876543210",
            address = "Line1\nLine2", notes = "VIP", openingBalance = 12550, dueDate = 1700000000000,
            createdAt = 5, updatedAt = 50)
        val s = Customer(id = "s", name = "Sharma Traders", kind = Kind.SUPPLIER, createdAt = 6, updatedAt = 60)
        val t1 = KhataTransaction(id = "t1", customerId = "a", type = TxType.GIVEN, amount = 200000,
            description = "Rice, Milk \"fresh\"", date = 10, createdAt = 10, updatedAt = 11)
        val t2 = KhataTransaction(id = "t2", customerId = "s", type = TxType.RECEIVED, amount = 50000,
            description = "", date = 20, createdAt = 20, updatedAt = 21)
        return BackupFormat.Data(listOf(a, s), listOf(t1, t2))
    }
}
