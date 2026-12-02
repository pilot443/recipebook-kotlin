// WorkManager: Не менее 1 фоновой задачи. WorkManager — для обновления сохранённых рецептов.

package com.example.recipebook.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.recipebook.RecipeApplication
import com.example.recipebook.data.NetworkError
import kotlin.coroutines.cancellation.CancellationException

const val KEY_CHECKED = "checked"
const val KEY_CHANGED = "changed"
const val KEY_ERROR = "error"
const val MAX_ATTEMPTS = 3

class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as RecipeApplication).container
        return try {
            val result = container.repository.refreshFavorites()
            container.settings.saveRefresh(result, System.currentTimeMillis())
            Result.success(workDataOf(KEY_CHECKED to result.checked, KEY_CHANGED to result.changed))
        } catch (e: CancellationException) {
            throw e
        } catch (e: NetworkError) {
            if (runAttemptCount < MAX_ATTEMPTS) Result.retry()
            else Result.failure(workDataOf(KEY_ERROR to "network"))
        } catch (e: Exception) {
            Result.failure(workDataOf(KEY_ERROR to (e.javaClass.simpleName)))
        }
    }
}
