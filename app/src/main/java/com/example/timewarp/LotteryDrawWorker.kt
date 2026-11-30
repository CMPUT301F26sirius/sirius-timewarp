package com.example.timewarp

import android.content.Context
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.timewarp.domain.usecase.LotteryDrawPollerUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException

/*
 * Background job that checks for lotteries ready to be drawn. Runs through Android's
 * WorkManager, so it keeps working even when the app isn't open.
 */

// Debug tag
const val TAG = "LotteryDrawWorker"

/**
 * Responsible for running one lottery draw check in the background.
 *
 * WorkManager creates and runs this worker on a schedule. Each run asks the poller to
 * check every lottery once and draw any that are due. If the check fails, WorkManager
 * is told to try again later.
 *
 * @param appContext The app's context, supplied by WorkManager
 * @param workerParams Settings for this run, supplied by WorkManager
 * @property poller Checks the lotteries and draws the ones that are ready
 */
@HiltWorker
class LotteryDrawWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val poller: LotteryDrawPollerUseCase,
) : CoroutineWorker(appContext, workerParams) {
    // Attempt to call pollOnce
    override suspend fun doWork(): Result {
        return try {
            poller.pollOnce()
            Result.success()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            Log.e(TAG, "Lottery draw poll failed; scheduling retry", error)
            Result.retry()
        }
    }
}
