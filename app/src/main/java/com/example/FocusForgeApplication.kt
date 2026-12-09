package com.example

import android.app.Application
import com.example.billing.BillingManager
import com.example.data.local.FocusForgeDatabase
import com.example.data.preferences.PreferencesRepository
import com.example.data.repository.BlockerRepository
import com.example.data.repository.FocusRepository
import com.example.data.repository.TaskRepository
import com.example.timer.NotificationHelper
import com.example.timer.TimerStateHolder

class AppContainer(application: Application) {
    private val database = FocusForgeDatabase.getInstance(application)
    val preferencesRepository = PreferencesRepository(application)
    val focusRepository = FocusRepository(database.focusDao(), database.presetDao())
    val taskRepository = TaskRepository(database.taskDao())
    val blockerRepository = BlockerRepository(application, database.blockerDao())
    val notificationHelper = NotificationHelper(application)
    val timerStateHolder = TimerStateHolder(
        context = application,
        preferencesRepository = preferencesRepository,
        focusRepository = focusRepository,
        notificationHelper = notificationHelper
    )
    val billingManager = BillingManager(application, preferencesRepository)
}

class FocusForgeApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
