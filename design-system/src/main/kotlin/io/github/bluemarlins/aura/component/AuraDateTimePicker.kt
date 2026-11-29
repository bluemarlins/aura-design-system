package io.github.bluemarlins.aura.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.bluemarlins.aura.foundation.auraPart
import io.github.bluemarlins.aura.foundation.theme.AuraColorMode
import io.github.bluemarlins.aura.foundation.theme.AuraTheme
import java.time.DayOfWeek
import java.time.Month
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale

/**
 * Temporal selection mode for [AuraDateTimePicker].
 */
enum class AuraDateTimeMode {
    Date,
    DateTime,
    YearVintage,
}

/**
 * Screen-reader labels and the time-row title used by [AuraDateTimePicker]. Month and weekday
 * names are not here: they come from the device locale (`java.time`). Pass translated strings
 * for apps whose UI language is not English.
 */
@Immutable
data class AuraDateTimePickerStrings(
    val previousMonth: String = "Previous month",
    val nextMonth: String = "Next month",
    val previousYears: String = "Previous years",
    val nextYears: String = "Next years",
    val time: String = "Time",
    val decreaseHour: String = "Decrease hour",
    val increaseHour: String = "Increase hour",
    val decreaseMinute: String = "Decrease minute",
    val increaseMinute: String = "Increase minute",
)

private const val PartSpecId = "aura.component.date-time-picker"

/** Every interactive part keeps a 48dp touch target (DTP-RULE-001); visuals sit inside it. */
private val PickerTouchTarget = 48.dp
private val PickerCellVisualHeight = 40.dp

/** Minutes step by five and snap to the 5-minute grid (§3 `DateTime`). */
private const val MinuteStep = 5

/** Years shown on one `YearVintage` page; the header arrows jump a whole page. */
private const val YearsPerPage = 12

internal fun isLeapYear(year: Int): Boolean =
    (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)

internal fun daysInMonth(year: Int, month: Int): Int = when (month) {
    1, 3, 5, 7, 8, 10, 12 -> 31
    4, 6, 9, 11 -> 30
    2 -> if (isLeapYear(year)) 29 else 28
    else -> 30
}

internal fun firstDayOfWeekSunday(year: Int, month: Int): Int {
    val t = intArrayOf(0, 3, 2, 5, 0, 3, 5, 1, 4, 6, 2, 4)
    val y = if (month < 3) year - 1 else year
    return (y + y / 4 - y / 100 + y / 400 + t[(month - 1).coerceIn(0, 11)] + 1) % 7
}

/** Next minute on the 5-minute grid in [direction] (`+1` / `-1`), wrapping within the hour. */
internal fun stepMinute(minute: Int, direction: Int): Int {
    val safe = minute.coerceIn(0, 59)
    val next = if (direction > 0) {
        (safe / MinuteStep + 1) * MinuteStep
    } else {
        val floor = (safe / MinuteStep) * MinuteStep
        if (floor == safe) safe - MinuteStep else floor
    }
    return (next + 60) % 60
}

/** ISO `yyyy-MM-dd` text announced for a day cell (§8). */
internal fun isoDate(year: Int, month: Int, day: Int): String =
    "%04d-%02d-%02d".format(Locale.ROOT, year, month, day)

private fun padTwoDigits(n: Int): String = if (n < 10) "0$n" else n.toString()

/**
 * Structured calendar date, time-slot, and vintage-year selector implementing `aura.component.date-time-picker`.
 *
 * @param strings Screen-reader labels and the time-row title; month and weekday names follow the device locale.
 */
@Composable
fun AuraDateTimePicker(
    selectedYear: Int,
    selectedMonth: Int,
    selectedDay: Int,
    onDateChange: (Int, Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    mode: AuraDateTimeMode = AuraDateTimeMode.Date,
    selectedHour: Int = 19,
    selectedMinute: Int = 0,
    onTimeChange: ((Int, Int) -> Unit)? = null,
    enabled: Boolean = true,
    label: String? = null,
    supportingText: String? = null,
    minYear: Int = 1950,
    maxYear: Int = 2030,
    strings: AuraDateTimePickerStrings = AuraDateTimePickerStrings(),
) {
    val colors = AuraTheme.colors
    val typography = AuraTheme.typography
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    val safeMinYear = minOf(minYear, maxYear)
    val safeMaxYear = maxOf(minYear, maxYear)
    val clampedMonth = selectedMonth.coerceIn(1, 12)
    val clampedYear = selectedYear.coerceIn(safeMinYear, safeMaxYear)
    val clampedDay = selectedDay.coerceIn(1, daysInMonth(clampedYear, clampedMonth))

    var displayYear by remember(clampedYear) { mutableIntStateOf(clampedYear) }
    var displayMonth by remember(clampedMonth) { mutableIntStateOf(clampedMonth) }

    val initialPageStart = (((clampedYear - safeMinYear) / YearsPerPage) * YearsPerPage + safeMinYear)
        .coerceIn(safeMinYear, safeMaxYear)
    var vintageStartYear by remember(clampedYear, safeMinYear, safeMaxYear) {
        mutableIntStateOf(initialPageStart)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!label.isNullOrBlank()) {
            AuraText(
                text = label,
                modifier = Modifier.auraPart(PartSpecId, "label"),
                style = typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                color = if (enabled) colors.content.secondary else colors.content.disabled,
            )
        }

        Column(
            modifier = Modifier
                .auraPart(PartSpecId, "root")
                .fillMaxWidth()
                .clip(AuraTheme.shapes.large)
                .background(if (enabled) colors.surface.default else colors.interaction.disabledContainer)
                .border(1.dp, colors.border.subtle, AuraTheme.shapes.large)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (mode == AuraDateTimeMode.YearVintage) {
                val pageEnd = minOf(safeMaxYear, vintageStartYear + YearsPerPage - 1)
                PickerHeaderBar(
                    title = "$vintageStartYear – $pageEnd",
                    canStepBack = enabled && vintageStartYear > safeMinYear,
                    canStepForward = enabled && pageEnd < safeMaxYear,
                    prevContentDescription = strings.previousYears,
                    nextContentDescription = strings.nextYears,
                    onPrevious = {
                        vintageStartYear = (vintageStartYear - YearsPerPage).coerceAtLeast(safeMinYear)
                    },
                    onNext = {
                        vintageStartYear = (vintageStartYear + YearsPerPage)
                            .coerceAtMost((safeMaxYear - YearsPerPage + 1).coerceAtLeast(safeMinYear))
                    },
                )

                val rows = (vintageStartYear..pageEnd).toList().chunked(4)
                Column(modifier = Modifier.selectableGroup()) {
                    rows.forEach { rowYears ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            for (i in 0 until 4) {
                                val yearVal = rowYears.getOrNull(i)
                                if (yearVal != null) {
                                    PickerCellPill(
                                        text = yearVal.toString(),
                                        partId = "yearCell",
                                        contentDescription = yearVal.toString(),
                                        selected = yearVal == clampedYear,
                                        enabled = enabled,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            val maxD = daysInMonth(yearVal, clampedMonth)
                                            onDateChange(yearVal, clampedMonth, clampedDay.coerceAtMost(maxD))
                                        },
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            } else {
                val canStepPrevMonth = enabled && (displayYear > safeMinYear || displayMonth > 1)
                val canStepNextMonth = enabled && (displayYear < safeMaxYear || displayMonth < 12)
                val monthName = Month.of(displayMonth).getDisplayName(JavaTextStyle.FULL_STANDALONE, locale)

                PickerHeaderBar(
                    title = "$monthName $displayYear",
                    canStepBack = canStepPrevMonth,
                    canStepForward = canStepNextMonth,
                    prevContentDescription = strings.previousMonth,
                    nextContentDescription = strings.nextMonth,
                    onPrevious = {
                        if (displayMonth > 1) {
                            displayMonth -= 1
                        } else if (displayYear > safeMinYear) {
                            displayYear -= 1
                            displayMonth = 12
                        }
                    },
                    onNext = {
                        if (displayMonth < 12) {
                            displayMonth += 1
                        } else if (displayYear < safeMaxYear) {
                            displayYear += 1
                            displayMonth = 1
                        }
                    },
                )

                // Sunday-first week, matching firstDayOfWeekSunday.
                val weekdays = listOf(DayOfWeek.SUNDAY) + DayOfWeek.values().filter { it != DayOfWeek.SUNDAY }
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekdays.forEach { day ->
                        AuraText(
                            text = day.getDisplayName(JavaTextStyle.SHORT_STANDALONE, locale),
                            style = typography.labelSmall,
                            color = colors.content.tertiary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                val firstWeekday = firstDayOfWeekSunday(displayYear, displayMonth)
                val totalDays = daysInMonth(displayYear, displayMonth)
                val weekCount = ((firstWeekday + totalDays + 6) / 7).coerceAtLeast(1)

                Column(modifier = Modifier.selectableGroup()) {
                    for (week in 0 until weekCount) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            for (col in 0 until 7) {
                                val dayNum = week * 7 + col - firstWeekday + 1
                                if (dayNum in 1..totalDays) {
                                    PickerCellPill(
                                        text = dayNum.toString(),
                                        partId = "dayCell",
                                        contentDescription = isoDate(displayYear, displayMonth, dayNum),
                                        selected = displayYear == clampedYear &&
                                            displayMonth == clampedMonth &&
                                            dayNum == clampedDay,
                                        enabled = enabled,
                                        isCircle = true,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onDateChange(displayYear, displayMonth, dayNum) },
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                if (mode == AuraDateTimeMode.DateTime) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(colors.border.subtle),
                    )
                    val safeHour = selectedHour.coerceIn(0, 23)
                    val safeMinute = selectedMinute.coerceIn(0, 59)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AuraText(
                            text = strings.time,
                            style = typography.labelLarge,
                            color = if (enabled) colors.content.primary else colors.content.disabled,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            TimeUnitStepper(
                                valueText = padTwoDigits(safeHour),
                                enabled = enabled,
                                decrementDescription = strings.decreaseHour,
                                incrementDescription = strings.increaseHour,
                                onDecrement = { onTimeChange?.invoke((safeHour + 23) % 24, safeMinute) },
                                onIncrement = { onTimeChange?.invoke((safeHour + 1) % 24, safeMinute) },
                            )
                            AuraText(
                                text = ":",
                                style = typography.monoMedium,
                                color = colors.content.secondary,
                            )
                            TimeUnitStepper(
                                valueText = padTwoDigits(safeMinute),
                                enabled = enabled,
                                decrementDescription = strings.decreaseMinute,
                                incrementDescription = strings.increaseMinute,
                                onDecrement = { onTimeChange?.invoke(safeHour, stepMinute(safeMinute, -1)) },
                                onIncrement = { onTimeChange?.invoke(safeHour, stepMinute(safeMinute, 1)) },
                            )
                        }
                    }
                }
            }
        }

        if (!supportingText.isNullOrBlank()) {
            AuraText(
                text = supportingText,
                modifier = Modifier.auraPart(PartSpecId, "supportingText"),
                style = typography.bodySmall,
                color = if (enabled) colors.content.secondary else colors.content.disabled,
            )
        }
    }
}

@Composable
private fun PickerHeaderBar(
    title: String,
    canStepBack: Boolean,
    canStepForward: Boolean,
    prevContentDescription: String,
    nextContentDescription: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = AuraTheme.colors
    val typography = AuraTheme.typography

    Row(
        modifier = Modifier
            .auraPart(PartSpecId, "monthHeader")
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        HeaderChevronButton(
            isNext = false,
            enabled = canStepBack,
            contentDescription = prevContentDescription,
            onClick = onPrevious,
        )
        AuraText(
            text = title,
            style = typography.titleSmall,
            color = colors.content.primary,
        )
        HeaderChevronButton(
            isNext = true,
            enabled = canStepForward,
            contentDescription = nextContentDescription,
            onClick = onNext,
        )
    }
}

/** Shared tactile press: compress to `pressedScaleDefault` on press-in / press-out springs (§6). */
@Composable
private fun rememberPickerPressScale(
    interactionSource: MutableInteractionSource,
    enabled: Boolean,
): Float {
    val motion = AuraTheme.motion
    val reducedMotion = rememberAuraReducedMotion()
    val isPressed by rememberAuraTactilePressed(
        interactionSource = interactionSource,
        minPressDurationMillis = motion.minPressDurationMillis,
    )
    val scale by animateFloatAsState(
        targetValue = if (!reducedMotion && enabled && isPressed) motion.pressedScaleDefault else 1f,
        animationSpec = when {
            reducedMotion -> snap()
            isPressed -> motion.pressInSpring()
            else -> motion.pressOutSpring()
        },
        label = "AuraPickerPressScale",
    )
    return scale
}

@Composable
private fun HeaderChevronButton(
    isNext: Boolean,
    enabled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colors = AuraTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPickerPressScale(interactionSource, enabled)
    val glyphColor = if (enabled) colors.content.primary else colors.content.disabled

    Box(
        modifier = Modifier
            .size(PickerTouchTarget)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(10.dp))
            .background(if (enabled) colors.surface.sunken else colors.interaction.disabledContainer)
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(16.dp)) {
            val stroke = 2.dp.toPx()
            val path = Path().apply {
                if (isNext) {
                    moveTo(size.width * 0.36f, size.height * 0.22f)
                    lineTo(size.width * 0.68f, size.height * 0.50f)
                    lineTo(size.width * 0.36f, size.height * 0.78f)
                } else {
                    moveTo(size.width * 0.64f, size.height * 0.22f)
                    lineTo(size.width * 0.32f, size.height * 0.50f)
                    lineTo(size.width * 0.64f, size.height * 0.78f)
                }
            }
            drawPath(
                path = path,
                color = glyphColor,
                style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

/**
 * One selectable day or year: a 48dp-tall touch target around a 40dp visual pill (circle for
 * days). Announced as a radio button with its full value and selected state.
 */
@Composable
private fun PickerCellPill(
    text: String,
    partId: String,
    contentDescription: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCircle: Boolean = false,
) {
    val colors = AuraTheme.colors
    val typography = AuraTheme.typography
    val motion = AuraTheme.motion
    val reducedMotion = rememberAuraReducedMotion()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by rememberAuraTactilePressed(
        interactionSource = interactionSource,
        minPressDurationMillis = motion.minPressDurationMillis,
    )
    val scale = rememberPickerPressScale(interactionSource, enabled)
    val colorSpec = if (reducedMotion) snap<Color>() else tween(durationMillis = motion.stateChangeDurationMillis)

    val containerColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color.Transparent
            selected -> colors.brand.primary
            isPressed -> colors.surface.sunken
            else -> Color.Transparent
        },
        animationSpec = colorSpec,
        label = "PickerCellBg",
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            !enabled -> colors.content.disabled
            selected -> colors.brand.onPrimary
            else -> colors.content.primary
        },
        animationSpec = colorSpec,
        label = "PickerCellFg",
    )
    // A disabled picker still shows which value is chosen: an outline ring instead of a fill.
    val ringColor = if (!enabled && selected) colors.border.default else Color.Transparent

    val shape = if (isCircle) CircleShape else RoundedCornerShape(10.dp)

    Box(
        modifier = modifier
            .auraPart(PartSpecId, partId)
            .heightIn(min = PickerTouchTarget)
            .semantics { this.contentDescription = contentDescription }
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .then(if (isCircle) Modifier.size(PickerCellVisualHeight) else Modifier.fillMaxWidth().height(PickerCellVisualHeight))
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(shape)
                .background(containerColor)
                .border(1.5.dp, ringColor, shape),
            contentAlignment = Alignment.Center,
        ) {
            AuraText(
                text = text,
                style = typography.monoMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = contentColor,
            )
        }
    }
}

@Composable
private fun TimeUnitStepper(
    valueText: String,
    enabled: Boolean,
    decrementDescription: String,
    incrementDescription: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
) {
    val colors = AuraTheme.colors
    val typography = AuraTheme.typography

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (enabled) colors.surface.sunken else colors.interaction.disabledContainer)
            .border(1.dp, colors.border.subtle, RoundedCornerShape(10.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TimeStepKey(symbol = "−", description = decrementDescription, enabled = enabled, onClick = onDecrement)
        AuraText(
            text = valueText,
            style = typography.monoMedium,
            color = if (enabled) colors.content.primary else colors.content.disabled,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
        TimeStepKey(symbol = "+", description = incrementDescription, enabled = enabled, onClick = onIncrement)
    }
}

@Composable
private fun TimeStepKey(
    symbol: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = AuraTheme.colors
    val typography = AuraTheme.typography
    val interactionSource = remember { MutableInteractionSource() }
    val scale = rememberPickerPressScale(interactionSource, enabled)

    Box(
        modifier = Modifier
            .auraPart(PartSpecId, "timeStepper")
            .size(PickerTouchTarget)
            .semantics { contentDescription = description }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center,
    ) {
        AuraText(
            text = symbol,
            style = typography.labelLarge,
            color = if (enabled) colors.content.secondary else colors.content.disabled,
        )
    }
}

@Preview(name = "AuraDateTimePicker Light", showBackground = true)
@Composable
private fun AuraDateTimePickerLightPreview() {
    AuraTheme(colorMode = AuraColorMode.Light) {
        Column(
            modifier = Modifier
                .background(AuraTheme.colors.background.primary)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AuraDateTimePicker(
                selectedYear = 2026,
                selectedMonth = 11,
                selectedDay = 15,
                onDateChange = { _, _, _ -> },
                mode = AuraDateTimeMode.DateTime,
                label = "Schedule Date & Time",
            )
        }
    }
}
