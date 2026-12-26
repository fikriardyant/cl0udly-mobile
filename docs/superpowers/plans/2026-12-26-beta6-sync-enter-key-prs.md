# Beta-6 Sync and Enter-Key PRs Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Sync the fork `main` to `v0.0.4-beta-6` and submit two small upstream PRs for the Enter-key setting in Layout and Enter-to-send in question cards.

**Architecture:** Fork `main` becomes the `v0.0.4-beta-6` tag plus the fork-only release signing commit. Each PR branch starts from the same tag and contains one focused change, with no fork signing config and no repo docs. The old `origin/main` is archived on a backup branch and the folder branch stays as an archive.

**Tech Stack:** Git, GitHub CLI, Kotlin, Jetpack Compose, JUnit 4, Robolectric 4.17, Gradle.

**Spec:** `docs/superpowers/specs/2026-12-26-beta6-sync-enter-key-prs-design.md`

## Global Constraints

- Do not submit folder features in either PR.
- Do not submit fork signing config or `docs/` commits in either PR.
- Do not change app version or release notes.
- Do not add AI or assistant attribution to commits; commit as Fikri.
- Each PR branch passes the full `./gradlew :app:testDebugUnitTest` before push.

---

### Task 1: Sync Fork Main to Beta-6

**Files:**
- Create: `docs/superpowers/specs/2026-12-26-beta6-sync-enter-key-prs-design.md`
- Create: `docs/superpowers/plans/2026-12-26-beta6-sync-enter-key-prs.md`
- Modify: `app/build.gradle.kts` (signing config only)
- Modify: `.gitignore` (`keystore.properties`)

**Interfaces:**
- Consumes: tag `v0.0.4-beta-6` (`cc09ff9`), signing commit `9ee0666`, old fork `main` (`9ee0666`).
- Produces: new `origin/main` based on `v0.0.4-beta-6` plus signing config.

- [x] **Step 1: Archive old fork main**

```bash
git branch backup/fork-main-2026-12-24 9ee0666
git push origin backup/fork-main-2026-12-24
```

Expected: remote branch `backup/fork-main-2026-12-24` exists at `9ee0666`.

- [x] **Step 2: Reset local main to beta-6 and add signing config**

```bash
git switch -C main v0.0.4-beta-6
git cherry-pick 9ee0666
```

Expected: `main` has `v0.0.4-beta-6` as parent of `Add release signing config`.

- [ ] **Step 3: Commit design and plan docs on fork main**

```bash
git add docs/superpowers/specs/2026-12-26-beta6-sync-enter-key-prs-design.md docs/superpowers/plans/2026-12-26-beta6-sync-enter-key-prs.md
git commit -m "Add plan for beta-6 sync and Enter key PRs"
```

- [ ] **Step 4: Force-push fork main safely**

```bash
git push --force-with-lease=main:9ee0666 origin main
```

Expected: `origin/main` points to the new docs commit whose ancestors include `v0.0.4-beta-6` and signing config.

---

### Task 2: PR 1 - Move Enter Key Setting into Layout

**Files:**
- Modify: `app/src/main/java/app/ocmobile/data/AppControl.kt`
- Modify: `app/src/main/java/app/ocmobile/ui/screens/LayoutScreen.kt`
- Modify: `app/src/main/java/app/ocmobile/ui/screens/SettingsScreen.kt`
- Modify: `app/src/main/java/app/ocmobile/ui/screens/SettingsSearch.kt`
- Modify: `app/src/main/java/app/ocmobile/ui/components/Composer.kt`
- Modify: `app/src/main/java/app/ocmobile/ui/components/WhatsNewPage.kt`
- Modify: `app/src/main/assets/i18n/id.tsv`, `pt.tsv`, `ru.tsv`, `zh.tsv`
- Test: `app/src/test/java/app/ocmobile/AppControlTest.kt`
- Branch: `feat/enter-key-in-layout` from `v0.0.4-beta-6`

**Interfaces:**
- Consumes: `EnterKeyMode`, `enterKeyModeFromPref`, `prefValue`, `PickerFrame`, `PickRow`, `AppControl`, `spots`.
- Produces: `enter_key` setting with place `Layout`; copy pointing to `Settings → Appearance → Layout`.

- [ ] **Step 1: Create branch from beta-6**

```bash
git switch -c feat/enter-key-in-layout v0.0.4-beta-6
```

- [ ] **Step 2: Apply the failing test from the old commit**

```bash
git show 8b583a6 -- app/src/test/java/app/ocmobile/AppControlTest.kt | git apply
./gradlew :app:testDebugUnitTest --tests app.ocmobile.AppControlTest
```

Expected: FAIL because `enter_key` still has place `Settings`.

- [ ] **Step 3: Apply the implementation from the old commit**

```bash
git show 8b583a6 -- app/src/main | git apply
```

- [ ] **Step 4: Update the Enter-key copy and translations**

Change these exact lines:

- `Composer.kt`:
  `// Enter sends on a physical keyboard by default (Settings → Layout → Enter key). Enter never stops a running task.`
- `WhatsNewPage.kt`:
  `Feature(Ic.ArrowUp, "Enter sends", "With a keyboard connected. Enter key in Settings → Appearance → Layout changes it"),`
- `i18n/id.tsv`:
  `With a keyboard connected. Enter key in Settings → Appearance → Layout changes it	Saat keyboard terhubung. Tombol Enter di Pengaturan → Tampilan → Tata letak mengubahnya`
- `i18n/pt.tsv`:
  `With a keyboard connected. Enter key in Settings → Appearance → Layout changes it	Com um teclado conectado. A Tecla Enter em Configurações → Aparência → Layout muda isso`
- `i18n/ru.tsv`:
  `With a keyboard connected. Enter key in Settings → Appearance → Layout changes it	Когда подключена клавиатура. Меняется в «Настройки» → «Внешний вид» → «Раскладка», «Клавиша Enter»`
- `i18n/zh.tsv`:
  `With a keyboard connected. Enter key in Settings → Appearance → Layout changes it	连接键盘时生效。可在“设置 → 外观 → 布局”中更改“Enter 键”`

- [ ] **Step 5: Run AppControlTest and the full unit suite**

```bash
./gradlew :app:testDebugUnitTest --tests app.ocmobile.AppControlTest
./gradlew :app:testDebugUnitTest
```

Expected: PASS.

- [ ] **Step 6: Commit the single PR change**

```bash
git add -A
git commit -m "Move the Enter key setting into Layout"
```

---

### Task 3: PR 2 - Enter Sends in Question Cards

**Files:**
- Modify: `app/src/main/java/app/ocmobile/ui/screens/Messages.kt`
- Test: `app/src/test/java/app/ocmobile/ui/QuestionPanelTest.kt` (create)
- Branch: `fix/enter-key-question-cards` from `v0.0.4-beta-6`

**Interfaces:**
- Consumes: `QuestionPanel(q: QuestionReq, directory: String?)`, `QuestionReq`, `QuestionItem`, `EnterKeyMode`, `enterKeyModeFromPref`, `enterShouldSend`, `Graph.prefs`.
- Produces: `QuestionPanel` sends/advances on Enter according to `enterKeyModeValue`, and `ImeAction.Send` when mode is `Always`.

- [ ] **Step 1: Create branch from beta-6**

```bash
git switch -c fix/enter-key-question-cards v0.0.4-beta-6
```

- [ ] **Step 2: Write the failing test**

Create `app/src/test/java/app/ocmobile/ui/QuestionPanelTest.kt`:

```kotlin
package app.ocmobile.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.assertDoesNotExist
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import app.ocmobile.Graph
import app.ocmobile.api.QuestionItem
import app.ocmobile.api.QuestionReq
import app.ocmobile.data.Devices
import app.ocmobile.data.I18n
import app.ocmobile.data.Prefs
import app.ocmobile.runtime.RuntimePaths
import app.ocmobile.ui.screens.QuestionPanel
import app.ocmobile.ui.theme.OcTheme
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class QuestionPanelTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val question = QuestionReq(
        id = "q1",
        sessionID = "s1",
        questions = listOf(
            QuestionItem(question = "First question", header = "", options = emptyList(), multiple = false, custom = true),
            QuestionItem(question = "Second question", header = "", options = emptyList(), multiple = false, custom = true),
        ),
    )

    @Before fun wire() {
        val a = compose.activity.application
        a.applicationInfo.nativeLibraryDir = a.filesDir.absolutePath
        Graph.app = a
        Graph.prefs = Prefs(a).apply { colorMode = "dark" }
        Graph.paths = RuntimePaths(a)
        Graph.devices = Devices(Graph.prefs)
        I18n.lang = "en"
    }

    @After fun back() { I18n.lang = "system" }

    private fun typeAndPressEnter(text: String) {
        compose.onNode(hasSetTextAction()).performClick()
        compose.onNode(hasSetTextAction()).performTextInput(text)
        compose.onNode(hasSetTextAction()).performKeyInput { pressKey(Key.Enter) }
        compose.waitForIdle()
    }

    @Test fun alwaysModeSendsOnEnter() {
        Graph.prefs.enterKeyModeValue = "always"
        compose.setContent { OcTheme { QuestionPanel(question, null) } }
        compose.waitForIdle()
        typeAndPressEnter("hello")
        compose.onNodeWithText("Second question").assertExists()
    }

    @Test fun neverModeDoesNotSendOnEnter() {
        Graph.prefs.enterKeyModeValue = "never"
        compose.setContent { OcTheme { QuestionPanel(question, null) } }
        compose.waitForIdle()
        typeAndPressEnter("hello")
        compose.onNodeWithText("Second question").assertDoesNotExist()
    }
}
```

- [ ] **Step 3: Run the test to confirm failure**

```bash
./gradlew :app:testDebugUnitTest --tests app.ocmobile.ui.QuestionPanelTest
```

Expected: `alwaysModeSendsOnEnter` fails because Enter does nothing.

- [ ] **Step 4: Apply only the Messages.kt change from old commit**

```bash
git show 6344370 -- app/src/main/java/app/ocmobile/ui/screens/Messages.kt | git apply
```

If context differs on beta-6, resolve only in `QuestionPanel` using the same imports and code from the old commit.

- [ ] **Step 5: Run the test and the full unit suite**

```bash
./gradlew :app:testDebugUnitTest --tests app.ocmobile.ui.QuestionPanelTest
./gradlew :app:testDebugUnitTest
```

Expected: PASS.

- [ ] **Step 6: Commit the single PR change**

```bash
git add -A
git commit -m "Let Enter send answers in question cards"
```

---

### Task 4: Push Branches and Open Two Pull Requests

**Files:** none.

**Interfaces:**
- Consumes: verified branches `feat/enter-key-in-layout` and `fix/enter-key-question-cards`.
- Produces: two upstream PRs against `mistqkw/cl0udly-mobile:main`.

- [ ] **Step 1: Push both branches to fork**

```bash
git push origin feat/enter-key-in-layout fix/enter-key-question-cards
```

- [ ] **Step 2: Open PR 1**

```bash
gh pr create --repo mistqkw/cl0udly-mobile --base main --head fikriardyant:feat/enter-key-in-layout \
  --title "Move the Enter key setting into Layout" \
  --body "Moves the Enter key setting from Settings to Settings -> Appearance -> Layout. Updates the related hint text and translations. Unit tests pass with ./gradlew :app:testDebugUnitTest."
```

- [ ] **Step 3: Open PR 2**

```bash
gh pr create --repo mistqkw/cl0udly-mobile --base main --head fikriardyant:fix/enter-key-question-cards \
  --title "Let Enter send answers in question cards" \
  --body "Enter in the question card's answer field now follows the Enter key setting: Always sends, Physical sends with a hardware keyboard, Shift+Enter adds a line, Never keeps a new line. Adds a Robolectric test for the panel. Unit tests pass with ./gradlew :app:testDebugUnitTest."
```
