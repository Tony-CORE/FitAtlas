package com.fitatlas.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitatlas.app.data.Exercise
import com.fitatlas.app.ui.AppViewModel
import com.fitatlas.app.ui.Nav
import com.fitatlas.app.ui.Routes
import com.fitatlas.app.ui.components.AppCard
import com.fitatlas.app.ui.components.IconBadge
import com.fitatlas.app.ui.components.ListRowCard
import com.fitatlas.app.ui.components.ScreenHeader
import com.fitatlas.app.ui.components.SectionTitle
import com.fitatlas.app.ui.formatDuration
import com.fitatlas.app.ui.theme.FitTheme
import com.fitatlas.app.ui.theme.accentFor
import com.fitatlas.app.ui.theme.iconFor

/** Level 1: muscle groups / cardio goals / joints / routines inside a category. */
@Composable
fun CategoryScreen(vm: AppViewModel, nav: Nav, categoryId: String) {
    val repo = vm.content
    val category = repo.category(categoryId) ?: return NotFound(nav)
    val accent = accentFor(category.id)

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            ScreenHeader(
                title = category.name, eyebrow = "Choose a section", subtitle = category.tagline,
                accent = accent, onBack = nav::back, horizontalPadding = 0.dp,
            )
        }
        items(category.groups, key = { it.id }) { group ->
            val meta = when {
                group.targets.isNotEmpty() -> "${group.targets.size} sub-muscles · ${repo.exerciseCount(group)} exercises"
                group.routine -> "${group.activities.size} drills · ${formatDuration(repo.routineSeconds(group))}"
                else -> "${group.activities.size} sessions"
            }
            AppCard(Modifier.fillMaxWidth().heightIn(min = 150.dp), onClick = { nav.to(Routes.group(group.id)) }) {
                Column(Modifier.padding(16.dp)) {
                    IconBadge(iconFor(category.id), accent, size = 36)
                    Spacer(Modifier.height(12.dp))
                    Text(group.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(4.dp))
                    Text(meta, style = MaterialTheme.typography.labelMedium, color = accent)
                }
            }
        }
    }
}

/** Level 2: sub-muscles (strength) or the list of sessions / drills. */
@Composable
fun GroupScreen(vm: AppViewModel, nav: Nav, groupId: String) {
    val repo = vm.content
    val (category, group) = repo.group(groupId) ?: return NotFound(nav)
    val accent = accentFor(category.id)
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val three by vm.threeD.collectAsStateWithLifecycle()

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            ScreenHeader(
                title = group.name, eyebrow = category.name, subtitle = group.summary,
                accent = accent, onBack = nav::back,
            )
        }
        if (group.targets.isNotEmpty()) {
            item { SectionTitle("Choose a sub-muscle") }
            items(group.targets, key = { it.id }) { sub ->
                ListRowCard(
                    title = sub.name, subtitle = sub.summary, accent = accent,
                    pills = listOf("${sub.activities.size} exercises"),
                    onClick = { nav.to(Routes.sub(sub.id)) },
                )
            }
        } else {
            if (group.routine) {
                item {
                    RoutineStartCard(
                        accent = accent,
                        title = "Guided routine",
                        detail = "${group.activities.size} drills · ${formatDuration(repo.routineSeconds(group))} · auto-advancing timer",
                        onStart = { nav.to(Routes.timerGroup(group.id)) },
                    )
                }
                item { SectionTitle("In this routine") }
            } else {
                item { SectionTitle("Sessions") }
            }
            itemsIndexed(group.activities, key = { _, e -> e.id }) { index, ex ->
                ExerciseRow(
                    ex, accent, favorite = ex.id in favorites,
                    leading = if (group.routine) "${index + 1}" else null, has3d = three.has(ex.id),
                ) { nav.to(Routes.exercise(ex.id)) }
            }
        }
    }
}

/** Level 3: exercises for a sub-muscle. */
@Composable
fun SubGroupScreen(vm: AppViewModel, nav: Nav, subId: String) {
    val repo = vm.content
    val (category, group, sub) = repo.sub(subId) ?: return NotFound(nav)
    val accent = accentFor(category.id)
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val three by vm.threeD.collectAsStateWithLifecycle()

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            ScreenHeader(title = sub.name, eyebrow = group.name, subtitle = sub.summary, accent = accent, onBack = nav::back)
        }
        item { SectionTitle("Exercises") }
        items(sub.activities, key = { it.id }) { ex ->
            ExerciseRow(ex, accent, favorite = ex.id in favorites, has3d = three.has(ex.id)) { nav.to(Routes.exercise(ex.id)) }
        }
    }
}

@Composable
fun ExerciseRow(ex: Exercise, accent: Color, favorite: Boolean, leading: String? = null, has3d: Boolean = false, onClick: () -> Unit) {
    val pills = buildList {
        add(ex.level)
        add(ex.equipment)
        ex.seconds?.let { add(formatDuration(it)) }
    }
    ListRowCard(
        title = ex.name, subtitle = ex.prescription, accent = accent, leading = leading, pills = pills,
        favorite = favorite, has3d = has3d,
        onClick = onClick,
    )
}

@Composable
fun RoutineStartCard(accent: Color, title: String, detail: String, onStart: () -> Unit) {
    AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), containerColor = accent.copy(alpha = 0.12f)) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Timer, null, tint = accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(4.dp))
                Text(detail, style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted)
            }
            Spacer(Modifier.width(12.dp))
            Button(
                onClick = onStart,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.Black),
            ) {
                Icon(Icons.Rounded.PlayArrow, null)
                Spacer(Modifier.width(4.dp))
                Text("Start")
            }
        }
    }
}

@Composable
fun NotFound(nav: Nav) {
    Column(Modifier.fillMaxWidth().padding(20.dp)) {
        ScreenHeader(title = "Not found", subtitle = "This item no longer exists.", onBack = nav::back)
    }
}
