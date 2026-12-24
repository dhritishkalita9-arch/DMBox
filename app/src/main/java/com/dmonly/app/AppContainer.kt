package com.dmonly.app

import android.content.Context
import com.dmonly.app.data.DmOnlyDatabaseHelper
import com.dmonly.app.data.QuarantineRepository
import com.dmonly.app.data.RulesPreferences
import com.dmonly.app.engine.DebugNotificationSimulator
import com.dmonly.app.engine.FilterEngine
import com.dmonly.app.engine.NotificationDeduplicator
import com.dmonly.app.service.AlertDispatcher

/**
 * Manual constructor dependency injection container.
 * Avoids Hilt/Dagger bytecode and reflection overhead to stay under 4 MB.
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val databaseHelper by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { DmOnlyDatabaseHelper(appContext) }
    val quarantineRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { QuarantineRepository(databaseHelper) }
    val rulesPreferences by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { RulesPreferences(appContext) }

    val filterEngine by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { FilterEngine() }
    val deduplicator by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { NotificationDeduplicator() }
    val alertDispatcher by lazy(LazyThreadSafetyMode.SYNCHRONIZED) { AlertDispatcher(appContext) }

    val simulator by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        DebugNotificationSimulator(
            filterEngine = filterEngine,
            quarantineRepository = quarantineRepository,
            alertDispatcher = alertDispatcher,
            rulesPreferences = rulesPreferences
        )
    }
}
