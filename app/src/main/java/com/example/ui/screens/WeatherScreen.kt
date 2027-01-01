package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbCloudy
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WindPower
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GeoCityResult
import com.example.data.WeatherData
import com.example.data.WeatherRepository
import com.example.ui.components.MetroEmptyState
import com.example.ui.components.MetroHubHeader
import com.example.ui.components.MetroPrimaryButton
import com.example.ui.components.MetroSectionHeading
import com.example.ui.components.contentColorFor
import com.example.ui.theme.LocalMetroExtras
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun weatherIconForCode(code: Int): ImageVector = when (code) {
    0, 1 -> Icons.Default.WbSunny
    2, 3 -> Icons.Default.WbCloudy
    95, 96, 99 -> Icons.Default.Thunderstorm
    else -> Icons.Default.Cloud
}

@Composable
fun WeatherScreen(
    hubColor: Color,
    useFahrenheit: Boolean,
    weatherData: WeatherData?,
    savedCityLabel: String,
    savedCityLat: Double,
    savedCityLon: Double,
    showBatteryPercent: Boolean = false,
    onToggleUnit: (Boolean) -> Unit,
    onWeatherUpdated: (WeatherData) -> Unit,
    onSaveCityOverride: (String, Double, Double) -> Unit,
    onOpenHubSettings: () -> Unit = {},
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val extras = LocalMetroExtras.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) } // 0=now, 1=forecast, 2=location
    var hasLocPermission by remember { mutableStateOf(WeatherRepository.hasLocationPermission(context)) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<GeoCityResult>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }

    fun fetchByCoordinates(lat: Double, lon: Double, label: String) {
        scope.launch {
            isLoading = true
            errorMsg = null
            WeatherRepository.fetchWeather(lat, lon, label)
                .onSuccess { onWeatherUpdated(it) }
                .onFailure { errorMsg = it.message ?: "Unable to fetch weather. Check internet connection." }
            isLoading = false
        }
    }

    fun fetchFromGps() {
        scope.launch {
            isLoading = true
            errorMsg = null
            val loc = WeatherRepository.getBestLocation(context)
            if (loc == null) {
                isLoading = false
                errorMsg = "Could not read GPS location yet. Turn on Location or search a city below."
            } else {
                WeatherRepository.fetchWeather(loc.latitude, loc.longitude, "Current location")
                    .onSuccess {
                        onSaveCityOverride("", 0.0, 0.0)
                        onWeatherUpdated(it)
                    }
                    .onFailure { errorMsg = it.message ?: "Weather request failed." }
                isLoading = false
            }
        }
    }

    val locPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val ok = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocPermission = ok
        if (ok) fetchFromGps()
    }

    LaunchedEffect(Unit) {
        if (weatherData == null) {
            if (savedCityLabel.isNotBlank() && (savedCityLat != 0.0 || savedCityLon != 0.0)) {
                fetchByCoordinates(savedCityLat, savedCityLon, savedCityLabel)
            } else if (hasLocPermission) {
                fetchFromGps()
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(cs.background)) {
        MetroHubHeader(
            appTitle = "weather",
            tabs = listOf("now", "7-day", "location"),
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            onBack = onBack,
            accentOverride = hubColor,
            showBatteryPercent = showBatteryPercent,
            onOpenHubSettings = onOpenHubSettings,
            trailing = {
                Text(
                    text = if (useFahrenheit) "°F" else "°C",
                    style = MaterialTheme.typography.titleMedium,
                    color = hubColor,
                    modifier = Modifier
                        .clickable { onToggleUnit(!useFahrenheit) }
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                )
                IconButton(
                    onClick = {
                        if (savedCityLabel.isNotBlank() && (savedCityLat != 0.0 || savedCityLon != 0.0)) {
                            fetchByCoordinates(savedCityLat, savedCityLon, savedCityLabel)
                        } else if (hasLocPermission) {
                            fetchFromGps()
                        } else {
                            locPermLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                        }
                    },
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh weather", tint = cs.onBackground)
                }
            },
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            if (!errorMsg.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(hubColor.copy(alpha = 0.16f))
                        .border(1.dp, hubColor)
                        .padding(12.dp),
                ) {
                    Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = cs.onBackground)
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            when (selectedTab) {
                0 -> {
                    val data = weatherData
                    if (data == null) {
                        MetroEmptyState(
                            icon = Icons.Default.LocationOn,
                            title = if (isLoading) "Updating weather..." else "Current weather",
                            subtitle = "Grant location access for your local forecast or search any city in the Location tab.",
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        MetroPrimaryButton(
                            text = "Use my GPS location",
                            accentColor = hubColor,
                            icon = Icons.Default.MyLocation,
                            onClick = {
                                if (hasLocPermission) fetchFromGps()
                                else locPermLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "weather_gps_btn",
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        MetroPrimaryButton(
                            text = "Search city",
                            filled = false,
                            icon = Icons.Default.Search,
                            onClick = { selectedTab = 2 },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(hubColor)
                                .padding(20.dp),
                        ) {
                            val fg = contentColorFor(hubColor)
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                                    Text(data.locationLabel, style = MaterialTheme.typography.titleMedium, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = WeatherRepository.formatTemp(data.tempC, useFahrenheit),
                                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 62.sp, fontWeight = FontWeight.Light),
                                        color = fg,
                                    )
                                    Icon(
                                        imageVector = weatherIconForCode(data.weatherCode),
                                        contentDescription = data.conditionText,
                                        tint = fg,
                                        modifier = Modifier.size(72.dp),
                                    )
                                }
                                Text(data.conditionText, style = MaterialTheme.typography.headlineSmall, color = fg)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Feels like ${WeatherRepository.formatTemp(data.feelsLikeC, useFahrenheit)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = fg.copy(alpha = 0.88f),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier.weight(1f).background(cs.surfaceVariant).border(1.dp, extras.borderColor).padding(14.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.WaterDrop, contentDescription = null, tint = hubColor)
                                    Column {
                                        Text("Humidity", style = MaterialTheme.typography.labelSmall, color = extras.subtleText)
                                        Text("${data.humidityPct}%", style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier.weight(1f).background(cs.surfaceVariant).border(1.dp, extras.borderColor).padding(14.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.WindPower, contentDescription = null, tint = hubColor)
                                    Column {
                                        Text("Wind", style = MaterialTheme.typography.labelSmall, color = extras.subtleText)
                                        Text("${data.windKmh.toInt()} km/h", style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                                    }
                                }
                            }
                        }

                        MetroSectionHeading("Next hours")
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            data.hourly.forEach { pt ->
                                Column(
                                    modifier = Modifier
                                        .width(74.dp)
                                        .background(cs.surfaceVariant)
                                        .border(1.dp, extras.borderColor)
                                        .padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(pt.timeLabel, style = MaterialTheme.typography.labelSmall, color = extras.subtleText)
                                    Icon(weatherIconForCode(pt.weatherCode), contentDescription = null, tint = hubColor, modifier = Modifier.size(22.dp))
                                    Text(WeatherRepository.formatTemp(pt.tempC, useFahrenheit), style = MaterialTheme.typography.titleSmall, color = cs.onBackground)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Live forecast via Open-Meteo (HTTPS, no API key required).",
                            style = MaterialTheme.typography.labelSmall,
                            color = extras.subtleText,
                        )
                    }
                }

                1 -> {
                    val data = weatherData
                    if (data == null || data.daily.isEmpty()) {
                        MetroEmptyState(Icons.Default.Cloud, "No forecast loaded", "Refresh from Now or select a city first.")
                    } else {
                        MetroSectionHeading("7-day outlook · ${data.locationLabel}")
                        data.daily.forEach { day ->
                            val label = runCatching {
                                LocalDate.parse(day.dateIso).format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
                            }.getOrDefault(day.dateIso)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(weatherIconForCode(day.weatherCode), contentDescription = null, tint = hubColor, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(label, style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                                    Text("${WeatherRepository.conditionForWmo(day.weatherCode)} · Rain ${day.precipProbPct}%", style = MaterialTheme.typography.bodySmall, color = extras.subtleText)
                                }
                                Text(
                                    "${WeatherRepository.formatTemp(day.maxC, useFahrenheit)} / ${WeatherRepository.formatTemp(day.minC, useFahrenheit)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = cs.onBackground,
                                )
                            }
                            HorizontalDivider(color = extras.borderColor)
                        }
                    }
                }

                else -> {
                    MetroSectionHeading("GPS location")
                    MetroPrimaryButton(
                        text = if (hasLocPermission) "Refresh from GPS" else "Grant location access & update",
                        accentColor = hubColor,
                        icon = Icons.Default.MyLocation,
                        onClick = {
                            if (hasLocPermission) fetchFromGps()
                            else locPermLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    MetroSectionHeading("Or search city")
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("City name (e.g. London, Lagos, Tokyo)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("weather_city_input"),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MetroPrimaryButton(
                        text = if (searching) "Searching..." else "Search city",
                        accentColor = hubColor,
                        icon = Icons.Default.Search,
                        enabled = !searching && searchQuery.trim().length >= 2,
                        onClick = {
                            scope.launch {
                                searching = true
                                errorMsg = null
                                WeatherRepository.searchCities(searchQuery)
                                    .onSuccess { searchResults = it }
                                    .onFailure { errorMsg = it.message ?: "Search failed." }
                                searching = false
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    searchResults.forEach { city ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSaveCityOverride(city.displayLabel, city.latitude, city.longitude)
                                    fetchByCoordinates(city.latitude, city.longitude, city.displayLabel)
                                    selectedTab = 0
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = hubColor)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(city.displayLabel, style = MaterialTheme.typography.titleMedium, color = cs.onBackground)
                        }
                        HorizontalDivider(color = extras.borderColor)
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
