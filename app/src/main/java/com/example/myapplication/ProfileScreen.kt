package com.example.myapplication

import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource

private val PfOrange = Color(0xFFD9480F)
private val PfAvatar = Color(0xFFF8D5B0)
private val PfBorder = Color(0xFFE0E0E0)

private fun initials(name: String): String {
    val parts = name.trim().split(" ").filter { it.isNotEmpty() }
    if (parts.isEmpty()) return "?"
    val first = parts[0].take(1)
    val second = if (parts.size > 1) parts[1].take(1) else ""
    return (first + second).uppercase()
}

@Composable
private fun ProfileRow(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, PfBorder, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        content()
    }
}

@Composable
fun ProfileScreen(
    email: String,
    onLogoutClick: () -> Unit,
    onOpenAlerts: () -> Unit = {}
) {
    var profile by remember { mutableStateOf(UserProfile()) }
    var loaded by remember { mutableStateOf(false) }
    var showEdit by remember { mutableStateOf(false) }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        ProfileRepo.load(
            context = context,
            onResult = {
                if (it != null) profile = it
                loaded = true
            },
            onError = { loaded = true }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            stringResource(R.string.rs_profile_title),
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(CircleShape)
                .background(PfAvatar),
            contentAlignment = Alignment.Center
        ) {
            Text(
                initials(profile.name),
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFB45309)
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(profile.name, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Text(email, color = Color.Gray, fontSize = 13.sp)
        Spacer(Modifier.height(24.dp))

        ProfileRow(onClick = { showEdit = true }) {
            Text(stringResource(R.string.rs_edit_profile))
        }
        Spacer(Modifier.height(12.dp))

        ProfileRow(onClick = { ThemeSettings.set(context, !ThemeSettings.dark) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(stringResource(R.string.rs_dark_mode))
                Switch(
                    checked = ThemeSettings.dark,
                    onCheckedChange = { ThemeSettings.set(context, it) },
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = PfOrange,
                        checkedThumbColor = Color.White,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0xFF6B6B6B)
                    )
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        ProfileRow(onClick = onOpenAlerts) {
            Text(stringResource(R.string.rs_notification_settings))
        }
        Spacer(Modifier.height(12.dp))

        LanguageSection()
        Spacer(Modifier.height(12.dp))

        ProfileRow(onClick = onLogoutClick) {
            Text(stringResource(R.string.rs_log_out), color = Color(0xFFB00020))
        }
    }

    if (showEdit) {
        var newName by remember { mutableStateOf(profile.name) }
        AlertDialog(
            onDismissRequest = { showEdit = false },
            title = { Text(stringResource(R.string.rs_edit_profile)) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text(stringResource(R.string.rs_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) {
                        val updated = profile.copy(name = newName.trim())
                        ProfileRepo.save(
                            updated,
                            onDone = { profile = updated },
                            onError = { },
                            context = context
                        )
                        showEdit = false
                    }
                }) { Text(stringResource(R.string.rs_save), color = PfOrange) }
            },
            dismissButton = {
                TextButton(onClick = { showEdit = false }) {
                    Text(stringResource(R.string.rs_cancel), color = Color.Gray)
                }
            }
        )
    }
}
