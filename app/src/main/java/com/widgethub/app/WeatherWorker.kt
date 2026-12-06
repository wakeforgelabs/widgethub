package com.widgethub.app

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.widgethub.app.widgets.NothingRedWeatherWidget
import com.widgethub.app.widgets.WeatherWidget
import com.widgethub.app.widgets.WindCompassWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Periodic weather refresh (every 30 min, only when online).
 * On success the live result is cached; on failure the previous cache stays
 * and the widgets keep showing the labelled sample — never a crash, never
 * a fake "live" reading.
 */
class WeatherWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val live = WeatherRepository.fetchCurrent(applicationContext)
        if (live != null) {
            WeatherRepository.save(applicationContext, live)
        }
        WeatherWidget.refresh(applicationContext)
        WindCompassWidget.refresh(applicationContext)
        NothingRedWeatherWidget.refresh(applicationContext)
        Result.success()
    }
}
