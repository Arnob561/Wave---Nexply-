package com.example

import android.app.Application
import coil.ImageLoader
import com.example.data.local.UserPreferencesRepository
import com.example.data.local.WaveDatabase
import com.example.data.provider.AudiusProvider
import com.example.data.provider.ItunesProvider
import com.example.data.provider.JamendoProvider
import com.example.data.provider.LocalMusicProvider
import com.example.data.repository.ArtworkColorExtractor
import com.example.data.repository.DownloadManager
import com.example.data.repository.MusicRepository
import com.example.playback.PlaybackController
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class WaveApplication : Application() {

    lateinit var container: WaveAppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = WaveAppContainer(this)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            container.musicRepository.ensureSeeded()
        }
    }
}

class WaveAppContainer(application: Application) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
        )
        .build()

    private val itunesRetrofit: Retrofit = Retrofit.Builder()
        .baseUrl("https://itunes.apple.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    private val jamendoRetrofit: Retrofit = Retrofit.Builder()
        .baseUrl("https://api.jamendo.com/v3.0/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    val database: WaveDatabase = WaveDatabase.getInstance(application)
    val dao = database.waveDao()

    val userPreferences: UserPreferencesRepository = UserPreferencesRepository(application)

    val imageLoader: ImageLoader = ImageLoader.Builder(application)
        .okHttpClient(okHttpClient)
        .crossfade(true)
        .build()

    val colorExtractor: ArtworkColorExtractor = ArtworkColorExtractor(application, imageLoader)

    private val itunesProvider = ItunesProvider(itunesRetrofit)
    private val audiusProvider = AudiusProvider(okHttpClient, moshi)
    private val jamendoProvider = JamendoProvider(jamendoRetrofit)
    private val localProvider = LocalMusicProvider(application)

    val musicRepository: MusicRepository = MusicRepository(
        dao = dao,
        providers = listOf(audiusProvider, jamendoProvider, itunesProvider),
        localProvider = localProvider
    )

    val downloadManager: DownloadManager = DownloadManager(
        context = application,
        dao = dao,
        okHttpClient = okHttpClient,
        prefs = userPreferences
    )

    val playbackController: PlaybackController = PlaybackController(
        context = application,
        dao = dao,
        repository = musicRepository,
        prefs = userPreferences,
        colorExtractor = colorExtractor
    )
}
