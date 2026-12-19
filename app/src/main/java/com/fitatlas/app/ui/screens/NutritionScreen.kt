package com.fitatlas.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitatlas.app.data.NutritionEngine
import com.fitatlas.app.ui.AppViewModel
import com.fitatlas.app.ui.Nav
import com.fitatlas.app.ui.Routes
import com.fitatlas.app.ui.components.AppCard
import com.fitatlas.app.ui.components.EmptyState
import com.fitatlas.app.ui.components.ScreenHeader
import com.fitatlas.app.ui.components.SectionTitle
import com.fitatlas.app.ui.theme.Accents
import com.fitatlas.app.ui.theme.EyebrowStyle
import com.fitatlas.app.ui.theme.FitTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NutritionScreen(vm: AppViewModel, nav: Nav) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    if (!profile.onboarded) {
        Column {
            ScreenHeader(title = "Nutrition", subtitle = "Calories, macros, micronutrients and Indian meal ideas based on your body and plan.")
            EmptyState(Icons.Rounded.Restaurant, "Set up your plan first", "Your targets come from your body stats and weekly training.")
            Button(onClick = { nav.to(Routes.ONBOARDING) }, modifier = Modifier.fillMaxWidth().padding(20.dp).height(54.dp)) { Text("Build my plan") }
        }
        return
    }
    val overview = remember(profile) { vm.planEngine.overview(profile) }
    val t = remember(profile, overview) { NutritionEngine.targets(profile, overview.weeklyMinutes) }
    val micros = remember(profile, t) { NutritionEngine.micros(profile, t) }
    var variant by rememberSaveable { mutableIntStateOf(0) }
    val day = remember(profile, t, variant) { NutritionEngine.sampleDay(profile, t, variant) }

    LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
        item { ScreenHeader(title = "Nutrition", eyebrow = "${profile.goal.label} · ${profile.diet.label}", subtitle = t.adjustmentLabel, accent = Accents.Nutrition) }
        item {
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Column(Modifier.padding(18.dp)) {
                    Text("DAILY TARGET", style = EyebrowStyle, color = Accents.Nutrition)
                    Spacer(Modifier.height(4.dp))
                    Text("${t.kcal} kcal", style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.height(12.dp))
                    MacroBar("Protein", t.proteinG, t.proteinG * 4f / t.kcal, Accents.Cardio)
                    MacroBar("Carbs", t.carbsG, t.carbsG * 4f / t.kcal, Accents.Warmup)
                    MacroBar("Fat", t.fatG, t.fatG * 9f / t.kcal, Accents.Cooldown)
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = FitTheme.extra.cardBorder)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        Stat("BMR", "${t.bmr}")
                        Stat("Daily burn", "${t.tdee}")
                        Stat("Fibre", "${t.fibreG} g")
                        Stat("Water", "${"%.1f".format(t.waterMl / 1000f)} L")
                    }
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("How this is calculated", style = MaterialTheme.typography.labelLarge)
                Text(
                    "BMR (Mifflin-St Jeor) × activity ${"%.2f".format(t.activityFactor)} from your ~${overview.weeklyMinutes / 60} h/week of training = daily burn. " +
                        "Protein ${"%.1f".format(t.proteinG / profile.weightKg)} g/kg, fat ≥ 25% of calories, carbs fill the rest.",
                    style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted,
                )
                t.notes.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted) }
            }
        }

        item { SectionTitle("Sample day of meals") }
        item {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                listOf("Day A", "Day B").forEachIndexed { i, label ->
                    SegmentedButton(selected = variant == i, onClick = { variant = i }, shape = SegmentedButtonDefaults.itemShape(i, 2)) { Text(label) }
                }
            }
            Text("${day.title} · ${day.kcal.roundToInt()} kcal · P ${day.p.roundToInt()} g · C ${day.c.roundToInt()} g · F ${day.f.roundToInt()} g",
                style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))
        }
        items(day.meals, key = { it.name }) { meal ->
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Row {
                        Text(meal.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Text("${meal.kcal.roundToInt()} kcal", style = MaterialTheme.typography.labelLarge, color = Accents.Nutrition)
                    }
                    Spacer(Modifier.height(6.dp))
                    meal.items.forEach { it2 ->
                        Row(Modifier.padding(vertical = 2.dp)) {
                            Text(it2.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text("${it2.p.roundToInt()} g P", style = MaterialTheme.typography.labelMedium, color = FitTheme.extra.muted)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("P ${meal.p.roundToInt()} g · C ${meal.c.roundToInt()} g · F ${meal.f.roundToInt()} g",
                        style = MaterialTheme.typography.labelMedium, color = FitTheme.extra.muted)
                }
            }
        }
        day.tip?.let { tip ->
            item {
                AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), containerColor = Accents.Cardio.copy(alpha = 0.10f)) {
                    Text("💡 $tip", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
                }
            }
        }

        item { SectionTitle("Micronutrients (daily)") }
        items(micros, key = { it.name }) { m ->
            AppCard(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Row {
                        Text(m.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Text(m.target, style = MaterialTheme.typography.titleSmall, color = Accents.Nutrition)
                    }
                    Text(m.why, style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted)
                    Spacer(Modifier.height(4.dp))
                    Text("Sources: ${m.sources}", style = MaterialTheme.typography.bodySmall)
                    m.note?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = Accents.Warmup) }
                }
            }
        }
        item {
            Text(
                "Targets are estimates based on Mifflin-St Jeor and NIH Dietary Reference Intakes. Food values are approximate for home-cooked dishes. " +
                    "This is general guidance, not medical advice — speak to a doctor or registered dietitian for conditions, pregnancy or supplements.",
                style = MaterialTheme.typography.bodySmall, color = FitTheme.extra.muted, modifier = Modifier.padding(20.dp),
            )
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column {
        Text(value, style = MaterialTheme.typography.titleSmall)
        Text(label, style = MaterialTheme.typography.labelMedium, color = FitTheme.extra.muted)
    }
}
