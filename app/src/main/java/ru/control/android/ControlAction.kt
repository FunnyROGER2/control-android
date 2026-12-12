package ru.control.android

enum class ActionGroup(val title: String) {
    XRAY_PROFILE("Xray · профили"),
    XRAY_CONTROL("Xray · xkeen"),
    BRIDGE("Bridge"),
    NFQWS("NFQWS · nfqws2"),
    LIGHTTPD("NFQWS · lighttpd"),
    SERVICES("Сервисы"),
}

/**
 * Stable action ids stored in DataStore. Map 1:1 onto control REST API.
 */
enum class ControlAction(
    val id: String,
    val label: String,
    val group: ActionGroup,
) {
    XRAY_APPLY_FR("xray.apply.fr", "FR", ActionGroup.XRAY_PROFILE),
    XRAY_APPLY_IPH("xray.apply.iph", "IPH", ActionGroup.XRAY_PROFILE),
    XRAY_START("xray.start", "Xray Вкл", ActionGroup.XRAY_CONTROL),
    XRAY_STOP("xray.stop", "Xray Выкл", ActionGroup.XRAY_CONTROL),
    XRAY_RESTART("xray.restart", "Xray Ребут", ActionGroup.XRAY_CONTROL),
    BRIDGE_SAFE("bridge.safe", "Bridge Safe", ActionGroup.BRIDGE),
    BRIDGE_RESTORE("bridge.restore", "Bridge Restore", ActionGroup.BRIDGE),
    NFQWS_START("nfqws.nfqws.start", "nfqws Вкл", ActionGroup.NFQWS),
    NFQWS_STOP("nfqws.nfqws.stop", "nfqws Выкл", ActionGroup.NFQWS),
    NFQWS_RESTART("nfqws.nfqws.restart", "nfqws Ребут", ActionGroup.NFQWS),
    LIGHTTPD_START("nfqws.lighttpd.start", "lighttpd Вкл", ActionGroup.LIGHTTPD),
    LIGHTTPD_STOP("nfqws.lighttpd.stop", "lighttpd Выкл", ActionGroup.LIGHTTPD),
    LIGHTTPD_RESTART("nfqws.lighttpd.restart", "lighttpd Ребут", ActionGroup.LIGHTTPD),
    SERVICES_BRIDGE("services.bridge.restart", "Restart bridge", ActionGroup.SERVICES),
    SERVICES_CONTROL("services.control.restart", "Restart control", ActionGroup.SERVICES);

    companion object {
        val allIds: Set<String> = entries.map { it.id }.toSet()

        fun fromId(id: String): ControlAction? = entries.find { it.id == id }

        fun grouped(): List<Pair<ActionGroup, List<ControlAction>>> =
            ActionGroup.entries.map { g -> g to entries.filter { it.group == g } }
    }
}
