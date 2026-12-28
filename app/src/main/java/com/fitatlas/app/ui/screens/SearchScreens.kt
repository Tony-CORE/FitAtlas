package com.fitatlas.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fitatlas.app.data.ExerciseRef
import com.fitatlas.app.ui.AppViewModel
import com.fitatlas.app.ui.Nav
import com.fitatlas.app.ui.Routes
import com.fitatlas.app.ui.components.AppCard
import com.fitatlas.app.ui.components.BodyPartChips
import com.fitatlas.app.ui.components.EmptyState
import com.fitatlas.app.ui.components.ListRowCard
import com.fitatlas.app.ui.components.ScreenHeader
import com.fitatlas.app.ui.components.SectionTitle
import com.fitatlas.app.ui.formatDuration
import com.fitatlas.app.ui.theme.FitTheme
import com.fitatlas.app.ui.theme.accentFor

@Composable
fun SearchScreen(vm: AppViewModel, nav: Nav) {
    val repo = vm.content
    var query by rememberSaveable { mutableStateOfString() }
    val results = remember(query) { repo.search(query) }
    val three by vm.threeD.collectAsStateWithLifecycle()
    val joints = remember { repo.content.bodyParts.filter { it.type == "JOINT" } }
    val muscles = remember { repo.content.bodyParts.filter { it.type == "MUSCLE" }.sortedBy { it.name } }
    val primaryColor = MaterialTheme.colorScheme.primary

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item { ScreenHeader(title = "Explore", subtitle = "Search any exercise, or browse by the muscle or joint you want to work.", onBack = nav::back) }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Try \"hamstrings\", \"hip\", \"dumbbell\"…") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, "Clear") }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = FitTheme.extra.card,
                    focusedContainerColor = FitTheme.extra.card,
                    unfocusedBorderColor = FitTheme.extra.cardBorder,
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            )
        }
        if (query.isBlank()) {
            item { SectionTitle("Browse by joint") }
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    BodyPartChips(joints, primaryColor, primary = true) { nav.to(Routes.bodyPart(it.id)) }
                }
            }
            item { SectionTitle("Browse by muscle") }
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    BodyPartChips(muscles, primaryColor, primary = false) { nav.to(Routes.bodyPart(it.id)) }
                }
            }
        } else if (results.isEmpty()) {
            item { EmptyState(Icons.Rounded.SearchOff, "No matches", "Try a muscle, joint, equipment or exercise name.") }
        } else {
            item { SectionTitle("${results.size} results") }
            items(results.take(80), key = { it.exercise.id }) { ref -> RefRow(ref, has3d = three.has(ref.exercise.id)) { nav.to(Routes.exercise(ref.exercise.id)) } }
        }
    }
}

private fun mutableStateOfString() = androidx.compose.runtime.mutableStateOf("")

@Composable
fun RefRow(ref: ExerciseRef, has3d: Boolean = false, onClick: () -> Unit) {
    val ex = ref.exercise
    ListRowCard(
        title = ex.name,
        subtitle = ref.path,
        accent = accentFor(ref.category.id),
        pills = listOfNotNull(ex.level, ex.equipment, ex.seconds?.let { formatDuration(it) }),
        has3d = has3d,
        onClick = onClick,
    )
}

/** Reverse lookup: everything that trains a given muscle or joint. */
@Composable
fun BodyPartScreen(vm: AppViewModel, nav: Nav, bodyPartId: String) {
    val repo = vm.content
    val part = repo.bodyParts[bodyPartId] ?: return NotFound(nav)
    val (primary, secondary) = remember(bodyPartId) { repo.exercisesFor(bodyPartId) }
    val three by vm.threeD.collectAsStateWithLifecycle()
    val typeLabel = when (part.type) { "JOINT" -> "Joint"; "SYSTEM" -> "Body system"; else -> "Muscle" }

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            ScreenHeader(
                title = part.name, eyebrow = typeLabel,
                subtitle = "${primary.size} main exercises · ${secondary.size} that also work it",
                onBack = nav::back,
            )
        }
        if (primary.isNotEmpty()) {
            item { SectionTitle(if (part.type == "JOINT") "Main focus" else "Primary target") }
            items(primary, key = { "p_" + it.exercise.id }) { ref -> RefRow(ref, has3d = three.has(ref.exercise.id)) { nav.to(Routes.exercise(ref.exercise.id)) } }
        }
        if (secondary.isNotEmpty()) {
            item { SectionTitle("Also works it") }
            items(secondary, key = { "s_" + it.exercise.id }) { ref -> RefRow(ref, has3d = three.has(ref.exercise.id)) { nav.to(Routes.exercise(ref.exercise.id)) } }
        }
        if (primary.isEmpty() && secondary.isEmpty()) {
            item { AppCard(Modifier.padding(20.dp)) { Text("Nothing tagged yet.", Modifier.padding(16.dp)) } }
        }
    }
}
