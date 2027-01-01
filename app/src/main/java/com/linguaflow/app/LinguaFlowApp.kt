package com.linguaflow.app

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.linguaflow.app.core.data.CurriculumRepository
import com.linguaflow.app.core.data.DictionaryDatabase
import com.linguaflow.app.core.data.ExerciseBankRepository
import com.linguaflow.app.core.data.LessonsDatabase
import com.linguaflow.app.core.notify.StreakReminderWorker
import com.linguaflow.app.core.profile.ProfileManager
import com.linguaflow.app.core.session.ScreenTimeTracker
import com.linguaflow.app.ui.visual.ArtBitmapCache
import java.util.concurrent.Executors

class LinguaFlowApp : Application() {
    @Volatile var databasesUnpacked: Boolean = false
        private set
    private val readyListeners = mutableListOf<() -> Unit>()

    override fun onCreate() {
        super.onCreate()
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        CurriculumRepository.init(this)
        ExerciseBankRepository.init(this)
        ProfileManager.init(this)
        com.linguaflow.app.core.update.AutoUpdate.start(this)
        ScreenTimeTracker.register(this)
        Executors.newSingleThreadExecutor().execute {
            ArtBitmapCache.preloadPack(this)
            LessonsDatabase.ensureOpen(this)
            DictionaryDatabase.ensureOpen(this)
            databasesUnpacked = true
            val snapshot = synchronized(readyListeners) {
                val c = readyListeners.toList(); readyListeners.clear(); c
            }
            snapshot.forEach { it.invoke() }
        }
        try { StreakReminderWorker.schedule(this) } catch (_: Throwable) {}
    }

    fun onDatabasesReady(listener: () -> Unit) {
        if (databasesUnpacked) { listener(); return }
        synchronized(readyListeners) {
            if (databasesUnpacked) listener() else readyListeners.add(listener)
        }
    }
}
