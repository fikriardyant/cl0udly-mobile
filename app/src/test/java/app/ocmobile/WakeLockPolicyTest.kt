package app.ocmobile

import app.ocmobile.runtime.RuntimeState
import app.ocmobile.runtime.WakeLockDecision
import app.ocmobile.runtime.WakeLockPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WakeLockPolicyTest {

    @Test fun shouldHold_rows() {
        assertTrue(WakeLockPolicy.shouldHold(keepAwake = true, serviceRunning = true))
        assertFalse(WakeLockPolicy.shouldHold(keepAwake = true, serviceRunning = false))
        assertFalse(WakeLockPolicy.shouldHold(keepAwake = false, serviceRunning = true))
        assertFalse(WakeLockPolicy.shouldHold(keepAwake = false, serviceRunning = false))
    }

    @Test fun decide_rows() {
        // (keepAwake, held, serviceRunning) -> decision
        assertEquals(WakeLockDecision.Keep, WakeLockPolicy.decide(keepAwake = true, held = true, serviceRunning = true))
        assertEquals(WakeLockDecision.Acquire, WakeLockPolicy.decide(keepAwake = true, held = false, serviceRunning = true))
        assertEquals(WakeLockDecision.Release, WakeLockPolicy.decide(keepAwake = true, held = true, serviceRunning = false))
        assertEquals(WakeLockDecision.Keep, WakeLockPolicy.decide(keepAwake = true, held = false, serviceRunning = false))
        assertEquals(WakeLockDecision.Release, WakeLockPolicy.decide(keepAwake = false, held = true, serviceRunning = true))
        assertEquals(WakeLockDecision.Keep, WakeLockPolicy.decide(keepAwake = false, held = false, serviceRunning = true))
        assertEquals(WakeLockDecision.Release, WakeLockPolicy.decide(keepAwake = false, held = true, serviceRunning = false))
        assertEquals(WakeLockDecision.Keep, WakeLockPolicy.decide(keepAwake = false, held = false, serviceRunning = false))
    }

    @Test fun shouldSendWakeUpdate_rows() {
        assertTrue(WakeLockPolicy.shouldSendWakeUpdate(RuntimeState.Running("1")))
        assertTrue(WakeLockPolicy.shouldSendWakeUpdate(RuntimeState.Starting))
        assertTrue(WakeLockPolicy.shouldSendWakeUpdate(RuntimeState.Crashed("x")))
        assertFalse(WakeLockPolicy.shouldSendWakeUpdate(RuntimeState.Stopped))
        assertFalse(WakeLockPolicy.shouldSendWakeUpdate(RuntimeState.NotInstalled))
        assertFalse(WakeLockPolicy.shouldSendWakeUpdate(RuntimeState.Installing("s", null)))
        assertFalse(WakeLockPolicy.shouldSendWakeUpdate(RuntimeState.InstallFailed("x")))
    }
}
