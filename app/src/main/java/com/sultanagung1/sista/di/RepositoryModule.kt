package com.sultanagung1.sista.di

import com.sultanagung1.sista.core.network.ApiClient
import com.sultanagung1.sista.core.storage.SessionManager
import com.sultanagung1.sista.core.widget.WidgetSnapshotStore
import com.sultanagung1.sista.data.api.*
import com.sultanagung1.sista.data.local.SistaDatabase
import com.sultanagung1.sista.data.local.SulaoneLocalStore
import com.sultanagung1.sista.data.repository.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideAuthRepository(
        @dagger.hilt.android.qualifiers.ApplicationContext context: android.content.Context,
        apiClient: ApiClient,
        sessionManager: SessionManager,
        localStore: SulaoneLocalStore,
        database: SistaDatabase,
        downloadManager: com.sultanagung1.sista.core.document.DownloadManager,
        widgetSnapshots: WidgetSnapshotStore,
        localeSync: LocaleSync,
        messages: FallbackMessages
    ): AuthRepository = AuthRepository(
        apiClient = apiClient,
        sessionManager = sessionManager,
        userDao = database.userDao(),
        widgetSnapshots = widgetSnapshots,
        localeSync = localeSync,
        messages = messages,
        localStore = localStore,
        onClearExternalStores = {
            database.clearAllTables()
            downloadManager.clearLocalDownloads()
            com.sultanagung1.sista.core.security.SessionArtifactCleaner.purgeLocalUserFileArtifacts(context)
        },
    )

    @Provides
    @Singleton
    fun provideFallbackMessages(@dagger.hilt.android.qualifiers.ApplicationContext context: android.content.Context): FallbackMessages =
        FallbackMessages(context)

    @Provides
    @Singleton
    fun provideLocaleSync(apiClient: ApiClient, @dagger.hilt.android.qualifiers.ApplicationContext context: android.content.Context): LocaleSync =
        LocaleSync(apiClient, context)

    @Provides
    @Singleton
    fun provideCapabilitiesRepository(
        api: CapabilitiesApiService,
        sessionManager: SessionManager
    ): CapabilitiesRepository = CapabilitiesRepository(api, sessionManager)

    @Provides
    @Singleton
    fun provideFeatureUsageRepository(
        database: SistaDatabase,
        sessionManager: SessionManager
    ): FeatureUsageRepository = FeatureUsageRepository(database.featureUsageDao(), sessionManager)

    @Provides
    @Singleton
    fun provideStudentRepository(
        apiClient: ApiClient,
        localStore: SulaoneLocalStore,
        widgetSnapshots: WidgetSnapshotStore,
        messages: FallbackMessages
    ): StudentRepository = StudentRepository(apiClient, localStore, widgetSnapshots, messages)

    @Provides
    @Singleton
    fun provideAttendanceRepository(apiClient: ApiClient): AttendanceRepository = AttendanceRepository(apiClient)

    @Provides
    @Singleton
    fun provideCbtRepository(apiClient: ApiClient, messages: FallbackMessages): CbtRepository =
        CbtRepository(apiClient, messages)

    @Provides
    @Singleton
    fun provideTeacherRepository(apiClient: ApiClient, messages: FallbackMessages): TeacherRepository =
        TeacherRepository(apiClient, messages)

    @Provides
    @Singleton
    fun provideParentRepository(
        apiClient: ApiClient,
        widgetSnapshots: WidgetSnapshotStore
    ): ParentRepository = ParentRepository(apiClient, widgetSnapshots)

    @Provides
    @Singleton
    fun provideAdminRepository(apiClient: ApiClient, messages: FallbackMessages): AdminRepository =
        AdminRepository(apiClient, messages)

    @Provides
    @Singleton
    fun provideChatRepository(apiClient: ApiClient, sessionManager: SessionManager): ChatRepository =
        ChatRepository(apiClient, sessionManager)

    @Provides
    @Singleton
    fun provideNotificationRepository(apiClient: ApiClient): NotificationRepository =
        NotificationRepository(apiClient)

    @Provides
    @Singleton
    fun provideAnalyticsRepository(apiClient: ApiClient): AnalyticsRepository =
        AnalyticsRepository(apiClient)

    @Provides
    @Singleton
    fun provideProfileRepository(apiClient: ApiClient): ProfileRepository =
        ProfileRepository(apiClient)

    @Provides
    @Singleton
    fun provideDisciplineRepository(disciplineApi: DisciplineApiService): DisciplineRepository =
        DisciplineRepository(disciplineApi)

    @Provides
    @Singleton
    fun provideLibraryRepository(libraryApi: LibraryApiService): LibraryRepository =
        LibraryRepository(libraryApi)

    @Provides
    @Singleton
    fun provideScannerRepository(scannerApi: ScannerMobileApiService): ScannerRepository =
        ScannerRepository(scannerApi)

    @Provides
    @Singleton
    fun provideExtracurricularRepository(extracurricularApi: ExtracurricularApiService): ExtracurricularRepository =
        ExtracurricularRepository(extracurricularApi)

    @Provides
    @Singleton
    fun provideAchievementRepository(achievementApi: AchievementApiService): AchievementRepository =
        AchievementRepository(achievementApi)

    @Provides
    @Singleton
    fun provideEvaluationRepository(evaluationApi: EvaluationApiService): EvaluationRepository =
        EvaluationRepository(evaluationApi)

    @Provides
    @Singleton
    fun provideQuestionBankRepository(questionBankApi: QuestionBankApiService, messages: FallbackMessages): QuestionBankRepository =
        QuestionBankRepository(questionBankApi, messages)

    @Provides
    @Singleton
    fun provideRaporRepository(raporApi: ERaporApiService, messages: FallbackMessages): RaporRepository =
        RaporRepository(raporApi, messages)

    @Provides
    @Singleton
    fun provideDailyAssessmentRepository(dailyAssessmentApi: DailyAssessmentMobileApiService, messages: FallbackMessages): DailyAssessmentRepository =
        DailyAssessmentRepository(dailyAssessmentApi, messages)

    @Provides
    @Singleton
    fun provideElearningMobileRepository(elearningApi: ElearningMobileApiService): ElearningMobileRepository =
        ElearningMobileRepository(elearningApi)

    @Provides
    @Singleton
    fun provideCounselingRepository(counselingApi: CounselingMobileApiService): CounselingRepository =
        CounselingRepository(counselingApi)

    @Provides
    @Singleton
    fun provideBullyingReportRepository(counselingApi: CounselingMobileApiService, messages: FallbackMessages): BullyingReportRepository =
        BullyingReportRepository(counselingApi, messages)

    @Provides
    @Singleton
    fun provideStudentProfileRepository(studentProfileApi: StudentProfileApiService): StudentProfileRepository =
        StudentProfileRepository(studentProfileApi)

    @Provides
    @Singleton
    fun provideUksRepository(uksApi: UksMobileApiService): UksRepository =
        UksRepository(uksApi)

    @Provides
    @Singleton
    fun provideSpmbRepository(spmbApi: SpmbMobileApiService): SpmbRepository =
        SpmbRepository(spmbApi)

    @Provides
    @Singleton
    fun provideCalendarRepository(calendarApi: CalendarMobileApiService): CalendarRepository =
        CalendarRepository(calendarApi)

    @Provides
    @Singleton
    fun provideTeachingJournalRepository(journalApi: TeachingJournalMobileApiService, messages: FallbackMessages): TeachingJournalRepository =
        TeachingJournalRepository(journalApi, messages)

    // Sesi Kelas Hidup - guru, siswa, dan admin/Waka Kurikulum/TU.
    @Provides
    @Singleton
    fun provideClassSessionRepository(
        classSessionApi: ClassSessionApiService,
        widgetSnapshots: WidgetSnapshotStore,
    ): ClassSessionRepository = ClassSessionRepository(classSessionApi, widgetSnapshots)

    @Provides
    @Singleton
    fun provideTahsinRepository(tahsinApi: TahsinApiService): TahsinRepository =
        TahsinRepository(tahsinApi)

    @Provides
    @Singleton
    fun provideAccountSecurityRepository(
        apiClient: ApiClient,
        sessionManager: SessionManager,
        messages: FallbackMessages
    ): AccountSecurityRepository = AccountSecurityRepository(apiClient, sessionManager, messages)

    @Provides
    @Singleton
    fun provideStudentLeaveRepository(
        studentLeaveApi: StudentLeaveApiService,
        messages: FallbackMessages
    ): StudentLeaveRepository = StudentLeaveRepository(studentLeaveApi, messages)

    @Provides
    @Singleton
    fun provideProfileChangeRepository(
        profileChangeApi: ProfileChangeApiService,
        messages: FallbackMessages
    ): ProfileChangeRepository = ProfileChangeRepository(profileChangeApi, messages)

    @Provides
    @Singleton
    fun provideP5ReportRepository(
        p5ReportApi: P5ReportApiService,
        messages: FallbackMessages
    ): P5ReportRepository = P5ReportRepository(p5ReportApi, messages)

    @Provides
    @Singleton
    fun provideAssetDamageReportRepository(
        assetDamageReportApi: AssetDamageReportApiService,
        messages: FallbackMessages
    ): AssetDamageReportRepository = AssetDamageReportRepository(assetDamageReportApi, messages)

    @Provides
    @Singleton
    fun provideDutyAndGatePassRepository(
        dutyAndGatePassApi: DutyAndGatePassApiService,
        messages: FallbackMessages
    ): DutyAndGatePassRepository = DutyAndGatePassRepository(dutyAndGatePassApi, messages)

    @Provides
    @Singleton
    fun provideBusiAndMentorRepository(
        busiAndMentorApi: BusiAndMentorApiService,
        messages: FallbackMessages
    ): BusiAndMentorRepository = BusiAndMentorRepository(busiAndMentorApi, messages)

    @Provides
    @Singleton
    fun provideSnbpAndUniversityPlanRepository(
        snbpApi: SnbpAndUniversityPlanApiService,
        messages: FallbackMessages
    ): SnbpAndUniversityPlanRepository = SnbpAndUniversityPlanRepository(snbpApi, messages)

    @Provides
    @Singleton
    fun provideGraduationDocumentRepository(
        graduationDocumentApi: GraduationDocumentApiService,
        messages: FallbackMessages
    ): GraduationDocumentRepository = GraduationDocumentRepository(graduationDocumentApi, messages)
}
