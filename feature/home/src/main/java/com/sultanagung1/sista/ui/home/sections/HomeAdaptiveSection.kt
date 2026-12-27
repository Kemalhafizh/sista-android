package com.sultanagung1.sista.ui.home.sections

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.sultanagung1.sista.core.ui.theme.Spacing
import com.sultanagung1.sista.data.model.PrayerSchedule
import com.sultanagung1.sista.data.model.ScheduleItem
import com.sultanagung1.sista.ui.navigation.Screen

/**
 * Balanced two-pane adaptive body for tablets and unfolded foldables
 * (width >= 640dp): today's schedule and prayer strip on the start pane,
 * quick-access shortcuts on the end pane.
 */
@Composable
fun HomeAdaptivePanes(
    todaySchedules: List<ScheduleItem>,
    nowMinutes: Int,
    isLoading: Boolean,
    errorMessage: String?,
    prayerSchedule: PrayerSchedule?,
    quickItems: List<QuickItem>,
    usage: Map<String, Int>,
    onRefresh: () -> Unit,
    onOpenRoute: (String) -> Unit,
    onOpenQuickItem: (QuickItem) -> Unit,
    onResetUsage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier.weight(1.15f),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            HomeTodayCard(
                todaySchedules = todaySchedules,
                nowMinutes = nowMinutes,
                isLoading = isLoading,
                loadError = errorMessage,
                onRetry = onRefresh,
                onOpenSchedule = { onOpenRoute(Screen.Schedule.route) },
            )
            if (prayerSchedule != null) {
                PrayerTimesStrip(prayerSchedule, nowMinutes)
            }
        }
        HomeQuickAccess(
            available = quickItems,
            usage = usage,
            onOpen = onOpenQuickItem,
            onOpenAllServices = { onOpenRoute(Screen.ServicesHub.route) },
            onResetUsage = onResetUsage,
            modifier = Modifier.weight(0.85f),
        )
    }
}
