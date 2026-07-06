package com.example.ui.screens.tasbih

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAppStrings
import kotlinx.coroutines.launch

data class DhikrItem(
    val nameEn: String,
    val nameBn: String,
    val meaningEn: String,
    val meaningBn: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasbihScreen(
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val dhikrs = listOf(
        DhikrItem("SubhanAllah", "সুবহানাল্লাহ", "Glory be to Allah", "আল্লাহ অতি পবিত্র"),
        DhikrItem("Alhamdulillah", "আলহামদুলিল্লাহ", "Praise be to Allah", "সমস্ত প্রশংসা আল্লাহর জন্য"),
        DhikrItem("Allahu Akbar", "আল্লাহু আকবার", "Allah is the Greatest", "আল্লাহ সবচেয়ে মহান"),
        DhikrItem("Astaghfirullah", "আস্তাগফিরুল্লাহ", "I seek forgiveness of Allah", "আমি আল্লাহর কাছে ক্ষমা প্রার্থনা করছি"),
        DhikrItem("La ilaha illa-Allah", "লা ইলাহা ইল্লাল্লাহ", "There is no god but Allah", "আল্লাহ ছাড়া কোনো উপাস্য নেই"),
        DhikrItem("SubhanAllahi wa bihamdihi", "সুবহানাল্লাহি ওয়া বিহামদিহি", "Glory be to Allah and His praise", "আল্লাহ পবিত্র এবং সমস্ত প্রশংসা তাঁরই")
    )

    var selectedDhikrIndex by remember { mutableStateOf(0) }
    var count by remember { mutableStateOf(0) }
    var target by remember { mutableStateOf(33) }
    var soundEnabled by remember { mutableStateOf(true) }
    var totalDhikrSessionsCount by remember { mutableStateOf(0) }

    val currentDhikr = dhikrs[selectedDhikrIndex]
    val currentName = if (strings.home == "Home") currentDhikr.nameEn else currentDhikr.nameBn
    val currentMeaning = if (strings.home == "Home") currentDhikr.meaningEn else currentDhikr.meaningBn

    // Pulse animation on tap
    val scale = remember { Animatable(1f) }

    val progress = if (target > 0) count.toFloat() / target.toFloat() else 0f

    fun triggerVibration() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (soundEnabled) {
            try {
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(45, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(45)
                }
            } catch (e: Exception) {
                // Ignore fallback
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.tasbihCounter, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { soundEnabled = !soundEnabled }) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                            contentDescription = "Toggle Vibration / Sound",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Preset Selector Card
            ElevatedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (strings.home == "Home") "Select Dhikr" else "জিকির নির্বাচন করুন",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    ScrollableTabRow(
                        selectedTabIndex = selectedDhikrIndex,
                        edgePadding = 8.dp,
                        containerColor = Color.Transparent,
                        divider = {},
                        indicator = {}
                    ) {
                        dhikrs.forEachIndexed { index, item ->
                            val isSelected = index == selectedDhikrIndex
                            Tab(
                                selected = isSelected,
                                onClick = {
                                    triggerVibration()
                                    selectedDhikrIndex = index
                                    count = 0
                                },
                                text = {
                                    Text(
                                        text = if (strings.home == "Home") item.nameEn else item.nameBn,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                },
                                selectedContentColor = MaterialTheme.colorScheme.primary,
                                unselectedContentColor = Color.Gray,
                                modifier = Modifier
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                        else Color.Transparent
                                    )
                            )
                        }
                    }
                }
            }

            // 2. Main Dhikr Display Area
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 16.dp)
            ) {
                Text(
                    text = currentName,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = currentMeaning,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            // 3. Main Glowing Tap Button & Progress Tracker
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(240.dp)
                    .clip(CircleShape)
            ) {
                // Outer ring progress
                CircularProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxSize(),
                    strokeWidth = 10.dp,
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                )

                // Giant Tap Button with scale animation
                ElevatedCard(
                    onClick = {
                        scope.launch {
                            scale.animateTo(0.92f, animationSpec = tween(50, easing = LinearEasing))
                            scale.animateTo(1.04f, animationSpec = tween(70, easing = FastOutSlowInEasing))
                            scale.animateTo(1.0f, animationSpec = tween(50, easing = LinearEasing))
                        }
                        
                        triggerVibration()
                        count++
                        
                        if (count == target) {
                            // Celebrate completion
                            totalDhikrSessionsCount++
                            // Strong vibration feedback on target completion
                            try {
                                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 100, 100, 200), -1))
                                } else {
                                    @Suppress("DEPRECATION")
                                    vibrator.vibrate(250)
                                }
                            } catch (e: Exception) {}
                        }
                    },
                    modifier = Modifier
                        .size(190.dp)
                        .scale(scale.value),
                    shape = CircleShape,
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    ),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 8.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (strings.home == "Home") "TAP" else "জপুন",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )
                        }
                    }
                }
            }

            // 4. Target Settings Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Predefined Targets
                listOf(33, 100, 9999).forEach { targetOption ->
                    val isSelected = target == targetOption
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                triggerVibration()
                                target = targetOption
                                if (count >= target) count = 0
                            },
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = if (targetOption == 9999) {
                                if (strings.home == "Home") "Infinite" else "অসীম"
                            } else "$targetOption",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // 5. Controls Bottom Panel
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Total completed sessions log
                Text(
                    text = if (strings.home == "Home") "Completed: $totalDhikrSessionsCount" else "পূর্ণ হয়েছে: $totalDhikrSessionsCount",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Beautiful reset button
                Button(
                    onClick = {
                        triggerVibration()
                        count = 0
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = if (strings.home == "Home") "Reset" else "রিসেট করুন", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
