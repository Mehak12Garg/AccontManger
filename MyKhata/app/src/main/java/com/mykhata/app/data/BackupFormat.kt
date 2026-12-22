package com.mykhata.app.data

import com.mykhata.app.util.DateUtil
import com.mykhata.app.util.Money
import org.json.JSONArray
import org.json.JSONObject

/** Pure (Android-free) JSON and CSV import/export so it can be unit tested. */
object BackupFormat {

    /** [customers] holds BOTH customers and suppliers; each has a [Customer.kind]. */
    class Data(val customers: List<Customer>, val transactions: List<KhataTransaction>)

    // ---------------- JSON ----------------
    // Customers and suppliers are written to separate arrays. Version 1 files (customers only) still load.

    private fun partyJson(c: Customer): JSONObject {
        val o = JSONObject()
        o.put("id", c.id)
        o.put("name", c.name)
        o.put("mobile", c.mobile)
        o.put("address", c.address)
        o.put("notes", c.notes)
        o.put("openingBalance", c.openingBalance)
        o.put("dueDate", c.dueDate ?: JSONObject.NULL)
        o.put("createdAt", c.createdAt)
        o.put("updatedAt", c.updatedAt)
        o.put("kind", c.kind)
        return o
    }

    fun toJson(data: Data): String {
        val root = JSONObject()
        root.put("app", "MyKhata")
        root.put("version", 2)
        root.put("note", "Amounts are in paise (100 paise = 1 rupee). Dates are epoch milliseconds.")
        root.put("exportedAt", System.currentTimeMillis())
        val cs = JSONArray()
        val ss = JSONArray()
        for (c in data.customers) {
            if (c.kind == Kind.SUPPLIER) ss.put(partyJson(c)) else cs.put(partyJson(c))
        }
        val ts = JSONArray()
        for (t in data.transactions) {
            val o = JSONObject()
            o.put("id", t.id)
            o.put("customerId", t.customerId) // id of the customer OR supplier
            o.put("type", t.type)
            o.put("amount", t.amount)
            o.put("description", t.description)
            o.put("date", t.date)
            o.put("createdAt", t.createdAt)
            o.put("updatedAt", t.updatedAt)
            ts.put(o)
        }
        root.put("customers", cs)
        root.put("suppliers", ss)
        root.put("transactions", ts)
        return root.toString(2)
    }

    private fun readParties(arr: JSONArray?, kind: String, out: MutableList<Customer>) {
        if (arr == null) return
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val created = o.optLong("createdAt", System.currentTimeMillis())
            out.add(
                Customer(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    mobile = o.optString("mobile", ""),
                    address = o.optString("address", ""),
                    notes = o.optString("notes", ""),
                    openingBalance = o.optLong("openingBalance", 0L),
                    dueDate = if (o.isNull("dueDate")) null else o.getLong("dueDate"),
                    createdAt = created,
                    kind = kind,
                    updatedAt = o.optLong("updatedAt", created)
                )
            )
        }
    }

    fun fromJson(text: String): Data {
        val root = try {
            JSONObject(text)
        } catch (e: Exception) {
            throw IllegalArgumentException("This file is not a valid MyKhata JSON backup")
        }
        if (!root.has("customers") || !root.has("transactions")) {
            throw IllegalArgumentException("This file is not a valid MyKhata JSON backup")
        }
        val parties = ArrayList<Customer>()
        readParties(root.getJSONArray("customers"), Kind.CUSTOMER, parties)
        readParties(root.optJSONArray("suppliers"), Kind.SUPPLIER, parties)
        val txs = ArrayList<KhataTransaction>()
        val ts = root.getJSONArray("transactions")
        for (i in 0 until ts.length()) {
            val o = ts.getJSONObject(i)
            val type = o.getString("type")
            val amount = o.getLong("amount")
            if ((type != TxType.GIVEN && type != TxType.RECEIVED) || amount <= 0) {
                throw IllegalArgumentException("Backup contains an invalid transaction")
            }
            val created = o.optLong("createdAt", System.currentTimeMillis())
            txs.add(
                KhataTransaction(
                    id = o.getString("id"),
                    customerId = o.getString("customerId"),
                    type = type,
                    amount = amount,
                    description = o.optString("description", ""),
                    date = o.getLong("date"),
                    createdAt = created,
                    updatedAt = o.optLong("updatedAt", created)
                )
            )
        }
        return Data(parties, txs)
    }

    // ---------------- CSV ----------------
    // One file, opens in Excel/Google Sheets. Rows are either CUSTOMER or TRANSACTION.
    // The "kind" column says CUSTOMER or SUPPLIER for CUSTOMER rows (older files without it load as customers).

    private val CSV_HEADER = listOf(
        "record", "id", "customer_id", "name", "mobile", "address", "notes",
        "opening_balance", "due_date", "type", "amount", "description", "date", "date_text", "created_at",
        "kind", "updated_at"
    )

    private fun esc(s: String): String =
        if (s.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + s.replace("\"", "\"\"") + "\"" else s

    fun toCsv(data: Data): String {
        val sb = StringBuilder()
        sb.append('\uFEFF') // BOM so Excel reads Hindi/Unicode names correctly
        sb.append(CSV_HEADER.joinToString(",")).append("\r\n")
        val byId = data.customers.associateBy { it.id }
        for (c in data.customers) {
            val row = listOf(
                "CUSTOMER", c.id, "", c.name, c.mobile, c.address, c.notes,
                Money.plain(c.openingBalance), c.dueDate?.toString() ?: "", "", "", "", "", "",
                c.createdAt.toString(), c.kind, c.updatedAt.toString()
            )
            sb.append(row.joinToString(",") { esc(it) }).append("\r\n")
        }
        for (t in data.transactions) {
            val cust = byId[t.customerId]
            val row = listOf(
                "TRANSACTION", t.id, t.customerId, cust?.name ?: "", cust?.mobile ?: "", "", "",
                "", "", t.type, Money.plain(t.amount), t.description, t.date.toString(),
                DateUtil.dateTime(t.date), t.createdAt.toString(), cust?.kind ?: "", t.updatedAt.toString()
            )
            sb.append(row.joinToString(",") { esc(it) }).append("\r\n")
        }
        return sb.toString()
    }

    fun parseCsv(text: String): List<List<String>> {
        val s = text.removePrefix("\uFEFF")
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < s.length && s[i + 1] == '"') {
                        sb.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    sb.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        row.add(sb.toString())
                        sb.setLength(0)
                    }
                    '\r' -> {}
                    '\n' -> {
                        row.add(sb.toString())
                        sb.setLength(0)
                        rows.add(row)
                        row = mutableListOf()
                    }
                    else -> sb.append(ch)
                }
            }
            i++
        }
        if (sb.isNotEmpty() || row.isNotEmpty()) {
            row.add(sb.toString())
            rows.add(row)
        }
        return rows.filter { r -> !(r.size == 1 && r[0].isBlank()) }
    }

    fun fromCsv(text: String): Data {
        val rows = parseCsv(text)
        if (rows.isEmpty()) throw IllegalArgumentException("The CSV file is empty")
        val header = rows[0].map { it.trim().lowercase() }
        val idx = HashMap<String, Int>()
        header.forEachIndexed { i, h -> idx[h] = i }
        fun col(name: String): Int = idx[name] ?: throw IllegalArgumentException("Not a MyKhata CSV (missing column: $name)")
        val iRec = col("record"); val iId = col("id"); val iCust = col("customer_id"); val iName = col("name")
        val iMobile = col("mobile"); val iAddr = col("address"); val iNotes = col("notes")
        val iOpen = col("opening_balance"); val iDue = col("due_date"); val iType = col("type")
        val iAmt = col("amount"); val iDesc = col("description"); val iDate = col("date"); val iCreated = col("created_at")
        val iKind = idx["kind"] ?: -1
        val iUpdated = idx["updated_at"] ?: -1

        fun cell(r: List<String>, i: Int): String = if (i >= 0 && i < r.size) r[i].trim() else ""

        val customers = ArrayList<Customer>()
        val txs = ArrayList<KhataTransaction>()
        for (n in 1 until rows.size) {
            val r = rows[n]
            val line = n + 1
            when (cell(r, iRec).uppercase()) {
                "CUSTOMER" -> {
                    val id = cell(r, iId)
                    val name = cell(r, iName)
                    if (id.isEmpty() || name.isEmpty()) throw IllegalArgumentException("Line $line: needs id and name")
                    val created = cell(r, iCreated).toLongOrNull() ?: System.currentTimeMillis()
                    customers.add(
                        Customer(
                            id = id,
                            name = name,
                            mobile = cell(r, iMobile),
                            address = r.getOrElse(iAddr) { "" },
                            notes = r.getOrElse(iNotes) { "" },
                            openingBalance = Money.parse(cell(r, iOpen)) ?: 0L,
                            dueDate = cell(r, iDue).toLongOrNull(),
                            createdAt = created,
                            kind = if (cell(r, iKind).uppercase() == Kind.SUPPLIER) Kind.SUPPLIER else Kind.CUSTOMER,
                            updatedAt = cell(r, iUpdated).toLongOrNull() ?: created
                        )
                    )
                }
                "TRANSACTION" -> {
                    val type = cell(r, iType).uppercase()
                    val amount = Money.parse(cell(r, iAmt))
                    val date = cell(r, iDate).toLongOrNull()
                    if (cell(r, iId).isEmpty() || cell(r, iCust).isEmpty() ||
                        (type != TxType.GIVEN && type != TxType.RECEIVED) ||
                        amount == null || amount <= 0 || date == null
                    ) throw IllegalArgumentException("Line $line: invalid transaction row")
                    val created = cell(r, iCreated).toLongOrNull() ?: date
                    txs.add(
                        KhataTransaction(
                            id = cell(r, iId),
                            customerId = cell(r, iCust),
                            type = type,
                            amount = amount,
                            description = r.getOrElse(iDesc) { "" },
                            date = date,
                            createdAt = created,
                            updatedAt = cell(r, iUpdated).toLongOrNull() ?: created
                        )
                    )
                }
                "" -> {}
                else -> throw IllegalArgumentException("Line $line: unknown record type")
            }
        }
        return Data(customers, txs)
    }
}
