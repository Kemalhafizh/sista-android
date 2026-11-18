package com.sultanagung1.sista.ui.calendar

import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sultanagung1.sista.core.ui.R as CoreUiR
import com.sultanagung1.sista.core.ui.component.CardVariant
import com.sultanagung1.sista.core.ui.component.EmptyState
import com.sultanagung1.sista.core.ui.component.ErrorState
import com.sultanagung1.sista.core.ui.component.FilterChipFlowRow
import com.sultanagung1.sista.core.ui.component.InlineBanner
import com.sultanagung1.sista.core.ui.component.SectionHeader
import com.sultanagung1.sista.core.ui.component.SistaCard
import com.sultanagung1.sista.core.ui.component.SistaTopBar
import com.sultanagung1.sista.core.ui.component.SkeletonList
import com.sultanagung1.sista.core.ui.component.StatusPill
import com.sultanagung1.sista.core.ui.text.displayLocale
import com.sultanagung1.sista.core.ui.theme.ShellTheme
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing
import com.sultanagung1.sista.core.ui.theme.StatusTone
import com.sultanagung1.sista.core.ui.theme.colors
import com.sultanagung1.sista.core.ui.theme.tabular
import com.sultanagung1.sista.data.model.CalendarEvent
import com.sultanagung1.sista.data.model.EventType
import com.sultanagung1.sista.feature.academic.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val ICAL_EXPORT_URL =
    "https://sista.sultanagung1.sch.id/api/v1/academic-calendar/export-ical"

@Composable
fun AcademicCalendarScreen(
    viewModel: CalendarViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToEventDetail: (String) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val shareSubject = stringResource(R.string.cal_share_subject)
    val shareBody = stringResource(R.string.cal_share_body, ICAL_EXPORT_URL)
    val shareChooser = stringResource(R.string.cal_share_chooser)

    AcademicCalendarContent(
        uiState = uiState,
        onTabSelected = viewModel::setSelectedTab,
        onCategorySelected = viewModel::setCategoryFilter,
        onPrevMonth = { viewModel.changeMonth(-1) },
        onNextMonth = { viewModel.changeMonth(1) },
        onSelectDate = viewModel::selectDate,
        onSelectEvent = onNavigateToEventDetail,
        onRetry = viewModel::loadEvents,
        onShare = {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, shareSubject)
                putExtra(Intent.EXTRA_TEXT, shareBody)
            }
            context.startActivity(Intent.createChooser(shareIntent, shareChooser))
        },
        onNavigateBack = onNavigateBack,
    )
}

/** Stateless Academic Calendar view for previews and Roborazzi screenshot tests. */
@Composable
fun AcademicCalendarContent(
    uiState: CalendarUiState,
    onTabSelected: (Int) -> Unit,
    onCategorySelected: (EventType?) -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (String) -> Unit,
    onSelectEvent: (String) -> Unit,
    onRetry: () -> Unit,
    onShare: () -> Unit,
    onNavigateBack: (() -> Unit)? = null,
) {
    val tabLabels = listOf(
        stringResource(R.string.cal_tab_month),
        stringResource(R.string.cal_tab_week),
        stringResource(R.string.cal_tab_agenda),
    )
    val activeTypes = remember(uiState.events, uiState.selectedCategory) {
        EventType.entries.filter { type ->
            uiState.events.any { it.type == type } || type == uiState.selectedCategory
        }
    }
    val categoryOptions = remember(activeTypes) {
        if (activeTypes.isEmpty()) emptyList() else listOf<EventType?>(null) + activeTypes
    }
    val allLabel = stringResource(R.string.cal_filter_all)
    val typeLabels = EventType.entries.associateWith { stringResource(eventTypeLabelRes(it)) }

    ShellTheme {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            topBar = {
                SistaTopBar(
                    title = stringResource(R.string.cal_title),
                    subtitle = stringResource(R.string.cal_subtitle),
                    onBack = onNavigateBack,
                    scrollBehavior = scrollBehavior,
                    actions = {
                        IconButton(onClick = onShare) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = stringResource(R.string.cal_share_cd),
                                tint = SistaTheme.colors.primary,
                            )
                        }
                    },
                )
            },
            containerColor = SistaTheme.colors.background,
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
            ) {
                SecondaryTabRow(
                    selectedTabIndex = uiState.selectedTab.coerceIn(0, tabLabels.lastIndex),
                    containerColor = SistaTheme.colors.surfaceContainerLowest,
                    contentColor = SistaTheme.colors.primary,
                    divider = { HorizontalDivider(color = SistaTheme.colors.outlineVariant) },
                ) {
                    tabLabels.forEachIndexed { index, label ->
                        val selected = uiState.selectedTab == index
                        Tab(
                            selected = selected,
                            onClick = { onTabSelected(index) },
                            text = {
                                Text(
                                    text = label,
                                    style = SistaTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = if (selected) SistaTheme.colors.primary else SistaTheme.colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }

                if (categoryOptions.size > 1) {
                    FilterChipFlowRow(
                        options = categoryOptions,
                        selected = uiState.selectedCategory,
                        onSelect = onCategorySelected,
                        label = { type -> if (type == null) allLabel else typeLabels.getValue(type) },
                        modifier = Modifier.padding(top = Spacing.xs, bottom = Spacing.xs),
                    )
                }

                when {
                    uiState.isLoading && uiState.events.isEmpty() -> {
                        SkeletonList(
                            rows = 5,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = Spacing.sm),
                        )
                    }

                    uiState.errorMessage != null && uiState.events.isEmpty() -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            ErrorState(
                                title = stringResource(R.string.cal_error_title),
                                body = uiState.errorMessage,
                                onRetry = onRetry,
                            )
                        }
                    }

                    else -> {
                        when (uiState.selectedTab) {
                            0 -> MonthView(
                                uiState = uiState,
                                onPrevMonth = onPrevMonth,
                                onNextMonth = onNextMonth,
                                onSelectDate = onSelectDate,
                                onSelectEvent = onSelectEvent,
                                onRetry = onRetry,
                            )

                            1 -> WeekView(
                                uiState = uiState,
                                onSelectEvent = onSelectEvent,
                                onRetry = onRetry,
                            )

                            else -> AgendaView(
                                uiState = uiState,
                                onSelectEvent = onSelectEvent,
                                onRetry = onRetry,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MonthView(
    uiState: CalendarUiState,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (String) -> Unit,
    onSelectEvent: (String) -> Unit,
    onRetry: () -> Unit = {},
) {
    val locale = displayLocale(LocalConfiguration.current.locales[0])
    val monthTitle = remember(uiState.year, uiState.month, locale) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, uiState.year)
            set(Calendar.MONTH, (uiState.month - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
        }
        SimpleDateFormat("MMMM yyyy", locale).format(Date(cal.timeInMillis))
            .replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Spacing.screen,
            end = Spacing.screen,
            top = Spacing.md,
            bottom = Spacing.xxl,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        uiState.errorMessage?.let { error ->
            item(key = "error_banner") {
                InlineBanner(
                    message = error,
                    tone = StatusTone.Warning,
                    actionLabel = stringResource(CoreUiR.string.core_reload),
                    onAction = onRetry,
                )
            }
        }

        item(key = "month_nav") {
            SistaCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = Spacing.xs, vertical = Spacing.xs),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onPrevMonth) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = stringResource(R.string.cal_prev_month),
                            tint = SistaTheme.colors.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = monthTitle,
                        style = SistaTheme.typography.titleMedium.tabular(),
                        color = SistaTheme.colors.onSurface,
                    )
                    IconButton(onClick = onNextMonth) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.cal_next_month),
                            tint = SistaTheme.colors.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item(key = "grid") {
            CalendarGrid(
                year = uiState.year,
                month = uiState.month,
                selectedDate = uiState.selectedDate,
                events = uiState.filteredEvents,
                onSelectDate = onSelectDate,
            )
        }

        item(key = "selected_day_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.cal_agenda_for, formatReadableDate(uiState.selectedDate, locale)),
                    style = SistaTheme.typography.titleSmall.tabular(),
                    color = SistaTheme.colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(Spacing.sm))
                Text(
                    text = stringResource(R.string.cal_event_count, uiState.selectedDayEvents.size),
                    style = SistaTheme.typography.labelMedium.tabular(),
                    color = SistaTheme.colors.onSurfaceVariant,
                )
            }
        }

        if (uiState.selectedDayEvents.isEmpty()) {
            item(key = "empty_day") {
                SistaCard(
                    variant = CardVariant.Outlined,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EventBusy,
                            contentDescription = null,
                            tint = SistaTheme.colors.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.cal_empty_day_title),
                                style = SistaTheme.typography.titleSmall,
                                color = SistaTheme.colors.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.cal_empty_day_body),
                                style = SistaTheme.typography.bodySmall,
                                color = SistaTheme.colors.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        } else {
            items(uiState.selectedDayEvents, key = { it.id }) { event ->
                EventCard(event = event, onClick = { onSelectEvent(event.id) })
            }
        }
    }
}

@Composable
fun CalendarGrid(
    year: Int,
    month: Int,
    selectedDate: String,
    events: List<CalendarEvent>,
    onSelectDate: (String) -> Unit,
) {
    val daysOfWeek = listOf(
        stringResource(R.string.cal_day_sun),
        stringResource(R.string.cal_day_mon),
        stringResource(R.string.cal_day_tue),
        stringResource(R.string.cal_day_wed),
        stringResource(R.string.cal_day_thu),
        stringResource(R.string.cal_day_fri),
        stringResource(R.string.cal_day_sat),
    )

    val calendar = remember(year, month) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK) - 1

    SistaCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(Spacing.md),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            daysOfWeek.forEachIndexed { index, day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = SistaTheme.typography.labelMedium,
                    color = if (index == 0) SistaTheme.colors.error else SistaTheme.colors.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }

        Spacer(modifier = Modifier.height(Spacing.sm))

        var currentDay = 1
        val totalCells = ((firstDayOfWeek + daysInMonth + 6) / 7) * 7

        for (week in 0 until (totalCells / 7)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.xxs),
            ) {
                for (dayOfWeek in 0..6) {
                    val cellIndex = week * 7 + dayOfWeek
                    if (cellIndex < firstDayOfWeek || currentDay > daysInMonth) {
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        val dayNum = currentDay
                        val dateStr = String.format(Locale.US, "%04d-%02d-%02d", year, month, dayNum)
                        val isSelected = dateStr == selectedDate
                        val dayEvents = events.filter { it.date == dateStr }
                        val cellShape = SistaTheme.shapes.small

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .aspectRatio(1f)
                                .clip(cellShape)
                                .background(
                                    if (isSelected) SistaTheme.colors.primary else Color.Transparent,
                                )
                                .then(
                                    if (!isSelected && dayEvents.isNotEmpty()) {
                                        Modifier.border(1.dp, SistaTheme.colors.outlineVariant, cellShape)
                                    } else {
                                        Modifier
                                    },
                                )
                                .clickable(role = Role.Button) { onSelectDate(dateStr) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    style = SistaTheme.typography.bodyMedium.tabular().copy(
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = when {
                                        isSelected -> SistaTheme.colors.onPrimary
                                        dayOfWeek == 0 -> SistaTheme.colors.error
                                        else -> SistaTheme.colors.onSurface
                                    },
                                )
                                if (dayEvents.isNotEmpty()) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.padding(top = 2.dp),
                                    ) {
                                        dayEvents.take(3).forEach { evt ->
                                            val dotColor = if (isSelected) {
                                                SistaTheme.colors.onPrimary
                                            } else {
                                                evt.type.statusTone().colors().content
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(dotColor),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        currentDay++
                    }
                }
            }
        }
    }
}

@Composable
fun WeekView(
    uiState: CalendarUiState,
    onSelectEvent: (String) -> Unit,
    onRetry: () -> Unit = {},
) {
    CalendarEventListTab(
        header = stringResource(R.string.cal_week_header),
        events = uiState.filteredEvents,
        errorMessage = uiState.errorMessage,
        onSelectEvent = onSelectEvent,
        onRetry = onRetry,
    )
}

@Composable
fun AgendaView(
    uiState: CalendarUiState,
    onSelectEvent: (String) -> Unit,
    onRetry: () -> Unit = {},
) {
    val sortedEvents = remember(uiState.filteredEvents) {
        uiState.filteredEvents.sortedBy { it.date }
    }
    CalendarEventListTab(
        header = stringResource(R.string.cal_agenda_header),
        events = sortedEvents,
        errorMessage = uiState.errorMessage,
        onSelectEvent = onSelectEvent,
        onRetry = onRetry,
    )
}

@Composable
private fun CalendarEventListTab(
    header: String,
    events: List<CalendarEvent>,
    errorMessage: String?,
    onSelectEvent: (String) -> Unit,
    onRetry: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Spacing.screen,
            end = Spacing.screen,
            top = Spacing.md,
            bottom = Spacing.xxl,
        ),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        errorMessage?.let { message ->
            item(key = "error_banner") {
                InlineBanner(
                    message = message,
                    tone = StatusTone.Warning,
                    actionLabel = stringResource(CoreUiR.string.core_reload),
                    onAction = onRetry,
                )
            }
        }

        item(key = "header") {
            SectionHeader(title = header)
        }

        if (events.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    title = stringResource(R.string.cal_empty_list_title),
                    body = stringResource(R.string.cal_empty_list_body),
                    icon = Icons.Outlined.EventBusy,
                )
            }
        } else {
            items(events, key = { it.id }) { event ->
                EventCard(event = event, onClick = { onSelectEvent(event.id) })
            }
        }
    }
}

@Composable
fun EventCard(
    event: CalendarEvent,
    onClick: () -> Unit,
) {
    val tone = event.type.statusTone()
    val accentColor = tone.colors().content
    val endFallback = stringResource(R.string.cal_end_until_done)

    SistaCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Box(
                modifier = Modifier
                    .padding(top = Spacing.xxs)
                    .width(3.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accentColor),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusPill(
                        text = stringResource(eventTypeLabelRes(event.type)),
                        tone = tone,
                    )
                    Text(
                        text = event.date,
                        style = SistaTheme.typography.labelSmall.tabular(),
                        color = SistaTheme.colors.onSurfaceVariant,
                    )
                }

                Text(
                    text = event.title,
                    style = SistaTheme.typography.titleMedium,
                    color = SistaTheme.colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                event.location?.let { location ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = SistaTheme.colors.onSurfaceVariant,
                        )
                        Text(
                            text = location,
                            style = SistaTheme.typography.bodySmall,
                            color = SistaTheme.colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (event.startTime != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccessTime,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = SistaTheme.colors.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(
                                R.string.cal_time_range,
                                event.startTime.orEmpty(),
                                event.endTime ?: endFallback,
                            ),
                            style = SistaTheme.typography.bodySmall.tabular(),
                            color = SistaTheme.colors.onSurfaceVariant,
                        )
                    }
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = stringResource(R.string.cal_event_detail_cd),
                tint = SistaTheme.colors.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.xs),
            )
        }
    }
}

private fun EventType.statusTone(): StatusTone = when (this) {
    EventType.KBM, EventType.KEISLAMAN -> StatusTone.Brand
    EventType.UJIAN, EventType.DEADLINE -> StatusTone.Danger
    EventType.LIBUR -> StatusTone.Warning
    EventType.KEGIATAN, EventType.EKSKUL, EventType.SPMB -> StatusTone.Info
    EventType.RAPAT -> StatusTone.Neutral
}

@StringRes
private fun eventTypeLabelRes(type: EventType): Int = when (type) {
    EventType.KBM -> R.string.cal_type_kbm
    EventType.UJIAN -> R.string.cal_type_ujian
    EventType.LIBUR -> R.string.cal_type_libur
    EventType.KEGIATAN -> R.string.cal_type_kegiatan
    EventType.KEISLAMAN -> R.string.cal_type_keislaman
    EventType.SPMB -> R.string.cal_type_spmb
    EventType.EKSKUL -> R.string.cal_type_ekskul
    EventType.RAPAT -> R.string.cal_type_rapat
    EventType.DEADLINE -> R.string.cal_type_deadline
}

fun formatReadableDate(dateStr: String, locale: Locale = Locale("id", "ID")): String {
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = sdf.parse(dateStr)
        val outSdf = SimpleDateFormat("EEEE, d MMMM yyyy", locale)
        if (date != null) outSdf.format(date) else dateStr
    } catch (_: Exception) {
        dateStr
    }
}
