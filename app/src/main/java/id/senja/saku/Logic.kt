package id.senja.saku

import kotlin.math.abs

/** Pure, unit-tested pocket logic. No Android, no network. */
object Logic {
    enum class Verdict { TARGET_TERCAPAI, DEKAT, MASIH_JAUH, TURUN_TAJAM, DATA_KURANG }

    data class Pocket(
        val solAmount: Double,
        val solPriceIdr: Double,
        val valueIdr: Double,
        val targetPriceIdr: Double,
        val distancePct: Double,      // signed % from current price to target
        val change24hPct: Double,
        val verdict: Verdict,
        val headline: String,
        val detail: String
    )

    fun evaluate(
        solAmount: Double,
        solPriceIdr: Double,
        change24hPct: Double,
        targetPriceIdr: Double,
        dropAlertPct: Double = 8.0
    ): Pocket {
        if (solPriceIdr <= 0.0 || targetPriceIdr <= 0.0 || solAmount < 0.0) {
            return Pocket(solAmount, solPriceIdr, 0.0, targetPriceIdr, 0.0, change24hPct,
                Verdict.DATA_KURANG, "DATA KURANG",
                "Harga atau target belum valid, jadi Senja Saku tidak mengarang angka.")
        }
        val value = solAmount * solPriceIdr
        val distance = (targetPriceIdr - solPriceIdr) / solPriceIdr * 100.0
        val verdict: Verdict
        val headline: String
        val detail: String
        when {
            change24hPct <= -abs(dropAlertPct) -> {
                verdict = Verdict.TURUN_TAJAM
                headline = "TURUN TAJAM"
                detail = "SOL turun ${fmtPct(change24hPct)} dalam 24 jam. Cek dulu sebelum panik jual atau serok."
            }
            solPriceIdr >= targetPriceIdr -> {
                verdict = Verdict.TARGET_TERCAPAI
                headline = "TARGET TERCAPAI"
                detail = "Harga SOL sudah melewati targetmu. Pertimbangkan ambil untung sebagian sesuai rencanamu."
            }
            abs(distance) <= 5.0 -> {
                verdict = Verdict.DEKAT
                headline = "DEKAT TARGET"
                detail = "Tinggal ${fmtPct(distance)} lagi menuju target. Siapkan rencana, jangan FOMO."
            }
            else -> {
                verdict = Verdict.MASIH_JAUH
                headline = "MASIH JAUH"
                detail = "Target masih ${fmtPct(distance)} di atas harga sekarang. Santai, pantau berkala."
            }
        }
        return Pocket(solAmount, solPriceIdr, value, targetPriceIdr, distance, change24hPct, verdict, headline, detail)
    }

    /** How much SOL is needed for the pocket to be worth [goalIdr] at the current price. */
    fun solNeededFor(goalIdr: Double, solPriceIdr: Double): Double =
        if (solPriceIdr <= 0.0 || goalIdr <= 0.0) 0.0 else goalIdr / solPriceIdr

    fun deltaSinceLast(currentIdr: Double, lastIdr: Double): Double? =
        if (lastIdr <= 0.0) null else (currentIdr - lastIdr) / lastIdr * 100.0

    fun fmtIdr(v: Double): String {
        val neg = v < 0
        val digits = kotlin.math.round(abs(v)).toLong().toString()
        val grouped = digits.reversed().chunked(3).joinToString(".").reversed()
        return (if (neg) "-Rp" else "Rp") + grouped
    }

    fun fmtPct(v: Double): String = (if (v >= 0) "+" else "") + String.format("%.2f", v) + "%"
}
