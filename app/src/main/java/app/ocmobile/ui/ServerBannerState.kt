package app.ocmobile.ui

import app.ocmobile.runtime.RuntimeState

enum class ServerBannerKind {
    Hidden, NoInternet, RemoteUnreachable, LocalUnreachable,
    SseDroppedHealthy, Starting, Stopped, Crashed, LocalUnsupported
}

enum class ServerBannerAction {
    None, StartServer, RestartServer, OpenServerScreen, OpenBatterySettings, OpenConnect
}

data class ServerBannerInput(
    val online: Boolean,
    val isRemote: Boolean,
    val localSupported: Boolean,
    val runtime: RuntimeState,
    val sseConnected: Boolean,
    val sseLostConfirmed: Boolean,
    val lastHealthOk: Boolean?,
    val userStopped: Boolean,
    val batteryExempt: Boolean,
)

data class ServerBannerUi(val kind: ServerBannerKind, val action: ServerBannerAction, val spinner: Boolean)

fun classifyServerBanner(i: ServerBannerInput): ServerBannerUi {
    fun ui(kind: ServerBannerKind, action: ServerBannerAction, spinner: Boolean = false) =
        ServerBannerUi(kind, action, spinner)
    if (i.isRemote) return when {
        !i.online -> ui(ServerBannerKind.NoInternet, ServerBannerAction.None)
        !i.sseConnected -> ui(ServerBannerKind.RemoteUnreachable, ServerBannerAction.None, spinner = true)
        else -> ui(ServerBannerKind.Hidden, ServerBannerAction.None)
    }
    if (!i.localSupported && i.runtime is RuntimeState.Stopped) {
        return ui(ServerBannerKind.LocalUnsupported, ServerBannerAction.OpenConnect)
    }
    return when (i.runtime) {
        is RuntimeState.Starting -> ui(ServerBannerKind.Starting, ServerBannerAction.None, spinner = true)
        is RuntimeState.Crashed -> ui(ServerBannerKind.Crashed, ServerBannerAction.StartServer)
        is RuntimeState.Stopped -> when {
            i.userStopped -> ui(ServerBannerKind.Stopped, ServerBannerAction.StartServer)
            !i.batteryExempt -> ui(ServerBannerKind.Stopped, ServerBannerAction.OpenBatterySettings)
            else -> ui(ServerBannerKind.Stopped, ServerBannerAction.OpenServerScreen)
        }
        is RuntimeState.Running -> when {
            !i.sseLostConfirmed -> ui(ServerBannerKind.Hidden, ServerBannerAction.None)
            i.lastHealthOk == false -> ui(ServerBannerKind.LocalUnreachable, ServerBannerAction.RestartServer)
            else -> ui(ServerBannerKind.SseDroppedHealthy, ServerBannerAction.OpenServerScreen, spinner = true)
        }
        else -> ui(ServerBannerKind.Hidden, ServerBannerAction.None)
    }
}
