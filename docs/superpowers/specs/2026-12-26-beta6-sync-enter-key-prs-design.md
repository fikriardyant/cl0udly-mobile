# Beta-6 Sync and Two Enter-Key Pull Requests

Date: 2026-12-26
Status: Approved
Fork: `fikriardyant/cl0udly-mobile`
Upstream: `mistqkw/cl0udly-mobile`

## Intent

PR #45 was closed because it mixed folder features with Enter-key changes, added too much to the interface, and conflicted with `main` after beta-6. The owner asked for small pull requests with one change each.

Update the fork to `v0.0.4-beta-6` first. Then submit only two small changes, one per pull request: move the Enter-key setting into Layout, and make Enter send answers in question cards.

## Goals

- Fork `main` is `v0.0.4-beta-6` plus the fork-only release signing config.
- PR 1 moves the Enter-key setting from Settings to Settings -> Appearance -> Layout and updates the related copy and translations.
- PR 2 makes Enter in the question card answer field follow the same rules as the chat input: `Always` sends, `Physical` sends with a hardware keyboard, `Shift+Enter` adds a line, `Never` does not send.

## Non-goals

- Folder groups, folder picker, folder badge, and folder-chat identity.
- Translation changes unrelated to the Enter-key location.
- Version bump, release notes, or release build.
- Sending the fork signing config or repo docs to upstream.

## Approaches

1. **Merge `v0.0.4-beta-6` into the current fork `main`.** Rejected. It conflicts in the i18n files and keeps the rejected folder commits on `main`.
2. **Reset fork `main` to `v0.0.4-beta-6`, add only the signing config, and archive the old `main` on a backup branch.** Chosen. It gives a clean base and keeps the previous work recoverable.

## Design

- Before the reset, `origin/main` (`9ee0666`) is saved to `backup/fork-main-2026-12-24`. The folder branch `feat/sidebar-folders-new-chat` stays as an archive.
- Fork `main` becomes `v0.0.4-beta-6` plus the release signing config commit.
- Each PR branch starts from upstream `v0.0.4-beta-6`, not from fork `main`, so the signing config and repo docs stay out.
- **PR 1 (`feat/enter-key-in-layout`)** takes commit `8b583a6` and the Enter-key copy from `a32e31a`: the `Composer.kt` comment, the `WhatsNewPage.kt` feature text, and the matching lines in the four i18n files. Folder copy is excluded.
- **PR 2 (`fix/enter-key-question-cards`)** takes only the `Messages.kt` part of commit `6344370`. The folder parts in `ChatHub.kt`, `AlmostDrawer.kt`, and `DrawerContent.kt` are excluded.
- PR 2 adds a Robolectric Compose test for `QuestionPanel` that enters text, presses Enter, and checks that the panel advances only when the Enter-key mode allows sending.

## Testing

- PR 1: `./gradlew :app:testDebugUnitTest --tests app.ocmobile.AppControlTest`, then the full unit test suite.
- PR 2: `./gradlew :app:testDebugUnitTest --tests app.ocmobile.ui.QuestionPanelTest`, then the full unit test suite.
- Both branches must pass the full `./gradlew :app:testDebugUnitTest` before push.

## What is left to the builder

- Resolve any small context differences on the new beta-6 base.
- Keep each PR branch to one clean commit.
- Open the two PRs against `mistqkw/cl0udly-mobile` with a short description of what changed and what was tested.
