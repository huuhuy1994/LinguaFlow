package com.linguaflow.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.RemoteViews
import com.linguaflow.app.R
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.ui.main.MainActivity
import java.util.Locale

class WordOfDayWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        CurriculumRepository.init(context)
        ProfileManager.init(context)
        val offset = context.getSharedPreferences("lf_widget", Context.MODE_PRIVATE).getInt("offset", 0)
        appWidgetIds.forEach { updateSingleWidget(context, appWidgetManager, it, offset) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        CurriculumRepository.init(context)
        ProfileManager.init(context)
        val mgr = AppWidgetManager.getInstance(context)
        val ids = mgr.getAppWidgetIds(ComponentName(context, WordOfDayWidgetProvider::class.java))
        when (intent.action) {
            ACTION_SPEAK -> speakOneShot(context, intent.getStringExtra(EXTRA_WORD) ?: CurriculumRepository.getWordOfDay().en)
            ACTION_NEXT -> {
                val prefs = context.getSharedPreferences("lf_widget", Context.MODE_PRIVATE)
                val offset = (prefs.getInt("offset", 0) + 1) % 30
                prefs.edit().putInt("offset", offset).apply()
                ids.forEach { updateSingleWidget(context, mgr, it, offset) }
            }
        }
    }

    private fun speakOneShot(context: Context, text: String) {
        var holder: TextToSpeech? = null
        holder = TextToSpeech(context.applicationContext) { status ->
            val tts = holder
            if (status == TextToSpeech.SUCCESS && tts != null) {
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) { try { tts.shutdown() } catch (_: Throwable) {} }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { try { tts.shutdown() } catch (_: Throwable) {} }
                })
                tts.language = Locale.US
                tts.setSpeechRate(0.85f)
                tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "widget_tts")
            } else {
                try { tts?.shutdown() } catch (_: Throwable) {}
            }
        }
    }

    companion object {
        const val ACTION_SPEAK = "com.linguaflow.app.ACTION_WIDGET_SPEAK"
        const val ACTION_NEXT = "com.linguaflow.app.ACTION_WIDGET_NEXT"
        const val EXTRA_WORD = "extra_word"

        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, WordOfDayWidgetProvider::class.java))
            val offset = context.getSharedPreferences("lf_widget", Context.MODE_PRIVATE).getInt("offset", 0)
            ids.forEach { updateSingleWidget(context, mgr, it, offset) }
        }

        fun updateSingleWidget(context: Context, mgr: AppWidgetManager, widgetId: Int, offset: Int) {
            val wod = CurriculumRepository.getWordOfDay(offset)
            val profile = ProfileManager.getActiveProfile()
            val streak = ProfileManager.getStreak(profile)
            val views = RemoteViews(context.packageName, R.layout.widget_word_of_day)
            views.setTextViewText(R.id.w_emoji, wod.emoji)
            views.setTextViewText(R.id.w_word, wod.en)
            views.setTextViewText(R.id.w_ipa, wod.ipa)
            views.setTextViewText(R.id.w_vi, wod.vi)
            views.setTextViewText(R.id.w_streak, "🔥 $streak ngày · ${profile.name}")

            val openPi = PendingIntent.getActivity(context, 201, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_root, openPi)

            val speakPi = PendingIntent.getBroadcast(context, 202, Intent(context, WordOfDayWidgetProvider::class.java).apply {
                action = ACTION_SPEAK; putExtra(EXTRA_WORD, wod.en)
            }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.w_btn_speak, speakPi)

            val nextPi = PendingIntent.getBroadcast(context, 203, Intent(context, WordOfDayWidgetProvider::class.java).apply {
                action = ACTION_NEXT
            }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.w_btn_next, nextPi)
            mgr.updateAppWidget(widgetId, views)
        }
    }
}
