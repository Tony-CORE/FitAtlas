package com.fitatlas.app.ui.three

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitatlas.app.data.ExerciseRef
import com.fitatlas.app.data.three.ThreeDRepository
import com.fitatlas.app.ui.AppViewModel
import com.fitatlas.app.ui.Nav
import com.fitatlas.app.ui.Routes
import com.fitatlas.app.ui.components.AppCard
import com.fitatlas.app.ui.components.EmptyState
import com.fitatlas.app.ui.components.ListRowCard
import com.fitatlas.app.ui.components.ScreenHeader
import com.fitatlas.app.ui.components.SectionTitle
import com.fitatlas.app.ui.screens.NotFound
import com.fitatlas.app.ui.theme.FitTheme
import com.fitatlas.app.ui.theme.accentFor

/** Prefix of a viewer target that is a bundled clip without a FitAtlas exercise (only in `--all` builds). */
const val CLIP_PREFIX = "clip:"

/**
 * Full-screen 3D viewer. [target] is a FitAtlas exercise id, or [CLIP_PREFIX] + clip id.
 * Opened from exercise details, plan sessions and the 3D library; back returns to where the user was,
 * and workout progress is untouched because it lives in the database, not in this screen.
 */
@Composable
fun Viewer3DScreen(vm: AppViewModel, nav: Nav, target: String) {
    val index by vm.threeD.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val ref = if (target.startsWith(CLIP_PREFIX)) null else vm.content.exercise(target)
    val clip = if (ref != null) index.clipFor(ref.exercise.id) else index.clips[target.removePrefix(CLIP_PREFIX)]
    val accent = ref?.let { accentFor(it.category.id) } ?: MaterialTheme.colorScheme.primary

    if (clip == null) {
        if (index.clips.isEmpty()) return // index still loading
        return NotFound(nav)
    }
    val exercise = remember(clip) { ThreeDRepository.playerExercise(clip) }
    val state = rememberViewer3DState(target, profile.gender)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        ScreenHeader(
            title = ref?.exercise?.name ?: clip.name,
            eyebrow = "3D model" + (ref?.let { " · ${it.path}" } ?: ""),
            subtitle = ref?.exercise?.prescription,
            accent = accent,
            onBack = nav::back,
        )
        if (!vm.threeDRepo.deviceSupported) {
            UnsupportedCard(Modifier.padding(horizontal = 20.dp))
            return@Column
        }
        Exercise3DViewer(
            exercise = exercise, library = vm.threeDRepo.library, state = state, accent = accent,
            playerHeight = 440.dp, modifier = Modifier.padding(horizontal = 20.dp),
            onFallback = ref?.let { r -> { nav.to(Routes.exercise(r.exercise.id)) } },
        )
        val link = ref?.let { index.link(it.exercise.id) }
        if (link?.match == "variant") {
            Text(
                "3D shows: ${clip.name} — the closest model to this exercise.",
                style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
        if (ref != null) {
            SectionTitle("Equipment")
            Text(ref.exercise.equipment, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 20.dp))
            if (ref.exercise.steps.isNotEmpty()) {
                SectionTitle("Technique")
                ref.exercise.steps.forEachIndexed { i, step ->
                    Text("${i + 1}. $step", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
                }
            }
            if (ref.exercise.mistakes.isNotEmpty()) {
                SectionTitle("Common mistakes")
                ref.exercise.mistakes.forEach {
                    Text("• $it", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 20.dp, vertical = 3.dp))
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            "3D models and player come from an open-source library (MIT License). See open-source licences.",
            style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted,
            modifier = Modifier.padding(horizontal = 20.dp).clickable { nav.to(Routes.LICENSES) },
        )
    }
}

@Composable
fun UnsupportedCard(modifier: Modifier = Modifier) {
    AppCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("3D models aren't supported on this device", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            Text(
                "They need OpenGL ES 3.0 graphics. FitAtlas animations, instructions and tracking work as usual.",
                style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted,
            )
        }
    }
}

/** Library of every exercise that has a 3D model, with search and muscle / equipment / category filters. */
@Composable
fun Library3DScreen(vm: AppViewModel, nav: Nav) {
    val index by vm.threeD.collectAsStateWithLifecycle()
    val repo = vm.content
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var muscle by rememberSaveable { mutableStateOf<String?>(null) }
    var equip by rememberSaveable { mutableStateOf<String?>(null) }
    var only3d by rememberSaveable { mutableStateOf(true) }

    val withModel = remember(index) { repo.allExercises.filter { index.has(it.exercise.id) } }
    val equipTags = remember(withModel) { withModel.flatMap { it.exercise.equip }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key } }
    val results = remember(index, query, category, muscle, equip, only3d) {
        val base = if (only3d) withModel else repo.allExercises
        filter3d(base, index, query, category, muscle, equip, repo.bodyParts.mapValues { it.value.name })
    }
    val extra = remember(index, query, muscle, category, equip) {
        if (category != null || equip != null) emptyList() else index.extraClips.filter { c ->
            (query.isBlank() || c.name.contains(query.trim(), ignoreCase = true)) &&
                (muscle == null || c.muscles.any { it.name == muscle })
        }
    }

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            ScreenHeader(
                title = "3D exercise library",
                eyebrow = "Library",
                subtitle = "${withModel.size} exercises with a rotatable 3D model · works offline",
                onBack = nav::back,
            )
        }
        if (!vm.threeDRepo.deviceSupported) item { UnsupportedCard(Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) }
        item {
            OutlinedTextField(
                value = query, onValueChange = { query = it.take(60) },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                placeholder = { Text("Search exercises, muscles, equipment") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            )
        }
        item { FilterRow("Category", repo.content.categories.map { it.id to it.name }, category) { category = it } }
        item { FilterRow("Muscle", index.muscleNames.map { it to it }, muscle) { muscle = it } }
        item { FilterRow("Equipment", equipTags.map { it to it.replaceFirstChar(Char::uppercase) }, equip) { equip = it } }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Only exercises with 3D", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(checked = only3d, onCheckedChange = { only3d = it })
            }
        }
        item { SectionTitle("${results.size} exercises") }
        if (results.isEmpty() && extra.isEmpty()) {
            item { EmptyState(Icons.Rounded.ViewInAr, "Nothing matches", "Try another search or clear a filter.") }
        }
        items(results, key = { it.exercise.id }) { ref ->
            val has = index.has(ref.exercise.id)
            ListRowCard(
                title = ref.exercise.name,
                subtitle = ref.path + if (!has) " · no 3D model yet" else "",
                accent = accentFor(ref.category.id),
                pills = listOfNotNull(ref.exercise.equipment, index.clipFor(ref.exercise.id)?.muscles?.firstOrNull()?.name),
                has3d = has,
                onClick = { nav.to(if (has) Routes.viewer3d(ref.exercise.id) else Routes.exercise(ref.exercise.id)) },
            )
        }
        if (extra.isNotEmpty()) {
            item { SectionTitle("More 3D exercises (${extra.size})") }
            items(extra, key = { "clip_" + it.id }) { c ->
                ListRowCard(
                    title = c.name, subtitle = c.muscles.take(3).joinToString(" · ") { it.name },
                    accent = MaterialTheme.colorScheme.primary, has3d = true,
                    onClick = { nav.to(Routes.viewer3d(CLIP_PREFIX + c.id)) },
                )
            }
        }
    }
}

/** Pure filter behind the 3D library (kept outside Compose so it stays simple to reason about). */
fun filter3d(
    base: List<ExerciseRef>,
    index: com.fitatlas.app.data.three.ThreeDIndex,
    query: String,
    category: String?,
    muscle: String?,
    equip: String?,
    bodyPartNames: Map<String, String>,
): List<ExerciseRef> {
    val q = query.trim().lowercase()
    return base.filter { ref ->
        val e = ref.exercise
        val clip = index.clipFor(e.id)
        (category == null || ref.category.id == category) &&
            (equip == null || equip in e.equip) &&
            (muscle == null || clip?.muscles?.any { it.name == muscle } == true) &&
            (q.isEmpty() || e.name.lowercase().contains(q) || e.equipment.lowercase().contains(q) ||
                ref.path.lowercase().contains(q) || clip?.name?.lowercase()?.contains(q) == true ||
                clip?.muscles?.any { it.name.lowercase().contains(q) } == true ||
                (e.primary + e.secondary).any { bodyPartNames[it]?.lowercase()?.contains(q) == true })
    }
}

@Composable
private fun FilterRow(title: String, options: List<Pair<String, String>>, selected: String?, onPick: (String?) -> Unit) {
    if (options.isEmpty()) return
    Column(Modifier.padding(top = 12.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = FitTheme.extra.muted, modifier = Modifier.padding(horizontal = 20.dp))
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Chip("All", selected == null, MaterialTheme.colorScheme.primary) { onPick(null) }
            options.forEach { (id, label) ->
                Chip(label, selected == id, MaterialTheme.colorScheme.primary) { onPick(if (selected == id) null else id) }
            }
        }
    }
}

/** Open-source licences: the 3D library, the gym machine meshes and the main libraries FitAtlas is built with. */
@Composable
fun LicensesScreen(vm: AppViewModel, nav: Nav) {
    val lib3d = remember { vm.threeDRepo.licenceText("LICENSE.txt") }
    val gym3d = remember { vm.threeDRepo.licenceText("equipment/gym3d-LICENSE.txt") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        ScreenHeader(title = "Open-source licences", subtitle = "FitAtlas is built on open-source work. Thank you!", onBack = nav::back)
        LicenceBlock(
            "3D exercise models, clips and Android player",
            "Open-source 3D exercise library by Mustafa Cihat Aykaş — github.com/cihataykas/talktofit-3d-exercises " +
                "(commit bb23e63). Used unmodified except for small compatibility changes in the player code. " +
                "FitAtlas is not affiliated with or endorsed by the authors, and claims no ownership of these assets.",
            lib3d,
        )
        LicenceBlock(
            "Gym machines, benches and cable towers in the 3D models",
            "Meshes from gym3d by devteamdrew — github.com/devteamdrew/gym3d.",
            gym3d,
        )
        LicenceBlock(
            "Android & Kotlin libraries",
            "AndroidX (Jetpack Compose, Material 3, Navigation, Lifecycle, Room, Core), Kotlin, kotlinx.coroutines and " +
                "kotlinx.serialization — Apache License 2.0, https://www.apache.org/licenses/LICENSE-2.0",
            null,
        )
    }
}

@Composable
private fun LicenceBlock(title: String, about: String, text: String?) {
    SectionTitle(title)
    AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(about, style = MaterialTheme.typography.bodyMedium)
            if (text != null) {
                Spacer(Modifier.height(10.dp))
                SelectionContainer {
                    Text(text.trim(), fontFamily = FontFamily.Monospace, fontSize = 11.sp, lineHeight = 15.sp, color = FitTheme.extra.muted)
                }
            }
        }
    }
}
