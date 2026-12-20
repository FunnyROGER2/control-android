package ru.control.android

/**
 * Snapshot from GET /api/xray, /api/nfqws, /api/bridge.
 */
data class ControlStatus(
    val reachable: Boolean,
    val xrayProfile: String?,
    val xrayRunning: Boolean,
    val nfqwsRunning: Boolean,
    val lighttpdRunning: Boolean,
    val bridgeMode: String?,
) {
    fun summaryLine(): String {
        if (!reachable) return "Нет связи с control"
        val profile = when (xrayProfile?.lowercase()) {
            "fr" -> "FR"
            "iph" -> "IPH"
            else -> "—"
        }
        val xray = if (xrayRunning) "Xray✓" else "Xray✗"
        val nfq = if (nfqwsRunning) "nfqws✓" else "nfqws✗"
        val light = if (lighttpdRunning) "http✓" else "http✗"
        val bridge = when (bridgeMode) {
            "safe" -> "Bridge:safe"
            "restore" -> "Bridge:live"
            else -> "Bridge:?"
        }
        return "$profile · $xray · $nfq · $light · $bridge"
    }

    companion object {
        val unavailable = ControlStatus(
            reachable = false,
            xrayProfile = null,
            xrayRunning = false,
            nfqwsRunning = false,
            lighttpdRunning = false,
            bridgeMode = null,
        )
    }
}

data class WidgetSlotPresentation(
    val label: String,
    val action: ControlAction,
    val highlighted: Boolean,
    val treatAsOn: Boolean,
)