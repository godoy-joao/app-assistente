package dev.godoy.assistente

import android.app.Application
import android.content.Context
import androidx.room.Room
import dev.godoy.assistente.data.AppDatabase
import dev.godoy.assistente.notifications.Notifications

class AssistenteApp : Application() {

    lateinit var repository: AssistantRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val db = Room.databaseBuilder(this, AppDatabase::class.java, "assistente.db").build()
        repository = AssistantRepository(this, db)
        Notifications.createChannels(this)
    }
}

val Context.repository: AssistantRepository
    get() = (applicationContext as AssistenteApp).repository
