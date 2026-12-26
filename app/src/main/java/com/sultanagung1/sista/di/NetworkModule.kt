package com.sultanagung1.sista.di

import android.content.Context
import com.sultanagung1.sista.core.network.ApiClient
import com.sultanagung1.sista.core.network.AuthInterceptor
import com.sultanagung1.sista.core.network.IdempotencyInterceptor
import com.sultanagung1.sista.core.storage.SessionManager
import com.sultanagung1.sista.core.util.Constants
import com.sultanagung1.sista.data.api.*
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
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor {
        return HttpLoggingInterceptor().apply {
            level = if (com.sultanagung1.sista.BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.HEADERS
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
            redactHeader("Authorization")
            redactHeader("Cookie")
            redactHeader("Set-Cookie")
            redactHeader("X-XSRF-TOKEN")
            redactHeader("X-SPMB-Upload-Token")
        }
    }

    @Provides
    @Singleton
    fun provideAuthInterceptor(
        @ApplicationContext context: Context,
        sessionManager: SessionManager,
        localStore: com.sultanagung1.sista.data.local.SulaoneLocalStore,
        database: com.sultanagung1.sista.data.local.SistaDatabase,
    ): AuthInterceptor {
        return AuthInterceptor(
            sessionManager = sessionManager,
            onAccountDeactivated = {
                runCatching { localStore.clearAllUserData() }
                runCatching { database.clearAllTables() }
                com.sultanagung1.sista.core.security.SessionArtifactCleaner.purgeLocalUserFileArtifacts(context)
            },
        )
    }

    @Provides
    @Singleton
    fun provideLanguageInterceptor(@ApplicationContext context: Context): com.sultanagung1.sista.core.network.LanguageInterceptor {
        return com.sultanagung1.sista.core.network.LanguageInterceptor {
            com.sultanagung1.sista.core.accessibility.AppLocale.headerValue(context)
        }
    }

    @Provides
    @Singleton
    fun provideNetworkPerformanceInterceptor(): com.sultanagung1.sista.core.telemetry.NetworkPerformanceInterceptor {
        return com.sultanagung1.sista.core.telemetry.NetworkPerformanceInterceptor()
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        authInterceptor: AuthInterceptor,
        languageInterceptor: com.sultanagung1.sista.core.network.LanguageInterceptor,
        loggingInterceptor: HttpLoggingInterceptor,
        networkPerformanceInterceptor: com.sultanagung1.sista.core.telemetry.NetworkPerformanceInterceptor
    ): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(networkPerformanceInterceptor)
            .addInterceptor(IdempotencyInterceptor())
            .addInterceptor(authInterceptor)
            .addInterceptor(languageInterceptor)
            .addInterceptor(loggingInterceptor)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl(Constants.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideApiClient(
        @ApplicationContext context: Context,
        sessionManager: SessionManager,
        okHttpClient: OkHttpClient,
        retrofit: Retrofit,
    ): ApiClient {
        return ApiClient(
            context = context,
            sessionManager = sessionManager,
            okHttpClient = okHttpClient,
            retrofit = retrofit,
        )
    }

    // 33 Retrofit API Services
    @Provides
    @Singleton
    fun provideAuthApiService(retrofit: Retrofit): AuthApiService =
        retrofit.create(AuthApiService::class.java)

    @Provides
    @Singleton
    fun provideCapabilitiesApiService(retrofit: Retrofit): CapabilitiesApiService =
        retrofit.create(CapabilitiesApiService::class.java)

    @Provides
    @Singleton
    fun provideStudentApiService(retrofit: Retrofit): StudentApiService =
        retrofit.create(StudentApiService::class.java)

    @Provides
    @Singleton
    fun provideAttendanceApiService(retrofit: Retrofit): AttendanceApiService =
        retrofit.create(AttendanceApiService::class.java)

    @Provides
    @Singleton
    fun provideCbtApiService(retrofit: Retrofit): CbtApiService =
        retrofit.create(CbtApiService::class.java)

    @Provides
    @Singleton
    fun provideTeacherApiService(retrofit: Retrofit): TeacherApiService =
        retrofit.create(TeacherApiService::class.java)

    @Provides
    @Singleton
    fun provideParentApiService(retrofit: Retrofit): ParentApiService =
        retrofit.create(ParentApiService::class.java)

    @Provides
    @Singleton
    fun provideAdminApiService(retrofit: Retrofit): AdminApiService =
        retrofit.create(AdminApiService::class.java)

    @Provides
    @Singleton
    fun provideChatApiService(retrofit: Retrofit): ChatApiService =
        retrofit.create(ChatApiService::class.java)

    @Provides
    @Singleton
    fun provideNotificationApiService(retrofit: Retrofit): NotificationApiService =
        retrofit.create(NotificationApiService::class.java)

    @Provides
    @Singleton
    fun provideAnalyticsApiService(retrofit: Retrofit): AnalyticsApiService =
        retrofit.create(AnalyticsApiService::class.java)

    @Provides
    @Singleton
    fun provideDisciplineApiService(retrofit: Retrofit): DisciplineApiService =
        retrofit.create(DisciplineApiService::class.java)

    @Provides
    @Singleton
    fun provideLibraryApiService(retrofit: Retrofit): LibraryApiService =
        retrofit.create(LibraryApiService::class.java)

    @Provides
    @Singleton
    fun provideExtracurricularApiService(retrofit: Retrofit): ExtracurricularApiService =
        retrofit.create(ExtracurricularApiService::class.java)

    @Provides
    @Singleton
    fun provideAchievementApiService(retrofit: Retrofit): AchievementApiService =
        retrofit.create(AchievementApiService::class.java)

    @Provides
    @Singleton
    fun provideEvaluationApiService(retrofit: Retrofit): EvaluationApiService =
        retrofit.create(EvaluationApiService::class.java)

    @Provides
    @Singleton
    fun provideQuestionBankApiService(retrofit: Retrofit): QuestionBankApiService =
        retrofit.create(QuestionBankApiService::class.java)

    @Provides
    @Singleton
    fun provideRaporApiService(retrofit: Retrofit): ERaporApiService =
        retrofit.create(ERaporApiService::class.java)

    @Provides
    @Singleton
    fun provideDailyAssessmentApiService(retrofit: Retrofit): DailyAssessmentMobileApiService =
        retrofit.create(DailyAssessmentMobileApiService::class.java)

    @Provides
    @Singleton
    fun provideElearningApiService(retrofit: Retrofit): ElearningMobileApiService =
        retrofit.create(ElearningMobileApiService::class.java)

    @Provides
    @Singleton
    fun provideCounselingApiService(retrofit: Retrofit): CounselingMobileApiService =
        retrofit.create(CounselingMobileApiService::class.java)

    @Provides
    @Singleton
    fun provideStudentProfileApiService(retrofit: Retrofit): StudentProfileApiService =
        retrofit.create(StudentProfileApiService::class.java)

    @Provides
    @Singleton
    fun provideCalendarApiService(retrofit: Retrofit): CalendarMobileApiService =
        retrofit.create(CalendarMobileApiService::class.java)

    @Provides
    @Singleton
    fun provideSpmbApiService(retrofit: Retrofit): SpmbMobileApiService =
        retrofit.create(SpmbMobileApiService::class.java)

    @Provides
    @Singleton
    fun provideUksApiService(retrofit: Retrofit): UksMobileApiService =
        retrofit.create(UksMobileApiService::class.java)

    @Provides
    @Singleton
    fun provideTeachingJournalApiService(retrofit: Retrofit): TeachingJournalMobileApiService =
        retrofit.create(TeachingJournalMobileApiService::class.java)

    // Sesi Kelas Hidup 
    @Provides
    @Singleton
    fun provideClassSessionApiService(retrofit: Retrofit): ClassSessionApiService =
        retrofit.create(ClassSessionApiService::class.java)

    @Provides
    @Singleton
    fun provideContextualHomeApiService(retrofit: Retrofit): ContextualHomeApiService =
        retrofit.create(ContextualHomeApiService::class.java)

    @Provides
    @Singleton
    fun provideParentExperienceApiService(retrofit: Retrofit): ParentExperienceApiService =
        retrofit.create(ParentExperienceApiService::class.java)

    @Provides
    @Singleton
    fun provideSyncApiService(retrofit: Retrofit): SyncApiService =
        retrofit.create(SyncApiService::class.java)

    @Provides
    @Singleton
    fun provideTahsinApiService(retrofit: Retrofit): TahsinApiService =
        retrofit.create(TahsinApiService::class.java)

    @Provides
    @Singleton
    fun provideScannerApiService(retrofit: Retrofit): ScannerMobileApiService =
        retrofit.create(ScannerMobileApiService::class.java)

    @Provides
    @Singleton
    fun provideStudentLeaveApiService(retrofit: Retrofit): StudentLeaveApiService =
        retrofit.create(StudentLeaveApiService::class.java)

    @Provides
    @Singleton
    fun provideProfileChangeApiService(retrofit: Retrofit): ProfileChangeApiService =
        retrofit.create(ProfileChangeApiService::class.java)

    @Provides
    @Singleton
    fun provideP5ReportApiService(retrofit: Retrofit): P5ReportApiService =
        retrofit.create(P5ReportApiService::class.java)

    @Provides
    @Singleton
    fun provideAssetDamageReportApiService(retrofit: Retrofit): AssetDamageReportApiService =
        retrofit.create(AssetDamageReportApiService::class.java)

    @Provides
    @Singleton
    fun provideDutyAndGatePassApiService(retrofit: Retrofit): DutyAndGatePassApiService =
        retrofit.create(DutyAndGatePassApiService::class.java)

    @Provides
    @Singleton
    fun provideBusiAndMentorApiService(retrofit: Retrofit): BusiAndMentorApiService =
        retrofit.create(BusiAndMentorApiService::class.java)

    @Provides
    @Singleton
    fun provideSnbpAndUniversityPlanApiService(retrofit: Retrofit): SnbpAndUniversityPlanApiService =
        retrofit.create(SnbpAndUniversityPlanApiService::class.java)

    @Provides
    @Singleton
    fun provideGraduationDocumentApiService(retrofit: Retrofit): GraduationDocumentApiService =
        retrofit.create(GraduationDocumentApiService::class.java)
}
