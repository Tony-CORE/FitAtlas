package com.fitatlas.app.data

import kotlin.math.max
import kotlin.math.roundToInt

data class NutritionTargets(
    val bmr: Int,
    val tdee: Int,
    val kcal: Int,
    val proteinG: Int,
    val fatG: Int,
    val carbsG: Int,
    val fibreG: Int,
    val waterMl: Int,
    val adjustmentLabel: String,
    val activityFactor: Float,
    val notes: List<String>,
)

data class Micro(val name: String, val target: String, val why: String, val sources: String, val note: String? = null)

data class Food(val name: String, val unit: String, val baseQty: Float, val kcal: Float, val p: Float, val c: Float, val f: Float)

data class MealItem(val food: Food, val qty: Float) {
    private val k get() = qty / food.baseQty
    val kcal get() = food.kcal * k
    val p get() = food.p * k
    val c get() = food.c * k
    val f get() = food.f * k
    val label: String get() {
        val q = if (qty % 1f == 0f) qty.toInt().toString() else qty.toString()
        return when (food.unit) {
            "g", "ml" -> "$q ${food.unit} ${food.name}"
            "piece" -> "$q × ${food.name}"
            else -> "$q ${food.unit} ${food.name}"
        }
    }
}

data class Meal(val name: String, val items: List<MealItem>) {
    val kcal get() = items.sumOf { it.kcal.toDouble() }.toFloat()
    val p get() = items.sumOf { it.p.toDouble() }.toFloat()
    val c get() = items.sumOf { it.c.toDouble() }.toFloat()
    val f get() = items.sumOf { it.f.toDouble() }.toFloat()
}

data class MealDay(val title: String, val meals: List<Meal>, val tip: String?) {
    val kcal get() = meals.sumOf { it.kcal.toDouble() }.toFloat()
    val p get() = meals.sumOf { it.p.toDouble() }.toFloat()
    val c get() = meals.sumOf { it.c.toDouble() }.toFloat()
    val f get() = meals.sumOf { it.f.toDouble() }.toFloat()
}

/**
 * Calorie, macro and micronutrient targets plus Indian sample meal days.
 * BMR: Mifflin-St Jeor. Micronutrients: US NIH Dietary Reference Intakes (adults).
 * Food values are typical home-cooked approximations.
 */
object NutritionEngine {

    fun bmr(p: Profile): Double {
        val base = 10 * p.weightKg + 6.25 * p.heightCm - 5 * p.age
        return if (p.gender == Gender.MALE) base + 5 else base - 161
    }

    /** Desk-job baseline 1.2, plus ~0.06 per weekly training hour, capped at 1.9. */
    fun activityFactor(weeklyMinutes: Int): Float = (1.2f + 0.06f * weeklyMinutes / 60f).coerceAtMost(1.9f)

    fun targets(p: Profile, weeklyMinutes: Int): NutritionTargets {
        val bmr = bmr(p)
        val factor = activityFactor(weeklyMinutes)
        val tdee = bmr * factor
        val notes = mutableListOf<String>()
        val minor = p.age < 18
        val (mult, label) = when (p.goal) {
            Goal.FAT_LOSS -> {
                val pct = when { minor -> 0.10; p.level == Level.ADVANCED -> 0.15; else -> 0.20 }
                (1 - pct) to "−${(pct * 100).roundToInt()}% for steady fat loss"
            }
            Goal.MUSCLE -> (if (p.level == Level.ADVANCED) 1.05 else 1.10) to if (p.level == Level.ADVANCED) "+5% lean bulk" else "+10% lean bulk"
            else -> 1.0 to "Maintenance — fuel performance"
        }
        var kcal = tdee * mult
        if (p.goal == Goal.FAT_LOSS) kcal = max(kcal, tdee - 750)
        val floor = if (p.gender == Gender.MALE) 1500.0 else 1200.0
        if (kcal < floor || (p.goal == Goal.FAT_LOSS && kcal < bmr)) {
            kcal = max(floor, bmr)
            notes += "Your target is held at a safe minimum. Losing weight slower than this is fine."
        }
        // protein: use a reference weight if BMI > 30 so the number stays realistic
        val h = p.heightCm / 100f
        val refWeight = if (p.bmi > 30f) 27f * h * h else p.weightKg
        val proteinPerKg = when (p.goal) {
            Goal.FAT_LOSS -> 2.0f; Goal.MUSCLE -> 1.8f; Goal.HYROX, Goal.IRONMAN -> 1.8f; else -> 1.6f
        }
        val protein = proteinPerKg * refWeight
        val fat = max(0.8f * refWeight, (kcal * 0.25 / 9).toFloat())
        val carbs = ((kcal - protein * 4 - fat * 9) / 4).toFloat().coerceAtLeast(50f)
        val fibre = (14 * kcal / 1000).toFloat()
        val trainingHoursPerDay = weeklyMinutes / 60f / 7f
        val water = 35 * p.weightKg + 500 * trainingHoursPerDay * 7f / max(1, p.daysPerWeek)

        when (p.goal) {
            Goal.IRONMAN, Goal.AEROBIC, Goal.HYROX -> {
                notes += "Carbs ≈ ${"%.1f".format(carbs / p.weightKg)} g/kg. On long-session days add roughly 1 g/kg of carbs per extra hour of training."
                notes += "During sessions over 90 min: 60–90 g carbs per hour, plus 300–600 mg sodium per hour in hot weather."
            }
            Goal.FAT_LOSS -> notes += "Aim to lose about 0.5–1% of body weight per week. Keep protein high to protect muscle."
            Goal.MUSCLE -> notes += "Aim to gain about 0.25–0.5% of body weight per week. Spread protein over 3–5 meals."
            Goal.FITNESS -> notes += "Eat at maintenance and adjust after 2–3 weeks using your weight trend."
        }
        if (minor) notes += "Under 18: deficit capped at 10%. Talk to a doctor or dietitian before dieting."
        notes += "Estimates assume a desk job. Check your weight trend in Me and adjust by ±150 kcal every 2 weeks."

        return NutritionTargets(
            bmr = bmr.roundToInt(), tdee = tdee.roundToInt(), kcal = kcal.roundToInt(),
            proteinG = protein.roundToInt(), fatG = fat.roundToInt(), carbsG = carbs.roundToInt(),
            fibreG = fibre.roundToInt(), waterMl = (water / 100).roundToInt() * 100,
            adjustmentLabel = label, activityFactor = factor, notes = notes,
        )
    }

    fun micros(p: Profile, t: NutritionTargets): List<Micro> {
        val male = p.gender == Gender.MALE
        val veg = p.diet == Diet.VEG || p.diet == Diet.VEGAN || p.diet == Diet.EGG
        val vegan = p.diet == Diet.VEGAN
        val nonVeg = p.diet == Diet.NON_VEG
        val eggs = p.diet == Diet.EGG || nonVeg
        val a = p.age
        fun src(vegList: String, egg: String? = null, meat: String? = null) =
            listOfNotNull(vegList, if (eggs) egg else null, if (nonVeg) meat else null).joinToString(", ")

        val iron = if (male || a >= 51) 8 else 18
        val calcium = when { a < 19 -> 1300; !male && a >= 51 -> 1200; male && a >= 71 -> 1200; else -> 1000 }
        val magnesium = when { a < 19 -> if (male) 410 else 360; a <= 30 -> if (male) 400 else 310; else -> if (male) 420 else 320 }
        return listOf(
            Micro("Iron", if (veg) "${(iron * 1.8f).roundToInt()} mg" else "$iron mg", "Carries oxygen — key for endurance",
                src("palak, rajma, chana, ragi, jaggery, dates", null, "chicken liver, mutton, fish"),
                if (veg) "Vegetarian target is 1.8× higher (plant iron absorbs less). Pair with vitamin C (lemon, amla); avoid tea with meals." else null),
            Micro("Calcium", "$calcium mg", "Bones, muscle contraction", src("curd, paneer, milk, ragi, til (sesame), tofu").let { if (vegan) "ragi, til, tofu, fortified soy milk, rajma" else it }),
            Micro("Vitamin D", if (a >= 71) "800 IU (20 µg)" else "600 IU (15 µg)", "Bones, immunity, muscle function",
                if (vegan) "15–20 min midday sun, fortified foods" else src("15–20 min midday sun, fortified milk", "egg yolks", "fatty fish (rawas, mackerel)"),
                "Deficiency is very common in India — consider a blood test."),
            Micro("Vitamin B12", "2.4 µg", "Energy, nerves, red blood cells",
                if (vegan) "fortified foods only" else src("milk, curd, paneer", "eggs", "fish, chicken, mutton"),
                if (vegan) "Vegans need a B12 supplement." else if (veg) "Vegetarians often run low — include dairy daily." else null),
            Micro("Magnesium", "$magnesium mg", "Muscle & nerve function, sleep", "almonds, peanuts, pumpkin seeds, whole grains, bananas, dark chocolate"),
            Micro("Potassium", if (male) "3,400 mg" else "2,600 mg", "Fluid balance, cramps, blood pressure", "banana, coconut water, potato, dal, palak, curd"),
            Micro("Sodium", "< 2,300 mg", "Fluid balance (lost in sweat)", "salt, pickles, papad (limit processed foods)",
                if (p.goal == Goal.IRONMAN || p.goal == Goal.HYROX || p.goal == Goal.AEROBIC) "Endurance: replace 300–600 mg per hour during long, sweaty sessions." else null),
            Micro("Zinc", if (male) "11 mg" else "8 mg", "Recovery, immunity, testosterone", src("pumpkin seeds, chana, cashews, oats", "eggs", "chicken, mutton"),
                if (veg) "Vegetarians may need up to 50% more." else null),
            Micro("Vitamin C", if (male) "90 mg" else "75 mg", "Immunity, collagen, iron absorption", "amla, guava, lemon, orange, tomato, capsicum"),
            Micro("Folate", "400 µg", "Cell repair, red blood cells", "dal, palak, chana, rajma, peanuts"),
            Micro("Vitamin A", if (male) "900 µg" else "700 µg", "Vision, immunity", src("carrot, sweet potato, papaya, palak, mango", "egg yolks")),
            Micro("Omega-3", if (male) "1.6 g ALA" else "1.1 g ALA", "Heart, joints, inflammation", src("flaxseed, walnuts, chia seeds", null, "mackerel, sardines, salmon")),
            Micro("Fibre", "${t.fibreG} g", "Gut health, fullness", "whole dal, rajma, chana, vegetables, fruit, oats, brown rice"),
            Micro("Water", "${"%.1f".format(t.waterMl / 1000f)} L", "Hydration (more on training days and in heat)", "water, buttermilk, coconut water, nimbu pani"),
        )
    }

    // ------------------------------------------------------------------ foods (approximate, home-cooked)
    private val F = mapOf(
        "oats" to Food("oats (dry)", "g", 100f, 389f, 13f, 66f, 7f),
        "milk" to Food("toned milk", "ml", 100f, 60f, 3.2f, 4.8f, 3f),
        "soymilk" to Food("soy milk", "ml", 100f, 45f, 3.3f, 3f, 1.8f),
        "banana" to Food("banana", "piece", 1f, 105f, 1.3f, 27f, 0.4f),
        "apple" to Food("apple", "piece", 1f, 95f, 0.5f, 25f, 0.3f),
        "egg" to Food("boiled egg", "piece", 1f, 72f, 6.3f, 0.4f, 4.8f),
        "bhurji" to Food("egg bhurji (eggs)", "piece", 1f, 95f, 6.5f, 1f, 7f),
        "roti" to Food("roti (whole wheat)", "piece", 1f, 120f, 3.5f, 18f, 3.5f),
        "rice" to Food("cooked rice", "g", 100f, 130f, 2.7f, 28f, 0.3f),
        "brownrice" to Food("cooked brown rice", "g", 100f, 112f, 2.3f, 24f, 0.8f),
        "dal" to Food("dal", "g", 100f, 120f, 7f, 17f, 3f),
        "rajma" to Food("rajma curry", "g", 100f, 140f, 8f, 20f, 3.5f),
        "chole" to Food("chole", "g", 100f, 165f, 8f, 24f, 4.5f),
        "paneer" to Food("paneer", "g", 100f, 265f, 18f, 3.4f, 20f),
        "tofu" to Food("firm tofu", "g", 100f, 144f, 15.6f, 3.5f, 8.7f),
        "soya" to Food("soya chunks (dry)", "g", 100f, 345f, 52f, 33f, 0.5f),
        "curd" to Food("curd (dahi)", "g", 100f, 60f, 3.5f, 4.5f, 3f),
        "greek" to Food("hung curd / Greek yogurt", "g", 100f, 100f, 10f, 4f, 5f),
        "chicken" to Food("grilled chicken breast", "g", 100f, 165f, 31f, 0f, 3.6f),
        "chickencurry" to Food("chicken curry", "g", 100f, 150f, 15f, 4f, 8f),
        "fishcurry" to Food("fish curry", "g", 100f, 130f, 16f, 3f, 6f),
        "sabzi" to Food("mixed veg sabzi", "g", 100f, 90f, 2.5f, 9f, 5f),
        "salad" to Food("salad (cucumber, tomato, onion)", "g", 100f, 20f, 1f, 4f, 0.2f),
        "poha" to Food("poha", "g", 100f, 160f, 3f, 27f, 4.5f),
        "idli" to Food("idli", "piece", 1f, 58f, 2f, 12f, 0.2f),
        "dosa" to Food("plain dosa", "piece", 1f, 133f, 2.7f, 19f, 5f),
        "sambar" to Food("sambar", "g", 100f, 65f, 3f, 9f, 2f),
        "upma" to Food("upma", "g", 100f, 150f, 3.5f, 22f, 5f),
        "sprouts" to Food("moong sprouts chaat", "g", 100f, 60f, 5f, 10f, 0.5f),
        "peanuts" to Food("roasted peanuts", "g", 100f, 567f, 25f, 16f, 49f),
        "almonds" to Food("almonds", "g", 100f, 579f, 21f, 22f, 50f),
        "chana" to Food("roasted chana", "g", 100f, 370f, 20f, 58f, 6f),
        "buttermilk" to Food("buttermilk (chaas)", "ml", 100f, 20f, 1f, 1.5f, 1f),
        "whey" to Food("whey protein", "scoop", 1f, 120f, 24f, 3f, 1.5f),
        "pb" to Food("peanut butter", "tbsp", 1f, 94f, 4f, 3f, 8f),
        "sweetpotato" to Food("boiled sweet potato", "g", 100f, 86f, 1.6f, 20f, 0.1f),
    )

    private fun m(name: String, vararg items: Pair<String, Float>) =
        Meal(name, items.map { (k, q) -> MealItem(F.getValue(k), q) })

    private fun template(diet: Diet, variant: Int): Pair<String, List<Meal>> = when (diet) {
        Diet.NON_VEG -> if (variant % 2 == 0) "Day A · North Indian" to listOf(
            m("Breakfast", "oats" to 50f, "milk" to 250f, "banana" to 1f, "egg" to 2f),
            m("Lunch", "rice" to 150f, "chickencurry" to 150f, "dal" to 100f, "salad" to 100f, "curd" to 100f),
            m("Snack", "sprouts" to 150f, "peanuts" to 20f, "apple" to 1f),
            m("Dinner", "roti" to 2f, "chicken" to 120f, "sabzi" to 150f),
        ) else "Day B · South Indian" to listOf(
            m("Breakfast", "bhurji" to 3f, "roti" to 2f),
            m("Lunch", "rice" to 150f, "fishcurry" to 150f, "sambar" to 150f, "sabzi" to 100f),
            m("Snack", "greek" to 150f, "banana" to 1f),
            m("Dinner", "brownrice" to 120f, "chickencurry" to 150f, "salad" to 100f),
        )
        Diet.EGG -> if (variant % 2 == 0) "Day A · North Indian" to listOf(
            m("Breakfast", "oats" to 50f, "milk" to 250f, "banana" to 1f, "egg" to 3f),
            m("Lunch", "roti" to 2f, "rice" to 100f, "rajma" to 150f, "salad" to 100f, "curd" to 100f),
            m("Snack", "greek" to 150f, "almonds" to 20f),
            m("Dinner", "roti" to 2f, "paneer" to 80f, "sabzi" to 150f),
        ) else "Day B · South Indian" to listOf(
            m("Breakfast", "dosa" to 2f, "sambar" to 150f, "egg" to 2f),
            m("Lunch", "rice" to 150f, "dal" to 150f, "bhurji" to 2f, "sabzi" to 100f, "curd" to 100f),
            m("Snack", "sprouts" to 150f, "peanuts" to 20f),
            m("Dinner", "roti" to 2f, "paneer" to 80f, "salad" to 100f),
        )
        Diet.VEG -> if (variant % 2 == 0) "Day A · North Indian" to listOf(
            m("Breakfast", "poha" to 200f, "curd" to 150f, "almonds" to 20f),
            m("Lunch", "roti" to 2f, "rice" to 100f, "rajma" to 150f, "salad" to 100f, "curd" to 100f),
            m("Snack", "chana" to 30f, "buttermilk" to 250f, "banana" to 1f),
            m("Dinner", "roti" to 2f, "paneer" to 100f, "sabzi" to 150f),
        ) else "Day B · South Indian" to listOf(
            m("Breakfast", "idli" to 4f, "sambar" to 200f, "greek" to 100f),
            m("Lunch", "rice" to 150f, "dal" to 150f, "soya" to 40f, "sabzi" to 100f, "curd" to 100f),
            m("Snack", "sprouts" to 150f, "peanuts" to 20f),
            m("Dinner", "roti" to 2f, "paneer" to 100f, "dal" to 100f),
        )
        Diet.VEGAN -> if (variant % 2 == 0) "Day A · North Indian" to listOf(
            m("Breakfast", "oats" to 60f, "soymilk" to 250f, "banana" to 1f, "pb" to 1f),
            m("Lunch", "roti" to 2f, "rice" to 100f, "chole" to 150f, "salad" to 100f),
            m("Snack", "chana" to 40f, "apple" to 1f),
            m("Dinner", "roti" to 2f, "tofu" to 150f, "sabzi" to 150f),
        ) else "Day B · South Indian" to listOf(
            m("Breakfast", "upma" to 200f, "peanuts" to 20f, "soymilk" to 200f),
            m("Lunch", "rice" to 150f, "sambar" to 200f, "soya" to 40f, "sabzi" to 100f),
            m("Snack", "sprouts" to 150f, "banana" to 1f),
            m("Dinner", "brownrice" to 120f, "tofu" to 150f, "dal" to 100f),
        )
    }

    private fun roundQty(unit: String, q: Float): Float = when (unit) {
        "g", "ml" -> max(10f, (q / 10f).roundToInt() * 10f)
        "piece" -> max(1f, q.roundToInt().toFloat())
        else -> max(0.5f, (q * 2).roundToInt() / 2f)
    }

    /** Builds a sample day for the diet, scaled to the calorie target, with a protein tip if it falls short. */
    fun sampleDay(p: Profile, t: NutritionTargets, variant: Int): MealDay {
        val (title, base) = template(p.diet, variant)
        val baseKcal = base.sumOf { it.kcal.toDouble() }.toFloat()
        val k = (t.kcal / baseKcal).coerceIn(0.6f, 1.8f)
        val meals = base.map { meal ->
            Meal(meal.name, meal.items.map { MealItem(it.food, roundQty(it.food.unit, it.qty * k)) })
        }
        // Top up protein with diet-appropriate foods, then trim starches to stay near the calorie target.
        val boosters = when (p.diet) {
            Diet.NON_VEG -> listOf(Triple("whey", 1f, 2), Triple("chicken", 100f, 1), Triple("egg", 2f, 0))
            Diet.EGG -> listOf(Triple("whey", 1f, 2), Triple("egg", 2f, 0), Triple("greek", 150f, 3))
            Diet.VEG -> listOf(Triple("whey", 1f, 2), Triple("paneer", 80f, 1), Triple("greek", 150f, 0), Triple("soya", 30f, 3))
            Diet.VEGAN -> listOf(Triple("soya", 40f, 2), Triple("tofu", 120f, 1), Triple("soya", 30f, 3))
        }
        var current = meals
        var added = 0
        while (added < boosters.size && t.proteinG - current.sumOf { it.p.toDouble() } > t.proteinG * 0.08) {
            val (key, qty, mealIdx) = boosters[added]
            current = current.mapIndexed { i, meal ->
                if (i == mealIdx.coerceAtMost(current.lastIndex)) Meal(meal.name, meal.items + MealItem(F.getValue(key), qty)) else meal
            }
            added++
        }
        val starches = setOf("cooked rice", "cooked brown rice", "roti (whole wheat)", "poha", "oats (dry)", "upma", "idli", "plain dosa")
        val over = current.sumOf { it.kcal.toDouble() } - t.kcal
        if (added > 0 && over > t.kcal * 0.05) {
            val starchKcal = current.sumOf { m -> m.items.filter { it.food.name in starches }.sumOf { it.kcal.toDouble() } }
            if (starchKcal > 0) {
                val f = ((starchKcal - over) / starchKcal).coerceIn(0.5, 1.0).toFloat()
                current = current.map { meal ->
                    Meal(meal.name, meal.items.map { if (it.food.name in starches) MealItem(it.food, roundQty(it.food.unit, it.qty * f)) else it })
                }
            }
        }
        val day = MealDay(title, current, null)
        val gap = t.proteinG - day.p
        val tip = when {
            gap > t.proteinG * 0.1f -> {
                val add = when (p.diet) {
                    Diet.NON_VEG -> "100 g grilled chicken (+31 g) or 1 scoop whey (+24 g)"
                    Diet.EGG -> "3 egg whites + 1 egg (+17 g) or 1 scoop whey (+24 g)"
                    Diet.VEG -> "100 g paneer (+18 g), 150 g hung curd (+15 g) or 1 scoop whey (+24 g)"
                    Diet.VEGAN -> "40 g soya chunks (+21 g) or 150 g tofu (+23 g)"
                }
                "About ${gap.roundToInt()} g protein short — add $add."
            }
            else -> null
        }
        return day.copy(tip = tip)
    }
}
