package com.example.notesida.ui.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.notesida.data.TodoNote

/**
 * 在应用本体中编辑已有便签：标题、描述以及截止日期/提醒时间。
 */
@Composable
fun EditNoteOverlay(
    note: TodoNote,
    onCancel: () -> Unit,
    onSave: (title: String, content: String, reminderAt: Long) -> Unit
) {
    var title by remember(note.id) { mutableStateOf(note.title) }
    var content by remember(note.id) { mutableStateOf(note.content) }
    var reminderAt by remember(note.id) { mutableStateOf(note.reminderAt) }
    var showDatePicker by remember(note.id) { mutableStateOf(false) }
    var showTimePicker by remember(note.id) { mutableStateOf(false) }
    var pendingDateMillis by remember(note.id) { mutableStateOf<Long?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onCancel
                )
        )

        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(20.dp)
                .pointerInput(note.id) { detectTapGestures { } },
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("编辑便签", style = MaterialTheme.typography.titleLarge)

                if (note.done) {
                    Text(
                        text = "该便签已完成。修改后仍保持已完成状态，撤销完成后会重新安排提醒。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(2) },
                    label = { Text("标题（最多2字）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("项目内容 / 描述") },
                    minLines = 3,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )

                ReminderPickerSection(
                    reminderAt = reminderAt,
                    onReminderChange = { reminderAt = it },
                    onCustomClick = { showDatePicker = true }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onCancel) { Text("取消") }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = title.isNotBlank(),
                        onClick = { onSave(title.trim(), content.trim(), reminderAt) }
                    ) {
                        Text("保存修改")
                    }
                }
            }
        }

        if (showDatePicker) {
            ReminderDatePickerOverlay(
                initialMillis = reminderAt,
                onDismiss = { showDatePicker = false },
                onDateSelected = { dateMillis ->
                    pendingDateMillis = dateMillis
                    showDatePicker = false
                    showTimePicker = true
                }
            )
        }

        if (showTimePicker) {
            ReminderTimePickerOverlay(
                initialMillis = reminderAt,
                onDismiss = { showTimePicker = false },
                onConfirm = { hour, minute ->
                    val dateMillis = pendingDateMillis
                        ?: localDateToUtcMillis(System.currentTimeMillis())
                    reminderAt = combineDateAndTime(dateMillis, hour, minute)
                    showTimePicker = false
                }
            )
        }
    }
}