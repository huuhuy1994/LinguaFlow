package com.linguaflow.app.ui.common

import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Bundle
import android.view.View
import android.widget.ScrollView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import com.linguaflow.app.R

/**
 * Lớp nền cho mọi màn hình:
 * - Điện thoại luôn giữ màn hình dọc, bé nghiêng máy không làm mất câu đang làm dở. Máy tính bảng vẫn xoay được.
 * - Cỡ chữ hệ thống quá lớn được giới hạn lại để nút không bị tràn chữ; máy tính bảng thì phóng chữ to theo hình.
 */
abstract class KidsActivity : AppCompatActivity() {

    /** Tên các nút được đưa xuống thanh nút ở đáy, tên đứng trước được ưu tiên. */
    protected open val dockMain: List<String> = emptyList()
    protected open val dockSide: List<String> = emptyList()
    /** Trang của phụ huynh: việc chính luôn là về màn hình của bé. */
    protected open val dockHome: Boolean = false

    override fun attachBaseContext(newBase: Context) {
        val current = newBase.resources.configuration
        val tabletBoost = when {
            current.smallestScreenWidthDp >= 720 -> 1.3f
            current.smallestScreenWidthDp >= TABLET_MIN_WIDTH_DP -> 1.18f
            else -> 1f
        }
        val wanted = current.fontScale.coerceAtMost(MAX_FONT_SCALE) * tabletBoost
        if (wanted == current.fontScale) { super.attachBaseContext(newBase); return }
        // Chỉ ghi đè cỡ chữ. Chép cả cấu hình hiện tại sẽ khóa luôn kích thước màn hình, máy tính bảng xoay ngang bị sai bố cục.
        val adjusted = Configuration().apply { fontScale = wanted }
        super.attachBaseContext(newBase.createConfigurationContext(adjusted))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Nền trời tràn ra sau thanh trạng thái trên mọi bản Android, không chỉ từ Android 15
        WindowCompat.setDecorFitsSystemWindows(window, false)
        // Không cho Android hiện danh sách số điện thoại, mật khẩu đã lưu đè lên màn hình của bé.
        window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        if (resources.configuration.smallestScreenWidthDp < TABLET_MIN_WIDTH_DP) {
            try { requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT } catch (_: Throwable) {}
        }
    }

    override fun onPostCreate(savedInstanceState: Bundle?) {
        super.onPostCreate(savedInstanceState)
        // Trên máy tính bảng, chừa hai bên cho các màn hình dạng cuộn
        val scroll = findViewById<View>(R.id.shell_container)?.parent as? ScrollView ?: return
        val side = KidsUi(this).sidePadding(12, 720)
        scroll.setPadding(side, scroll.paddingTop, side, scroll.paddingBottom)
        findViewById<android.widget.TextView>(R.id.shell_title)?.textSize = 23f
        val frame = findViewById<android.widget.FrameLayout>(R.id.shell_frame) ?: return
        if (dockMain.isNotEmpty() || dockHome) ActionDock(this, frame, findViewById(R.id.shell_container), dockMain, dockSide, dockHome) { findViewById<View>(R.id.shell_btn_back)?.performClick() }
    }

    private companion object {
        const val MAX_FONT_SCALE = 1.15f
        const val TABLET_MIN_WIDTH_DP = 600
    }
}
