package com.linguaflow.app.core.session

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.kids.AudioBathActivity
import com.linguaflow.app.ui.main.MainActivity

/**
 * Đếm giờ học trên MỌI màn hình của bé.
 * Trước đây đồng hồ chỉ chạy ở trang chủ: thời gian học bài và chơi game không được tính, nên giới hạn
 * phút mỗi ngày, giờ đi ngủ và nhắc nghỉ mắt gần như không bao giờ có tác dụng.
 */
object ScreenTimeTracker : Application.ActivityLifecycleCallbacks {

    /** Trang chủ tự vẽ màn hình khóa và hộp nhắc nghỉ mắt. */
    interface Host {
        fun onScreenTimeChanged()
        fun onEyeBreakDue()
    }

    private const val TICK_MS = 10_000L
    private const val MINUTE_MS = 60_000L
    /** Nghỉ từ 5 phút trở lên thì tính lại từ đầu cho lần nhắc nghỉ mắt. */
    private const val LONG_REST_MS = 5 * 60_000L

    private val handler by lazy { Handler(Looper.getMainLooper()) }
    private var current: Activity? = null
    private var lastTickAt = 0L
    private var pausedAt = 0L
    private var carryMs = 0L
    private var minutesSinceBreak = 0
    private var eyeBreakPending = false

    private val ticker = object : Runnable {
        override fun run() {
            accumulate()
            if (current != null) handler.postDelayed(this, TICK_MS)
        }
    }

    fun register(app: Application) = app.registerActivityLifecycleCallbacks(this)

    private fun isKidScreen(a: Activity): Boolean {
        val pkg = a.javaClass.name
        return !pkg.contains(".ui.parent.") && !pkg.contains(".ui.settings.") && !pkg.contains(".ui.welcome.")
    }

    override fun onActivityResumed(activity: Activity) {
        val now = SystemClock.elapsedRealtime()
        if (pausedAt > 0L && now - pausedAt >= LONG_REST_MS) { minutesSinceBreak = 0; eyeBreakPending = false }
        current = activity
        lastTickAt = now
        handler.removeCallbacks(ticker)
        if (isKidScreen(activity)) {
            handler.postDelayed(ticker, TICK_MS)
            if (eyeBreakPending && activity is Host) { eyeBreakPending = false; activity.onEyeBreakDue() }
        }
    }

    override fun onActivityPaused(activity: Activity) {
        if (current !== activity) return
        if (isKidScreen(activity)) accumulate()
        handler.removeCallbacks(ticker)
        current = null
        pausedAt = SystemClock.elapsedRealtime()
    }

    private fun accumulate() {
        val a = current ?: return
        val now = SystemClock.elapsedRealtime()
        carryMs += (now - lastTickAt).coerceIn(0L, 2 * TICK_MS)
        lastTickAt = now
        var added = 0
        while (carryMs >= MINUTE_MS) { carryMs -= MINUTE_MS; added++ }
        if (added > 0) {
            ProfileManager.addStudyMinute(added)
            minutesSinceBreak += added
        }
        if (a.isFinishing) return
        // "Tắm tiếng Anh" là phần nghe ru ngủ nên vẫn được mở khi đã khóa màn hình.
        val locked = ProfileManager.isDailyScreenCapReached() || ProfileManager.isBedtimeLockedNow()
        if (locked && a !is AudioBathActivity) {
            if (a is Host) { if (added > 0) a.onScreenTimeChanged() } else goHome(a)
            return
        }
        val every = ProfileManager.eyeBreakMinutes
        if (every > 0 && minutesSinceBreak >= every && ProfileManager.getActiveProfile().kidsUiEnabled) {
            minutesSinceBreak = 0
            // Đang giữa bài thì chờ bé về trang chủ rồi mới nhắc, để không cắt ngang câu đang làm.
            if (a is Host) a.onEyeBreakDue() else eyeBreakPending = true
        }
    }

    private fun goHome(a: Activity) {
        try {
            a.startActivity(Intent(a, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
            a.finish()
        } catch (_: Throwable) {}
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
    override fun onActivityStarted(activity: Activity) {}
    override fun onActivityStopped(activity: Activity) {}
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
    override fun onActivityDestroyed(activity: Activity) { if (current === activity) current = null }
}
