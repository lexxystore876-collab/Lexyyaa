package id.lexxystore.app.data

/** Seluruh konfigurasi pertandingan. repeatCount = 0 berarti Unlimited. */
data class MatchConfig(
    val rounds: Int = 3,
    val myPlusClicks: Int = 14,
    val repeatCount: Int = 0,
    val normalDelayMs: Long = 2000L,
    val myPlusIntervalMs: Long = 0L,
    val searchTimeoutMs: Long = 10000L,
    val confidence: Float = 0.80f,
    val manualX: Int = 540,
    val manualY: Int = 960,
    val theme: String = "purple",
    val verifyClick: Boolean = true,
    val gamePackage: String = ""
)
