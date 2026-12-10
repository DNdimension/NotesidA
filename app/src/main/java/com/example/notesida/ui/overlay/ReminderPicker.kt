package com.example.notesida.ui.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import java.util.Calendar
import java.util.TimeZone

data class ReminderPreset(val label: String, val millis: Long)

/** 常用提醒时间；真正的截止日期/时间通过“自定义日期和时间”任意选择。 */
fun buildReminderPresets(now: Long = System.currentTimeMillis()): List<ReminderPreset> = listOf(
    ReminderPreset("不提醒", 0L),
    ReminderPreset("10分钟后", now + 10 * 60_000L),
    ReminderPreset("30分钟后", now + 30 * 60_000L),
    ReminderPreset("1小时后", now + 60 * 60_000L),
    ReminderPreset("3小时后", now + 3 * 60 * 60_000L),
    ReminderPreset("明天9:00", tomorrowAtNine())
)

/**
 * 截止日期 / 提醒时间选择区。
 *
 * 预设时间会自动换行，避免“自定义日期和时间”被横向滚动隐藏；
 * 点击自定义按钮后由父级显示 [ReminderDatePickerOverlay] 与 [ReminderTimePickerOverlay]。
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ReminderPickerSection(
    reminderAt: Long,
    onReminderChange: (Long) -> Unit,
    onCustomClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val presets = remember { buildReminderPresets() }
    val isCustom = reminderAt > 0L && presets.none { it.millis == reminderAt }
    val isPast = reminderAt > 0L && reminderAt <= System.currentTimeMillis()

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("截止日期 / 提醒时间", style = MaterialTheme.typography.titleSmall)

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            presets.forEach { preset ->
                FilterChip(
                    selected = reminderAt == preset.millis,
                    onClick = { onReminderChange(preset.millis) },
                    label = { Text(preset.label) }
                )
            }
        }

        OutlinedButton(onClick = onCustomClick, modifier = Modifier.fillMaxWidth()) {
            Text(if (isCustom) "修改自定义日期和时间" else "自定义日期和时间")
        }

        Text(
            text = when {
                reminderAt <= 0L -> "未设置提醒"
                isPast -> "已过期：" + formatReminder(reminderAt) + "（保存后不会补发提醒）"
                isCustom -> "将于 " + formatReminder(reminderAt) + " 提醒（自定义）"
                else -> "将于 " + formatReminder(reminderAt) + " 提醒"
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (isPast) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    }
}

/** 日期选择弹层，选定日期后进入时间选择。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderDatePickerOverlay(
    initialMillis: Long,
    onDismiss: () -> Unit,
    onDateSelected: (Long) -> Unit
) {
    val initialDate = remember(initialMillis) {
        localDateToUtcMillis(if (initialMillis > 0L) initialMillis else System.currentTimeMillis())
    }
    val dateState = rememberDatePickerState(initialSelectedDateMillis = initialDate)

    TimeDateSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .heightIn(max = 520.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DatePicker(state = dateState)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("取消") }
                Spacer(Modifier.width(8.dp))
                TextButton(
                    enabled = dateState.selectedDateMillis != null,
                    onClick = { dateState.selectedDateMillis?.let(onDateSelected) }
                ) {
                    Text("下一步")
                }
            }
        }
    }
}

/** 时间选择弹层。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderTimePickerOverlay(
    initialMillis: Long,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit
) {
    val calendar = remember(initialMillis) {
        Calendar.getInstance().apply {
            timeInMillis = if (initialMillis > 0L) initialMillis else System.currentTimeMillis()
        }
    }
    val timeState = rememberTimePickerState(
        initialHour = calendar.get(Calendar.HOUR_OF_DAY),
        initialMinute = calendar.get(Calendar.MINUTE),
        is24Hour = true
    )

    TimeDateSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("选择时间", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            TimePicker(state = timeState)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("取消") }
                Spacer(Modifier.width(8.dp))
                Button(onClick = { onConfirm(timeState.hour, timeState.minute) }) {
                    Text("确定")
                }
            }
        }
    }
}

/** 覆盖在表单之上的选择器弹层。 */
@Composable
private fun TimeDateSheet(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(16.dp)
                .pointerInput(Unit) { detectTapGestures { } },
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp
        ) {
            Box(modifier = Modifier.padding(8.dp), contentAlignment = Alignment.Center) {
                content()
            }
        }
    }
}

/** 把 DatePicker 返回的 UTC 日期与本地时区的时/分组合成提醒时间。 */
fun combineDateAndTime(dateUtcMillis: Long, hour: Int, minute: Int): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        timeInMillis = dateUtcMillis
    }
    val local = Calendar.getInstance().apply {
        clear()
        set(
            utc.get(Calendar.YEAR),
            utc.get(Calendar.MONTH),
            utc.get(Calendar.DAY_OF_MONTH),
            hour,
            minute,
            0
        )
    }
    return local.timeInMillis
}

/** 把本地时间所在的日期转换为 DatePicker 需要的 UTC 当日零点。 */
fun localDateToUtcMillis(localMillis: Long): Long {
    val local = Calendar.getInstance().apply { timeInMillis = localMillis }
    return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        clear()
        set(
            local.get(Calendar.YEAR),
            local.get(Calendar.MONTH),
            local.get(Calendar.DAY_OF_MONTH)
        )
    }.timeInMillis
}

private fun tomorrowAtNine(): Long {
    return Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, 1)
        set(Calendar.HOUR_OF_DAY, 9)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}