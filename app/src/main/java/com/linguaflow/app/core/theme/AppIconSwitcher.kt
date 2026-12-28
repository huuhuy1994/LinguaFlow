package com.linguaflow.app.core.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

object AppIconSwitcher {
    enum class IconStyle(val id: String, val labelVi: String, val descVi: String, val aliasSuffix: String) {
        FRESH("fresh", "Xanh da trời", "Kính mờ xanh da trời pha bạc hà tươi vui", ".MainAliasFresh"),
        CERAMIC("ceramic", "Trắng sứ", "Men sứ trắng ngọc trai ánh cực quang", ".MainAliasCeramic"),
        SLATE("slate", "Xanh than", "Kính xanh than tối khớp bộ bàn phím Slate", ".MainAliasSlate")
    }

    fun switchTo(context: Context, style: IconStyle): Boolean = try {
        val pm = context.packageManager; val pkg = context.packageName
        for (item in IconStyle.entries) {
            val st = if (item == style) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            pm.setComponentEnabledSetting(ComponentName(pkg, pkg + item.aliasSuffix), st, PackageManager.DONT_KILL_APP)
        }
        true
    } catch (_: Throwable) { false }
}
