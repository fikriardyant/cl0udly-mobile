package app.ocmobile.data

import app.ocmobile.api.Session

/** Key of the folder group that holds normal chats (blank directory or [CHAT_DIR]). */
const val CHATS_FOLDER_KEY = "chats"

/** A group of chats in the side menu; [folder] marks groups shown as foldable folder headers. */
data class ChatGroup(val key: String, val label: String, val sessions: List<Session>, val folder: Boolean = false)

private fun normalizedDir(directory: String?): String = directory.orEmpty().trim().trimEnd('/')

/** Stable group identity for a chat's directory: [CHATS_FOLDER_KEY] for chats, else the normalized path. */
fun folderGroupKey(directory: String?): String {
    val d = normalizedDir(directory)
    return if (d.isBlank() || d == CHAT_DIR) CHATS_FOLDER_KEY else d
}

/** Short folder name for the chat top-bar badge; null for chats and service folders. */
fun folderBadgeName(directory: String?): String? {
    val d = normalizedDir(directory)
    if (d.isBlank() || d == CHAT_DIR || d == BugReport.CHAT_DIR || d == LangMaker.DIR) return null
    return d.substringAfterLast('/').ifBlank { d }
}

/** Chats grouped by folder: Chats first, then folders alphabetically by full path. */
fun folderGroups(list: List<Session>): List<ChatGroup> {
    val grouped = list.groupBy { folderGroupKey(it.directory) }
    val keys = grouped.keys.filter { it != CHATS_FOLDER_KEY }
    val baseCounts = keys.groupingBy { it.substringAfterLast('/') }.eachCount()
    val labels = keys.associateWith { key ->
        val base = key.substringAfterLast('/').ifBlank { key }
        if ((baseCounts[base] ?: 0) > 1) key.removePrefix("/root/") else base
    }.toMutableMap()
    val labelCounts = labels.values.groupingBy { it }.eachCount()
    labels.keys.toList().forEach { key ->
        if ((labelCounts[labels.getValue(key)] ?: 0) > 1) labels[key] = key
    }
    val out = mutableListOf<ChatGroup>()
    grouped[CHATS_FOLDER_KEY]?.let { out += ChatGroup(CHATS_FOLDER_KEY, "Chats", it, folder = true) }
    keys.sortedBy { it.lowercase() }.forEach { key ->
        out += ChatGroup(key, labels.getValue(key), grouped.getValue(key), folder = true)
    }
    return out
}

/** Whether [key] is in the newline-separated collapsed folder keys [value]. */
fun isFolderCollapsed(value: String, key: String): Boolean =
    key.isNotBlank() && value.lineSequence().any { it.trim() == key }

/** Add [key] to [value] if it is not there, else remove it; one key per line. */
fun toggleFolderCollapsed(value: String, key: String): String {
    if (key.isBlank()) return value
    val keys = value.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.toMutableList()
    if (!keys.remove(key)) keys += key
    return keys.joinToString("\n")
}

/** Project folders a new chat can be started in: service folders, chats and blanks dropped, trimmed and deduplicated. */
fun newChatProjects(projects: List<Pair<String, Int>>): List<Pair<String, Int>> {
    val seen = mutableSetOf<String>()
    return projects.mapNotNull { (dir, n) ->
        val d = dir.trim().trimEnd('/')
        if (d.isBlank() || d == CHAT_DIR || d == BugReport.CHAT_DIR || d == LangMaker.DIR) null
        else if (seen.add(d)) d to n else null
    }
}
