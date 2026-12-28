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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Search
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
import com.fitatlas.app.data.Category
import com.fitatlas.app.ui.AppViewModel
import com.fitatlas.app.ui.Nav
import com.fitatlas.app.ui.Routes
import com.fitatlas.app.ui.components.AppCard
import com.fitatlas.app.ui.components.IconBadge
import com.fitatlas.app.ui.components.SectionTitle
import com.fitatlas.app.ui.components.StatTile
import com.fitatlas.app.ui.formatDuration
import com.fitatlas.app.ui.greeting
import com.fitatlas.app.ui.startOfWeekMillis
import com.fitatlas.app.ui.theme.Accents
import com.fitatlas.app.ui.theme.EyebrowStyle
import com.fitatlas.app.ui.theme.FitTheme
import com.fitatlas.app.ui.theme.accentFor
import com.fitatlas.app.ui.theme.iconFor

private data class QuickStart(val title: String, val subtitle: String, val accent: Color, val route: String)

@Composable
fun LibraryScreen(vm: AppViewModel, nav: Nav) {
    val repo = vm.content
    val logs by vm.logs.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val three by vm.threeD.collectAsStateWithLifecycle()
    val weekStart = remember { startOfWeekMillis() }
    val weekLogs = logs.filter { it.timestamp >= weekStart }
    val weekMinutes = weekLogs.sumOf { it.durationSec ?: 0 } / 60
    val activeDays = weekLogs.map { it.timestamp / 86_400_000L }.distinct().size

    val quickStarts = remember {
        listOfNotNull(
            repo.group("mobility__mob_daily")?.let { (_, g) ->
                QuickStart("Daily mobility", "${formatDuration(repo.routineSeconds(g))} · ${g.activities.size} drills", Accents.Mobility, Routes.timerGroup(g.id))
            },
            repo.group("warmup__wu_quick")?.let { (_, g) ->
                QuickStart("Quick warm-up", "${formatDuration(repo.routineSeconds(g))} · ${g.activities.size} moves", Accents.Warmup, Routes.timerGroup(g.id))
            },
            repo.group("cardio__zone2")?.let { (_, g) ->
                QuickStart("Zone 2 cardio", "Build your aerobic base", Accents.Cardio, Routes.group(g.id))
            },
            repo.group("cooldown__cd_recovery")?.let { (_, g) ->
                QuickStart("Recovery flow", "${formatDuration(repo.routineSeconds(g))} · relax & restore", Accents.Cooldown, Routes.timerGroup(g.id))
            },
        )
    }

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(Modifier.padding(horizontal = 20.dp).padding(top = 20.dp, bottom = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("EXERCISE LIBRARY", style = EyebrowStyle, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Text("Library", style = MaterialTheme.typography.headlineLarge)
                    }
                    androidx.compose.material3.IconButton(onClick = { nav.to(Routes.SEARCH) }) {
                        Icon(androidx.compose.material.icons.Icons.Rounded.Search, "Search")
                    }
                    androidx.compose.material3.IconButton(onClick = { nav.to(Routes.FAVORITES) }) {
                        Icon(androidx.compose.material.icons.Icons.Rounded.FavoriteBorder, "Saved")
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "${repo.allExercises.size} exercises, drills and routines — all offline.",
                    style = MaterialTheme.typography.bodyMedium, color = FitTheme.extra.muted,
                )
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatTile("$activeDays", "Active days (7d)", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                StatTile("$weekMinutes", "Minutes (7d)", Accents.Cardio, Modifier.weight(1f))
                StatTile("${favorites.size}", "Saved", Accents.Cooldown, Modifier.weight(1f))
            }
        }
        if (three.links.isNotEmpty()) {
            item {
                AppCard(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 16.dp),
                    onClick = { nav.to(Routes.LIBRARY_3D) },
                    containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Rounded.ViewInAr, null, tint = MaterialTheme.colorScheme.onPrimary) }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("3D exercise library", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${three.links.size} exercises · rotate 360°, zoom, slow-mo, muscles & form check",
                                style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted,
                            )
                        }
                    }
                }
            }
        }
        item { SectionTitle("Quick start") }
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(quickStarts) { q ->
                    AppCard(Modifier.width(200.dp), onClick = { nav.to(q.route) }) {
                        Column(Modifier.padding(16.dp)) {
                            Box(
                                Modifier.size(36.dp).clip(CircleShape).background(q.accent),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.PlayArrow, null, tint = Color.Black)
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(q.title, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(2.dp))
                            Text(q.subtitle, style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted)
                        }
                    }
                }
            }
        }
        item { SectionTitle("Train") }
        items(repo.content.categories, key = { it.id }) { cat ->
            CategoryCard(cat, cat.groups.sumOf { g -> repo.exerciseCount(g) }) {
                nav.to(Routes.category(cat.id))
            }
        }
    }
}

@Composable
private fun CategoryCard(category: Category, count: Int, onClick: () -> Unit) {
    val accent = accentFor(category.id)
    AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), onClick = onClick) {
        Box {
            Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBadge(iconFor(category.id), accent, size = 52)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(category.name, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(2.dp))
                    Text(category.tagline, style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "${category.groups.size} sections · $count items",
                        style = MaterialTheme.typography.labelMedium, color = accent,
                    )
                }
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = accent)
            }
        }
    }
}
