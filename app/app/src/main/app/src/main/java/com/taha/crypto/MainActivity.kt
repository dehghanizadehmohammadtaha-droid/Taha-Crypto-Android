
package com.taha.crypto

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.view.Gravity
import android.widget.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.NumberFormat
import java.util.Locale
import kotlin.concurrent.thread

class MainActivity : Activity() {

    private val bg = Color.rgb(9, 14, 25)
    private val panel = Color.rgb(19, 28, 44)
    private val gold = Color.rgb(226, 190, 105)
    private val white = Color.rgb(242, 245, 250)
    private val muted = Color.rgb(153, 166, 186)

    private val api = "http://127.0.0.1:8787"
    private val coins = listOf(
        "BTC", "ETH", "BNB", "SOL", "XRP",
        "ADA", "DOGE", "TRX", "TON", "LINK"
    )

    private lateinit var content: LinearLayout
    private lateinit var status: TextView
    private lateinit var refresh: Button

    private val fmt = NumberFormat.getNumberInstance(Locale.US)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        buildUi()
        loadMarket()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(20, 28, 20, 16)
        }

        val title = TextView(this).apply {
            text = "TAHA CRYPTO"
            textSize = 25f
            setTextColor(gold)
            typeface = Typeface.DEFAULT_BOLD
        }
        root.addView(title)

        val subtitle = TextView(this).apply {
            text = "PERSONAL CRYPTO DASHBOARD"
            textSize = 11f
            setTextColor(muted)
            setPadding(0, 5, 0, 18)
        }
        root.addView(subtitle)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 14, 16, 14)
            background = rounded(panel, 18)
        }

        status = TextView(this).apply {
            text = "در حال اتصال به سرور..."
            textSize = 14f
            setTextColor(white)
        }
        card.addView(status)

        refresh = Button(this).apply {
            text = "به‌روزرسانی بازار"
            setTextColor(bg)
            setBackgroundColor(gold)
            setOnClickListener { loadMarket() }
        }
        card.addView(refresh)
        root.addView(card)

        val heading = TextView(this).apply {
            text = "ارزهای منتخب بازار"
            textSize = 18f
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 22, 0, 12)
        }
        root.addView(heading)

        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val footer = TextView(this).apply {
            text = "متصل به موتور TAHA CRYPTO در Termux"
            textSize = 10f
            setTextColor(muted)
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 0)
        }
        root.addView(footer)

        setContentView(root)
    }

    private fun rounded(
        color: Int,
        radius: Float
    ): android.graphics.drawable.GradientDrawable {
        return android.graphics.drawable.GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
        }
    }

    private fun requestJson(path: String): JSONObject {
        val connection =
            URL("$api$path").openConnection() as HttpURLConnection

        try {
            connection.connectTimeout = 10000
            connection.readTimeout = 15000
            connection.requestMethod = "GET"

            val code = connection.responseCode
            val stream = if (code in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val response = stream.bufferedReader().use { it.readText() }

            if (code !in 200..299) {
                throw Exception("HTTP $code: $response")
            }

            return JSONObject(response)
        } finally {
            connection.disconnect()
        }
    }

    private fun loadMarket() {
        refresh.isEnabled = false
        status.text = "در حال اتصال به موتور ربات..."
        content.removeAllViews()

        thread {
            try {
                requestJson("/api/health")

                val results = mutableListOf<Triple<String, Double, Double>>()
                var failed = 0

                for (symbol in coins) {
                    try {
                        val response =
                            requestJson("/api/price?symbol=$symbol")

                        val data = response.optJSONObject("price")
                            ?: throw Exception("Invalid price response")

                        val price = data.optDouble("price", Double.NaN)
                        val change = data.optDouble("change", 0.0)

                        if (!price.isNaN() && price > 0) {
                            results.add(Triple(symbol, price, change))
                        } else {
                            failed++
                        }
                    } catch (_: Exception) {
                        failed++
                    }
                }

                runOnUiThread {
                    content.removeAllViews()

                    results.forEach { item ->
                        addCoin(item.first, item.second, item.third)
                    }

                    status.text = if (results.isNotEmpty()) {
                        "اتصال برقرار • ${results.size} نماد دریافت شد" +
                            if (failed > 0) " • $failed خطا" else ""
                    } else {
                        "سرور روشن است، اما قیمت دریافت نشد."
                    }

                    if (results.isEmpty()) {
                        showMessage("داده‌ای دریافت نشد. API و اتصال Termux را بررسی کن.")
                    }

                    refresh.isEnabled = true
                }

            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "اتصال به سرور ناموفق بود."
                    showMessage(
                        "مطمئن شو سرور Termux روشن است.\n\n${e.message ?: "خطای ناشناخته"}"
                    )
                    refresh.isEnabled = true
                }
            }
        }
    }

    private fun showMessage(message: String) {
        val text = TextView(this).apply {
            this.text = message
            textSize = 13f
            setTextColor(muted)
            setPadding(12, 18, 12, 18)
        }
        content.addView(text)
    }

    private fun addCoin(
        symbol: String,
        price: Double,
        change: Double
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(15, 15, 15, 15)
            background = rounded(panel, 14)
        }

        val left = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val name = TextView(this).apply {
            text = symbol
            textSize = 16f
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
        }

        val pair = TextView(this).apply {
            text = "$symbol / USDT"
            textSize = 10f
            setTextColor(muted)
        }

        left.addView(name)
        left.addView(pair)

        row.addView(left, LinearLayout.LayoutParams(0, -2, 1f))

        val right = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END
        }

        val p = TextView(this).apply {
            text = "$" + fmt.format(price)
            textSize = 15f
            setTextColor(white)
            typeface = Typeface.DEFAULT_BOLD
        }

        val c = TextView(this).apply {
            text = String.format(Locale.US, "%+.2f%%", change)
            textSize = 12f
            setTextColor(
                if (change >= 0) Color.rgb(69, 200, 145)
                else Color.rgb(245, 105, 105)
            )
        }

        right.addView(p)
        right.addView(c)
        row.addView(right)

        val params = LinearLayout.LayoutParams(-1, -2)
        params.bottomMargin = 9
        content.addView(row, params)
    }
}
