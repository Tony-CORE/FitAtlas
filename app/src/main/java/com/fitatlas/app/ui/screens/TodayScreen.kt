package com.fitatlas.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitatlas.app.data.NutritionEngine
import com.fitatlas.app.data.SessionType
import com.fitatlas.app.ui.AppViewModel
import com.fitatlas.app.ui.Nav
import com.fitatlas.app.ui.Routes
import com.fitatlas.app.ui.components.AppCard
import com.fitatlas.app.ui.components.SectionTitle
import com.fitatlas.app.ui.greeting
import com.fitatlas.app.ui.theme.Accents
import com.fitatlas.app.ui.theme.EyebrowStyle
import com.fitatlas.app.ui.theme.FitTheme

@Composable
fun TodayScreen(vm: AppViewModel, nav: Nav) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val logs by vm.logs.collectAsStateWithLifecycle()
    val engine = vm.planEngine
    val doneIds = logs.map { it.itemId }.toSet()

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(Modifier.padding(horizontal = 20.dp).padding(top = 20.dp, bottom = 8.dp)) {
                Text(greeting().uppercase(), style = EyebrowStyle, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                Text(if (profile.onboarded) "Today" else "Welcome to FitAtlas", style = MaterialTheme.typography.headlineLarge)
            }
        }

        if (!profile.onboarded) {
            item {
                AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)) {
                    Column(Modifier.padding(20.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("Build your personal plan", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(4.dp))
                        Text("Pick a goal — fat loss, muscle, fitness, endurance, Ironman or HYROX — and get a weekly program with calories, macros and Indian meal ideas.",
                            style = MaterialTheme.typography.bodyMedium, color = FitTheme.extra.muted)
                        Spacer(Modifier.height(16.dp))
                        Button(onClick = { nav.to(Routes.ONBOARDING) }, modifier = Modifier.fillMaxWidth().height(50.dp)) { Text("Build my plan · 1 min") }
                    }
                }
            }
        } else {
            val week = engine.currentWeek(profile)
            val plan = engine.week(profile, week)
            val until = engine.daysUntilStart(profile)
            val today = engine.todayIndex(profile)
            val session = plan.days[today.coerceAtLeast(0)]
            val c = sessionColor(session.type)
            val done = sessionLogId(profile, session) in doneIds
            if (until > 0) item {
                AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 12.dp), containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)) {
                    Column(Modifier.padding(18.dp)) {
                        Text("YOUR PLAN STARTS ${engine.dateOf(profile, 1, 0).format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM", java.util.Locale.getDefault())).uppercase()}",
                            style = EyebrowStyle, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Text(if (until == 1) "Tomorrow is Day 1" else "Day 1 is in $until days", style = MaterialTheme.typography.titleLarge)
                        Text("Here's your first session. Until then, try the daily mobility flow below.",
                            style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted)
                    }
                }
            }
            item {
                Text((if (until > 0) "Starts soon" else "Day ${engine.dayNumber(profile, week, today)} · Week $week of ${engine.programWeeks(profile)}") + " · ${plan.phase} · ${profile.goal.label}",
                    style = MaterialTheme.typography.bodyMedium, color = FitTheme.extra.muted, modifier = Modifier.padding(horizontal = 20.dp))
                Spacer(Modifier.height(12.dp))
            }
            item {
                AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp), containerColor = c.copy(alpha = 0.12f),
                    onClick = if (session.type == SessionType.REST) null else ({ nav.to(Routes.session(week, today.coerceAtLeast(0))) })) {
                    Column(Modifier.padding(20.dp)) {
                        Text((if (until > 0) "DAY 1 · " else "TODAY'S SESSION · ") + session.type.label.uppercase(), style = EyebrowStyle, color = c)
                        Spacer(Modifier.height(8.dp))
                        Text(session.title, style = MaterialTheme.typography.headlineSmall)
                        Text(session.subtitle + if (session.minutes > 0) " · ~${session.minutes} min" else "",
                            style = MaterialTheme.typography.bodyMedium, color = FitTheme.extra.muted)
                        if (session.items.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            session.items.take(4).forEach { item ->
                                Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(6.dp).clip(CircleShape).background(c))
                                    Spacer(Modifier.width(10.dp))
                                    Text(item.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    Text(item.detail, style = MaterialTheme.typography.labelMedium, color = FitTheme.extra.muted, maxLines = 1)
                                }
                            }
                            if (session.items.size > 4) Text("+${session.items.size - 4} more", style = MaterialTheme.typography.labelMedium, color = FitTheme.extra.muted)
                        }
                        if (session.type != SessionType.REST) {
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = { nav.to(Routes.session(week, today.coerceAtLeast(0))) },
                                modifier = Modifier.fillMaxWidth().height(50.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = c, contentColor = Color.Black),
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null); Spacer(Modifier.width(6.dp))
                                Text(when { done -> "Completed — view session"; until > 0 -> "Preview session"; else -> "Start session" })
                            }
                        }
                    }
                }
            }
            item { SectionTitle("This week") }
            item { WeekStrip(plan.days, doneIds, profile, today) { s -> nav.to(Routes.session(week, s.day)) } }

            item { SectionTitle("Today's nutrition") }
            item {
                val overview = remember(profile) { engine.overview(profile) }
                val t = remember(profile, overview) { NutritionEngine.targets(profile, overview.weeklyMinutes) }
                AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp), onClick = { nav.tab(Routes.NUTRITION) }) {
                    Column(Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("${t.kcal}", style = MaterialTheme.typography.headlineMedium)
                            Spacer(Modifier.width(6.dp))
                            Text("kcal target", style = MaterialTheme.typography.bodyMedium, color = FitTheme.extra.muted, modifier = Modifier.padding(bottom = 4.dp))
                        }
                        Spacer(Modifier.height(12.dp))
                        MacroBar("Protein", t.proteinG, t.proteinG * 4f / t.kcal, Accents.Cardio)
                        MacroBar("Carbs", t.carbsG, t.carbsG * 4f / t.kcal, Accents.Warmup)
                        MacroBar("Fat", t.fatG, t.fatG * 9f / t.kcal, Accents.Cooldown)
                    }
                }
            }
        }

        item { SectionTitle("Quick start") }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickTile("Daily mobility", Accents.Mobility, Modifier.weight(1f)) { nav.to(Routes.timerGroup("mobility__mob_daily")) }
                QuickTile("Quick warm-up", Accents.Warmup, Modifier.weight(1f)) { nav.to(Routes.timerGroup("warmup__wu_quick")) }
            }
        }
        item {
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), onClick = { nav.tab(Routes.LIBRARY) }) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Exercise library", style = MaterialTheme.typography.titleMedium)
                        Text("${vm.content.allExercises.size} exercises, drills and race sessions with animated guides",
                            style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted)
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun MacroBar(label: String, grams: Int, fraction: Float, color: Color) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Row {
            Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            Text("$grams g · ${(fraction * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = color)
        }
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
            Box(Modifier.fillMaxWidth(fraction.coerceIn(0.02f, 1f)).height(8.dp).clip(RoundedCornerShape(4.dp)).background(color))
        }
    }
}

@Composable
private fun QuickTile(title: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    AppCard(modifier, onClick = onClick) {
        Column(Modifier.padding(16.dp)) {
            Box(Modifier.size(34.dp).clip(CircleShape).background(color), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.PlayArrow, null, tint = Color.Black)
            }
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleSmall)
        }
    }
}
