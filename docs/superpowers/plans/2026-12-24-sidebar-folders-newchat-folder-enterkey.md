# Sidebar Folders, New Chat Folder, Enter Key in Layout Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make "By folder" drawer groups collapsible with real folder headers, let a long-press on New chat pick a project folder while folder-chat sessions behave as normal chats and show a folder badge in the chat top bar, and move the Enter-key setting into Settings → Appearance → Layout.

**Architecture:** Pure grouping/filter helpers live in `data/ChatFolders.kt` and are unit-tested without Android. Persistence goes through existing state-backed `Prefs` string fields. Folder chats are an id set in `Prefs` consumed by `ChatHub` filters, `ChatKind`, and `Session.displayTitle`. A small in-memory `NewChatTarget` state carries the pending folder from the picker to Home. The Enter-key move is UI relocation plus `AppControl`/`SettingsSearch` metadata.

**Tech Stack:** Kotlin, Jetpack Compose Material 3, SharedPreferences (`Prefs`), JUnit 4, Robolectric 4.17, Compose UI test, Gradle.

**Spec:** `docs/superpowers/specs/2026-12-24-sidebar-folders-newchat-folder-enterkey.md`

## Global Constraints

- Do not revert or rewrite the existing uncommitted baseline work (release signing config in `app/build.gradle.kts`, `.gitignore`, `ChatHub.folderOnly`, `Messages.kt` enter-key fixes); it is committed as the starting point before tasks run.
- No new dependencies. Follow existing Compose/Kotlin style in each file.
- Keep `versionName` `"0.0.4 beta-3"`, `applicationId` `"app.ocmobile"`, and signing config unchanged.
- Never add AI/assistant attribution to commits; commit as the user.
- Run `./gradlew :app:testDebugUnitTest` after every task; it must pass.
- Do not change other grouping modes (By day, By state, No groups), service chats (`BugReport.CHAT_DIR`, `LangMaker.DIR`), or `ui/EnterKeyMode.kt` behavior.
- All commits on the working branch only; do not push.

## Review Focus

- Duplicate folder basenames, trailing slashes, blank directory, and `CHAT_DIR` fold into the right groups, keep stable identity for collapsed state, and never render stale/duplicate rows — a person with `/root/work/a/app` and `/root/work/b/app` expects two distinct folders with distinct headers and independent fold state.
- A folder chat created from the pending target must never appear in the Code tab, never receive a `/root/chats/<id>` workspace, keep default title "New chat", and have `Talk` kind after the app restarts — a person sending "hello" into a chosen folder expects a normal chat listed under Chats/By folder and opening without a code workspace.
- Long-press works on every New chat control (default drawer, Claude/cloud circle, Kimi circle buttons, AlmostDrawer button, Recents `New session` pill, Chat menu `New chat` tile); plain tap clears any pending target; the Home chip clears it; a failed `createSession` keeps the target; non-code send uses the target while code/remote paths keep prior behavior.
- The chat top bar badge appears only for real project directories (not `CHAT_DIR`, `BugReport.CHAT_DIR`, `LangMaker.DIR`, blank), is display-only, updates when `chat.directory` arrives, and does not squeeze the model pill to zero on narrow widths.
- The Enter-key setting works from Layout (same pref values, picker and note), is gone from Settings → App, and `AppControl`/`SettingsSearch` point to `Layout` with search words moved — searching "enter key" or Russian keywords must still find it, and no other settings/spots regress.

---

### Task 1: Folder grouping, folder headers, and collapsed persistence

**Files:**
- Create: `app/src/main/java/app/ocmobile/data/ChatFolders.kt`
- Modify: `app/src/main/java/app/ocmobile/data/Prefs.kt`
- Modify: `app/src/main/java/app/ocmobile/ui/screens/DrawerContent.kt`
- Modify: `app/src/main/java/app/ocmobile/ui/screens/AlmostDrawer.kt`
- Test: `app/src/test/java/app/ocmobile/ChatFoldersTest.kt` (create)
- Test: `app/src/test/java/app/ocmobile/PrefsFoldersTest.kt` (create)

**Interfaces:**
- Consumes: `app.ocmobile.api.Session`, `app.ocmobile.data.CHAT_DIR`, existing `Prefs` `str` helper.
- Produces:
  - `data class ChatGroup(val key: String, val label: String, val sessions: List<Session>, val folder: Boolean = false)` in `app.ocmobile.data`
  - `const val CHATS_FOLDER_KEY = "chats"`
  - `fun folderGroupKey(directory: String?): String`
  - `fun folderGroups(list: List<Session>): List<ChatGroup>`
  - `fun folderBadgeName(directory: String?): String?` (used by Task 3/4)
  - `fun isFolderCollapsed(value: String, key: String): Boolean`
  - `fun toggleFolderCollapsed(value: String, key: String): String`
  - `Prefs.drawerCollapsedFolders: String` (key `drawer_collapsed_folders`), `Prefs.folderCollapsed(key: String): Boolean`, `Prefs.toggleFolder(key: String)`
  - `listGroups(...)` in `DrawerContent.kt` now returns `List<ChatGroup>` (same parameters); drawer calls consume `g.key`, `g.label`, `g.sessions`, `g.folder`.

- [ ] **Step 1: Write failing pure tests for grouping helpers.** Create `ChatFoldersTest.kt` (plain JUnit, package `app.ocmobile`) with `Session` fixtures:
  - `duplicateBasenamesStaySeparate`: sessions in `/root/work/alpha/app` and `/root/work/beta/app` produce two groups with keys `/root/work/alpha/app` and `/root/work/beta/app`, distinct labels both containing `app` (and distinguishable, e.g. `work/alpha/app` / `work/beta/app`), each with its own sessions.
  - `chatsGroupMergesBlankAndChatDir`: blank directory and `CHAT_DIR` sessions collapse into one group with key `chats`, label `Chats`, `folder == true`, first in the list.
  - `nonDuplicateFoldersUseLastSegment`: `/root/work/Proyek/` label is `Proyek`, group sorted after Chats and alphabetically by full path.
  - `badgeNameHidesServiceAndChatDirs`: `folderBadgeName(CHAT_DIR)`, `folderBadgeName(BugReport.CHAT_DIR)`, `folderBadgeName(LangMaker.DIR)`, `folderBadgeName("")`, `folderBadgeName(null)` are null; `folderBadgeName("/root/work/Proyek/") == "Proyek"`.
  - `collapseTokensRoundTripAndAreLineSeparated`: `isFolderCollapsed("", "/root/work/a")` false; `toggleFolderCollapsed("", "/root/work/a")` gives a line containing `/root/work/a`; toggling again returns to not collapsed; two keys persist independently.
- [ ] **Step 2: Run the test to confirm failure:** `./gradlew :app:testDebugUnitTest --tests app.ocmobile.ChatFoldersTest` (fails to compile / missing helpers).
- [ ] **Step 3: Implement `ChatFolders.kt`.** Normalize directory with `trimEnd('/')`; blank or `CHAT_DIR` -> key `chats`. Non-chat key = normalized path. Label = basename; for basenames shared by two or more non-chat keys use `key.removePrefix("/root/")`; if still duplicated use full key. Order: Chats first, then non-chat keys sorted by `lowercase()`. `folderBadgeName` returns null for blank/`CHAT_DIR`/`BugReport.CHAT_DIR`/`LangMaker.DIR`, else basename (fallback full path). `folderGroups` attaches `folder = true` to every group.
- [ ] **Step 4: Add collapse state to `Prefs.kt`.** Add `var drawerCollapsedFolders by str("drawer_collapsed_folders", "")`, plus `fun folderCollapsed(key: String) = isFolderCollapsed(drawerCollapsedFolders, key)` and `fun toggleFolder(key: String) { drawerCollapsedFolders = toggleFolderCollapsed(drawerCollapsedFolders, key) }`.
- [ ] **Step 5: Write `PrefsFoldersTest.kt`.** Robolectric (`@RunWith(RobolectricTestRunner::class)`, `@Config(sdk = [34], application = android.app.Application::class)`), clear `"oc"` SharedPreferences in `@Before`. Test toggling `/root/work/app` persists across two `Prefs` instances, a second folder toggles independently, and toggling off persists.
- [ ] **Step 6: Run ChatFoldersTest and PrefsFoldersTest; make them pass.**
- [ ] **Step 7: Update `listGroups` in `DrawerContent.kt`.** Keep the signature; change return type to `List<ChatGroup>`. `"folder"` -> `folderGroups(list)`. `"status"` -> map existing pairs to `ChatGroup(label, label, sessions)`. `else` -> map `dayGroups(list)` similarly. `folder = false` for non-folder groups and `folder = true` only for folder mode.
- [ ] **Step 8: Render collapsible folder headers in `DrawerContent.kt`.**
  - In the `prefs.group() != "none"` LazyColumn branch, iterate `listGroups(...).forEach { g -> ... }`.
  - Header item key `"h" + g.key`: if `g.folder`, render a new private `@Composable FolderHeader(label, count, collapsed, onToggle, modifier)`; otherwise keep existing `Txt(g.label, Modifier.padding(start = 24.dp, top = 14.dp, bottom = 6.dp), size = 13.sp, color = c.textDim)`.
  - `FolderHeader`: outer padding `horizontal = 12.dp, vertical = 4.dp`; Row height `38.dp`, full width, `clip(RoundedCornerShape(12.dp))`, background `c.surfaceHigh.copy(alpha = 0.55f)`, `.tap(scale = 0.98f, onClick = onToggle).padding(horizontal = 10.dp)`; contents: `Ico(Ic.Folder, tint = c.textDim, size = 16.dp)`, 8 dp spacer, label `Txt` weight 1f `13.sp` `c.text` Medium single-line ellipsis, count `Txt("$count", size = 12.sp, color = c.textDim)`, 4 dp spacer, chevron `Ico(Ic.ChevronDown, tint = c.textDim, size = 15.dp)` rotated `-90f` in `graphicsLayer` when collapsed.
  - Read `val folded = prefs.folderCollapsed(g.key)`; when `g.folder && folded`, do not emit the `items(g.sessions, ...)` rows. Rows keep key `"r" + id` and `SessionRow(...)`.
  - Add missing imports (`RoundedCornerShape`, `graphicsLayer`, `TextOverflow`, `FontWeight`, `Alignment`, `Ico`, `Ic`, `ChatGroup`, `folderGroups`/`folderList` helpers as needed).
- [ ] **Step 9: Render the same folding in `AlmostDrawer.kt`.** In the groups branch, maintain a running `slot` starting at `after`. For each group compute `val headIndex = slot++` before `item(key = "h" + g.key)`; for folder groups render an Almost-style `FolderHeader` (rounded bordered surface, folder icon, label, count, rotating chevron, `.tap(onClick = { prefs.toggleFolder(g.key) })`, wrapped `Modifier.rise(headIndex, shown)`); for others keep `Label(g.label, Modifier.rise(headIndex, shown))`. If not folded, emit `itemsIndexed(g.sessions, ...)` using `val start = slot` and `Modifier.rise(start + k, shown)`, then `slot += g.sessions.size`. Add missing imports.
- [ ] **Step 10: Run full unit tests and commit.**
  - `./gradlew :app:testDebugUnitTest`
  - Commit message: `Make folder groups in the side menu collapsible`

---

### Task 2: Folder-chat identity (normal chat everywhere, excluded from Code tab)

**Files:**
- Modify: `app/src/main/java/app/ocmobile/data/Prefs.kt`
- Modify: `app/src/main/java/app/ocmobile/data/ChatHub.kt`
- Modify: `app/src/main/java/app/ocmobile/data/ChatKind.kt`
- Modify: `app/src/main/java/app/ocmobile/api/Models.kt`
- Modify: `app/src/main/java/app/ocmobile/data/Reflect.kt`
- Modify: `app/src/main/java/app/ocmobile/ui/screens/ChatScreen.kt`
- Test: `app/src/test/java/app/ocmobile/FolderChatIdentityTest.kt` (create)

**Interfaces:**
- Consumes: `Prefs` state-backed `str`; `ChatHub.isChat`, `chatsOnly`, `folderOnly`, `codeOnly`, `workspace`; `ChatKind.of`; `Session.displayTitle`.
- Produces: `Prefs.folderChatIds: String` (key `folder_chat_ids`), `Prefs.isFolderChat(id: String): Boolean`, `Prefs.markFolderChat(id: String)`.

- [ ] **Step 1: Add failing tests in `FolderChatIdentityTest.kt`.** Robolectric plain test (no Compose rule needed) with `@RunWith(RobolectricTestRunner::class)` and `@Config(sdk = [34], application = android.app.Application::class)`. In `@Before`: clear `"oc"` prefs; wire the same way `TopBarShotsTest.wire()` does:
  ```kotlin
  val a = RuntimeEnvironment.getApplication()
  a.applicationInfo.nativeLibraryDir = a.filesDir.absolutePath
  val prefs = Prefs(a).apply { colorMode = "dark" }
  Graph.app = a
  Graph.prefs = prefs
  Graph.paths = RuntimePaths(a)
  Graph.devices = Devices(prefs)
  Graph.api = OpenCodeApi(prefs)
  Graph.runtime = RuntimeController(a, Graph.paths, prefs, Graph.api)
  Graph.events = EventHub(Graph.api, Graph.runtime)
  Graph.chats = ChatHub(Graph.api, Graph.events, prefs)
  Graph.catalog = Catalog(Graph.api, prefs, Graph.events)
  Graph.usage = UsageTracker(a, Graph.api, prefs, Graph.events)
  I18n.lang = "en"
  ```
  Build `Session(id = "fc1", title = "New session - 2026-12-24T10:00:00.000Z", directory = "/root/work/Proyek")` and a regular chat in `CHAT_DIR`.
  - Without marking, folder-dir session is not `isChat`, not in `chatsOnly`, and is in `codeOnly`.
  - After `prefs.markFolderChat("fc1")`: `isChat` true; `chatsOnly(listOf(folderChat))` contains it; `folderOnly` contains it; `codeOnly(listOf(folderChat))` is empty; `ChatKind.of(folderChat) == ChatKind.Talk`; `folderChat.displayTitle == "New chat"`.
  - `markFolderChat` twice does not duplicate the id in `prefs.folderChatIds`; a new `Prefs(app)` still reports `isFolderChat("fc1")`.
  - A default-titled chat in an ordinary project directory that is NOT remembered still reads `"New session"`.
- [ ] **Step 2: Run test to confirm failure:** `./gradlew :app:testDebugUnitTest --tests app.ocmobile.FolderChatIdentityTest`.
- [ ] **Step 3: Implement Prefs helpers.** Store ids newline-separated in `folder_chat_ids`; `isFolderChat` checks non-blank trimmed id membership; `markFolderChat` appends only when absent.
- [ ] **Step 4: Update `ChatHub.kt`.**
  - `isChat(s) = s.directory.trimEnd('/') == CHAT_DIR || prefs.isFolderChat(s.id)`.
  - `folderOnly` already includes `isChat`; leave behavior, no service change.
  - `codeOnly` add `&& !prefs.isFolderChat(s.id)` before the `(!isChat(s) || ChatKind.of(s) == ChatKind.Code)` clause.
  - `workspace(id)`: after fetching `s`, return null unless `s.directory.trimEnd('/') == CHAT_DIR` (replace `if (!isChat(s)) return null`), so folder chats never get `/root/chats/<id>`.
- [ ] **Step 5: Update `ChatKind.of(s)`** so a remembered folder chat returns `ChatKind.Talk` before the directory check; guard `Graph.prefs` with `runCatching { Graph.prefs.isFolderChat(s.id) }.getOrDefault(false)` so previews without Graph wiring stay safe.
- [ ] **Step 6: Update `Session.displayTitle` in `api/Models.kt`.** If `isDefaultTitle`, return `I18n.t("New chat")` when `directory == CHAT_DIR` or `runCatching { Graph.prefs.isFolderChat(id) }.getOrDefault(false)`; otherwise keep `"New session"`. (Use `false`, not `true`: only remembered ids and `CHAT_DIR` chats read "New chat".)
- [ ] **Step 7: Update code-only directory checks.**
  - `ChatScreen.kt` composer chips condition: do not show `ComposerChips` when `Graph.prefs.isFolderChat(id)` (keep the existing `dir.trimEnd('/') != CHAT_DIR` check for code chats).
  - `Reflect.kt` project stats filter: exclude ids where `runCatching { Graph.prefs.isFolderChat(it.id) }.getOrDefault(false)` while keeping the existing non-blank and `!= CHAT_DIR` conditions.
- [ ] **Step 8: Run full unit tests and commit.**
  - `./gradlew :app:testDebugUnitTest`
  - Commit message: `Treat chats created in a folder as normal chats`

---

### Task 3: New chat folder picker, long-press wiring, pending chip on Home

**Files:**
- Create: `app/src/main/java/app/ocmobile/data/NewChatTarget.kt`
- Modify: `app/src/main/java/app/ocmobile/data/ChatFolders.kt`
- Modify: `app/src/main/java/app/ocmobile/ui/screens/ProjectsScreen.kt`
- Modify: `app/src/main/java/app/ocmobile/ui/components/Components.kt` (`Pill` long-press)
- Modify: `app/src/main/java/app/ocmobile/ui/components/KimiUi.kt` (`KimiCircleBtn` long-press)
- Modify: `app/src/main/java/app/ocmobile/ui/screens/DrawerContent.kt`
- Modify: `app/src/main/java/app/ocmobile/ui/screens/AlmostDrawer.kt`
- Modify: `app/src/main/java/app/ocmobile/ui/screens/RecentsScreen.kt`
- Modify: `app/src/main/java/app/ocmobile/ui/screens/ChatScreen.kt`
- Modify: `app/src/main/java/app/ocmobile/ui/screens/HomeScreen.kt`
- Test: `app/src/test/java/app/ocmobile/ChatFoldersTest.kt` (extend)

**Interfaces:**
- Consumes: `knownProjects()`, `NewProjectDialog`, `ChoiceRow`, `OcSheet`, `folderBadgeName`, `Prefs.markFolderChat`, `Route.Home`, `CHAT_DIR`, `BugReport.CHAT_DIR`, `LangMaker.DIR`.
- Produces:
  - `object NewChatTarget { var folder: String?; fun set(folder: String?) }` (in-memory Compose state; `set` trims trailing `/`, blank -> null)
  - `fun newChatProjects(projects: List<Pair<String, Int>>): List<Pair<String, Int>>` in `ChatFolders.kt`
  - `@Composable fun NewChatFolderPicker(onDismiss: () -> Unit, onPick: (String?) -> Unit)` in `ProjectsScreen.kt`
  - `Pill(..., onLongClick: (() -> Unit)? = null)`, `KimiCircleBtn(..., onLongClick: (() -> Unit)? = null)`

- [ ] **Step 1: Add failing tests.** In `ChatFoldersTest.kt`:
  - `newChatProjectsDropsServiceAndChatDirs`: input pairs for `CHAT_DIR`, `BugReport.CHAT_DIR`, `LangMaker.DIR`, blank, a valid `/root/work/Proyek`, and a duplicate `/root/work/Proyek/` -> only the valid project remains, with trailing slash trimmed and no duplicate; counts preserved.
  - `newChatTargetTrimsAndClears`: `NewChatTarget.set("/root/work/Proyek///")` -> `folder == "/root/work/Proyek"`; `set(null)` and `set("   ")` -> null.
- [ ] **Step 2: Run test to confirm failure:** `./gradlew :app:testDebugUnitTest --tests app.ocmobile.ChatFoldersTest`.
- [ ] **Step 3: Implement `ChatFolders.newChatProjects`** and `NewChatTarget.kt` (Compose `mutableStateOf`, private set).
- [ ] **Step 4: Add long-press support to shared controls.** In `Components.kt`, add optional `onLongClick: (() -> Unit)? = null` to `Pill` and forward it to the existing `.tap(...)` call. In `KimiUi.kt`, do the same for `KimiCircleBtn`. Verify `tap` keeps haptics (`Gestures.kt` already fires on long press).
- [ ] **Step 5: Build `NewChatFolderPicker` in `ProjectsScreen.kt`.**
  - Use `OcSheet(onDismiss, "New chat in", skipHalf = false)` containing a `LazyColumn(Modifier.fillMaxWidth())`.
  - Row 1: `ChoiceRow("Chats", selected = NewChatTarget.folder == null, onClick = { onPick(null) }, icon = Ic.Chat, subtitle = "A regular chat")`.
  - Project rows: `newChatProjects(knownProjects())`, key `it.first`; each `ChoiceRow(dir.removePrefix("/root/").ifBlank { "/" }, selected = NewChatTarget.folder == dir, onClick = { onPick(dir) }, icon = Ic.Folder, subtitle = "$n sessions")`.
  - Last row: `ChoiceRow("New project…", selected = false, onClick = { create = true }, icon = Ic.Plus)`.
  - When `create` is true show `NewProjectDialog { create = false; onPick(Graph.prefs.currentDir.ifBlank { null }) }` (NewProjectDialog sets `prefs.currentDir` to the new folder and opens/creates it; guard mkdir errors as existing dialog does).
  - Do not dismiss inside the picker; callers set `NewChatTarget` and close/navigate.
- [ ] **Step 6: Wire long-press and plain-tap clearing in every New chat control.**
  - `DrawerContent.kt`: add `var newChatPicker by remember { mutableStateOf(false) }`; local `fun newChat() { NewChatTarget.set(null); go(Route.Home) }` and `fun pickNewChatFolder() { newChatPicker = true }`. Pass these into `DrawerHeader` (add parameters `onNewChat`, `onNewChatLong`) so the non-cloud Kimi header `KimiCircleBtn(Ic.Edit, ...)` gets both callbacks. Bottom Kimi/cloud circle `KimiCircleBtn(Ic.Edit, { newChat() }, size = 52.dp, onLongClick = { pickNewChatFolder() })`; Claude white circle `.tap(onLongClick = { pickNewChatFolder() }) { newChat() }`; default `Pill("New chat", { newChat() }, icon = Ic.Plus, onLongClick = { pickNewChatFolder() })`. Render `if (newChatPicker) NewChatFolderPicker({ newChatPicker = false }) { f -> NewChatTarget.set(f); newChatPicker = false; go(Route.Home) }` inside `DrawerContent` (outside the list/Box so it overlays).
  - `AlmostDrawer.kt`: add `var newChatPicker by remember { mutableStateOf(false) }`; white New chat Row `.tap(onLongClick = { newChatPicker = true }) { NewChatTarget.set(null); go(Route.Home) }`; after the main Box render the same picker with `onPick` setting target, closing, then `go(Route.Home)`.
  - `RecentsScreen.kt`: add picker state; `Pill("New session", { NewChatTarget.set(null); nav.root(Route.Home) }, icon = Ic.Plus, onLongClick = { newChatPicker = true })`; render picker with `onPick` -> set target, close, `nav.root(Route.Home)`.
  - `ChatScreen.kt`: extend private `MenuItem` with `val long: (() -> Unit)? = null`; in `ChatMenu`'s quick tile use `.tap(scale = 0.96f, onLongClick = item.long?.let { long -> { onDismiss(); long() } }) { onDismiss(); item.act() }`. Add `var newChatFolder by remember { mutableStateOf(false) }` alongside `menu`; `MenuItem("New chat", Ic.Plus, group = QUICK, long = { newChatFolder = true }) { NewChatTarget.set(null); nav.root(Route.Home) }`; render `NewChatFolderPicker({ newChatFolder = false }) { f -> NewChatTarget.set(f); newChatFolder = false; nav.root(Route.Home) }` at the screen level when `newChatFolder` is true. Long press closes the popup and opens the picker; plain tap clears target and starts a normal new chat.
- [ ] **Step 7: Home pending chip and send behavior in `HomeScreen.kt`.**
  - In the bottom `Column`, before the code `ComposerChips`, read `val pendingFolder = NewChatTarget.folder`. If `!code && pendingFolder != null`, show a `Box(Modifier.padding(bottom = 6.dp))` with private `@Composable NewChatFolderChip(dir: String)`: a rounded pill (surfaceHigh background, 1 dp border, CircleShape) with `Ic.Folder` 14 dp, text `"New chat in ${folderBadgeName(dir) ?: dir}"` 13 sp textDim single-line, and `Ic.Close` 14 dp, whole pill `.tap(scale = 0.98f) { NewChatTarget.set(null) }`, padding horizontal 12 dp vertical 8 dp.
  - In `onSend`, replace the directory line with:
    ```kotlin
    val pending = NewChatTarget.folder
    val dir = when {
        code -> Graph.prefs.currentDir
        pending != null -> pending
        Graph.devices.isRemote -> Graph.prefs.currentDir
        else -> CHAT_DIR
    }
    ```
  - After `createSession(dir)` succeeds, before `Graph.chats.send`: if `!code && pending != null && dir.trimEnd('/') != CHAT_DIR`, call `Graph.prefs.markFolderChat(s.id)`; if `pending != null`, call `NewChatTarget.set(null)`. Keep ghost/incognito, mkdirs, runtime wait, stall handling unchanged.
- [ ] **Step 8: Run full unit tests and commit.**
  - `./gradlew :app:testDebugUnitTest`
  - Commit message: `Add folder picker for new chats`

---

### Task 4: Display-only folder badge in chat top bar

**Files:**
- Modify: `app/src/main/java/app/ocmobile/data/Chat.kt`
- Create: `app/src/main/java/app/ocmobile/ui/components/ChatFolderBadge.kt`
- Modify: `app/src/main/java/app/ocmobile/ui/screens/ChatScreen.kt`
- Test: `app/src/test/java/app/ocmobile/ui/ChatFolderBadgeTest.kt` (create)

**Interfaces:**
- Consumes: `folderBadgeName(directory)` from Task 1, existing `TopModelPill(state, title)`, `TopBar`.
- Produces: `Chat.directory: String?` as Compose state; `@Composable fun ChatFolderBadge(name: String, modifier: Modifier = Modifier)`.

- [ ] **Step 1: Write a failing UI test.** Create `ChatFolderBadgeTest.kt` in `app.ocmobile.ui`: Robolectric with `@GraphicsMode(GraphicsMode.Mode.NATIVE)`, `@Config(sdk = [34], application = android.app.Application::class)`, `createAndroidComposeRule<ComponentActivity>()`. Wire Graph in `@Before` the same way `TopBarShotsTest.wire()` does (code in Task 2 Step 1). `compose.setContent { OcTheme { ChatFolderBadge("Proyek") } }`; assert `compose.onNodeWithText("Proyek").assertExists()`. Also render `ChatFolderBadge("A-very-long-project-folder-name")` and assert its text node exists. (No click test: the badge has no click action by design; keep it display-only.)
- [ ] **Step 2: Run test to confirm failure:** `./gradlew :app:testDebugUnitTest --tests app.ocmobile.ui.ChatFolderBadgeTest`.
- [ ] **Step 3: Implement `ChatFolderBadge.kt`.**
  - `Row(modifier.clip(CircleShape).background(c.surfaceHigh.copy(alpha = 0.7f)).border(1.dp, c.border, CircleShape).padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically)` with `Ico(Ic.Folder, tint = c.textDim, size = 13.dp)`, 4 dp spacer, `Txt(name, modifier = Modifier.widthIn(max = 96.dp), size = 12.sp, color = c.textDim, maxLines = 1)`. `Txt` already applies ellipsis whenever `maxLines != Int.MAX_VALUE`, so no extra overflow parameter is needed.
- [ ] **Step 4: Make `Chat.directory` observable.** In `Chat.kt` change `var directory: String? = null` to `var directory: String? by mutableStateOf(null)` (imports already support state delegates; add missing).
- [ ] **Step 5: Wire badge in `ChatScreen.kt` top bar.**
  - In the top-bar block compute `val folderName = folderBadgeName(chat.directory)`.
  - Replace the left Row with a layout that lets the pill shrink before the badge:
    ```kotlin
    left = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (incognito) IconBtn(Ic.Close, { nav.pop() }) else MenuBtn(onMenu)
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f, fill = false)) {
                    TopModelPill(state, title = if (Oc.almost) hub.session(id)?.displayTitle?.takeIf { it.isNotBlank() } else null)
                }
                if (folderName != null) {
                    Spacer(Modifier.width(6.dp))
                    ChatFolderBadge(folderName)
                }
            }
        }
    }
    ```
  - Add missing imports (`folderBadgeName`, `ChatFolderBadge`, `Spacer`, `width`, `Alignment`, `Box`, `weight` extension).
  - Ensure badge shows for any real project directory including code sessions and folder chats, and never for `CHAT_DIR`/service dirs (helper handles it). Badge must not have `.clickable`/`.tap`.
- [ ] **Step 6: Run full unit tests and commit.**
  - `./gradlew :app:testDebugUnitTest`
  - Commit message: `Show a folder badge in the chat top bar`

---

### Task 5: Move Enter key from Settings to Layout

**Files:**
- Modify: `app/src/main/java/app/ocmobile/ui/screens/SettingsScreen.kt`
- Modify: `app/src/main/java/app/ocmobile/ui/screens/LayoutScreen.kt`
- Modify: `app/src/main/java/app/ocmobile/data/AppControl.kt`
- Modify: `app/src/main/java/app/ocmobile/ui/screens/SettingsSearch.kt`
- Test: `app/src/test/java/app/ocmobile/AppControlTest.kt`

**Interfaces:**
- Consumes: `enterKeyModeFromPref`, `EnterKeyMode`, `EnterKeyMode.prefValue()`, `prefs.enterKeyModeValue`, `PickerFrame`, `PickRow`, `SettingsRow`.
- Produces: Enter-key UI in Layout Message-field group; `AppControl` `enter_key` setting place `"Layout"`; updated `spots` words.

- [ ] **Step 1: Add failing assertions in `AppControlTest.kt`.**
  ```kotlin
  @Test fun enterKeyLivesInLayout() {
      assertEquals("enter_key", AppControl.setting("Enter key")?.id)
      assertEquals("Layout", AppControl.setting("Enter key")?.place)
      assertEquals("Layout", AppControl.place("Layout"))
      assertTrue("enter key" in spots.first { it.title == "Layout" }.words)
      assertFalse("enter key" in spots.first { it.title == "Settings" }.words)
  }
  ```
- [ ] **Step 2: Run test to confirm failure:** `./gradlew :app:testDebugUnitTest --tests app.ocmobile.AppControlTest`.
- [ ] **Step 3: Move the picker UI from `SettingsScreen.kt` to `LayoutScreen.kt`.**
  - In `SettingsScreen.kt`, delete the Enter-key block (the comment, `enterMode`, `enterModeOpen`, `enterModeName`, the `SettingsRow("Enter key", ...)` and the `PickerFrame("Enter key", ...)` with the Shift+Enter note). Remove now-unused imports (`enterKeyModeFromPref`, `EnterKeyMode`, `prefValue`) only if no other use remains.
  - In `LayoutScreen.kt` Message field group, add as the first row:
    ```kotlin
    val enterMode = enterKeyModeFromPref(prefs.enterKeyModeValue)
    var enterModeOpen by remember { mutableStateOf(false) }
    val enterModeName = mapOf(
        EnterKeyMode.Physical to "Send on physical keyboard",
        EnterKeyMode.Always to "Always send",
        EnterKeyMode.Never to "Always new line",
    )
    SettingsRow("Enter key", subtitle = enterModeName.getValue(enterMode), icon = Ic.ArrowUp, chevron = true, onClick = { enterModeOpen = true })
    ```
    After the scrolling Column (alongside the `when (dialog)` block), render the picker:
    ```kotlin
    if (enterModeOpen) PickerFrame("Enter key", { enterModeOpen = false }, skipHalf = false) {
        listOf(EnterKeyMode.Physical, EnterKeyMode.Always, EnterKeyMode.Never).forEach { mode ->
            PickRow(enterModeName.getValue(mode), { prefs.enterKeyModeValue = mode.prefValue(); enterModeOpen = false }, selected = mode == enterMode)
        }
        Txt("Shift+Enter adds a new line with a physical keyboard.", Modifier.padding(horizontal = 24.dp, vertical = 16.dp), size = 14.sp, color = c.textDim, lineHeight = 20.sp)
    }
    ```
    Add imports (`enterKeyModeFromPref`, `EnterKeyMode`, `prefValue`, `PickerFrame`, `PickRow`, `lineHeight`; `Txt`/`Ic`/`Oc` already imported). Confirm `PickerFrame`/`PickRow` live in `app.ocmobile.ui.components`.
  - Change the Layout footer string to: `"Everything here only changes how the app is laid out and how the message field behaves; nothing is sent anywhere."`
- [ ] **Step 4: Update `AppControl.kt`.** Change the `choice("enter_key", "Enter key", "Settings", ...)` place to `"Layout"`; keep id, options, getter/setter untouched.
- [ ] **Step 5: Update `SettingsSearch.kt` spots.** Remove `enter key` from the `Settings` spot words; add message-field/enter-key words to the `Layout` spot, e.g. `"tabs bottom bar message field enter key вкладки нижняя панель поле сообщения клавиша ввода"`. Keep `layout`, tabs and Russian words intact. Check other spots do not claim enter key.
- [ ] **Step 6: Run full unit tests and commit.**
  - `./gradlew :app:testDebugUnitTest`
  - Commit message: `Move Enter key setting to Layout`

---

## Final verification (whole branch)

- Run `./gradlew :app:testDebugUnitTest` and `./gradlew :app:assembleRelease` (signed release uses existing `keystore.properties`; confirm APK produced).
- Confirm `git diff --stat` against the branch base contains only the planned files and no secrets (`keystore.properties` stays ignored/untracked).
- Hand over the built APK in the chat outbox path with a markdown link on its own line.
