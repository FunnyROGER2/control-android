package ru.control.android

/**
 * Maps a configured widget button to label, click target, and on/off highlight.
 * Pairs start/stop collapse to one toggle when only one side is visible in the list.
 */
object WidgetPresentation {
    fun present(
        action: ControlAction,
        configured: List<ControlAction>,
        status: ControlStatus,
    ): WidgetSlotPresentation {
        if (!status.reachable) {
            return WidgetSlotPresentation(
                label = glyph(action.kind) + action.label,
                action = action,
                highlighted = false,
                treatAsOn = false,
            )
        }
        return when (action) {
            ControlAction.XRAY_APPLY_FR -> {
                val on = status.xrayProfile.equals("fr", ignoreCase = true)
                WidgetSlotPresentation(
                    label = (if (on) "* " else "- ") + "FR",
                    action = action,
                    highlighted = on,
                    treatAsOn = on,
                )
            }
            ControlAction.XRAY_APPLY_IPH -> {
                val on = status.xrayProfile.equals("iph", ignoreCase = true)
                WidgetSlotPresentation(
                    label = (if (on) "* " else "- ") + "IPH",
                    action = action,
                    highlighted = on,
                    treatAsOn = on,
                )
            }
            ControlAction.XRAY_START -> toggleService(
                action,
                ControlAction.XRAY_STOP,
                configured,
                status.xrayRunning,
                "Xray",
            )
            ControlAction.XRAY_STOP -> toggleService(
                action,
                ControlAction.XRAY_START,
                configured,
                status.xrayRunning,
                "Xray",
                invert = true,
            )
            ControlAction.NFQWS_START -> toggleService(
                action,
                ControlAction.NFQWS_STOP,
                configured,
                status.nfqwsRunning,
                "nfqws",
            )
            ControlAction.NFQWS_STOP -> toggleService(
                action,
                ControlAction.NFQWS_START,
                configured,
                status.nfqwsRunning,
                "nfqws",
                invert = true,
            )
            ControlAction.LIGHTTPD_START -> toggleService(
                action,
                ControlAction.LIGHTTPD_STOP,
                configured,
                status.lighttpdRunning,
                "lighttpd",
            )
            ControlAction.LIGHTTPD_STOP -> toggleService(
                action,
                ControlAction.LIGHTTPD_START,
                configured,
                status.lighttpdRunning,
                "lighttpd",
                invert = true,
            )
            ControlAction.BRIDGE_SAFE -> {
                val on = status.bridgeMode == "safe"
                WidgetSlotPresentation(
                    label = (if (on) "* " else "- ") + "Bridge Safe",
                    action = action,
                    highlighted = on,
                    treatAsOn = on,
                )
            }
            ControlAction.BRIDGE_RESTORE -> {
                val on = status.bridgeMode == "restore"
                WidgetSlotPresentation(
                    label = (if (on) "* " else "- ") + "Bridge Restore",
                    action = action,
                    highlighted = on,
                    treatAsOn = on,
                )
            }
            else -> WidgetSlotPresentation(
                label = glyph(action.kind) + action.label,
                action = action,
                highlighted = false,
                treatAsOn = false,
            )
        }
    }

    private fun toggleService(
        self: ControlAction,
        peer: ControlAction,
        configured: List<ControlAction>,
        running: Boolean,
        title: String,
        invert: Boolean = false,
    ): WidgetSlotPresentation {
        val hasPeer = peer in configured
        val onlySelf = !hasPeer
        val on = running xor invert

        if (onlySelf) {
            val next = if (running) peer else self
            return WidgetSlotPresentation(
                label = if (running) "[ ] $title Выкл" else "[>] $title Вкл",
                action = next,
                highlighted = true,
                treatAsOn = running,
            )
        }
        val highlight = if (invert) on else !on
        return WidgetSlotPresentation(
            label = glyph(self.kind) + self.label,
            action = self,
            highlighted = highlight,
            treatAsOn = on,
        )
    }

    private fun glyph(kind: ActionKind): String = when (kind) {
        ActionKind.START -> "> "
        ActionKind.STOP -> "[] "
        ActionKind.RESTART -> "R "
        ActionKind.APPLY -> "ok "
        ActionKind.OTHER -> "- "
    }
}