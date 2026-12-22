package com.mykhata.app.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** All money is stored as Long paise (1 rupee = 100 paise) so there are no floating point errors. */
object Money {
    /** Parses "1500", "1,500.50" etc. Returns null when invalid. */
    fun parse(input: String): Long? {
        val s = input.trim().replace(",", "")
        if (s.isEmpty()) return null
        return try {
            val bd = BigDecimal(s)
            if (bd.scale() > 2) return null
            bd.setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact()
        } catch (e: Exception) {
            null
        }
    }

    /** Display format with rupee sign and Indian digit grouping, e.g. ₹1,50,000 */
    fun format(paise: Long): String {
        val neg = paise < 0
        val abs = Math.abs(paise)
        val rupees = abs / 100
        val p = abs % 100
        val grouped = groupIndian(rupees)
        val body = if (p == 0L) grouped else grouped + "." + p.toString().padStart(2, '0')
        return (if (neg) "-" else "") + "\u20B9" + body
    }

    /** Plain number for CSV / editing fields, e.g. 1500.00 */
    fun plain(paise: Long): String {
        val neg = paise < 0
        val abs = Math.abs(paise)
        return (if (neg) "-" else "") + (abs / 100).toString() + "." + (abs % 100).toString().padStart(2, '0')
    }

    /** Plain number for text fields: 1500 or 1500.50 */
    fun field(paise: Long): String = plain(paise).removeSuffix(".00")

    private fun groupIndian(n: Long): String {
        val s = n.toString()
        if (s.length <= 3) return s
        val last3 = s.takeLast(3)
        var rest = s.dropLast(3)
        val parts = mutableListOf<String>()
        while (rest.length > 2) {
            parts.add(0, rest.takeLast(2))
            rest = rest.dropLast(2)
        }
        if (rest.isNotEmpty()) parts.add(0, rest)
        return parts.joinToString(",") + "," + last3
    }
}

object DateUtil {
    fun dateTime(ms: Long): String = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(ms))
    fun date(ms: Long): String = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(ms))

    /** Keeps the time of day of [base] but changes the calendar day. */
    fun setDay(base: Long, year: Int, month: Int, day: Int): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = base
        cal.set(year, month, day)
        return cal.timeInMillis
    }

    fun startOfDay(ms: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = ms
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    /** Start of the day that is [days] days after the day containing [ms] (negative = before). */
    fun addDays(ms: Long, days: Int): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = startOfDay(ms)
        cal.add(Calendar.DAY_OF_YEAR, days)
        return cal.timeInMillis
    }

    fun startOfMonth(ms: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = startOfDay(ms)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        return cal.timeInMillis
    }

    fun startOfNextMonth(ms: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = startOfMonth(ms)
        cal.add(Calendar.MONTH, 1)
        return cal.timeInMillis
    }

    fun startOfToday(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}

object Phone {
    /** Removes spaces, dashes and brackets. Keeps digits and a leading +. */
    fun clean(s: String): String = s.trim().filter { it.isDigit() || it == '+' }

    /** Comparison key so +91 98765 43210 and 9876543210 count as the same number. */
    fun key(s: String): String = s.filter { it.isDigit() }.takeLast(10)

    /** Number in international format without +, for wa.me links. Assumes India (+91) for 10 digit numbers. */
    fun forWhatsApp(s: String): String {
        var d = s.filter { it.isDigit() }
        if (d.length == 11 && d.startsWith("0")) d = d.drop(1)
        if (d.length == 10) d = "91$d"
        return d
    }
}

object Actions {
    fun toast(ctx: Context, msg: String) = Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()

    fun call(ctx: Context, mobile: String) {
        if (mobile.isBlank()) {
            toast(ctx, "No mobile number saved for this customer")
            return
        }
        start(ctx, Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + Uri.encode(mobile))))
    }

    fun whatsapp(ctx: Context, mobile: String, text: String? = null) {
        if (mobile.isBlank()) {
            if (text != null) shareText(ctx, text) else toast(ctx, "No mobile number saved for this customer")
            return
        }
        var url = "https://wa.me/" + Phone.forWhatsApp(mobile)
        if (text != null) url += "?text=" + Uri.encode(text)
        start(ctx, Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    fun shareText(ctx: Context, text: String) {
        val i = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        start(ctx, Intent.createChooser(i, "Share balance summary"))
    }

    private fun start(ctx: Context, i: Intent) {
        try {
            ctx.startActivity(i)
        } catch (e: ActivityNotFoundException) {
            toast(ctx, "No app found to handle this action")
        }
    }
}
