package app.ocmobile.runtime

enum class WakeLockDecision { Acquire, Release, Keep }

object WakeLockPolicy {
    fun shouldHold(keepAwake: Boolean, serviceRunning: Boolean): Boolean =
        keepAwake && serviceRunning

    fun decide(keepAwake: Boolean, held: Boolean, serviceRunning: Boolean): WakeLockDecision =
        when {
            shouldHold(keepAwake, serviceRunning) && !held -> WakeLockDecision.Acquire
            held && !shouldHold(keepAwake, serviceRunning) -> WakeLockDecision.Release
            else -> WakeLockDecision.Keep
        }

    fun shouldSendWakeUpdate(state: RuntimeState): Boolean =
        state is RuntimeState.Running || state is RuntimeState.Starting || state is RuntimeState.Crashed
}
