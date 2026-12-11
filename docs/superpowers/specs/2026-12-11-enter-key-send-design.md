# Enter-key send for physical keyboards — Design

Date: 2026-12-11
Repo: fork `fikriardyant/cl0udly-mobile`, branch `fix/enter-key-physical-send` (based on `fix/issues-25-26-27-server-state-sidebar`)
Requester proposal, approved 2026-12-11: default physical-keyboard behaviour
(Enter sends, Shift+Enter adds a line), exposed as a Settings choice.

## Intent

On a tablet with a physical keyboard, pressing Enter in the chat composer adds
a new paragraph. Desktop convention is Enter = send, Shift+Enter = new line.
The requester works on a tablet with a keyboard and expects that convention.

## Current behaviour (verified in code)

- Chat composer has three `BasicTextField` variants in
  `ui/components/Composer.kt`: cloud morph (~line 292, maxLines 6), compact
  (~line 315, maxLines 6), classic (~line 341, maxLines 8).
- No `onPreviewKeyEvent`, `onKeyEvent`, `KeyboardOptions`, or `KeyboardActions`
  anywhere in the composer. Enter therefore inserts a newline by default.
- Sending happens only via the send button (`onSend`); the button also stops
  a running task when stopping and text is empty.

## Goals

1. Default: with a physical keyboard attached, Enter sends the message and
   Shift+Enter adds a new line. Soft keyboard behaviour is unchanged.
2. Settings exposes an `Enter key` choice with three modes (below).
3. Safety: Enter sends only when text is ready. Enter never stops a task.

## Non-goals

- No Ctrl+Enter binding.
- No change to search, settings, or other text fields. Scope is the chat
  composer only.
- No change to soft keyboard behaviour in the default mode.

## Approaches considered

A. Physical-keyboard detection only, no setting. (Rejected by requester.)
   Simple, but users who dislike Enter-to-send cannot opt out.

B. Hybrid (chosen). Default mode is physical-keyboard Enter-to-send. A
   Settings picker also offers always-send and always-new-line. Covers the
   requester's tablet habit and every other preference.

C. Enter always sends for every keyboard. (Rejected.)
   Soft keyboard users lose new lines; soft keyboards have no Shift+Enter.

## Design

### Setting

- New Settings row `Enter key` in the main Settings `App` group, using the
  same picker pattern as the `Language` row.
- Modes (string pref `enter_key_mode`, default `physical`):
  - `physical` — "Send on physical keyboard" (default)
  - `always` — "Always send"
  - `never` — "Always new line" (today's behaviour everywhere)

### Decision logic (pure, unit-tested)

```kotlin
enum class EnterKeyMode { Physical, Always, Never }

fun enterShouldSend(mode: EnterKeyMode, hasPhysicalKeyboard: Boolean, shiftPressed: Boolean): Boolean =
    !shiftPressed && when (mode) {
        EnterKeyMode.Always -> true
        EnterKeyMode.Physical -> hasPhysicalKeyboard
        EnterKeyMode.Never -> false
    }
```

Lives in a new Android-free file `ui/EnterKeyMode.kt` so plain JUnit tests
load it without Robolectric.

### Composer wiring

- Physical keyboard detection:
  `LocalConfiguration.current.keyboard != KEYBOARD_NOKEYS &&
   hardKeyboardHidden == HARDKEYBOARDHIDDEN_NO`.
- One shared `Modifier.onPreviewKeyEvent` handler for all three composer
  fields: on KeyDown of Enter or NumpadEnter, if `enterShouldSend(...)` is
  true, consume the event; call the send action only when text is ready
  (`state.canSend`) and the composer is not in stopping state. When stopping,
  consume without action (never stop a task via Enter).
- If the skill-suggestion popup is open, Enter must not send the raw text.
  The implementer checks the popup state in Composer and consumes without
  sending (or lets the existing tap-to-select flow own Enter); the chosen
  branch is recorded in the plan.
- `Always` mode only: set `KeyboardOptions(imeAction = ImeAction.Send)` and
  `KeyboardActions(onSend = ...)` on the three fields so the soft keyboard
  enter button also sends. Other modes keep default keyboard options.

### i18n

New literals with ru/pt rows:
- `Enter key` → RU `Клавиша Enter` / PT `Tecla Enter`
- `Send on physical keyboard` → RU `Отправлять с физической клавиатуры` / PT `Enviar no teclado físico`
- `Always send` → RU `Всегда отправлять` / PT `Enviar sempre`
- `Always new line` → RU `Всегда новая строка` / PT `Nova linha sempre`

## Verification

- Unit tests for every decision row (mode × physical × shift).
- Full unit suite + `:app:assembleDebug` green per task.
- Manual checks for the requester (no tablet attached here): Enter sends and
  Shift+Enter adds a line with the tablet keyboard; soft keyboard enter adds
  a line in default mode; setting switches change behaviour on relaunch.
