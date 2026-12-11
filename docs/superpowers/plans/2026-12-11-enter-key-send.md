# Enter-Key Send Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Physical-keyboard Enter sends the chat message by default (Shift+Enter adds a line), with a Settings `Enter key` choice covering always-send and always-new-line.

**Architecture:** A pure, unit-tested decision function (`enterShouldSend`) over (mode, physical keyboard present, shift pressed). Prefs stores only the raw mode string; the UI converts. Composer wires one shared preview-key handler into all three text-field variants and enables IME send actions only in Always mode.

**Tech Stack:** Kotlin, Jetpack Compose (BasicTextField, onPreviewKeyEvent), JUnit4 unit tests, Gradle wrapper 9.8.0, JDK 21.

**Design:** `docs/superpowers/specs/2026-12-11-enter-key-send-design.md`

---

## Global Constraints

- Build prefix always: `JAVA_HOME=$HOME/development/jdk21 ./gradlew --no-daemon`
- Unit tests: `JAVA_HOME=$HOME/development/jdk21 ./gradlew --no-daemon :app:testDebugUnitTest`
- Scope is the chat composer only. No other text fields change.
- Enter never stops a running task. Enter sends only when `state.canSend` and not stopping.
- New literals follow the existing hardcoded-English + `Txt()` pattern; add ru/pt TSV rows (Task 2).
- One implementer subagent at a time; reviewer subagent (spec verdict, then quality verdict) after each task.
- Gradle guard before first run per implementer: `pgrep -f '[g]radle'`, wait up to 2 minutes if busy.

## File Structure

- Create: `app/src/main/java/app/ocmobile/ui/EnterKeyMode.kt` — pure enum + decision + pref-string conversion (no Android imports).
- Create: `app/src/test/java/app/ocmobile/ui/EnterKeyModeTest.kt` — decision-table tests.
- Modify: `app/src/main/java/app/ocmobile/data/Prefs.kt` — raw string pref `enterKeyModeValue`, key `enter_key_mode`, default `"physical"`.
- Modify: `app/src/main/java/app/ocmobile/ui/screens/SettingsScreen.kt` — `Enter key` picker row in the App group.
- Modify: `app/src/main/java/app/ocmobile/ui/components/Composer.kt` — shared Enter handler on all three fields; IME send actions in Always mode.
- Modify: `app/src/main/assets/i18n/ru.tsv`, `pt.tsv` — 5 new literals.

---

### Task 1: Pure Enter-key mode decision

**Files:**
- Create: `app/src/main/java/app/ocmobile/ui/EnterKeyMode.kt`
- Test: `app/src/test/java/app/ocmobile/ui/EnterKeyModeTest.kt`

**Interfaces:**
- Produces: `enum class EnterKeyMode { Physical, Always, Never }`, `fun enterShouldSend(mode: EnterKeyMode, hasPhysicalKeyboard: Boolean, shiftPressed: Boolean): Boolean`, `fun enterKeyModeFromPref(value: String?): EnterKeyMode`, `fun EnterKeyMode.prefValue(): String`.

- [ ] **Step 1: Write failing test** `EnterKeyModeTest.kt` (package `app.ocmobile.ui`, plain JUnit4): all 12 decision rows — Always: (physical=F,shift=F)→true, (F,T)→false, (T,F)→true, (T,T)→false; Physical: (T,F)→true, (T,T)→false, (F,F)→false, (F,T)→false; Never: all four false. Plus conversion: `enterKeyModeFromPref("physical")`=Physical, `("always")`=Always, `("never")`=Never, `(null)`=Physical, `("")`=Physical, `("garbage")`=Physical, `("ALWAYS")`=Physical; `prefValue()` round-trip for all three modes.
- [ ] **Step 2: Run, verify FAIL** (unresolved references). Command: `JAVA_HOME=$HOME/development/jdk21 ./gradlew --no-daemon :app:testDebugUnitTest --tests "app.ocmobile.ui.EnterKeyModeTest"`.
- [ ] **Step 3: Implement** `EnterKeyMode.kt` (package `app.ocmobile.ui`, no imports):

```kotlin
enum class EnterKeyMode { Physical, Always, Never }

fun enterShouldSend(mode: EnterKeyMode, hasPhysicalKeyboard: Boolean, shiftPressed: Boolean): Boolean =
    !shiftPressed && when (mode) {
        EnterKeyMode.Always -> true
        EnterKeyMode.Physical -> hasPhysicalKeyboard
        EnterKeyMode.Never -> false
    }

fun enterKeyModeFromPref(value: String?): EnterKeyMode = when (value) {
    "always" -> EnterKeyMode.Always
    "never" -> EnterKeyMode.Never
    else -> EnterKeyMode.Physical
}

fun EnterKeyMode.prefValue(): String = when (this) {
    EnterKeyMode.Physical -> "physical"
    EnterKeyMode.Always -> "always"
    EnterKeyMode.Never -> "never"
}
```

- [ ] **Step 4: Run, verify PASS** (same command).
- [ ] **Step 5: Commit** the two files: `feat(composer): add pure Enter-key mode decision`.

### Task 2: Pref + Settings picker row

**Files:**
- Modify: `app/src/main/java/app/ocmobile/data/Prefs.kt`
- Modify: `app/src/main/java/app/ocmobile/ui/screens/SettingsScreen.kt`
- Modify: `app/src/main/assets/i18n/ru.tsv`, `pt.tsv`

**Interfaces:**
- Consumes: Task 1 `EnterKeyMode`, `enterKeyModeFromPref`, `prefValue()`.
- Produces: `Prefs.enterKeyModeValue: String` (raw pref, key `enter_key_mode`, default `"physical"`). UI converts with `enterKeyModeFromPref(...)`; UI writes with `mode.prefValue()`. Prefs stays free of ui imports.

- [ ] **Step 1: Prefs.** Read `Prefs.kt` delegate helpers first (bool delegate ~lines 41–47; find the existing string-pref delegate used by `language`/`variant` and mirror it exactly). Add raw string pref with key `enter_key_mode`, default `"physical"`, exposed as `enterKeyModeValue`. No enum import in Prefs.
- [ ] **Step 2: Settings row.** In `SettingsScreen.kt`, Settings main screen, `App` group: add the row immediately after the `OpenCode` row (uses `route:OcSettings` push; find it by content, line ~149 pre-change). Mirror the `Language` row pattern directly below it: local `var enterModeOpen by remember { mutableStateOf(false) }`, label map `mode names` (Physical→"Send on physical keyboard", Always→"Always send", Never→"Always new line"), row title `"Enter key"`, trailing `Txt(current label)`, `chevron = true`, icon = closest existing `Ic.*` member for a keyboard (grep `ui/theme/Icons.kt` first; fallback `Ic.Globe` as Language uses). Picker: `PickerFrame` with one `PickRow` per mode (selected = current), writing `prefs.enterKeyModeValue = mode.prefValue()` and closing; plus one explanatory `Txt("Enter sends the message. Shift+Enter adds a new line with a physical keyboard.")` matching the Language picker's explanatory text position. Current mode read: `val enterMode = enterKeyModeFromPref(prefs.enterKeyModeValue)` (import from `app.ocmobile.ui`).
- [ ] **Step 3: i18n.** Append tab-separated rows to both TSVs for exactly 5 literals (check TSV head format; no duplicates):
  - `Enter key` → RU `Клавиша Enter` / PT `Tecla Enter`
  - `Send on physical keyboard` → RU `Отправлять с физической клавиатуры` / PT `Enviar no teclado físico`
  - `Always send` → RU `Всегда отправлять` / PT `Enviar sempre`
  - `Always new line` → RU `Всегда новая строка` / PT `Nova linha sempre`
  - `Enter sends the message. Shift+Enter adds a new line with a physical keyboard.` → RU `Enter отправляет сообщение. Shift+Enter добавляет новую строку на физической клавиатуре.` / PT `Enter envia a mensagem. Shift+Enter adiciona uma nova linha no teclado físico.`
- [ ] **Step 4: Run** full unit tests + `:app:assembleDebug`. Verify PASS.
- [ ] **Step 5: Commit** `feat(settings): add Enter key mode setting`.

### Task 3: Composer Enter handling

**Files:**
- Modify: `app/src/main/java/app/ocmobile/ui/components/Composer.kt`

**Interfaces:**
- Consumes: Task 1 decision, Task 2 `prefs.enterKeyModeValue`.

- [ ] **Step 1: Read first.** Composer signature and branches (three `BasicTextField` calls: cloud ~292, compact ~315, classic ~341); how `prefs` is obtained in this file (`Graph.prefs`); send-button click logic (stopping→stop, else haptics+`onSend()`); skill-suggestion popup state (grep `showSkills`/suggestion visibility in this file and note the exact state variable).
- [ ] **Step 2: Shared handler.** Before the branch `when`, compute:
  - `val enterMode = enterKeyModeFromPref(prefs.enterKeyModeValue)` (via the file's existing prefs reference).
  - `val hasPhysical = LocalConfiguration.current.let { it.keyboard != android.content.res.Configuration.KEYBOARD_NOKEYS && it.hardKeyboardHidden == android.content.res.Configuration.HARDKEYBOARDHIDDEN_NO }` (add `LocalConfiguration` import in file style).
  - `val enterSend: () -> Unit = { if (!stopping && state.canSend) { app.ocmobile.data.Haptics.send(); onSend() } }` — match the send buttons' haptics call exactly as written in this file.
  - `val enterKeyModifier = Modifier.onPreviewKeyEvent { event -> if (event.type == KeyEventType.KeyDown && (event.key == Key.Enter || event.key == Key.NumPadEnter) && enterShouldSend(enterMode, hasPhysical, event.isShiftPressed)) { if (!skillsPopupOpen) enterSend(); true } else false }` where `skillsPopupOpen` is the exact popup-visibility state found in Step 1 (if none exists, omit that check and note it in the report). Imports: `androidx.compose.ui.input.key.Key`, `KeyEventType`, `isShiftPressed`, `onPreviewKeyEvent`.
- [ ] **Step 3: Apply to all three fields, outermost.** Chain `enterKeyModifier` FIRST in each `BasicTextField` modifier (cloud field: prepend before its existing chain; compact/classic: `Modifier.then(enterKeyModifier).fillMaxWidth()` equivalent preserving existing modifiers). Add to all three calls: `keyboardOptions = if (enterMode == EnterKeyMode.Always) KeyboardOptions(imeAction = ImeAction.Send) else KeyboardOptions.Default` and `keyboardActions = if (enterMode == EnterKeyMode.Always) KeyboardActions(onSend = { enterSend() }) else KeyboardActions.Default`. Imports: `androidx.compose.foundation.text.KeyboardActions`, `KeyboardOptions`, `androidx.compose.ui.text.input.ImeAction`.
- [ ] **Step 4: Run** full unit tests + `:app:assembleDebug`. Verify PASS.
- [ ] **Step 5: Commit** `feat(composer): Enter sends on physical keyboard by default`.

### Task 4: Final verification and push

- [ ] **Step 1:** `JAVA_HOME=$HOME/development/jdk21 ./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug` — all green.
- [ ] **Step 2:** `git push -u origin fix/enter-key-physical-send`.
- [ ] **Step 3:** Report manual tablet checks (no tablet attached here): physical Enter sends, Shift+Enter adds a line, soft enter adds a line in default mode, setting changes persist across relaunch, Enter during a running task never stops it.
