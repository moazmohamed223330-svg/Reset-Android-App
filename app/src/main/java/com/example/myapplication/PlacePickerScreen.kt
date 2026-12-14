package com.example.myapplication

import android.Manifest
import android.content.Context
import android.content.Intent
import android.location.Geocoder
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val PkOrange = Color(0xFFD9480F)

data class PlaceResult(
    val name: String,
    val address: String,
    val lat: Double,
    val lng: Double
)

@Composable
fun PlacePickerScreen(
    initialLat: Double = 0.0,
    initialLng: Double = 0.0,
    initialName: String = "",
    initialRadius: Int = 200,
    onResult: (Double, Double, String, Int) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(listOf<PlaceResult>()) }
    var searching by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    var latText by remember {
        mutableStateOf(if (initialLat != 0.0) initialLat.toString() else "")
    }
    var lngText by remember {
        mutableStateOf(if (initialLng != 0.0) initialLng.toString() else "")
    }
    var placeName by remember { mutableStateOf(initialName) }
    var radius by remember { mutableStateOf(if (initialRadius > 0) initialRadius else 200) }

    var hasFine by remember { mutableStateOf(GeofenceManager.hasFineLocation(context)) }
    val fineLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasFine = granted }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text(stringResource(R.string.rs_back), color = PkOrange) }
            Spacer(Modifier.weight(1f))
            Text(stringResource(R.string.rs_place_title), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.rs_place_intro),
            color = Color.Gray,
            fontSize = 13.sp
        )
        Spacer(Modifier.height(16.dp))



        // Search by name

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(stringResource(R.string.rs_place_name_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    val text = query.trim()
                    if (text.isEmpty()) return@Button
                    searching = true
                    message = null
                    scope.launch {
                        val found = withContext(Dispatchers.IO) { lookup(context, text) }
                        results = found
                        searching = false
                        if (found.isEmpty()) {
                            message = context.getString(R.string.rs_place_no_results)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PkOrange),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    if (searching) stringResource(R.string.rs_searching) else stringResource(R.string.rs_search),
                    color = Color.White
                )
            }
            OutlinedButton(
                onClick = {
                    if (!hasFine) {
                        fineLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    } else {
                        locateMe(context, onLat = { latText = it.toString() },
                            onLng = { lngText = it.toString() },
                            onError = { message = it })
                    }
                },
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(stringResource(R.string.rs_place_my_location), color = PkOrange)
            }
        }

        for (r in results) {
            Spacer(Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(12.dp))
                    .clickable {
                        latText = r.lat.toString()
                        lngText = r.lng.toString()
                        if (placeName.isBlank()) placeName = r.name
                        results = emptyList()
                        message = null
                    }
                    .padding(12.dp)
            ) {
                Text(r.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                if (r.address.isNotBlank()) {
                    Text(r.address, color = Color.Gray, fontSize = 11.sp)
                }
            }
        }

        message?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = Color(0xFFC62828), fontSize = 12.sp)
        }

        Spacer(Modifier.height(18.dp))

        Text(stringResource(R.string.rs_place_or_coords), fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = latText,
                onValueChange = { latText = it },
                label = { Text(stringResource(R.string.rs_latitude)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = lngText,
                onValueChange = { lngText = it },
                label = { Text(stringResource(R.string.rs_longitude)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = placeName,
            onValueChange = { placeName = it },
            label = { Text(stringResource(R.string.rs_place_name_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = {
                val lat = latText.trim().toDoubleOrNull()
                val lng = lngText.trim().toDoubleOrNull()
                if (lat == null || lng == null) {
                    message = context.getString(R.string.rs_coords_invalid)
                } else {
                    openInMaps(context, lat, lng, placeName)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text(stringResource(R.string.rs_open_in_maps), color = PkOrange)
        }

        Spacer(Modifier.height(18.dp))
        Text(stringResource(R.string.rs_place_radius), fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (option in listOf(100, 200, 500, 1000)) {
                val selected = radius == option
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) PkOrange else AppColors.orangeTint)
                        .clickable { radius = option }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        stringResource(R.string.rs_place_radius_m, option),
                        color = if (selected) Color.White else PkOrange,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (!GeofenceManager.hasBackgroundLocation(context)) {
            Spacer(Modifier.height(16.dp))
            Surface(
                color = AppColors.orangeTint,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        stringResource(R.string.rs_place_need_always),
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = { openAppSettings(context) }) {
                        Text(stringResource(R.string.rs_open_app_settings), color = PkOrange, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        Button(
            onClick = {
                val lat = latText.trim().toDoubleOrNull()
                val lng = lngText.trim().toDoubleOrNull()
                if (lat == null || lng == null || lat < -90 || lat > 90 || lng < -180 || lng > 180) {
                    message = context.getString(R.string.rs_coords_invalid)
                } else {
                    onResult(lat, lng, placeName.trim(), radius)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PkOrange)
        ) {
            Text(stringResource(R.string.rs_done), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        Spacer(Modifier.height(30.dp))
    }
}

fun openInMaps(context: Context, lat: Double, lng: Double, label: String) {
    val name = label.trim()
    val uri = if (name.isEmpty()) {
        Uri.parse("geo:" + lat + "," + lng + "?q=" + lat + "," + lng)
    } else {
        Uri.parse("geo:" + lat + "," + lng + "?q=" + lat + "," + lng + "(" + Uri.encode(name) + ")")
    }
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    } catch (e: Exception) {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://maps.google.com/?q=" + lat + "," + lng))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

@Suppress("DEPRECATION")
private fun lookup(context: Context, query: String): List<PlaceResult> {
    val local = try {
        val geocoder = Geocoder(context, Locale.getDefault())
        geocoder.getFromLocationName(query, 6).orEmpty().map { address ->
            PlaceResult(
                name = address.featureName ?: address.locality ?: query,
                address = address.getAddressLine(0) ?: "",
                lat = address.latitude,
                lng = address.longitude
            )
        }
    } catch (e: Exception) {
        emptyList()
    }
    if (local.isNotEmpty()) return local
    return lookupOnline(query)
}
private fun lookupOnline(query: String): List<PlaceResult> {
    return try {
        val encoded = java.net.URLEncoder.encode(query, "UTF-8")
        val url = java.net.URL(
            "https://nominatim.openstreetmap.org/search?format=json&limit=6&accept-language=ar,en&q=" + encoded
        )
        val conn = url.openConnection() as java.net.HttpURLConnection
        conn.setRequestProperty("User-Agent", "ReSET-App/1.0")
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        conn.disconnect()
        val array = org.json.JSONArray(body)
        val out = mutableListOf<PlaceResult>()
        for (i in 0 until array.length()) {
            val o = array.getJSONObject(i)
            val display = o.optString("display_name", "")
            val shortName = display.split(",").firstOrNull()?.trim()
            val lat = o.optString("lat").toDoubleOrNull() ?: 0.0
            val lng = o.optString("lon").toDoubleOrNull() ?: 0.0
            if (lat != 0.0 && lng != 0.0) {
                out.add(
                    PlaceResult(
                        name = if (shortName.isNullOrBlank()) query else shortName,
                        address = display,
                        lat = lat,
                        lng = lng
                    )
                )
            }
        }
        out
    } catch (e: Exception) {
        emptyList()
    }
}



private fun locateMe(
    context: Context,
    onLat: (Double) -> Unit,
    onLng: (Double) -> Unit,
    onError: (String) -> Unit
) {
    try {
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location != null) {
                    onLat(location.latitude)
                    onLng(location.longitude)
                } else {
                    onError(context.getString(R.string.rs_location_unavailable))
                }
            }
            .addOnFailureListener {
                onError(context.getString(R.string.rs_location_unavailable))
            }
    } catch (e: SecurityException) {
        onError(context.getString(R.string.rs_location_permission_first))
    }
}
