# Indonesian Locale Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add complete Bahasa Indonesia (`id`, formal `Anda`) locale: all 2,072 dictionary strings, all 178 pattern replacements, code wiring, and a green i18n gate.

**Architecture:** Keys and pattern regexes are copied verbatim from the Russian files; only right-hand translations are new. Ten parallel translator subagents produce chunk part-files (independent outputs, no shared writes, no Gradle), the controller assembles and mechanically verifies them, and one implementer wires the codepoints (`I18n.supported`, picker, prompt maps, speech list).

**Tech Stack:** Kotlin/Jetpack Compose app, TSV dictionaries, Python gate script `tools/i18n_check.py`, JUnit4 tests, JDK 21.

**Design:** `docs/superpowers/specs/2026-12-11-indonesian-locale-design.md`

---

## Global Constraints

- Branch: `fix/indonesian-locale` from `885f4a6` (tip of `fix/issues-25-26-27-server-state-sidebar`).
- Build prefix: `JAVA_HOME=$HOME/development/jdk21 ./gradlew --no-daemon`.
- Tone: formal `Anda`. Never `kamu` for "you".
- Left column of every TSV line is byte-identical to the Russian file's left column.
- Preserve in translations: `$n` placeholders, `%d`/`%s`, literal `\n` sequences, product names (`OpenCode`, `cl0udly`, provider names), identifiers, paths, URLs, backticked code.
- English source literals in code stay untouched. No new languages.

## File Structure

- Create: `app/src/main/assets/i18n/id.tsv` (2,072 lines), `app/src/main/assets/i18n/id.patterns.tsv` (178 lines).
- Create: `app/src/test/java/app/ocmobile/I18nLocaleTest.kt`.
- Modify: `app/src/main/java/app/ocmobile/data/I18n.kt`, `data/Reflect.kt`, `data/Speech.kt`, `ui/screens/SettingsScreen.kt`, `ui/screens/ChessGame.kt`.
- Scratch (not committed): `/tmp/opencode/id-parts/id-part-1..8.tsv`, `id-patterns-part-1..2.tsv`.

---

### Task 1: Code wiring for `id`

**Files:**
- Modify: `data/I18n.kt:13-21`, `ui/screens/SettingsScreen.kt` langName map (~line 167), `data/Reflect.kt:76`, `ui/screens/ChessGame.kt:293`, `data/Speech.kt:10-15`
- Test: `app/src/test/java/app/ocmobile/I18nLocaleTest.kt`

- [ ] **Step 1: Write failing test** `I18nLocaleTest.kt` (package `app.ocmobile`, plain JUnit4): `assertTrue("id" in I18n.supported)`, `assertTrue("ru" in I18n.supported)`, `assertTrue("pt" in I18n.supported)`.
- [ ] **Step 2: Run, verify FAIL.** Command: `JAVA_HOME=$HOME/development/jdk21 ./gradlew --no-daemon :app:testDebugUnitTest --tests "app.ocmobile.I18nLocaleTest"`.
- [ ] **Step 3: Wire code.**
  - `I18n.kt`: `supported = listOf("ru", "pt", "id")`; update the class comment language list to include Indonesian.
  - `SettingsScreen.kt`: langName map gains `"id" to "Bahasa Indonesia"` after `"pt"`.
  - `Reflect.kt:76`: add `"id" -> "Indonesian"` to the code-to-name `when`.
  - `ChessGame.kt:293`: add `"id" -> "Indonesian"` to the language `when`.
  - `Speech.kt` languages list: add `"id-ID" to "Bahasa Indonesia"` after the `pt-BR` entry.
- [ ] **Step 4: Run, verify PASS** (same command), then full `:app:testDebugUnitTest :app:assembleDebug`.
- [ ] **Step 5: Commit** `feat(i18n): wire Indonesian locale code`.

### Task 2: Parallel translation chunks

**Files:**
- Read: `app/src/main/assets/i18n/ru.tsv` (2,072 lines), `ru.patterns.tsv` (178 lines)
- Create: `/tmp/opencode/id-parts/id-part-1.tsv` … `id-part-8.tsv`, `id-patterns-part-1.tsv`, `id-patterns-part-2.tsv`

Chunk table (1-based inclusive line ranges of the Russian files):

| Part | File | Lines |
|---|---|---|
| id-part-1 | ru.tsv | 1–259 |
| id-part-2 | ru.tsv | 260–518 |
| id-part-3 | ru.tsv | 519–777 |
| id-part-4 | ru.tsv | 778–1036 |
| id-part-5 | ru.tsv | 1037–1295 |
| id-part-6 | ru.tsv | 1296–1554 |
| id-part-7 | ru.tsv | 1555–1813 |
| id-part-8 | ru.tsv | 1814–2072 |
| id-patterns-part-1 | ru.patterns.tsv | 1–89 |
| id-patterns-part-2 | ru.patterns.tsv | 90–178 |

- [ ] **Step 1:** Dispatch 10 translator subagents in parallel, one per chunk. Each worker prompt contains: exact source file + line range, output part path, glossary rules (formal `Anda`; product names unchanged; `$n`, `%d`, `%s`, `\n`, backticked code, URLs, paths unchanged), instruction to copy the left column byte-for-byte and translate only the right column (Russian right column is reference for meaning), and self-checks: output line count equals chunk size, exactly one tab per line.
- [ ] **Step 2:** Collect all 10 reports. Any worker reporting BLOCKED or a count mismatch gets a follow-up dispatch with the specific discrepancy. No assembly until all 10 parts report DONE with matching counts.

### Task 3: Assembly and mechanical verification

**Files:**
- Create: `app/src/main/assets/i18n/id.tsv`, `app/src/main/assets/i18n/id.patterns.tsv`

- [ ] **Step 1: Assemble** in order: `cat /tmp/opencode/id-parts/id-part-1.tsv … id-part-8.tsv > app/src/main/assets/i18n/id.tsv` (same for patterns part 1–2).
- [ ] **Step 2: Mechanical checks** (all must pass; fix by re-dispatching the owning chunk worker, never by controller hand-edits to translations):
  - `wc -l` → 2072 and 178.
  - Keys identical: `diff <(cut -f1 app/src/main/assets/i18n/ru.tsv) <(cut -f1 app/src/main/assets/i18n/id.tsv)` empty; same for patterns left columns.
  - One tab per line: `awk -F'\t' 'NF!=2' app/src/main/assets/i18n/id.tsv` prints nothing (sanity: same check on `ru.tsv` prints nothing).
  - No duplicate keys: `cut -f1 app/src/main/assets/i18n/id.tsv | sort | uniq -d` empty.
  - Placeholders preserved per pattern line: python3 one-liner comparing sorted `$[0-9]+` tokens of line N in `ru.patterns.tsv` vs `id.patterns.tsv` for all N; prints nothing on success.
  - No line equals its English key unchanged unless the correct Indonesian text happens to match (report count of identical right columns; expect only proper nouns/identifiers — spot-check them).
- [ ] **Step 3: Gate.** `python3 tools/i18n_check.py id` exits 0. Sanity: `python3 tools/i18n_check.py ru` exits 0.
- [ ] **Step 4: Commit** `feat(i18n): add full Indonesian translations`.

### Task 4: Final verification, rebuild, push

- [ ] **Step 1:** `JAVA_HOME=$HOME/development/jdk21 ./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease` — all green.
- [ ] **Step 2:** `apksigner verify --print-certs` on the release APK (build-tools 36.0.0); SHA-256 starts `5672af10`.
- [ ] **Step 3:** `git push -u origin fix/indonesian-locale`.
- [ ] **Step 4:** Report manual checks: Settings → Language shows `Bahasa Indonesia`; Indonesian system locale auto-selects `id`; spot-check chat, settings, backup screens in Indonesian; requester reviews tone samples.
