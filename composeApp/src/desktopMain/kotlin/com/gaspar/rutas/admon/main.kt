package com.gaspar.rutas.admon

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.ui.window.WindowPlacement
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.gaspar.rutas.admon.data.RutasAdmonDatabase
import com.gaspar.rutas.admon.ui.App
import rutas_admon.composeapp.generated.resources.Res
import rutas_admon.composeapp.generated.resources.tekins_icon
import kotlinx.coroutines.Dispatchers
import java.io.File

import java.io.RandomAccessFile
import java.nio.channels.FileLock
import javax.swing.JOptionPane
import kotlin.system.exitProcess

fun main() {
    val appDir = File(System.getProperty("user.home"), ".rutas_admon")
    if (!appDir.exists()) {
        appDir.mkdirs()
    }
    
    val lockFile = File(appDir, "app.lock")
    try {
        val randomAccessFile = RandomAccessFile(lockFile, "rw")
        val fileChannel = randomAccessFile.channel
        val lock: FileLock? = fileChannel.tryLock()
        
        if (lock == null) {
            JOptionPane.showMessageDialog(null, "La aplicación Tekins Senderismo ya está en ejecución.", "Atención", JOptionPane.WARNING_MESSAGE)
            exitProcess(0)
        }
    } catch (e: Exception) {
        JOptionPane.showMessageDialog(null, "Error al verificar instancia única: ${e.message}", "Error", JOptionPane.ERROR_MESSAGE)
        exitProcess(1)
    }

    application {
        val dbFile = File(appDir, "rutas_admon.db")

    val db = Room.databaseBuilder<RutasAdmonDatabase>(
        name = dbFile.absolutePath
    )
    .setDriver(BundledSQLiteDriver())
    .setQueryCoroutineContext(Dispatchers.IO)
    .fallbackToDestructiveMigration(true)
    .build()

    var windowTitle by remember { mutableStateOf("Tekins Senderismo Admon") }

    val windowState = rememberWindowState(placement = WindowPlacement.Maximized)

    Window(
        onCloseRequest = {
            com.gaspar.rutas.admon.sync.SessionManager.setLoggedInGroupId(null)
            exitApplication()
        },
        title = windowTitle,
        state = windowState,
        icon = org.jetbrains.compose.resources.painterResource(Res.drawable.tekins_icon)
    ) {
        App(
            db = db,
            onTitleChanged = { windowTitle = it },
            onExitApp = { exitApplication() }
        )
    }
    }
}
