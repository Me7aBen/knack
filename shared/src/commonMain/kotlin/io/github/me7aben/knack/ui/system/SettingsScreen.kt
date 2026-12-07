package io.github.me7aben.knack.ui.system

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.grade_scale_letter
import io.github.me7aben.knack.resources.grade_scale_percent
import io.github.me7aben.knack.resources.grade_scale_twenty
import io.github.me7aben.knack.resources.reminder_earlier
import io.github.me7aben.knack.resources.reminder_later
import io.github.me7aben.knack.resources.settings_character
import io.github.me7aben.knack.resources.settings_grade_scale
import io.github.me7aben.knack.resources.settings_import
import io.github.me7aben.knack.resources.settings_import_hint
import io.github.me7aben.knack.resources.settings_language
import io.github.me7aben.knack.resources.settings_language_system
import io.github.me7aben.knack.resources.settings_notifications_off
import io.github.me7aben.knack.resources.settings_offline
import io.github.me7aben.knack.resources.settings_reminder
import io.github.me7aben.knack.resources.settings_reminder_at
import io.github.me7aben.knack.resources.settings_sound
import io.github.me7aben.knack.resources.settings_title
import io.github.me7aben.knack.resources.settings_vibration
import io.github.me7aben.knack.scoring.GradeScale
import io.github.me7aben.knack.ui.buddy.BenchBuddy
import io.github.me7aben.knack.ui.buddy.BuddyState
import io.github.me7aben.knack.ui.theme.Bench
import io.github.me7aben.knack.ui.theme.BenchPanel
import io.github.me7aben.knack.ui.theme.BenchSegmented
import io.github.me7aben.knack.ui.theme.BenchSwitch
import io.github.me7aben.knack.ui.theme.CuttingMat
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.RoundBenchButton
import org.jetbrains.compose.resources.stringResource

private const val DIVIDER_ALPHA = 0.1f

/**
 * Settings: language, sound, vibration, a daily reminder, importing a kit and showing the buddy.
 * Every change goes out as a new [AppSettings] through [onChange]. [notificationsBlocked] says the
 * system refused the reminder's notifications.
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
    onTeacherKits: () -> Unit,
    modifier: Modifier = Modifier,
    notificationsBlocked: Boolean = false,
) {
    val bench = KnackTheme.bench
    CuttingMat(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .safeContentPadding()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = Bench.Gutter,
                    end = Bench.Gutter,
                    top = Bench.Gutter,
                    bottom =
                        Bench.BuddySize + Bench.Gutter,
                ).wrapContentWidth()
                // Centered and no wider than a phone held sideways: on a tablet the rows keep their labels
                // near their controls.
                .widthIn(max = 640.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Bench.CardGap),
        ) {
            Text(
                stringResource(Res.string.settings_title),
                style = KnackTheme.type.bar,
                color = bench.title,
                modifier = Modifier.heightIn(min = Bench.BarHeight).wrapContentHeight(),
            )
            DevicePanel(settings, onChange, notificationsBlocked)
            KitsPanel(settings, onChange, onTeacherKits)
            BenchPanel(Modifier.fillMaxWidth()) {
                Text(stringResource(Res.string.settings_offline), style = KnackTheme.type.help, color = bench.help)
            }
        }
        if (settings.showCharacter) {
            BenchBuddy(
                BuddyState(),
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = Bench.BuddyEnd, bottom = Bench.BuddyBottom)
                    .size(Bench.BuddySize),
                belly = null,
            )
        }
    }
}

/** Language, sound, vibration and the reminder. */
@Composable
private fun DevicePanel(
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
    notificationsBlocked: Boolean,
) {
    var pickingTime by remember { mutableStateOf(false) }
    BenchPanel(Modifier.fillMaxWidth()) {
        Column {
            // The four choices beside the label, or under it where the phone is too narrow for both.
            FlowRow(
                Modifier.fillMaxWidth().heightIn(min = Bench.ListRowHeight).padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(Res.string.settings_language),
                    style = KnackTheme.type.body,
                    color = KnackTheme.bench.title,
                    modifier = Modifier.padding(end = 12.dp),
                )
                BenchSegmented(
                    listOf(
                        AppLanguage.System to stringResource(Res.string.settings_language_system),
                        AppLanguage.English to "EN",
                        AppLanguage.Spanish to "ES",
                        AppLanguage.Quechua to "QU",
                    ),
                    settings.language,
                    { onChange(settings.copy(language = it)) },
                    Modifier.testTag("settings-language"),
                )
            }
            SwitchRow(stringResource(Res.string.settings_sound), settings.sound, "settings-sound") {
                onChange(settings.copy(sound = it))
            }
            SwitchRow(stringResource(Res.string.settings_vibration), settings.vibration, "settings-vibration") {
                onChange(settings.copy(vibration = it))
            }
            SwitchRow(
                stringResource(Res.string.settings_reminder),
                settings.reminder,
                "settings-reminder",
                caption = stringResource(Res.string.settings_reminder_at, settings.reminderTime.toString()),
                onCaptionClick = { pickingTime = !pickingTime },
            ) { onChange(settings.copy(reminder = it)) }
            if (notificationsBlocked && !settings.reminder) {
                Text(
                    stringResource(Res.string.settings_notifications_off),
                    style = KnackTheme.type.small,
                    color = KnackTheme.feedback.mistake,
                    modifier = Modifier.padding(bottom = 12.dp).testTag("settings-notifications-off"),
                )
            }
            if (pickingTime) {
                ReminderTimePicker(settings.reminderTime, { onChange(settings.copy(reminderTime = it)) })
            }
        }
    }
}

/** The reminder's time: the hour one step at a time, the minutes in quarters. */
@Composable
private fun ReminderTimePicker(
    time: ReminderTime,
    onChange: (ReminderTime) -> Unit,
) {
    val bench = KnackTheme.bench
    // The hour and the minutes side by side, or the minutes under the hour where the panel is narrow.
    FlowRow(
        Modifier.fillMaxWidth().padding(bottom = 12.dp).testTag("settings-reminder-picker"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RoundBenchButton(
                { onChange(time.plusHours(-1)) },
                stringResource(Res.string.reminder_earlier),
                Modifier.testTag("settings-reminder-earlier"),
            ) { drawStroke(it, plus = false) }
            Text(
                time.hour.toString().padStart(2, '0'),
                style = KnackTheme.type.bar,
                color = bench.title,
                modifier = Modifier.testTag("settings-reminder-hour"),
            )
            RoundBenchButton(
                { onChange(time.plusHours(1)) },
                stringResource(Res.string.reminder_later),
                Modifier.testTag("settings-reminder-later"),
            ) { drawStroke(it, plus = true) }
        }
        BenchSegmented(
            QUARTERS.map { it to ":${it.toString().padStart(2, '0')}" },
            time.minute,
            { onChange(time.copy(minute = it)) },
            Modifier.testTag("settings-reminder-minute"),
        )
    }
}

/** A minus, or a plus when [plus]. */
private fun DrawScope.drawStroke(
    color: Color,
    plus: Boolean,
) {
    val s = size.minDimension
    val w = s * STROKE_WIDTH
    drawLine(color, Offset(s * STROKE_INSET, s / 2), Offset(s * (1 - STROKE_INSET), s / 2), w, StrokeCap.Round)
    if (plus) {
        drawLine(
            color,
            Offset(s / 2, s * STROKE_INSET),
            Offset(s / 2, s * (1 - STROKE_INSET)),
            w,
            StrokeCap.Round,
        )
    }
}

private val QUARTERS = listOf(0, 15, 30, 45)
private const val STROKE_WIDTH = 0.13f
private const val STROKE_INSET = 0.2f

/** Where the teacher's kits come from, showing the buddy and the grade scale of results. */
@Composable
private fun KitsPanel(
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
    onTeacherKits: () -> Unit,
) {
    val bench = KnackTheme.bench
    BenchPanel(Modifier.fillMaxWidth()) {
        Column {
            SettingRow(
                stringResource(Res.string.settings_import),
                divider = false,
                caption = stringResource(Res.string.settings_import_hint),
                modifier =
                    Modifier
                        .clickable(
                            role = Role.Button,
                            onClick = onTeacherKits,
                        ).testTag("settings-teacher-kits"),
            ) { Text("+", style = KnackTheme.type.bar, color = bench.title) }
            SwitchRow(
                stringResource(Res.string.settings_character),
                settings.showCharacter,
                "settings-character",
            ) { onChange(settings.copy(showCharacter = it)) }
            SettingRow(stringResource(Res.string.settings_grade_scale)) {
                BenchSegmented(
                    listOf(
                        GradeScale.Percent to stringResource(Res.string.grade_scale_percent),
                        GradeScale.Twenty to stringResource(Res.string.grade_scale_twenty),
                        GradeScale.Letter to stringResource(Res.string.grade_scale_letter),
                    ),
                    settings.gradeScale,
                    { onChange(settings.copy(gradeScale = it)) },
                    Modifier.testTag("settings-grade-scale"),
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    tag: String,
    caption: String? = null,
    onCaptionClick: (() -> Unit)? = null,
    onChange: (Boolean) -> Unit,
) {
    SettingRow(label, caption = caption, onCaptionClick = onCaptionClick, tag = tag) {
        BenchSwitch(checked, onChange, Modifier.testTag(tag))
    }
}

@Composable
private fun SettingRow(
    label: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    divider: Boolean = true,
    onCaptionClick: (() -> Unit)? = null,
    tag: String? = null,
    control: @Composable () -> Unit,
) {
    val bench = KnackTheme.bench
    if (divider) HorizontalDivider(color = bench.title.copy(alpha = DIVIDER_ALPHA))
    Row(
        modifier.fillMaxWidth().heightIn(min = Bench.ListRowHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = KnackTheme.type.body, color = bench.title)
            caption?.let {
                Text(
                    it,
                    style = KnackTheme.type.small,
                    color = if (onCaptionClick != null) bench.title else bench.help,
                    textDecoration = if (onCaptionClick != null) TextDecoration.Underline else null,
                    modifier =
                        if (onCaptionClick != null) {
                            Modifier
                                .clickable(role = Role.Button, onClick = onCaptionClick)
                                .padding(vertical = 4.dp)
                                .testTag("$tag-caption")
                        } else {
                            Modifier
                        },
                )
            }
        }
        control()
    }
}
