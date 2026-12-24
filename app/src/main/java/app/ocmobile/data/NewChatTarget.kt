package app.ocmobile.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Folder picked for the next new chat; null means a normal chat in [CHAT_DIR]. */
object NewChatTarget {
    var folder: String? by mutableStateOf(null)
        private set

    fun set(folder: String?) {
        this.folder = folder?.trim()?.trimEnd('/')?.takeIf { it.isNotBlank() }
    }
}
