package com.example.myapplication

import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ResetOrange = Color(0xFFD9480F)
val FieldGray = Color(0xFFF3F3F3)

// A task with a place is a place task: it lives in "By place", not in a day
fun taskHasPlace(t: PlannerTask): Boolean =
    t.placeName.isNotBlank() || t.lat != 0.0 || t.lng != 0.0
@Composable
fun fieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = FieldGray,
    unfocusedContainerColor = FieldGray,
    focusedIndicatorColor = Color.Transparent,
    unfocusedIndicatorColor = Color.Transparent
)