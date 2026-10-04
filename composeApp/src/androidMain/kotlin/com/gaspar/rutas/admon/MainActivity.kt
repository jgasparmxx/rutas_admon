package com.gaspar.rutas.admon

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.gaspar.rutas.admon.data.RutasAdmonDatabase
import com.gaspar.rutas.admon.ui.App
import kotlinx.coroutines.Dispatchers

class MainActivity : ComponentActivity() {
    companion object {
        lateinit var appContext: android.content.Context
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appContext = applicationContext.applicationContext

        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val logFile = java.io.File(applicationContext.getExternalFilesDir(null), "crash_log.txt")
                logFile.writeText("Crash in thread ${thread.name}:\n" + android.util.Log.getStackTraceString(throwable))
            } catch (e: Exception) {
                // Ignore
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }

        val dbFile = applicationContext.getDatabasePath("rutas_admon.db")
        val db = Room.databaseBuilder<RutasAdmonDatabase>(
            context = applicationContext,
            name = dbFile.absolutePath
        )
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .fallbackToDestructiveMigration(true)
        .build()

        setContent {
            App(
                db = db,
                onExitApp = {
                    finishAffinity()
                }
            )
        }
    }
}
