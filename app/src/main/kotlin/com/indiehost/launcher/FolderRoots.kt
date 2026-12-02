package com.indiehost.launcher

import java.net.URLDecoder

/**
 * A remembered SAF tree plus the only two facts the UI needs: a human label and
 * whether the persisted read grant is still present. No file contents or paths.
 */
data class FolderRoot(
    val uri: String,
    val label: String,
    val granted: Boolean,
)

/**
 * Best-effort label from a SAF tree URI without asking the provider. The tree
 * document id is percent-encoded, for example `primary%3AGames`, and the last
 * path segment is the part the user recognises.
 */
fun folderDisplayName(treeUri: String, fallback: String): String {
    if (!treeUri.contains("/tree/")) return fallback
    val raw = treeUri.substringAfterLast("/tree/")
    if (raw.isBlank()) return fallback
    val decoded = runCatching {
        URLDecoder.decode(raw.replace("%3A", ":").replace("%3a", ":"), "UTF-8")
    }.getOrElse { raw }
    val name = decoded.substringAfterLast(':').substringAfterLast('/').trim()
    return name.ifBlank { fallback }
}
