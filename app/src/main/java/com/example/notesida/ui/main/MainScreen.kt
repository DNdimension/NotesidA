package com.example.notesida.ui.main

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.notesida.data.TodoNote
import com.example.notesida.ui.overlay.EditNoteOverlay
import com.example.notesida.ui.overlay.formatReminder

/**
 * 应用主界面：申请权限、启停悬浮服务，并管理已有便签。
 *
 * 已添加的便签可以在本界面编辑标题、描述和截止/提醒时间；
 * 已完成的便签可以撤销完成，并自动恢复未来的提醒。
 */
@Composable
fun MainScreen(
    overlayGranted: Boolean,
    exactAlarmOk: Boolean,
    serviceRunning: Boolean,
    notes: List<TodoNote>,
    onRequestOverlay: () -> Unit,
    onRequestExactAlarm: () -> Unit,
    onToggleService: () -> Unit,
    onCompleteNote: (String) -> Unit,
    onUndoNote: (String) -> Unit,
    onUpdateNote: (String, String, String, Long) -> Unit,
    onToggleFloating: (String, Boolean) -> Unit,
    onDeleteNote: (String) -> Unit,
    onClearCompleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingNoteId by remember { mutableStateOf<String?>(null) }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }
    var showClearCompletedConfirm by remember { mutableStateOf(false) }
    val editingNote = notes.firstOrNull { it.id == editingNoteId }
    val pendingDelete = notes.firstOrNull { it.id == pendingDeleteId }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("悬浮便签", style = MaterialTheme.typography.headlineMedium)

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (overlayGranted) "✅ 已获得悬浮窗权限" else "⚠️ 尚未获得悬浮窗权限",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "便签会悬浮在屏幕左右两侧，左侧悬浮按钮用于新增便签。" +
                            "每个便签包含二字标题、项目内容和截止/提醒时间，" +
                            "可以随时编辑、开关悬浮显示或撤销完成。",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (!overlayGranted) {
                        Button(onClick = onRequestOverlay) {
                            Text("授予悬浮窗权限")
                        }
                    }
                    if (!exactAlarmOk) {
                        Text(
                            text = "开启精确闹钟权限后，提醒会准时触发。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(onClick = onRequestExactAlarm) {
                            Text("允许精确闹钟")
                        }
                    }
                    Button(onClick = onToggleService) {
                        Text(if (serviceRunning) "停止悬浮便签" else "启动悬浮便签")
                    }
                }
            }

            val active = notes.filter { !it.done }
            val completed = notes.filter { it.done }

            Text(
                text = "进行中（${active.size}）",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (active.isEmpty()) {
                Text(
                    text = "还没有便签，点击左侧悬浮按钮 ＋ 添加。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                active.forEach { note ->
                    NoteCard(
                        note = note,
                        onComplete = { onCompleteNote(note.id) },
                        onUndo = null,
                        onEdit = { editingNoteId = note.id },
                        onFloatingChange = { onToggleFloating(note.id, it) },
                        onDelete = { pendingDeleteId = note.id }
                    )
                }
            }

            if (completed.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "已完成（${completed.size}）",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedButton(onClick = { showClearCompletedConfirm = true }) { Text("清空") }
                }
                completed.forEach { note ->
                    NoteCard(
                        note = note,
                        onComplete = null,
                        onUndo = { onUndoNote(note.id) },
                        onEdit = { editingNoteId = note.id },
                        onFloatingChange = { onToggleFloating(note.id, it) },
                        onDelete = { pendingDeleteId = note.id }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }

        if (editingNote != null) {
            EditNoteOverlay(
                note = editingNote,
                onCancel = { editingNoteId = null },
                onSave = { title, content, reminderAt ->
                    onUpdateNote(editingNote.id, title, content, reminderAt)
                    editingNoteId = null
                }
            )
        }

        if (pendingDelete != null) {
            AlertDialog(
                onDismissRequest = { pendingDeleteId = null },
                title = { Text("删除便签") },
                text = {
                    Text("确定删除“${pendingDelete.title}”吗？删除后无法恢复。")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDeleteNote(pendingDelete.id)
                            pendingDeleteId = null
                        }
                    ) {
                        Text("删除", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteId = null }) { Text("取消") }
                }
            )
        }

        if (showClearCompletedConfirm) {
            val completedCount = notes.count { it.done }
            AlertDialog(
                onDismissRequest = { showClearCompletedConfirm = false },
                title = { Text("清空已完成") },
                text = {
                    Text("确定删除全部 $completedCount 个已完成便签吗？删除后无法恢复。")
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onClearCompleted()
                            showClearCompletedConfirm = false
                        }
                    ) {
                        Text("清空", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showClearCompletedConfirm = false }) { Text("取消") }
                }
            )
        }
    }
}

@Composable
private fun NoteCard(
    note: TodoNote,
    onComplete: (() -> Unit)?,
    onUndo: (() -> Unit)?,
    onEdit: () -> Unit,
    onFloatingChange: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val now = System.currentTimeMillis()
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (note.done) {
                    Text("已完成", color = MaterialTheme.colorScheme.primary)
                }
            }
            if (note.content.isNotBlank()) {
                Text(note.content, style = MaterialTheme.typography.bodyMedium)
            }
            if (note.reminderAt > 0L) {
                val overdue = !note.done && note.reminderAt < now
                Text(
                    text = (if (overdue) "⚠️ 已逾期 " else "⏰ ") + formatReminder(note.reminderAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (overdue) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("悬浮显示", style = MaterialTheme.typography.bodyMedium)
                    if (note.done) {
                        Text(
                            text = "撤销完成后按此设置显示",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = note.floating,
                    onCheckedChange = onFloatingChange
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onComplete != null) {
                    Button(onClick = onComplete, contentPadding = compactButtonPadding) {
                        Text("完成")
                    }
                }
                if (onUndo != null) {
                    Button(onClick = onUndo, contentPadding = compactButtonPadding) {
                        Text("撤销完成")
                    }
                }
                OutlinedButton(onClick = onEdit, contentPadding = compactButtonPadding) {
                    Text("编辑")
                }
                OutlinedButton(onClick = onDelete, contentPadding = compactButtonPadding) {
                    Text("删除")
                }
            }
        }
    }
}

private val compactButtonPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)