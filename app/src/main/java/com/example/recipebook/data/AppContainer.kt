package com.example.recipebook.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.example.recipebook.data.local.AppDatabase
import com.example.recipebook.data.local.MIGRATION_1_2
import com.example.recipebook.data.remote.RecipeApi
import com.example.recipebook.data.settings.SettingsRepository
import com.example.recipebook.work.RefreshScheduler
import com.example.recipebook.work.WorkManagerScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

private const val BASE_URL = "https://www.themealdb.com/api/json/v1/1/"

class OfflineInterceptor(private val context: Context) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        val caps = manager?.getNetworkCapabilities(manager.activeNetwork)
        if (caps == null || !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            throw IOException("No network")
        }
        return chain.proceed(chain.request())
    }
}

class AppContainer(context: Context) {

    val client: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(OfflineInterceptor(context.applicationContext))
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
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
    ).addMigrations(MIGRATION_1_2).build()

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val settings = SettingsRepository(
        PreferenceDataStoreFactory.create(
            scope = appScope,
            produceFile = { context.applicationContext.preferencesDataStoreFile("settings") }
        )
    )

    val repository = RecipeRepository(
        api,
        database.favorites(),
        database.notes(),
        database.cache(),
        database.shopping(),
        database.plan()
    )

    val scheduler: RefreshScheduler = WorkManagerScheduler(context.applicationContext)
}
