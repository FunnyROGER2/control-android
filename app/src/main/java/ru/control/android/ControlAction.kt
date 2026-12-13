package ru.control.android

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes

enum class ActionKind {
    START,
    STOP,
    RESTART,
    APPLY,
    OTHER,
}

enum class ActionGroup(
    val title: String,
    val shortTitle: String,
    @ColorRes val colorRes: Int,
    /** ARGB for Compose / RemoteViews without looking up resources. */
    val colorArgb: Long,
) {
    XRAY_PROFILE("Xray · профили", "Xray", R.color.group_xray_profile, 0xFF0D9488),
    XRAY_CONTROL("Xray · xkeen", "Xray", R.color.group_xray_control, 0xFF2563EB),
    BRIDGE("Bridge", "Bridge", R.color.group_bridge, 0xFFD97706),
    NFQWS("NFQWS · nfqws2", "nfqws", R.color.group_nfqws, 0xFF16A34A),
    LIGHTTPD("NFQWS · lighttpd", "lighttpd", R.color.group_lighttpd, 0xFF7C3AED),
    SERVICES("Сервисы", "Сервисы", R.color.group_services, 0xFF57534E),
}

/**
 * Stable action ids stored in DataStore. Map 1:1 onto control REST API.
 */
enum class ControlAction(
    val id: String,
    val label: String,
    val group: ActionGroup,
    val kind: ActionKind,
) {
    XRAY_APPLY_FR("xray.apply.fr", "FR", ActionGroup.XRAY_PROFILE, ActionKind.APPLY),
    XRAY_APPLY_IPH("xray.apply.iph", "IPH", ActionGroup.XRAY_PROFILE, ActionKind.APPLY),
    XRAY_START("xray.start", "Xray Вкл", ActionGroup.XRAY_CONTROL, ActionKind.START),
    XRAY_STOP("xray.stop", "Xray Выкл", ActionGroup.XRAY_CONTROL, ActionKind.STOP),
    XRAY_RESTART("xray.restart", "Xray Ребут", ActionGroup.XRAY_CONTROL, ActionKind.RESTART),
    BRIDGE_SAFE("bridge.safe", "Bridge Safe", ActionGroup.BRIDGE, ActionKind.OTHER),
    BRIDGE_RESTORE("bridge.restore", "Bridge Restore", ActionGroup.BRIDGE, ActionKind.OTHER),
    NFQWS_START("nfqws.nfqws.start", "nfqws Вкл", ActionGroup.NFQWS, ActionKind.START),
    NFQWS_STOP("nfqws.nfqws.stop", "nfqws Выкл", ActionGroup.NFQWS, ActionKind.STOP),
    NFQWS_RESTART("nfqws.nfqws.restart", "nfqws Ребут", ActionGroup.NFQWS, ActionKind.RESTART),
    LIGHTTPD_START("nfqws.lighttpd.start", "lighttpd Вкл", ActionGroup.LIGHTTPD, ActionKind.START),
    LIGHTTPD_STOP("nfqws.lighttpd.stop", "lighttpd Выкл", ActionGroup.LIGHTTPD, ActionKind.STOP),
    LIGHTTPD_RESTART("nfqws.lighttpd.restart", "lighttpd Ребут", ActionGroup.LIGHTTPD, ActionKind.RESTART),
    SERVICES_BRIDGE("services.bridge.restart", "Restart bridge", ActionGroup.SERVICES, ActionKind.RESTART),
    SERVICES_CONTROL("services.control.restart", "Restart control", ActionGroup.SERVICES, ActionKind.RESTART);

    @DrawableRes
    fun actionIconRes(): Int = when (kind) {
        ActionKind.START -> R.drawable.ic_action_start
        ActionKind.STOP -> R.drawable.ic_action_stop
        ActionKind.RESTART -> R.drawable.ic_action_restart
        ActionKind.APPLY -> R.drawable.ic_action_apply
        ActionKind.OTHER -> R.drawable.ic_action_other
    }

    companion object {
        val allIds: Set<String> = entries.map { it.id }.toSet()

        fun fromId(id: String): ControlAction? = entries.find { it.id == id }

        fun grouped(): List<Pair<ActionGroup, List<ControlAction>>> =
            ActionGroup.entries.map { g -> g to entries.filter { it.group == g } }
    }
}
