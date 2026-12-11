package app.ocmobile.ui

import app.ocmobile.runtime.RuntimeState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ServerBannerStateTest {

    private fun input(
        online: Boolean = true,
        isRemote: Boolean = false,
        localSupported: Boolean = true,
        runtime: RuntimeState = RuntimeState.Running("1.0"),
        sseConnected: Boolean = true,
        sseLostConfirmed: Boolean = false,
        lastHealthOk: Boolean? = true,
        userStopped: Boolean = false,
        batteryExempt: Boolean = true,
    ) = ServerBannerInput(
        online = online,
        isRemote = isRemote,
        localSupported = localSupported,
        runtime = runtime,
        sseConnected = sseConnected,
        sseLostConfirmed = sseLostConfirmed,
        lastHealthOk = lastHealthOk,
        userStopped = userStopped,
        batteryExempt = batteryExempt,
    )

    private fun assertUi(expectedKind: ServerBannerKind, expectedAction: ServerBannerAction, ui: ServerBannerUi) {
        assertEquals(expectedKind, ui.kind)
        assertEquals(expectedAction, ui.action)
    }

    @Test fun remoteOffline() {
        assertUi(ServerBannerKind.NoInternet, ServerBannerAction.None, classifyServerBanner(input(online = false, isRemote = true)))
    }

    @Test fun remoteDisconnected() {
        val ui = classifyServerBanner(input(isRemote = true, sseConnected = false))
        assertUi(ServerBannerKind.RemoteUnreachable, ServerBannerAction.None, ui)
        assertTrue(ui.spinner)
    }

    @Test fun remoteHiddenEvenWhenLocalStopped() {
        assertUi(
            ServerBannerKind.Hidden, ServerBannerAction.None,
            classifyServerBanner(input(isRemote = true, runtime = RuntimeState.Stopped, sseConnected = true)),
        )
    }

    @Test fun unsupportedStopped() {
        assertUi(
            ServerBannerKind.LocalUnsupported, ServerBannerAction.OpenConnect,
            classifyServerBanner(input(localSupported = false, runtime = RuntimeState.Stopped)),
        )
    }

    @Test fun starting() {
        val ui = classifyServerBanner(input(runtime = RuntimeState.Starting))
        assertUi(ServerBannerKind.Starting, ServerBannerAction.None, ui)
        assertTrue(ui.spinner)
    }

    @Test fun crashed() {
        assertUi(
            ServerBannerKind.Crashed, ServerBannerAction.StartServer,
            classifyServerBanner(input(runtime = RuntimeState.Crashed("x"))),
        )
    }

    @Test fun stoppedUser() {
        assertUi(
            ServerBannerKind.Stopped, ServerBannerAction.StartServer,
            classifyServerBanner(input(runtime = RuntimeState.Stopped, userStopped = true)),
        )
    }

    @Test fun stoppedKilledNotExempt() {
        assertUi(
            ServerBannerKind.Stopped, ServerBannerAction.OpenBatterySettings,
            classifyServerBanner(input(runtime = RuntimeState.Stopped, userStopped = false, batteryExempt = false)),
        )
    }

    @Test fun stoppedKilledExempt() {
        assertUi(
            ServerBannerKind.Stopped, ServerBannerAction.OpenServerScreen,
            classifyServerBanner(input(runtime = RuntimeState.Stopped, userStopped = false, batteryExempt = true)),
        )
    }

    @Test fun runningLostHealthFail() {
        assertUi(
            ServerBannerKind.LocalUnreachable, ServerBannerAction.RestartServer,
            classifyServerBanner(input(runtime = RuntimeState.Running("1.0"), sseLostConfirmed = true, lastHealthOk = false)),
        )
    }

    @Test fun runningLostHealthOk() {
        val ui = classifyServerBanner(input(sseLostConfirmed = true, lastHealthOk = true))
        assertUi(ServerBannerKind.SseDroppedHealthy, ServerBannerAction.OpenServerScreen, ui)
        assertTrue(ui.spinner)
    }

    @Test fun runningLostHealthUnknown() {
        assertUi(
            ServerBannerKind.SseDroppedHealthy, ServerBannerAction.OpenServerScreen,
            classifyServerBanner(input(sseLostConfirmed = true, lastHealthOk = null)),
        )
    }

    @Test fun runningHealthyOffline() {
        assertUi(
            ServerBannerKind.Hidden, ServerBannerAction.None,
            classifyServerBanner(input(online = false, runtime = RuntimeState.Running("1.0"), sseConnected = true)),
        )
    }

    @Test fun runningHealthyOnline() {
        assertUi(ServerBannerKind.Hidden, ServerBannerAction.None, classifyServerBanner(input()))
    }
}
