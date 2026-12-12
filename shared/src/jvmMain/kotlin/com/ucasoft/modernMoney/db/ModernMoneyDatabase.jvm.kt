package com.ucasoft.modernMoney.db

import androidx.room.Room
import androidx.room.RoomDatabase
import java.io.File

fun getDatabaseBuilder() : RoomDatabase.Builder<ModernMoneyDatabase> {
    val file = File(getAppDataDir(), "modern_money.db")
    return Room.databaseBuilder<ModernMoneyDatabase>(
        name = file.absolutePath
    )
}

private fun getAppDataDir(): File {
    val os = System.getProperty("os.name").lowercase()
    val userHome = System.getProperty("user.home")

    val baseDir = when {
        os.contains("win") -> {
            System.getenv("LOCALAPPDATA")?.takeIf { it.isNotBlank() }?.let(::File)
                ?: File(userHome, "AppData/Local")
        }
        os.contains("mac") -> File(userHome, "Library/Application Support")
        else -> {
            System.getenv("XDG_DATA_HOME")?.takeIf { it.isNotBlank() }?.let(::File)
                ?: File(userHome, ".local/share")
        }
    }

    return File(baseDir, "UCASoft/ModernMoney").apply { mkdirs() }
}