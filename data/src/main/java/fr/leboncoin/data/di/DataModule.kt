package fr.leboncoin.data.di

import androidx.room.Room
import fr.leboncoin.data.BuildConfig
import fr.leboncoin.data.local.AlbumDatabase
import fr.leboncoin.data.network.api.AlbumApiService
import fr.leboncoin.data.repository.AlbumRepositoryImpl
import fr.leboncoin.domain.repository.AlbumRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.android.ext.koin.androidContext
import org.koin.core.qualifier.named
import org.koin.dsl.module
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.create
import java.util.concurrent.TimeUnit

const val IO_DISPATCHER = "io_dispatcher"
private const val USER_AGENT = "LeboncoinApp/1.0"
private const val TIMEOUT_SECONDS = 30L

val dataModule = module {

    single<CoroutineDispatcher>(named(IO_DISPATCHER)) { Dispatchers.IO }

    single<Json> {
        Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
        }
    }

    single<OkHttpClient> {
        val builder = OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", USER_AGENT)
                    .build()
                chain.proceed(request)
            }

        if (BuildConfig.DEBUG) {
            val loggingInterceptor = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            builder.addInterceptor(loggingInterceptor)
        }

        builder.build()
    }

    single<Retrofit> {
        Retrofit.Builder()
            .baseUrl(AlbumApiService.BASE_URL)
            .client(get<OkHttpClient>())
            .addConverterFactory(get<Json>().asConverterFactory("application/json".toMediaType()))
            .build()
    }

    single<AlbumApiService> { get<Retrofit>().create<AlbumApiService>() }

    single<AlbumDatabase> {
        Room.databaseBuilder(
            androidContext(),
            AlbumDatabase::class.java,
            AlbumDatabase.DATABASE_NAME,
        ).build()
    }

    single { get<AlbumDatabase>().albumDao() }
    single { get<AlbumDatabase>().favoriteDao() }

    single<AlbumRepository> {
        AlbumRepositoryImpl(
            apiService = get(),
            albumDao = get(),
            favoriteDao = get(),
            ioDispatcher = get(named(IO_DISPATCHER)),
        )
    }
}
