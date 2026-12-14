package com.example.myapplication

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val NoteOrange = Color(0xFFD9480F)

private val NoteColors = listOf(
    Color(0xFFFFF3B0),
    Color(0xFFFFD6D6),
    Color(0xFFD6E9FF),
    Color(0xFFD9F7D9),
    Color(0xFFE8D9FF),
    Color(0xFFFFE0B2)
)

private fun noteColor(index: Int): Color =
    NoteColors[if (index < 0 || index > NoteColors.lastIndex) 0 else index]

private fun noteDate(createdAt: Long): String {
    if (createdAt <= 0L) return ""
    return SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(createdAt))
}

@Composable
fun NotesScreen() {
    val context = LocalContext.current
    var notes by remember { mutableStateOf(listOf<Note>()) }
    var showNew by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Note?>(null) }

    LaunchedEffect(Unit) {
        notes = NoteStore.load(context).sortedByDescending { it.createdAt }
    }

    fun apply(list: List<Note>) {
        val sorted = list.sortedByDescending { it.createdAt }
        notes = sorted
        NoteStore.save(context, sorted)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            Text(
                stringResource(R.string.rs_projects_title),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
            if (notes.isNotEmpty()) {
                Text(
                    notes.size.toString(),
                    color = Color(0xFFB0B0B0),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Spacer(Modifier.height(14.dp))

            if (notes.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF1F1F1)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Edit,
                                contentDescription = null,
                                tint = Color(0xFFBDBDBD)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            stringResource(R.string.rs_no_projects),
                            color = Color.Gray,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    contentPadding = PaddingValues(bottom = 100.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(notes, key = { it.id }) { n ->
                        NoteCard(note = n, onClick = { editing = n })
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showNew = true },
            containerColor = NoteOrange,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        ) {
            Icon(Icons.Filled.Edit, contentDescription = stringResource(R.string.rs_new_note))
        }
    }

    val current = editing
    if (showNew || current != null) {
        NoteDialog(
            note = current ?: Note(id = "", text = "", color = 0, createdAt = 0L),
            isNew = current == null,
            onSave = { saved ->
                val withId = if (saved.id.isEmpty()) {
                    saved.copy(
                        id = System.currentTimeMillis().toString(),
                        createdAt = System.currentTimeMillis()
                    )
                } else saved
                if (current == null) {
                    apply(notes + withId)
                } else {
                    apply(notes.map { if (it.id == withId.id) withId else it })
                }
                showNew = false
                editing = null
            },
            onDelete = {
                if (current != null) apply(notes.filter { it.id != current.id })
                showNew = false
                editing = null
            },
            onDismiss = {
                showNew = false
                editing = null
            }
        )
    }
}

@Composable
private fun NoteCard(note: Note, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(3.dp, shape)
            .clip(shape)
            .background(noteColor(note.color))
            .clickable { onClick() }
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = 108.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                note.text,
                color = Color(0xFF3A2E1E),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 9,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(8.dp))
            Text(
                noteDate(note.createdAt),
                color = Color(0x993A2E1E),
                fontSize = 10.sp
            )
        }
    }
}

@Composable
private fun NoteDialog(
    note: Note,
    isNew: Boolean,
    onSave: (Note) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(note.text) }
    var color by remember { mutableStateOf(note.color) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isNew) stringResource(R.string.rs_new_note)
                else stringResource(R.string.rs_edit_note)
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text(stringResource(R.string.rs_note_hint)) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                    maxLines = 8
                )
                Spacer(Modifier.height(14.dp))
                Text(stringResource(R.string.rs_note_color), fontSize = 13.sp, color = Color.Gray)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (i in NoteColors.indices) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(NoteColors[i])
                                .border(
                                    width = if (color == i) 3.dp else 1.dp,
                                    color = if (color == i) NoteOrange else Color(0xFFBDBDBD),
                                    shape = CircleShape
                                )
                                .clickable { color = i }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (text.isNotBlank()) onSave(note.copy(text = text.trim(), color = color))
            }) { Text(stringResource(R.string.rs_save), color = NoteOrange) }
        },
        dismissButton = {
            Row {
                if (!isNew) {
                    TextButton(onClick = onDelete) {
                        Text(stringResource(R.string.rs_delete_note), color = Color(0xFFC62828))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.rs_cancel), color = Color.Gray)
                }
            }
        }
    )
}
