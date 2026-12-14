package id.senja.saku

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

/**
 * Senja Saku — native Android pocket companion for Indonesian Solana users.
 * Read-only: CoinGecko IDR prices + Solana JSON-RPC getBalance/getSlot.
 * Never asks for a seed phrase or private key, never signs, never trades.
 */
class MainActivity : Activity() {
    private lateinit var walletInput: EditText
    private lateinit var targetInput: EditText
    private lateinit var goalInput: EditText
    private lateinit var result: TextView
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val prefs = getSharedPreferences("senja_saku", MODE_PRIVATE)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 64, 48, 48)
            setBackgroundColor(Color.rgb(24, 18, 38))
        }
        fun label(text: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
            this.text = text; textSize = size; setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, 18, 0, 6)
        }
        fun input(hint: String, value: String) = EditText(this).apply {
            this.hint = hint; setText(value); textSize = 15f
            setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            setBackgroundColor(Color.rgb(44, 34, 66)); setPadding(28, 24, 28, 24)
        }
        root.addView(label("🌇 Senja Saku", 30f, Color.rgb(255, 183, 106), true))
        root.addView(label("Saku Solana-mu dalam rupiah. Harga CoinGecko (IDR) + saldo wallet read-only. Tanpa seed phrase, tanpa tanda tangan, tanpa trading.", 15f, Color.rgb(220, 214, 235)))
        root.addView(label("Alamat wallet Solana (publik)", 14f, Color.rgb(255, 183, 106), true))
        walletInput = input("Alamat wallet publik", prefs.getString("wallet", DEFAULT_WALLET) ?: DEFAULT_WALLET)
        root.addView(walletInput)
        root.addView(label("Target harga SOL (Rp)", 14f, Color.rgb(255, 183, 106), true))
        targetInput = input("cth 1300000", prefs.getString("target", "1300000") ?: "1300000")
        root.addView(targetInput)
        root.addView(label("Tujuan nilai saku (Rp)", 14f, Color.rgb(255, 183, 106), true))
        goalInput = input("cth 5000000", prefs.getString("goal", "5000000") ?: "5000000")
        root.addView(goalInput)
        val button = Button(this).apply {
            text = "Cek Saku Sekarang"; textSize = 17f
            setBackgroundColor(Color.rgb(255, 140, 66)); setTextColor(Color.rgb(24, 18, 38))
            setPadding(0, 28, 0, 28)
            setOnClickListener { checkPocket() }
        }
        root.addView(button)
        status = label("", 13f, Color.rgb(170, 160, 195))
        root.addView(status)
        result = label("Tekan “Cek Saku Sekarang” untuk melihat nilai saku, jarak ke target, dan verdict hari ini.", 17f, Color.WHITE)
        result.gravity = Gravity.START
        root.addView(result)
        root.addView(label("Data: CoinGecko API (harga IDR) • Solana mainnet RPC (getBalance, getSlot). Bukan nasihat keuangan.", 12f, Color.rgb(150, 140, 175)))
        setContentView(ScrollView(this).apply { addView(root) })
        checkPocket()
    }

    private fun checkPocket() {
        val wallet = walletInput.text.toString().trim()
        val target = targetInput.text.toString().replace(".", "").replace(",", ".").toDoubleOrNull() ?: 0.0
        val goal = goalInput.text.toString().replace(".", "").replace(",", ".").toDoubleOrNull() ?: 0.0
        val prefs = getSharedPreferences("senja_saku", MODE_PRIVATE)
        prefs.edit().putString("wallet", wallet)
            .putString("target", targetInput.text.toString())
            .putString("goal", goalInput.text.toString()).apply()
        status.text = "Mengambil harga CoinGecko (IDR) + saldo Solana…"
        thread {
            try {
                val markets = JSONArray(get(COINGECKO_URL))
                var solPrice = 0.0; var change24 = 0.0; var change7 = 0.0; var usdcPrice = 0.0
                for (i in 0 until markets.length()) {
                    val c = markets.getJSONObject(i)
                    when (c.optString("id")) {
                        "solana" -> {
                            solPrice = c.optDouble("current_price")
                            change24 = c.optDouble("price_change_percentage_24h_in_currency", c.optDouble("price_change_percentage_24h"))
                            change7 = c.optDouble("price_change_percentage_7d_in_currency", 0.0)
                        }
                        "usd-coin" -> usdcPrice = c.optDouble("current_price")
                    }
                }
                val lamports = rpcLong("getBalance", JSONArray().put(wallet))
                val slot = rpcLong("getSlot", JSONArray())
                val sol = lamports / 1_000_000_000.0
                val pocket = Logic.evaluate(sol, solPrice, change24, target)
                val last = prefs.getFloat("last_value_idr", 0f).toDouble()
                val delta = Logic.deltaSinceLast(pocket.valueIdr, last)
                if (pocket.valueIdr > 0) prefs.edit().putFloat("last_value_idr", pocket.valueIdr.toFloat()).apply()
                val need = Logic.solNeededFor(goal, solPrice)
                val text = buildString {
                    appendLine("★ ${pocket.headline}")
                    appendLine(pocket.detail)
                    appendLine()
                    appendLine("Nilai saku: ${Logic.fmtIdr(pocket.valueIdr)}  (${String.format("%.4f", sol)} SOL)")
                    appendLine("Harga SOL: ${Logic.fmtIdr(solPrice)}  (24j ${Logic.fmtPct(change24)}, 7h ${Logic.fmtPct(change7)})")
                    if (usdcPrice > 0) appendLine("USDC: ${Logic.fmtIdr(usdcPrice)}")
                    appendLine("Target: ${Logic.fmtIdr(target)}  •  jarak ${Logic.fmtPct(pocket.distancePct)}")
                    if (goal > 0) appendLine("Tujuan ${Logic.fmtIdr(goal)} butuh ±${String.format("%.4f", need)} SOL di harga sekarang")
                    if (delta != null) appendLine("Sejak cek terakhir: ${Logic.fmtPct(delta)}")
                    appendLine()
                    appendLine("Wallet: ${wallet.take(6)}…${wallet.takeLast(6)} (read-only)")
                    appendLine("Solana slot: $slot")
                }
                runOnUiThread { result.text = text; status.text = "Selesai • data live CoinGecko + Solana RPC" }
            } catch (e: Exception) {
                runOnUiThread {
                    status.text = "Gagal mengambil data"
                    result.text = "DATA KURANG — ${e.message ?: "koneksi bermasalah"}. Senja Saku tidak mengarang angka; coba lagi saat online."
                }
            }
        }
    }

    private fun get(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15000; conn.readTimeout = 15000
        conn.setRequestProperty("Accept", "application/json")
        return conn.inputStream.bufferedReader().use { it.readText() }
    }

    private fun rpcLong(method: String, params: JSONArray): Long {
        val body = JSONObject().put("jsonrpc", "2.0").put("id", 1).put("method", method).put("params", params)
        val conn = URL(SOLANA_RPC).openConnection() as HttpURLConnection
        conn.requestMethod = "POST"; conn.doOutput = true
        conn.connectTimeout = 15000; conn.readTimeout = 15000
        conn.setRequestProperty("Content-Type", "application/json")
        conn.outputStream.use { it.write(body.toString().toByteArray()) }
        val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        val result = json.get("result")
        return if (result is JSONObject) result.getLong("value") else (result as Number).toLong()
    }

    companion object {
        const val DEFAULT_WALLET = "BVyVBvTQStmQpc4ecgqtzfHM5sfkjWF8nbiGeWeHshRw"
        const val SOLANA_RPC = "https://api.mainnet-beta.solana.com"
        const val COINGECKO_URL = "https://api.coingecko.com/api/v3/coins/markets?vs_currency=idr&ids=solana,usd-coin&price_change_percentage=24h,7d"
    }
}
