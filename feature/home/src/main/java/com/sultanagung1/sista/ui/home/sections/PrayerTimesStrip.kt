package com.sultanagung1.sista.ui.home.sections

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sultanagung1.sista.core.ui.component.SistaCard
import com.sultanagung1.sista.core.ui.component.StatusPill
import com.sultanagung1.sista.core.ui.theme.SistaTheme
import com.sultanagung1.sista.core.ui.theme.Spacing
import com.sultanagung1.sista.core.ui.theme.StatusTone
import com.sultanagung1.sista.core.ui.theme.tabular
import com.sultanagung1.sista.core.util.DateUtils
import com.sultanagung1.sista.data.model.PrayerSchedule
import com.sultanagung1.sista.feature.home.R

private data class PrayerSlot(
    val key: String,
    @StringRes val labelRes: Int,
    val time: String,
)

/**
 * Compact 5-prayer strip driven strictly by the backend `prayer-times` response
 * when available, highlighting the next prayer relative to [nowMinutes].
 */
@Composable
fun PrayerTimesStrip(
    schedule: PrayerSchedule,
    nowMinutes: Int,
    modifier: Modifier = Modifier,
) {
    val slots = listOf(
        PrayerSlot("fajr", R.string.prayer_subuh, schedule.fajr),
        PrayerSlot("dhuhr", R.string.prayer_dzuhur, schedule.dhuhr),
        PrayerSlot("asr", R.string.prayer_ashar, schedule.asr),
        PrayerSlot("maghrib", R.string.prayer_maghrib, schedule.maghrib),
        PrayerSlot("isha", R.string.prayer_isya, schedule.isha),
    )
    val nextSlot = slots.firstOrNull { slot ->
        val slotMinutes = DateUtils.parseMinutesOfDay(slot.time)
        slotMinutes != null && slotMinutes >= nowMinutes
    } ?: slots.first()

    SistaCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screen),
        contentPadding = PaddingValues(Spacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.home_prayer_times),
                style = SistaTheme.typography.titleSmall,
                color = SistaTheme.colors.onSurface,
                modifier = Modifier.weight(1f),
            )
            StatusPill(
                text = stringResource(R.string.home_prayer_next, stringResource(nextSlot.labelRes), nextSlot.time),
                tone = StatusTone.Brand,
            )
        }
        Spacer(Modifier.height(Spacing.md))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            slots.forEach { slot ->
                val isNext = slot.key == nextSlot.key
                val shape = SistaTheme.shapes.small
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(if (isNext) SistaTheme.colors.primaryContainer else SistaTheme.colors.surface)
                        .border(
                            width = 1.dp,
                            color = if (isNext) SistaTheme.colors.primary.copy(alpha = 0.35f) else SistaTheme.colors.outlineVariant,
                            shape = shape,
                        )
                        .padding(vertical = Spacing.sm, horizontal = Spacing.xxs)
                        .semantics(mergeDescendants = true) {},
                ) {
                    Text(
                        text = stringResource(slot.labelRes),
                        style = SistaTheme.typography.labelSmall,
                        color = if (isNext) SistaTheme.colors.onPrimaryContainer else SistaTheme.colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(Spacing.xxs))
                    Text(
                        text = slot.time,
                        style = SistaTheme.typography.labelLarge.tabular().copy(
                            fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (isNext) SistaTheme.colors.primary else SistaTheme.colors.onSurface,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
