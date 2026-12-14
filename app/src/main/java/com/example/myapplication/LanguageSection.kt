package com.example.myapplication

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Drop this inside ProfileScreen's Column: LanguageSection()
@Composable
fun LanguageSection(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val current = Lang.code

    Surface(
        color = AppColors.card,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                stringResource(R.string.rs_language_title),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
            Spacer(Modifier.height(2.dp))
            Text(
                stringResource(R.string.rs_language_note),
                color = Color.Gray,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LangChip(
                    label = stringResource(R.string.rs_language_english),
                    selected = current == Lang.EN,
                    onClick = { Lang.set(context, Lang.EN) },
                    modifier = Modifier.weight(1f)
                )
                LangChip(
                    label = stringResource(R.string.rs_language_arabic),
                    selected = current == Lang.AR,
                    onClick = { Lang.set(context, Lang.AR) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun LangChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) Color(0xFFD9480F) else AppColors.orangeTint)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) Color.White else Color(0xFFD9480F),
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}
