# Sidebar Folders, New Chat Folder, and Enter Key in Layout

**Date:** 2026-12-24
**Status:** Approved for implementation
**Repo:** cl0udly-mobile (`/tmp/cl0udly-mobile`)

## 1. Sidebar "By folder": collapsible, visually distinct folder headers

In the side menu when Group chats is set to **By folder** (`prefs.group() == "folder"`):

- Every folder group, including the **Chats** group, gets a real header row: folder icon, short group name, session count, chevron. Chats under it stay plain session rows.
- Tapping a header folds or unfolds that group. Folded state is remembered across drawer closes and app restarts. All folders start expanded.
- Groups are keyed by the **full normalized directory path** (`trimEnd('/')`), so two folders with the same basename (`/root/work/a/app` and `/root/work/b/app`) no longer merge.
- Blank directories and `CHAT_DIR` fold into one **Chats** group keyed `chats`.
- Labels: `Chats` for the chats bucket; otherwise the last path segment. If two non-chat groups share a basename, each label becomes the path without the `/root/` prefix; if labels still collide, the full path is used.
- Order: **Chats** first, then folders alphabetically by full path.
- Both drawer styles (default `DrawerContent` and `Share styles`/Almost `AlmostDrawer`) render the same folding behavior. Other grouping modes (By day, By state, No groups) are unchanged.

Persistence: `Prefs.drawerCollapsedFolders` (`SharedPreferences("oc")` key `drawer_collapsed_folders`) stores collapsed group keys separated by newlines. Pure helpers live in `data/ChatFolders.kt`; `Prefs` exposes `folderCollapsed(key)` and `toggleFolder(key)`.

## 2. Hold New chat -> folder picker; folder chats behave like chats; chat screen folder badge

### Picker and pending target

- Long-pressing any **New chat** control opens a sheet titled **New chat in**. This covers:
  - default drawer `Pill("New chat")`
  - Claude/cloud white round New chat button in the drawer
  - Kimi (non-cloud) header round New chat button and cloud bottom round New chat button
  - AlmostDrawer white "New chat" button
  - Recents screen "New session" pill
  - Chat menu quick "New chat" tile
- The sheet lists:
  - **Chats** (selected by default when no folder is pending) — starts a regular chat.
  - Real project folders from `knownProjects()`, filtered to exclude blank paths, `CHAT_DIR`, `BugReport.CHAT_DIR`, and `LangMaker.DIR`. Each row shows folder icon, label like `ProjectPicker` (`removePrefix("/root/")`), and `"$n sessions"`.
  - **New project…** — opens the existing `NewProjectDialog`; picking that new folder is then treated as choosing it.
- Choosing a folder stores it in memory as the pending target for the next new chat (`NewChatTarget`, not persisted) and goes to Home. Choosing **Chats** clears the target.
- A plain tap on any New chat control clears the pending target and opens Home as before.
- Home shows a small clickable chip above the composer while a target folder is pending: folder icon, `New chat in <short folder name>`, close icon. Tapping the chip clears the target.

### Creating the chat

- On Home send: `dir` becomes:
  - `code || remote` without a target → `prefs.currentDir` (existing behavior);
  - pending target (non-code) → the pending folder;
  - otherwise local normal chat → `CHAT_DIR`.
- After `createSession(dir)` succeeds, if a folder was pending and the folder is not `CHAT_DIR` (and not a service directory), remember the session id as a **folder chat** (`Prefs.folderChatIds`, key `folder_chat_ids`, ids separated by newlines). Then clear the pending target.
- Folder chats count as normal chats everywhere:
  - `ChatHub.isChat(s)` is true for a `CHAT_DIR` session or a remembered folder chat.
  - They appear in `chatsOnly` and `folderOnly`.
  - They are excluded from `codeOnly` (Code tab).
  - `ChatHub.workspace(id)` strongly returns `null` for any session whose directory is not `CHAT_DIR` (no `CHAT_DIR/<id>` workspace).
  - `ChatKind.of(s)` returns `Talk` for a folder chat.
  - `Session.displayTitle` reads **New chat** for a default-titled folder chat (like a regular chat), not "New session".
  - Chat screen does not show the code-style folder/branch `ComposerChips` for a folder chat.
  - Reflect "projects" stats do not count folder chats as projects.
- Service chats (`BugReport.CHAT_DIR`, `LangMaker.DIR`) are unchanged.

### Chat screen folder badge

- `Chat.directory` becomes Compose-observable (`mutableStateOf`) so the badge updates when the directory arrives.
- For a directory that is a real project folder (non-blank and not `CHAT_DIR`, `BugReport.CHAT_DIR`, or `LangMaker.DIR`), show a small **display-only** badge directly right of the model pill in the chat top bar: folder icon + short folder name, compact pill, single line ellipsis. It does not open anything.
- Name is the last path segment (`/root/work/Proyek` -> `Proyek`). No badge for regular chats or service chats.
- The top-bar left row gives the model pill flexible width so a narrow screen shrinks the pill, not the badge.

## 3. Move Enter key setting to Settings → Appearance → Layout

- Remove the "Enter key" row and picker from `SettingsScreen` (Settings → App).
- Add **Enter key** as the first row in Layout's **Message field** group, with the current mode as subtitle, `Ic.ArrowUp` icon, chevron, and the same picker (three choices + note "Shift+Enter adds a new line with a physical keyboard."). Same `prefs.enterKeyModeValue` values `physical | always | never`.
- Update `AppControl`: `enter_key` place becomes `"Layout"`.
- Update `SettingsSearch` spots: move `enter key` keywords to the Layout spot; Settings spot keeps its other words. Layout spot gains message-field and enter-key terms (e.g. `message field enter key клавиша ввод поле сообщения`).
- Soften the Layout footer to: "Everything here only changes how the app is laid out and how the message field behaves; nothing is sent anywhere."

## Global constraints

- No new dependencies. Kotlin/Compose Material 3 patterns already in the repo.
- Do not change `versionName` or `applicationId`; do not touch signing configuration.
- Do not add AI/assistant attribution to commits; commit as Fikri.
- Existing behavior of other grouping modes, code chats, service chats, and Enter-key logic (`ui/EnterKeyMode.kt`) must stay intact.
- Phone app is touch-first: headers and chips need at least ~40 dp tap targets; long-press uses existing `tap(onLongClick = ...)` so haptics keep working.

## Testing

- Plain JUnit for pure grouping/badge/filter helpers (`ChatFoldersTest`).
- Robolectric JUnit (`@RunWith(RobolectricTestRunner::class)`, `@Config(sdk = [34], application = android.app.Application::class)`) for SharedPreferences persistence (`PrefsFoldersTest`) and ChatHub identity filters (`FolderChatIdentityTest`).
- `AppControlTest` updated for the new Enter-key place and search terms.
- Full `./gradlew :app:testDebugUnitTest` must pass after every task.
