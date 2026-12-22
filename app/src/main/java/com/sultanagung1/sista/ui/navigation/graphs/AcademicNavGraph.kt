package com.sultanagung1.sista.ui.navigation.graphs

import androidx.compose.runtime.CompositionLocalProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import com.sultanagung1.sista.ui.navigation.guardedComposable
import androidx.navigation.navArgument
import com.sultanagung1.sista.core.motion.LocalNavAnimatedVisibilityScope
import com.sultanagung1.sista.ui.academic.*
import com.sultanagung1.sista.ui.attendance.StudentSessionQrScanScreen
import com.sultanagung1.sista.ui.attendance.StudentSessionQrScanViewModel
import com.sultanagung1.sista.ui.analytics.AcademicAnalyticsScreen
import com.sultanagung1.sista.ui.analytics.ClassAnalyticsScreen
import com.sultanagung1.sista.ui.analytics.ClassAnalyticsViewModel
import com.sultanagung1.sista.ui.analytics.StudentAnalyticsViewModel
import com.sultanagung1.sista.ui.calendar.AcademicCalendarScreen
import com.sultanagung1.sista.ui.calendar.CalendarViewModel
import com.sultanagung1.sista.ui.calendar.EventDetailScreen
import com.sultanagung1.sista.ui.elearning.AdaptiveElearningScreen
import com.sultanagung1.sista.ui.elearning.AssignmentSubmitScreen
import com.sultanagung1.sista.ui.elearning.ElearningClassDetailScreen
import com.sultanagung1.sista.ui.elearning.ElearningClassListScreen
import com.sultanagung1.sista.ui.elearning.ElearningViewModel
import com.sultanagung1.sista.ui.busi.BusiDailyScreen
import com.sultanagung1.sista.ui.busi.BusiDailyViewModel
import com.sultanagung1.sista.ui.busi.MorningCharityScreen
import com.sultanagung1.sista.ui.busi.MorningCharityViewModel
import com.sultanagung1.sista.ui.busi.StudentCertificationAndMentoringScreen
import com.sultanagung1.sista.ui.busi.StudentCertificationAndMentoringViewModel
import com.sultanagung1.sista.ui.mentor.MenteeSummaryScreen
import com.sultanagung1.sista.ui.mentor.MenteeSummaryViewModel
import com.sultanagung1.sista.ui.mentor.MentorMenteesScreen
import com.sultanagung1.sista.ui.mentor.MentorMenteesViewModel
import com.sultanagung1.sista.ui.navigation.Screen
import com.sultanagung1.sista.ui.piket.DutyBoardScreen
import com.sultanagung1.sista.ui.piket.DutyBoardViewModel
import com.sultanagung1.sista.ui.piket.StaffGatePassScreen
import com.sultanagung1.sista.ui.piket.StaffGatePassViewModel
import com.sultanagung1.sista.ui.piket.StudentGatePassScreen
import com.sultanagung1.sista.ui.piket.StudentGatePassViewModel
import com.sultanagung1.sista.ui.sarpras.AssetDamageReportScreen
import com.sultanagung1.sista.ui.sarpras.AssetDamageReportViewModel
import com.sultanagung1.sista.ui.snbp.SnbpBoardScreen
import com.sultanagung1.sista.ui.snbp.SnbpBoardViewModel
import com.sultanagung1.sista.ui.snbp.StudentSnbpScreen
import com.sultanagung1.sista.ui.snbp.StudentSnbpViewModel
import com.sultanagung1.sista.ui.snbp.StudentUniversityPlanScreen
import com.sultanagung1.sista.ui.snbp.StudentUniversityPlanViewModel
import com.sultanagung1.sista.ui.graduation.GraduationDocumentsBoardScreen
import com.sultanagung1.sista.ui.graduation.GraduationDocumentsBoardViewModel
import com.sultanagung1.sista.ui.graduation.MyGraduationDocumentsScreen
import com.sultanagung1.sista.ui.graduation.MyGraduationDocumentsViewModel

/**
 * Sub-Navigation Graph untuk Modul Akademik, LMS, Kalender & Analitik.
 */
fun NavGraphBuilder.academicNavGraph(
    navController: NavHostController,
    userRole: String,
    navigateToRoleHome: () -> Unit
) {
    // per-subject attendance by scanning the teacher's rotating QR.
    // Backend student/* routes are role:student,siswa.
    guardedComposable(Screen.StudentSessionQrScan.route) {
        val viewModel: StudentSessionQrScanViewModel = hiltViewModel()
        StudentSessionQrScanScreen(
            viewModel = viewModel,
            onNavigateHome = navigateToRoleHome,
            onNavigateBack = { navController.popBackStack() }
        )
    }

    guardedComposable(Screen.Schedule.route) {
        CompositionLocalProvider(LocalNavAnimatedVisibilityScope provides this) {
            val viewModel: AcademicViewModel = hiltViewModel()
            ScheduleScreen(
                viewModel = viewModel,
                onNavigateBack = if (navController.previousBackStackEntry != null) { { navController.popBackStack() } } else null
            )
        }
    }

    guardedComposable(Screen.Grades.route) {
        val viewModel: AcademicViewModel = hiltViewModel()
        GradesScreen(
            viewModel = viewModel,
            onNavigateBack = if (navController.previousBackStackEntry != null) { { navController.popBackStack() } } else null
        )
    }

    guardedComposable(Screen.RaporDetail.route) {
        val viewModel: RaporViewModel = hiltViewModel()
        RaporDetailScreen(
            viewModel = viewModel,
            onNavigateBack = { navController.popBackStack() },
            onNavigateToPdfViewer = { filePath, title ->
                val resolvedUrl = com.sultanagung1.sista.core.util.Constants.resolveStorageUrl(filePath)
                navController.navigate(Screen.PdfViewer.createRoute(resolvedUrl, title, 0L))
            },
            onNavigateToP5Report = {
                navController.navigate(Screen.P5Report.createRoute())
            }
        )
    }

    guardedComposable(
        route = Screen.P5Report.route,
        arguments = listOf(navArgument("studentUuid") {
            type = NavType.StringType
            nullable = true
            defaultValue = null
        })
    ) {
        val viewModel: P5ReportViewModel = hiltViewModel()
        P5ReportScreen(
            viewModel = viewModel,
            onNavigateBack = { navController.popBackStack() }
        )
    }

    guardedComposable(
        route = Screen.AssetDamageReport.route,
        arguments = listOf(navArgument("assetUuid") {
            type = NavType.StringType
            nullable = true
            defaultValue = null
        })
    ) {
        val viewModel: AssetDamageReportViewModel = hiltViewModel()
        AssetDamageReportScreen(
            viewModel = viewModel,
            onNavigateBack = { navController.popBackStack() }
        )
    }

    guardedComposable(Screen.ElearningClassList.route) {
        val viewModel: ElearningViewModel = hiltViewModel()
        AdaptiveElearningScreen(
            viewModel = viewModel,
            onNavigateBack = { navController.popBackStack() },
            onSelectClass = { classId ->
                navController.navigate(Screen.ElearningClassDetail.createRoute(classId))
            },
            onNavigateToSubmitAssignment = { assignmentId ->
                navController.navigate(Screen.AssignmentSubmit.createRoute(assignmentId))
            }
        )
    }

    guardedComposable(
        route = Screen.ElearningClassDetail.route,
        arguments = listOf(navArgument("classId") { type = NavType.LongType })
    ) { backStackEntry ->
        val classId = backStackEntry.arguments?.getLong("classId") ?: 1L
        val viewModel: ElearningViewModel = hiltViewModel()
        ElearningClassDetailScreen(
            classId = classId,
            viewModel = viewModel,
            onNavigateBack = { navController.popBackStack() },
            onNavigateToSubmitAssignment = { assignmentId ->
                navController.navigate(Screen.AssignmentSubmit.createRoute(assignmentId))
            }
        )
    }

    guardedComposable(
        route = Screen.AssignmentSubmit.route,
        arguments = listOf(navArgument("assignmentId") { type = NavType.LongType })
    ) { backStackEntry ->
        val assignmentId = backStackEntry.arguments?.getLong("assignmentId") ?: 1L
        val viewModel: ElearningViewModel = hiltViewModel()
        AssignmentSubmitScreen(
            assignmentId = assignmentId,
            viewModel = viewModel,
            onNavigateBack = { navController.popBackStack() }
        )
    }

    guardedComposable(Screen.AcademicCalendar.route) {
        val viewModel: CalendarViewModel = hiltViewModel()
        AcademicCalendarScreen(
            viewModel = viewModel,
            onNavigateBack = { navController.popBackStack() },
            onNavigateToEventDetail = { eventId ->
                navController.navigate(Screen.EventDetail.createRoute(eventId))
            }
        )
    }

    guardedComposable(
        route = Screen.EventDetail.route,
        arguments = listOf(navArgument("eventId") { type = NavType.StringType })
    ) { backStackEntry ->
        val eventId = backStackEntry.arguments?.getString("eventId") ?: ""
        val viewModel: CalendarViewModel = hiltViewModel()
        EventDetailScreen(
            eventId = eventId,
            viewModel = viewModel,
            onNavigateBack = { navController.popBackStack() }
        )
    }

    guardedComposable(Screen.AcademicAnalytics.route) {
        val viewModel: StudentAnalyticsViewModel = hiltViewModel()
        AcademicAnalyticsScreen(
            viewModel = viewModel,
            onNavigateBack = { navController.popBackStack() }
        )
    }

    guardedComposable(Screen.ClassAnalytics.route) {
        val viewModel: ClassAnalyticsViewModel = hiltViewModel()
        ClassAnalyticsScreen(
            viewModel = viewModel,
            onNavigateBack = { navController.popBackStack() }
        )
    }

    guardedComposable(Screen.DutyBoard.route) {
        val viewModel: DutyBoardViewModel = hiltViewModel()
        DutyBoardScreen(
            viewModel = viewModel,
            onOpenGatePass = { navController.navigate(Screen.StaffGatePass.route) },
            onNavigateBack = { navController.popBackStack() }
        )
    }

    guardedComposable(Screen.StaffGatePass.route) {
        val viewModel: StaffGatePassViewModel = hiltViewModel()
        StaffGatePassScreen(
            viewModel = viewModel,
            onNavigateBack = { navController.popBackStack() }
        )
    }

    guardedComposable(Screen.StudentGatePasses.route) {
        val viewModel: StudentGatePassViewModel = hiltViewModel()
        StudentGatePassScreen(
            viewModel = viewModel,
            onNavigateBack = { navController.popBackStack() }
        )
    }

    guardedComposable(Screen.BusiDaily.route) {
        val viewModel: BusiDailyViewModel = hiltViewModel()
        BusiDailyScreen(
            viewModel = viewModel,
            onNavigateBack = { navController.popBackStack() }
        )
    }

    guardedComposable(Screen.MorningCharity.route) {
        val viewModel: MorningCharityViewModel = hiltViewModel()
        MorningCharityScreen(
            viewModel = viewModel,
            onNavigateBack = { navController.popBackStack() }
        )
    }

    guardedComposable(Screen.StudentIslamicCertification.route) {
        val viewModel: StudentCertificationAndMentoringViewModel = hiltViewModel()
        StudentCertificationAndMentoringScreen(
            viewModel = viewModel,
            onNavigateBack = { navController.popBackStack() }
        )
    }

    guardedComposable(Screen.MentorMentees.route) {
        val viewModel: MentorMenteesViewModel = hiltViewModel()
        MentorMenteesScreen(
            viewModel = viewModel,
            onOpenMenteeSummary = { studentKey ->
                navController.navigate(Screen.MenteeSummary.createRoute(studentKey))
            },
            onNavigateBack = { navController.popBackStack() }
        )
    }

    guardedComposable(
        route = Screen.MenteeSummary.route,
        arguments = listOf(navArgument("studentKey") { type = NavType.StringType })
    ) {
        val viewModel: MenteeSummaryViewModel = hiltViewModel()
        MenteeSummaryScreen(
            viewModel = viewModel,
            onNavigateBack = { navController.popBackStack() }
        )
    }

    guardedComposable(Screen.SnbpBoard.route) {
        val viewModel: SnbpBoardViewModel = hiltViewModel()
        SnbpBoardScreen(
            viewModel = viewModel,
            onNavigateBack = { navController.popBackStack() }
        )
    }

    guardedComposable(Screen.StudentSnbp.route) {
        val viewModel: StudentSnbpViewModel = hiltViewModel()
        StudentSnbpScreen(
            viewModel = viewModel,
            onOpenUniversityPlan = { navController.navigate(Screen.StudentUniversityPlan.route) },
            onNavigateBack = { navController.popBackStack() }
        )
    }

    guardedComposable(Screen.StudentUniversityPlan.route) {
        val viewModel: StudentUniversityPlanViewModel = hiltViewModel()
        StudentUniversityPlanScreen(
            viewModel = viewModel,
            onNavigateBack = { navController.popBackStack() }
        )
    }

    guardedComposable(Screen.GraduationDocumentsBoard.route) {
        val viewModel: GraduationDocumentsBoardViewModel = hiltViewModel()
        GraduationDocumentsBoardScreen(
            viewModel = viewModel,
            onOpenPdf = { fileUrl, title ->
                val resolvedUrl = com.sultanagung1.sista.core.util.Constants.resolveStorageUrl(fileUrl)
                navController.navigate(Screen.PdfViewer.createRoute(resolvedUrl, title, 0L))
            },
            onNavigateBack = { navController.popBackStack() }
        )
    }

    guardedComposable(Screen.MyGraduationDocuments.route) {
        val viewModel: MyGraduationDocumentsViewModel = hiltViewModel()
        MyGraduationDocumentsScreen(
            viewModel = viewModel,
            onOpenPdf = { fileUrl, title ->
                val resolvedUrl = com.sultanagung1.sista.core.util.Constants.resolveStorageUrl(fileUrl)
                navController.navigate(Screen.PdfViewer.createRoute(resolvedUrl, title, 0L))
            },
            onNavigateBack = { navController.popBackStack() }
        )
    }
}
