package contexpo.croppedia.app.feature.weather

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import contexpo.croppedia.app.core.settings.SettingsRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.io.IOException
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Lets the worker (created by WorkManager, not Hilt) reach the Hilt graph. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WeatherWorkerEntryPoint {
    fun weatherCheck(): WeatherCheck

    fun settings(): SettingsRepository
}

/** The daily background check: network problems are retried with backoff, then it waits for tomorrow. */
class WeatherCheckWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(applicationContext, WeatherWorkerEntryPoint::class.java)
        if (!entryPoint.settings().weatherAlertsEnabled.first()) return Result.success()

        return try {
            entryPoint.weatherCheck().run(notify = true)
            Result.success()
        } catch (error: IOException) {
            Log.w(TAG, "Weather check failed (network), will retry", error)
            Result.retry()
        } catch (error: WeatherException) {
            Log.e(TAG, "Weather check failed", error)
            if (error.retryable) Result.retry() else Result.failure()
        }
    }

    private companion object {
        const val TAG = "WeatherCheckWorker"
    }
}

@Singleton
class WeatherScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val workManager: WorkManager get() = WorkManager.getInstance(context)

    private val needsNetwork = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    /** Once a day, first run at the next 07:00. Keeps an existing schedule, so calling it again is harmless. */
    fun schedule(now: LocalDateTime = LocalDateTime.now()) {
        val request = PeriodicWorkRequestBuilder<WeatherCheckWorker>(1, TimeUnit.DAYS)
            .setConstraints(needsNetwork)
            .setInitialDelay(Duration.between(now, nextRun(now)))
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
            .build()
        workManager.enqueueUniquePeriodicWork(DAILY_WORK, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** One check as soon as there is a connection (after the user picks a place). */
    fun checkSoon() {
        val request = OneTimeWorkRequestBuilder<WeatherCheckWorker>()
            .setConstraints(needsNetwork)
            .build()
        workManager.enqueueUniqueWork(NOW_WORK, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel() {
        workManager.cancelUniqueWork(DAILY_WORK)
    }

    companion object {
        private const val DAILY_WORK = "weather_check_daily"
        private const val NOW_WORK = "weather_check_now"
        private val RUN_AT = LocalTime.of(7, 0)

        /** The next moment strictly after [now] at which the check should run (07:00). */
        fun nextRun(now: LocalDateTime): LocalDateTime {
            val today = now.toLocalDate().atTime(RUN_AT)
            return if (now.isBefore(today)) today else today.plusDays(1)
        }
    }
}
