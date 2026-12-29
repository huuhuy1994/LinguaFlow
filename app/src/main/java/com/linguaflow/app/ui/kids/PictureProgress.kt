package com.linguaflow.app.ui.kids

import android.content.Context
import com.linguaflow.app.core.profile.ProfileManager

/** Những tranh bé đã chạm nghe trong từ điển tranh, lưu riêng cho từng hồ sơ. */
object PictureProgress {
    private fun prefs(context: Context) = context.getSharedPreferences("picture_words", Context.MODE_PRIVATE)
    private fun key(group: String) = "${ProfileManager.getActiveProfile().id}/$group"

    fun heard(context: Context, group: String): Set<String> = prefs(context).getStringSet(key(group), null)?.toSet() ?: emptySet()

    /** Trả về true nếu đây là lần đầu bé nghe từ này. */
    fun markHeard(context: Context, group: String, art: String): Boolean {
        val now = heard(context, group)
        if (art in now) return false
        prefs(context).edit().putStringSet(key(group), now + art).apply()
        return true
    }
}
