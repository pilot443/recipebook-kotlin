package com.example.recipebook.data

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.example.recipebook.data.local.AppDatabase
import com.example.recipebook.data.remote.RecipeApi
import com.example.recipebook.data.settings.SettingsRepository
import com.example.recipebook.work.RefreshScheduler
import com.example.recipebook.work.WorkManagerScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

private const val BASE_URL = "https://www.themealdb.com/api/json/v1/1/"

class AppContainer(context: Context) {

    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val json = Json { ignoreUnknownKeys = true }

    val api: RecipeApi = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(client)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(RecipeApi::class.java)

    private val database: AppDatabase = Room.databaseBuilder(
        context.applicationContext,
        AppDatabase::class.java,
        "recipebook.db"
    ).build()

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val settings = SettingsRepository(
        PreferenceDataStoreFactory.create(
            scope = appScope,
            produceFile = { context.applicationContext.preferencesDataStoreFile("settings") }
        )
    )

    val repository = RecipeRepository(api, database.favorites(), database.notes())

    val scheduler: RefreshScheduler = WorkManagerScheduler(context.applicationContext)
}
