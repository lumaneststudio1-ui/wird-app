package com.alisalah.wird.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.alisalah.wird.data.content.CityDirectory
import com.alisalah.wird.data.model.AsrMadhab
import com.alisalah.wird.data.model.CalculationMethod
import com.alisalah.wird.data.model.PrayerName
import com.alisalah.wird.prayer.CompassReading
import com.alisalah.wird.prayer.CompassSensorFlow
import com.alisalah.wird.prayer.PrayerTimeCalculator
import com.alisalah.wird.prayer.QiblaCalculator
import com.alisalah.wird.ui.components.HapticHelper
import com.alisalah.wird.ui.components.SectionHeading
import com.alisalah.wird.ui.components.WirdCard
import com.alisalah.wird.ui.state.ArabicFormatters
import com.alisalah.wird.ui.state.WirdViewModel
import com.alisalah.wird.ui.theme.LocalWirdExtraColors
import java.time.LocalTime
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerScreen(viewModel: WirdViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsState()
    val times by viewModel.todayPrayerTimes.collectAsState()
    val extras = LocalWirdExtraColors.current

    val nextPrayer = remember(times) { PrayerTimeCalculator.nextPrayer(times, LocalTime.now()) }
    val qiblaBearing = remember(settings.latitude, settings.longitude) {
        QiblaCalculator.bearingDegrees(settings.latitude, settings.longitude)
    }
    val qiblaDistanceKm = remember(settings.latitude, settings.longitude) {
        QiblaCalculator.distanceKm(settings.latitude, settings.longitude)
    }

    val compassFlow = remember(context) { CompassSensorFlow(context) }
    val compass by compassFlow.observeAzimuth(settings.latitude, settings.longitude)
        .collectAsState(initial = CompassReading(0f, hasSensor = true, accuracy = 0))

    val angleDiff = QiblaCalculator.shortestAngleDiff(qiblaBearing, compass.azimuthDegrees.toDouble())
    val isAligned = compass.hasSensor && abs(angleDiff) <= 4.0

    var wasAligned by remember { mutableStateOf(false) }
    LaunchedEffect(isAligned) {
        if (isAligned && !wasAligned) {
            HapticHelper.success(context, settings.hapticEnabled)
        }
        wasAligned = isAligned
    }

    var showCitySheet by remember { mutableStateOf(false) }
    var showMethodSheet by remember { mutableStateOf(false) }
    var citySearch by remember { mutableStateOf("") }

    val detectLocationAction = {
        val loc = getBestLastKnownLocation(context)
        if (loc != null) {
            val nearest = CityDirectory.nearestCity(loc.latitude, loc.longitude)
            val dist = CityDirectory.haversineKm(loc.latitude, loc.longitude, nearest.latitude, nearest.longitude)
            val label = if (dist < 45.0) "${nearest.nameAr}، ${nearest.countryAr}" else "موقعك الحالي (قرب ${nearest.nameAr})"
            viewModel.setCustomCoordinates(label, loc.latitude, loc.longitude)
        } else {
            viewModel.showMessage("تعذّر الحصول على إحداثيات GPS حالياً؛ اختر مدينتك من القائمة.")
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            detectLocationAction()
        } else {
            viewModel.showMessage("يمكنك اختيار مدينتك يدوياً دون الحاجة لإذن الموقع.")
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("مواقيت الصلاة والقبلة", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "${settings.cityName} · حساب فلكي بدون إنترنت",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { showMethodSheet = true }) {
                    Icon(Icons.Rounded.Tune, contentDescription = "طريقة الحساب")
                }
            }
        }

        // Next Prayer Hero
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(extras.heroStart, extras.heroEnd)))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "الصلاة القادمة",
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.onHero.copy(alpha = 0.78f)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = nextPrayer.prayer.arabicName,
                            style = MaterialTheme.typography.displaySmall,
                            color = extras.onHero
                        )
                        Text(
                            text = ArabicFormatters.formatMinutes12h(nextPrayer.targetMinutesOfDay),
                            style = MaterialTheme.typography.headlineMedium,
                            color = extras.goldAccent
                        )
                    }
                    Text(
                        text = ArabicFormatters.formatRemainingDuration(nextPrayer.remainingMinutes) +
                            if (nextPrayer.isTomorrow) " (فجر الغد)" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = extras.onHero.copy(alpha = 0.88f)
                    )
                }
            }
        }

        // Location actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { showCitySheet = true },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("اختيار المدينة")
                }
                OutlinedButton(
                    onClick = {
                        val hasFine = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        val hasCoarse = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasFine || hasCoarse) {
                            detectLocationAction()
                        } else {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                    Manifest.permission.ACCESS_FINE_LOCATION
                                )
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("تحديد موقعي")
                }
            }
        }

        // Today's Prayer Schedule with per-prayer alert toggles
        item {
            WirdCard(modifier = Modifier.fillMaxWidth()) {
                val rows = listOf(
                    Triple(PrayerName.FAJR, times.fajrMinutes, settings.fajrAlertEnabled),
                    Triple(PrayerName.SUNRISE, times.sunriseMinutes, false),
                    Triple(PrayerName.DHUHR, times.dhuhrMinutes, settings.dhuhrAlertEnabled),
                    Triple(PrayerName.ASR, times.asrMinutes, settings.asrAlertEnabled),
                    Triple(PrayerName.MAGHRIB, times.maghribMinutes, settings.maghribAlertEnabled),
                    Triple(PrayerName.ISHA, times.ishaMinutes, settings.ishaAlertEnabled)
                )
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    rows.forEachIndexed { idx, (prayer, min, alertEnabled) ->
                        val isNext = prayer == nextPrayer.prayer && !nextPrayer.isTomorrow
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (isNext) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.surface
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = prayer.arabicName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                                color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = ArabicFormatters.formatMinutes12h(min),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.width(10.dp))
                            if (prayer != PrayerName.SUNRISE) {
                                IconButton(
                                    onClick = { viewModel.togglePrayerAlert(prayer, !alertEnabled) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = if (alertEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                                        contentDescription = "تنبيه الصلاة",
                                        tint = if (alertEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            } else {
                                Spacer(Modifier.size(34.dp))
                            }
                        }
                        if (idx < rows.lastIndex) {
                            HorizontalDivider(color = extras.subtleBorder.copy(alpha = 0.5f))
                        }
                    }
                }
            }
        }

        // Qibla Compass Card
        item {
            SectionHeading(title = "اتجاه القبلة")
        }

        item {
            val primaryColor = MaterialTheme.colorScheme.primary
            val goldColor = extras.goldAccent
            val ringBorder = extras.subtleBorder
            val onSurfaceVar = MaterialTheme.colorScheme.onSurfaceVariant

            WirdCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(210.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val needleRotation = if (compass.hasSensor) {
                            (qiblaBearing - compass.azimuthDegrees).toFloat()
                        } else {
                            qiblaBearing.toFloat()
                        }

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val radius = size.minDimension / 2f - 10.dp.toPx()

                            // Outer calm compass ring
                            drawCircle(
                                color = if (isAligned) primaryColor else ringBorder,
                                radius = radius,
                                center = center,
                                style = Stroke(width = if (isAligned) 3.dp.toPx() else 1.5.dp.toPx())
                            )

                            // Rotate dial relative to North
                            rotate(degrees = if (compass.hasSensor) -compass.azimuthDegrees else 0f, pivot = center) {
                                // North marker tick
                                drawLine(
                                    color = onSurfaceVar,
                                    start = Offset(center.x, center.y - radius + 4.dp.toPx()),
                                    end = Offset(center.x, center.y - radius + 16.dp.toPx()),
                                    strokeWidth = 3.dp.toPx()
                                )
                            }

                            // Qibla pointer needle
                            rotate(degrees = needleRotation, pivot = center) {
                                val pointer = Path().apply {
                                    moveTo(center.x, center.y - radius + 20.dp.toPx())
                                    lineTo(center.x - 13.dp.toPx(), center.y + 8.dp.toPx())
                                    lineTo(center.x, center.y - 4.dp.toPx())
                                    lineTo(center.x + 13.dp.toPx(), center.y + 8.dp.toPx())
                                    close()
                                }
                                drawPath(
                                    path = pointer,
                                    color = if (isAligned) primaryColor else goldColor
                                )
                                drawCircle(
                                    color = primaryColor,
                                    radius = 6.dp.toPx(),
                                    center = center
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Explore,
                            contentDescription = null,
                            tint = if (isAligned) MaterialTheme.colorScheme.primary else extras.goldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isAligned) {
                                "أنت الآن متجه نحو القبلة الشريفة"
                            } else {
                                "زاوية القبلة: ${ArabicFormatters.toArabicDigits(qiblaBearing.roundToInt())}° من الشمال"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isAligned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = "المسافة إلى الكعبة المشرفة: ${ArabicFormatters.toArabicDigits(qiblaDistanceKm.roundToInt())} كم" +
                            if (!compass.hasSensor) " · (مستشعر البوصلة غير متوفر؛ تُعرض الزاوية الجغرافية)" else " · حرّك الهاتف على شكل ∞ للمعايرة",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showCitySheet) {
        val filtered = remember(citySearch) {
            val q = citySearch.trim()
            if (q.isEmpty()) CityDirectory.cities
            else CityDirectory.cities.filter { it.nameAr.contains(q) || it.countryAr.contains(q) }
        }
        ModalBottomSheet(
            onDismissRequest = { showCitySheet = false },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Text("اختر المدينة (بدون إنترنت)", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = citySearch,
                    onValueChange = { citySearch = it },
                    placeholder = { Text("ابحث عن مدينة أو دولة…") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    items(filtered) { city ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectCity(city)
                                    showCitySheet = false
                                }
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(city.nameAr, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                city.countryAr,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider(color = extras.subtleBorder.copy(alpha = 0.5f))
                    }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    if (showMethodSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMethodSheet = false },
            containerColor = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("إعدادات حساب المواقيت", style = MaterialTheme.typography.titleLarge)
                Text("طريقة الحساب", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                CalculationMethod.entries.forEach { method ->
                    FilterChip(
                        selected = settings.calculationMethod == method,
                        onClick = { viewModel.setCalculationMethod(method) },
                        label = { Text(method.arabicName) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                HorizontalDivider(color = extras.subtleBorder)
                Text("مذهب وقت العصر", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AsrMadhab.entries.forEach { madhab ->
                        FilterChip(
                            selected = settings.asrMadhab == madhab,
                            onClick = { viewModel.setAsrMadhab(madhab) },
                            label = { Text(madhab.arabicName, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Spacer(Modifier.height(22.dp))
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun getBestLastKnownLocation(context: Context): Location? {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
    return providers.mapNotNull { provider ->
        try {
            if (lm.isProviderEnabled(provider)) lm.getLastKnownLocation(provider) else null
        } catch (_: Throwable) {
            null
        }
    }.maxByOrNull { it.time }
}
