package com.appfitness.di

import android.content.Context
import androidx.room.Room
import com.appfitness.data.local.AppDatabase
import com.appfitness.data.local.NutritionDao
import com.appfitness.data.local.TokenManager
import com.appfitness.data.local.TrackingDao
import com.appfitness.data.local.WorkoutDao
import com.appfitness.data.remote.AuthApi
import com.appfitness.data.remote.AuthInterceptor
import com.appfitness.data.remote.NutritionApi
import com.appfitness.data.remote.TokenAuthenticator
import com.appfitness.data.remote.TrackingApi
import com.appfitness.data.remote.WorkoutApi
import com.appfitness.data.repository.AuthRepositoryImpl
import com.appfitness.data.repository.NutritionRepositoryImpl
import com.appfitness.data.repository.TrackingRepositoryImpl
import com.appfitness.data.repository.WorkoutRepositoryImpl
import com.appfitness.domain.repository.AuthRepository
import com.appfitness.domain.repository.NutritionRepository
import com.appfitness.domain.repository.TrackingRepository
import com.appfitness.domain.repository.WorkoutRepository
import com.appfitness.domain.usecase.AddTrackingEntryUseCase
import com.appfitness.domain.usecase.GenerateNutritionPlanUseCase
import com.appfitness.domain.usecase.GetDailyNutritionLogUseCase
import com.appfitness.domain.usecase.GetNutritionPlanUseCase
import com.appfitness.domain.usecase.GetTrackingHistoryUseCase
import com.appfitness.domain.usecase.GetWorkoutPlansUseCase
import com.appfitness.domain.usecase.LogMealUseCase
import com.appfitness.domain.usecase.LogWorkoutSessionUseCase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    /**
     * 10.0.2.2 es el alias del localhost de la máquina anfitriona
     * cuando se ejecuta en el emulador de Android Studio.
     * Para dispositivo físico, usar la IP local del backend.
     * TODO: mover a BuildConfig por buildType.
     */
    private const val BASE_URL = "http://10.0.2.2:3000/"

    // ─────────────── Almacenamiento seguro ───────────────

    @Provides
    @Singleton
    fun provideTokenManager(@ApplicationContext context: Context): TokenManager =
        TokenManager(context)

    // ─────────────── Base de datos local (Room) ───────────────

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "appfitness.db")
            // v1 → v2 renombró workout_plans.category a goalType.
            // Aceptable en desarrollo; sustituir por Migration antes de release.
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideWorkoutDao(db: AppDatabase): WorkoutDao = db.workoutDao

    @Provides
    fun provideNutritionDao(db: AppDatabase): NutritionDao = db.nutritionDao

    @Provides
    fun provideTrackingDao(db: AppDatabase): TrackingDao = db.trackingDao

    // ─────────────── Red (OkHttp + Retrofit) ───────────────

    /**
     * Retrofit "desnudo" SOLO para AuthApi: sin AuthInterceptor ni Authenticator.
     * Evita la dependencia circular TokenAuthenticator → AuthApi → OkHttp → TokenAuthenticator.
     */
    @Provides
    @Singleton
    @Named("authRetrofit")
    fun provideAuthRetrofit(): Retrofit {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        val client = OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideAuthApi(@Named("authRetrofit") retrofit: Retrofit): AuthApi =
        retrofit.create(AuthApi::class.java)

    /**
     * Cliente principal: añade el Bearer token a cada petición (AuthInterceptor)
     * y refresca automáticamente en 401 (TokenAuthenticator).
     */
    @Provides
    @Singleton
    fun provideOkHttpClient(tokenManager: TokenManager, authApi: AuthApi): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        return OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenManager))
            .authenticator(TokenAuthenticator(tokenManager, authApi))
            .addInterceptor(logging)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    @Provides
    @Singleton
    fun provideWorkoutApi(retrofit: Retrofit): WorkoutApi = retrofit.create(WorkoutApi::class.java)

    @Provides
    @Singleton
    fun provideNutritionApi(retrofit: Retrofit): NutritionApi = retrofit.create(NutritionApi::class.java)

    @Provides
    @Singleton
    fun provideTrackingApi(retrofit: Retrofit): TrackingApi = retrofit.create(TrackingApi::class.java)

    // ─────────────── Repositorios ───────────────

    @Provides
    @Singleton
    fun provideAuthRepository(api: AuthApi, tokenManager: TokenManager): AuthRepository =
        AuthRepositoryImpl(api, tokenManager)

    @Provides
    @Singleton
    fun provideWorkoutRepository(dao: WorkoutDao, api: WorkoutApi): WorkoutRepository =
        WorkoutRepositoryImpl(dao, api)

    @Provides
    @Singleton
    fun provideNutritionRepository(dao: NutritionDao, api: NutritionApi): NutritionRepository =
        NutritionRepositoryImpl(dao, api)

    @Provides
    @Singleton
    fun provideTrackingRepository(dao: TrackingDao, api: TrackingApi): TrackingRepository =
        TrackingRepositoryImpl(dao, api)

    // ─────────────── Use Cases ───────────────

    @Provides
    fun provideGetWorkoutPlansUseCase(repo: WorkoutRepository) = GetWorkoutPlansUseCase(repo)

    @Provides
    fun provideLogWorkoutSessionUseCase(repo: WorkoutRepository) = LogWorkoutSessionUseCase(repo)

    @Provides
    fun provideGetNutritionPlanUseCase(repo: NutritionRepository) = GetNutritionPlanUseCase(repo)

    @Provides
    fun provideGenerateNutritionPlanUseCase(repo: NutritionRepository) = GenerateNutritionPlanUseCase(repo)

    @Provides
    fun provideGetDailyNutritionLogUseCase(repo: NutritionRepository) = GetDailyNutritionLogUseCase(repo)

    @Provides
    fun provideLogMealUseCase(repo: NutritionRepository) = LogMealUseCase(repo)

    @Provides
    fun provideGetTrackingHistoryUseCase(repo: TrackingRepository) = GetTrackingHistoryUseCase(repo)

    @Provides
    fun provideAddTrackingEntryUseCase(repo: TrackingRepository) = AddTrackingEntryUseCase(repo)
}
