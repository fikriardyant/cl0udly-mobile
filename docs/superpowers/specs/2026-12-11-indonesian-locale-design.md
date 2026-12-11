# Indonesian locale — Design

Date: 2026-12-11
Repo: fork `fikriardyant/cl0udly-mobile`, branch `fix/indonesian-locale` (based on `fix/issues-25-26-27-server-state-sidebar`)
Requester decision 2026-12-11: full translation, formal `Anda` tone.

## Intent

Add Bahasa Indonesia (`id`) as a fourth app language beside English, Russian,
and Brazilian Portuguese. The requester speaks Indonesian and uses the app daily.

## Current behaviour (verified in code)

- `data/I18n.kt`: `supported = listOf("ru", "pt")`. Lookup is exact-match in
  `assets/i18n/<code>.tsv`, then regex patterns in `<code>.patterns.tsv`.
  Missing text stays English.
- Dictionaries: `ru.tsv` and `pt.tsv` hold 2,072 lines each
  (`English<TAB>translation`). Patterns: `ru.patterns.tsv` 178 lines,
  `pt.patterns.tsv` 181 lines (same English regex keys, translated
  replacements with `$1` placeholders).
- `tools/i18n_check.py` auto-discovers languages from `*.tsv` files in the
  assets folder and exits 1 when a language misses literals. Adding `id.tsv`
  makes the gate check Indonesian automatically.
- Language picker: `SettingsScreen.kt` label map
  (`system`, `en`, `ru`, `pt`).
- Agent-prompt language names: `data/Reflect.kt` and `ui/screens/ChessGame.kt`
  map `I18n.code` to a language name for prompts.
- Speech voices: `data/Speech.kt` `languages` list has no Indonesian entry.

## Goals

1. Complete Indonesian translation: all 2,072 dictionary strings and all
   pattern replacements, formal `Anda` tone.
2. `id` selectable in Settings and auto-selected on Indonesian system locale.
3. `i18n_check.py` passes for `id` with zero missing literals.
4. Agent prompts and speech list know Indonesian.

## Non-goals

- No desktop-app locale. This fork covers mobile only.
- No new languages besides Indonesian.
- No string changes in code. English literals stay untouched.

## Approaches considered

A. Full translation, formal `Anda` (chosen by requester). Matches Indonesian
   Android system UI. Passes the gate. Largest effort: 10 parallel chunk
   translators, then assembly and mechanical key verification.

B. Full translation, casual `kamu`. Rejected by requester choice.

C. Core partial translation. Rejected by requester choice. Missing strings
   would fall back to English and the gate would report them as missing.

## Design

### Translation production

- Keys come verbatim from `ru.tsv` left columns. Translators replace only the
  right column. Russian text is reference for meaning on short strings.
- Patterns: left regex copied verbatim; right side translated with every
  `$n` placeholder preserved in place.
- Glossary rules: `Anda` for "you"; product names (`OpenCode`, `cl0udly`,
  providers) unchanged; identifiers, paths, URLs, `%d`/`%s`, `$n`, and `\n`
  sequences unchanged; short UI brevity kept.
- 8 chunks of 259 lines for the dictionary, 2 chunks for patterns. Each chunk
  lands as its own part file. Assembly concatenates in original order.

### Code wiring

- `I18n.supported` gains `"id"`; header comment updated.
- Settings label map gains `"id" to "Bahasa Indonesia"`.
- `Reflect.kt` and `ChessGame.kt` gain `"id" -> "Indonesian"`.
- `Speech.languages` gains `"id-ID" to "Bahasa Indonesia"`.
- New unit test asserts `supported` contains `ru`, `pt`, `id`.

### Verification

- Mechanical checks: part assembly equals 2,072 lines; left columns identical
  to `ru.tsv`; pattern left columns identical to `ru.patterns.tsv`; one tab
  per line; no duplicate keys; `$n` placeholders preserved per pattern line.
- `python3 tools/i18n_check.py id` exits 0.
- Full unit suite + debug and release builds pass; release signature verified.
