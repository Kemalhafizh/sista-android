package com.sultanagung1.sista.ui.home.sections

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sultanagung1.sista.core.motion.sulaoneSharedBounds
import com.sultanagung1.sista.core.ui.component.EmptyState
import com.sultanagung1.sista.core.ui.component.ErrorState
import com.sultanagung1.sista.core.ui.component.SectionHeader
import com.sultanagung1.sista.core.ui.component.SistaCard
import com.sultanagung1.sista.core.ui.component.SkeletonList
import com.sultanagung1.sista.core.ui.component.StatusPill
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing
import com.sultanagung1.sista.core.ui.theme.StatusTone
import com.sultanagung1.sista.core.ui.theme.tabular
import com.sultanagung1.sista.data.model.ScheduleItem
import com.sultanagung1.sista.feature.home.R
import com.sultanagung1.sista.data.model.ScheduleRules
import com.sultanagung1.sista.data.model.ScheduleRules.LessonStatus

/**
 * Today's lessons from `student/schedule`, in time order, with the one
 * going on (or the next one) marked from the clock. "Tidak ada pelajaran"
 * is only claimed once the server has answered.
 */
@Composable
fun HomeTodayCard(
    todaySchedules: List<ScheduleItem>,
    nowMinutes: Int,
    isLoading: Boolean,
    loadError: String?,
    onRetry: () -> Unit,
    onOpenSchedule: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val lessons = todaySchedules.sortedBy { ScheduleRules.minutesOf(it.startTime) ?: Int.MAX_VALUE }
    val focus = ScheduleRules.focusOf(lessons, isToday = true, nowMinutes = nowMinutes)

    Column(modifier.padding(horizontal = Spacing.screen)) {
        SectionHeader(stringResource(R.string.home_today), actionLabel = stringResource(R.string.home_full_schedule), onAction = onOpenSchedule)
        when {
            todaySchedules.isEmpty() && isLoading -> SkeletonList(rows = 3)
            todaySchedules.isEmpty() && loadError != null -> ErrorState(
                title = stringResource(R.string.home_schedule_error),
                body = loadError,
                onRetry = onRetry,
            )
            todaySchedules.isEmpty() -> EmptyState(
                title = stringResource(R.string.home_no_lessons),
                body = stringResource(R.string.home_no_lessons_body),
                icon = Icons.Outlined.EventAvailable,
            )
            else -> SistaCard(modifier = Modifier.fillMaxWidth(), accentTone = StatusTone.Brand) {
                lessons.forEachIndexed { index, lesson ->
                    if (index > 0) HorizontalDivider(color = SistaTheme.colors.outlineVariant)
                    val status = ScheduleRules.statusOf(lesson, isToday = true, nowMinutes = nowMinutes)
                    TodayLessonRow(
                        lesson = lesson,
                        status = status,
                        isNext = focus?.first?.id == lesson.id && focus.second == LessonStatus.UPCOMING,
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayLessonRow(lesson: ScheduleItem, status: LessonStatus, isNext: Boolean) {
    val start = ScheduleRules.displayTime(lesson.startTime)
    val end = ScheduleRules.displayTime(lesson.endTime)
    val done = status == LessonStatus.DONE
    val label = when {
        status == LessonStatus.ONGOING -> R.string.lesson_ongoing
        isNext -> R.string.lesson_next
        done -> R.string.lesson_done
        else -> null
    }?.let { stringResource(it) }
    val barColor = when {
        status == LessonStatus.ONGOING -> SistaTheme.colors.primary
        isNext -> SistaTheme.extendedColors.info
        done -> SistaTheme.colors.outlineVariant.copy(alpha = 0.65f)
        else -> SistaTheme.colors.outlineVariant
    }
    val lessonText = stringResource(R.string.home_lesson_cd, ScheduleRules.subjectOf(lesson), start, end)
    val spoken = if (label == null) lessonText else stringResource(R.string.home_lesson_cd_status, lessonText, label)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            // The Schedule screen continues this card for the same lesson.
            .sulaoneSharedBounds(key = "schedule_card_${lesson.id}")
            .padding(vertical = Spacing.sm)
            .semantics(mergeDescendants = true) {
                contentDescription = spoken
            },
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(34.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(barColor),
        )
        Spacer(Modifier.width(Spacing.sm))
        Column(modifier = Modifier.width(48.dp)) {
            Text(
                start,
                style = SistaTheme.typography.labelLarge.tabular(),
                color = if (done) SistaTheme.colors.onSurfaceVariant else SistaTheme.colors.onSurface,
                maxLines = 1,
            )
            Text(
                end,
                style = SistaTheme.typography.labelSmall.tabular(),
                color = SistaTheme.colors.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Spacer(Modifier.width(Spacing.sm))
        Column(Modifier.weight(1f)) {
            Text(
                ScheduleRules.subjectOf(lesson),
                style = SistaTheme.typography.bodyLarge.copy(
                    fontWeight = if (status == LessonStatus.ONGOING || isNext) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = if (done) SistaTheme.colors.onSurfaceVariant else SistaTheme.colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                ScheduleRules.detailsOf(lesson),
                style = SistaTheme.typography.bodySmall,
                color = SistaTheme.colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(Spacing.sm))
        when {
            status == LessonStatus.ONGOING -> StatusPill(label.orEmpty(), StatusTone.Success)
            isNext -> StatusPill(label.orEmpty(), StatusTone.Info)
            done -> StatusPill(label.orEmpty(), StatusTone.Neutral)
        }
    }
}
