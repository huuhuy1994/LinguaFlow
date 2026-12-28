package com.linguaflow.app.core.data

import android.content.Context
import com.linguaflow.app.core.update.InAppUpdateManager

/** Quản lý các tệp dữ liệu được bung ra từ gói cài đặt. */
internal object AssetVersion {
    fun code(context: Context): Long = InAppUpdateManager.getCurrentVersionInfo(context).second

    fun deleteOldCopies(context: Context, prefix: String, keep: String) {
        try {
            context.getDatabasePath(keep).parentFile?.listFiles()?.forEach { f ->
                if (f.name.startsWith(prefix) && !f.name.startsWith(keep)) f.delete()
            }
        } catch (_: Throwable) {}
    }
}
