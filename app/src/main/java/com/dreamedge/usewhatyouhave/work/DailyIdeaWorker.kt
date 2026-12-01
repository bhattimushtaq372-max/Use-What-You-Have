package com.dreamedge.usewhatyouhave.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.domain.engine.MatchEngine
import com.dreamedge.usewhatyouhave.domain.model.MatchFilter
import com.dreamedge.usewhatyouhave.domain.repository.ItemRepository
import com.dreamedge.usewhatyouhave.domain.repository.PreferencesRepository
import com.dreamedge.usewhatyouhave.domain.repository.ProjectRepository
import com.dreamedge.usewhatyouhave.presentation.MainActivity
import kotlinx.coroutines.flow.first
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * One idea a day, chosen on the device.
 *
 * The pick is seeded by the calendar date, so it is deterministic and testable — the same
 * day always yields the same idea, and no randomness leaks between runs. Nothing is
 * fetched; the whole catalogue is already in the database.
 */
class DailyIdeaWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params), KoinComponent {

    private val itemRepository: ItemRepository by inject()
    private val projectRepository: ProjectRepository by inject()
    private val preferences: PreferencesRepository by inject()

    override suspend fun doWork(): Result {
        // The user may have revoked the permission since the work was scheduled.
        if (!canNotify()) {
            cancel(applicationContext)
            return Result.success()
        }
        if (!preferences.observeReminderEnabled().value) {
            cancel(applicationContext)
            return Result.success()
        }

        val ownedItems = itemRepository.observeOwned().first()
        val owned = ownedItems.map { it.id }.toSet()
        if (owned.isEmpty()) return Result.success()

        val projects = projectRepository.all()
        if (projects.isEmpty()) return Result.success()

        // Someone whose whole inventory is items they named themselves still gets an idea.
        val kinds = ownedItems.mapNotNull { item -> item.kindOf?.let { item.id to it } }.toMap()

        val match = MatchEngine(projects, kindOf = { kinds[it] }).surprise(
            owned = owned,
            selected = owned.toList(),
            filter = MatchFilter(allowIncomplete = true),
            seed = todaySeed(),
        ) ?: return Result.success()

        notify(match.project.title, match.project.description)
        return Result.success()
    }

    private fun canNotify(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            applicationContext,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun notify(title: String, body: String) {
        val manager = applicationContext.getSystemService(NotificationManager::class.java) ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    applicationContext.getString(R.string.settings_daily_idea),
                    NotificationManager.IMPORTANCE_DEFAULT,
                )
            )
        }

        val open = PendingIntent.getActivity(
            applicationContext,
            0,
            Intent(applicationContext, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_sparkle)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()

        runCatching { NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification) }
    }

    /** Date-seeded: same day, same idea, on any device, in any test. */
    private fun todaySeed(): Int {
        val calendar = Calendar.getInstance()
        return calendar.get(Calendar.YEAR) * 1000 + calendar.get(Calendar.DAY_OF_YEAR)
    }

    companion object {
        private const val WORK_NAME = "daily-idea"
        private const val CHANNEL_ID = "daily_idea"
        private const val NOTIFICATION_ID = 1001

        /**
         * A single 24h periodic request, KEEP policy so re-enabling does not stack a
         * second one. No foreground service, no alarm, no boot receiver — losing the boot
         * receiver only means it reschedules on next launch.
         */
        fun schedule(context: Context, minuteOfDay: Int) {
            val request = PeriodicWorkRequestBuilder<DailyIdeaWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(delayToNext(minuteOfDay), TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }

        /** Minutes until the next occurrence of [minuteOfDay], today or tomorrow. */
        internal fun delayToNext(minuteOfDay: Int, now: Calendar = Calendar.getInstance()): Long {
            val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
            val target = minuteOfDay.coerceIn(0, MINUTES_PER_DAY - 1)
            val delta = target - nowMinutes
            return if (delta > 0) delta.toLong() else (delta + MINUTES_PER_DAY).toLong()
        }

        private const val MINUTES_PER_DAY = 24 * 60
    }
}
