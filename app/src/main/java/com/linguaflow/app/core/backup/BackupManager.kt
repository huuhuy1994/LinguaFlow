package com.linguaflow.app.core.backup

import android.content.Context
import android.net.Uri
import com.linguaflow.app.core.profile.ProfileManager

object BackupManager {
    fun exportToUri(context: Context, uri: Uri): Boolean = try {
        val json = ProfileManager.exportBackupJson()
        val out = context.contentResolver.openOutputStream(uri, "wt")
        out?.use { it.write(json.toByteArray(Charsets.UTF_8)); it.flush() }
        out != null
    } catch (_: Exception) { false }

    fun importFromUri(context: Context, uri: Uri): Boolean = try {
        val json = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        if (json.isNullOrBlank()) false else ProfileManager.importAllFromJson(json)
    } catch (_: Exception) { false }
}
