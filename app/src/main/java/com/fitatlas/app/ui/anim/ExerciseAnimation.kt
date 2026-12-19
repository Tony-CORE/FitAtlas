package com.fitatlas.app.ui.anim

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// ---------------------------------------------------------------------------------------------
// Model. Angles are degrees from straight down; positive = toward the figure's front; 180 = up.
// ---------------------------------------------------------------------------------------------

data class Pose(
    val torso: Float = 180f, val head: Float = 0f,
    val uaN: Float = 0f, val faN: Float = 0f, val uaF: Float = 0f, val faF: Float = 0f,
    val thN: Float = 0f, val shN: Float = 0f, val thF: Float = 0f, val shF: Float = 0f,
    val footN: Float = 90f, val footF: Float = 90f,
    val lift: Float = 0f, val shrug: Float = 0f, val bend: Float = 0f,
)

enum class View { SIDE, FRONT }
enum class Anchor { GROUND, HANDS, FIXED }
enum class Prop { BENCH, SEAT, DIP_BARS, BAR_OVERHEAD, CABLE_TOP, RAIL, SLED, BREATH, BIKE, WATER, BALL }
enum class Weight { NONE, BARBELL, DUMBBELL, KETTLEBELL }
enum class Segment { TORSO, NECK, UPPER_ARMS, FOREARMS, THIGHS, SHINS }

data class AnimPattern(
    val poses: List<Pose>,
    val cycle: Boolean,
    val durationMs: Int,
    val view: View,
    val anchor: Anchor,
    val props: Set<Prop>,
    val weighted: Boolean,
)

private const val T = 0.30f
private const val NECK = 0.035f
private const val HEAD_R = 0.055f
private const val UA = 0.165f
private const val FA = 0.15f
private const val TH = 0.24f
private const val SH = 0.23f
private const val FOOT = 0.07f
private const val SHOULDER_AT = 0.93f
private const val FRONT_SHOULDER_W = 0.085f
private const val FRONT_HIP_W = 0.055f

/** Joint positions in figure units (y grows downward). */
private class Joints {
    var hip = Offset.Zero; var neck = Offset.Zero; var head = Offset.Zero
    var shN = Offset.Zero; var shF = Offset.Zero; var elN = Offset.Zero; var elF = Offset.Zero
    var wrN = Offset.Zero; var wrF = Offset.Zero; var hipN = Offset.Zero; var hipF = Offset.Zero
    var knN = Offset.Zero; var knF = Offset.Zero; var anN = Offset.Zero; var anF = Offset.Zero
    var toN = Offset.Zero; var toF = Offset.Zero

    fun all() = listOf(hip, neck, head, shN, shF, elN, elF, wrN, wrF, hipN, hipF, knN, knF, anN, anF, toN, toF)

    fun shift(d: Offset) {
        hip += d; neck += d; head += d; shN += d; shF += d; elN += d; elF += d; wrN += d; wrF += d
        hipN += d; hipF += d; knN += d; knF += d; anN += d; anF += d; toN += d; toF += d
    }
}

private fun dir(deg: Float): Offset {
    val r = deg * PI.toFloat() / 180f
    return Offset(sin(r), cos(r))
}

private fun Offset.go(deg: Float, len: Float) = this + dir(deg) * len

private fun joints(p: Pose, view: View): Joints {
    val j = Joints()
    j.hip = Offset.Zero
    j.neck = j.hip.go(p.torso, T)
    val top = j.hip.go(p.torso, T * SHOULDER_AT)
    val lift = 0.035f * p.shrug
    if (view == View.SIDE) {
        j.shN = Offset(top.x, top.y - lift); j.shF = j.shN
        j.head = j.neck.go(p.torso + p.head, NECK + HEAD_R)
        j.hipN = j.hip; j.hipF = j.hip
        j.elN = j.shN.go(p.uaN, UA); j.wrN = j.elN.go(p.faN, FA)
        j.elF = j.shF.go(p.uaF, UA); j.wrF = j.elF.go(p.faF, FA)
        j.knN = j.hip.go(p.thN, TH); j.anN = j.knN.go(p.shN, SH); j.toN = j.anN.go(p.footN, FOOT)
        j.knF = j.hip.go(p.thF, TH); j.anF = j.knF.go(p.shF, SH); j.toF = j.anF.go(p.footF, FOOT)
    } else {
        j.shN = Offset(top.x + FRONT_SHOULDER_W, top.y - lift)
        j.shF = Offset(top.x - FRONT_SHOULDER_W, top.y - lift)
        j.head = j.neck.go(180f + p.head, NECK + HEAD_R)
        j.hipN = Offset(FRONT_HIP_W, 0f); j.hipF = Offset(-FRONT_HIP_W, 0f)
        j.elN = j.shN.go(p.uaN, UA); j.wrN = j.elN.go(p.faN, FA)
        j.elF = j.shF.go(-p.uaF, UA); j.wrF = j.elF.go(-p.faF, FA)
        j.knN = j.hipN.go(p.thN, TH); j.anN = j.knN.go(p.shN, SH); j.toN = Offset(j.anN.x + 0.02f, j.anN.y)
        j.knF = j.hipF.go(-p.thF, TH); j.anF = j.knF.go(-p.shF, SH); j.toF = Offset(j.anF.x - 0.02f, j.anF.y)
    }
    return j
}

private fun lerpAngle(a: Float, b: Float, t: Float): Float {
    val diff = ((b - a + 540f) % 360f) - 180f
    return a + diff * t
}

private fun ease(t: Float) = t * t * (3 - 2 * t)

private fun lerpPose(a: Pose, b: Pose, f: Float) = Pose(
    torso = lerpAngle(a.torso, b.torso, f), head = lerpAngle(a.head, b.head, f),
    uaN = lerpAngle(a.uaN, b.uaN, f), faN = lerpAngle(a.faN, b.faN, f),
    uaF = lerpAngle(a.uaF, b.uaF, f), faF = lerpAngle(a.faF, b.faF, f),
    thN = lerpAngle(a.thN, b.thN, f), shN = lerpAngle(a.shN, b.shN, f),
    thF = lerpAngle(a.thF, b.thF, f), shF = lerpAngle(a.shF, b.shF, f),
    footN = lerpAngle(a.footN, b.footN, f), footF = lerpAngle(a.footF, b.footF, f),
    lift = a.lift + (b.lift - a.lift) * f, shrug = a.shrug + (b.shrug - a.shrug) * f, bend = a.bend + (b.bend - a.bend) * f,
)

private fun poseAt(p: AnimPattern, tIn: Float): Pose {
    val t = tIn - kotlin.math.floor(tIn)
    if (p.poses.size == 1) return p.poses[0]
    return if (p.cycle) {
        val n = p.poses.size
        val x = t * n
        val i = x.toInt() % n
        val f = x - x.toInt()
        lerpPose(p.poses[i], p.poses[(i + 1) % n], if (n > 2) f else ease(f))
    } else {
        val f = when {
            t < 0.15f -> 0f
            t < 0.5f -> ease((t - 0.15f) / 0.35f)
            t < 0.65f -> 1f
            else -> 1f - ease((t - 0.65f) / 0.35f)
        }
        lerpPose(p.poses.first(), p.poses.last(), f)
    }
}

/** Joints after applying the pattern's anchor rule. */
private fun placed(p: AnimPattern, t: Float): Pair<Joints, Pose> {
    val pose = poseAt(p, t)
    val j = joints(pose, p.view)
    when (p.anchor) {
        Anchor.GROUND -> {
            val g = j.all().maxOf { it.y }
            j.shift(Offset(0f, -g - pose.lift))
        }
        Anchor.HANDS -> j.shift(Offset(-j.wrN.x, -j.wrN.y))
        Anchor.FIXED -> Unit
    }
    return j to pose
}

private class Frame(val minX: Float, val maxX: Float, val minY: Float, val maxY: Float, val ground: Float?)

private fun frameFor(p: AnimPattern): Frame {
    var minX = Float.MAX_VALUE; var maxX = -Float.MAX_VALUE; var minY = Float.MAX_VALUE; var maxY = -Float.MAX_VALUE
    for (i in 0 until 32) {
        val (j, _) = placed(p, i / 32f)
        j.all().forEach { minX = min(minX, it.x); maxX = max(maxX, it.x); minY = min(minY, it.y); maxY = max(maxY, it.y) }
    }
    val ground = when (p.anchor) {
        Anchor.GROUND -> 0f
        Anchor.FIXED -> maxY + 0.01f
        Anchor.HANDS -> null
    }
    // headroom for the head circle and props
    return Frame(minX - 0.1f, maxX + 0.1f, minY - 0.1f, max(maxY, ground ?: maxY) + 0.04f, ground)
}

// ---------------------------------------------------------------------------------------------
// Composable
// ---------------------------------------------------------------------------------------------

/**
 * Stylised looping figure that demonstrates an exercise.
 * @param patternId one of [AnimationPatterns.all] keys (comes from the exercise's "anim" field)
 * @param highlight body segments drawn in [accent] (the muscles being trained)
 * @param joints joint dots to highlight (mobility drills), e.g. "j_hip"
 */
@Composable
fun ExerciseAnimation(
    patternId: String,
    accent: Color,
    figure: Color,
    modifier: Modifier = Modifier,
    highlight: Set<Segment> = emptySet(),
    joints: Set<String> = emptySet(),
    weight: Weight = Weight.NONE,
    playing: Boolean = true,
) {
    val pattern = AnimationPatterns.all[patternId] ?: AnimationPatterns.all.getValue("breathing")
    val frame = remember(patternId) { frameFor(pattern) }
    val transition = rememberInfiniteTransition(label = "exercise")
    val t by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(pattern.durationMs, easing = LinearEasing), RepeatMode.Restart),
        label = "t",
    )
    val time = if (playing) t else 0.55f
    val effectiveWeight = if (pattern.weighted) weight else Weight.NONE

    Canvas(modifier) {
        val w = frame.maxX - frame.minX
        val h = frame.maxY - frame.minY
        val scale = min(size.width / w, size.height / h) * 0.92f
        val ox = size.width / 2f - (frame.minX + frame.maxX) / 2f * scale
        val oy = size.height / 2f - (frame.minY + frame.maxY) / 2f * scale
        fun S(o: Offset) = Offset(ox + o.x * scale, oy + o.y * scale)

        val (j, pose) = placed(pattern, time)
        val muted = figure.copy(alpha = 0.35f)
        val line = figure.copy(alpha = 0.18f)

        // ground / environment
        frame.ground?.let { g ->
            val y = oy + g * scale
            drawLine(line, Offset(0f, y), Offset(size.width, y), strokeWidth = 2f * density)
        }
        drawProps(pattern, j, frame, scale, ::S, figure, accent, time)

        val torsoW = 0.07f * scale
        val limbW = 0.048f * scale
        fun seg(a: Offset, b: Offset, s: Segment, far: Boolean) {
            val c = when {
                s in highlight -> if (far) accent.copy(alpha = 0.55f) else accent
                far -> muted
                else -> figure
            }
            drawLine(c, S(a), S(b), strokeWidth = if (s == Segment.TORSO) torsoW else limbW, cap = StrokeCap.Round)
        }

        // far limbs first
        seg(j.hipF, j.knF, Segment.THIGHS, true); seg(j.knF, j.anF, Segment.SHINS, true); seg(j.anF, j.toF, Segment.SHINS, true)
        seg(j.shF, j.elF, Segment.UPPER_ARMS, true); seg(j.elF, j.wrF, Segment.FOREARMS, true)

        // torso (curved when bend != 0, e.g. cat–cow)
        val torsoColor = if (Segment.TORSO in highlight) accent else figure
        if (pattern.view == View.SIDE && pose.bend != 0f) {
            val a = S(j.hip); val b = S(j.neck)
            val mid = (a + b) / 2f
            val dx = b.x - a.x; val dy = b.y - a.y
            val len = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
            val ctrl = Offset(mid.x + dy / len * pose.bend * scale * -1f, mid.y - dx / len * pose.bend * scale * -1f)
            val path = Path().apply { moveTo(a.x, a.y); quadraticTo(ctrl.x, ctrl.y, b.x, b.y) }
            drawPath(path, torsoColor, style = Stroke(width = torsoW, cap = StrokeCap.Round))
        } else if (pattern.view == View.FRONT) {
            // shoulders-to-hips block reads better from the front
            drawLine(torsoColor, S(j.hip), S(j.neck), strokeWidth = torsoW * 1.9f, cap = StrokeCap.Round)
            drawLine(torsoColor, S(j.shF), S(j.shN), strokeWidth = limbW, cap = StrokeCap.Round)
        } else {
            drawLine(torsoColor, S(j.hip), S(j.neck), strokeWidth = torsoW, cap = StrokeCap.Round)
        }
        val neckColor = if (Segment.NECK in highlight) accent else figure
        drawLine(neckColor, S(j.neck), S(j.head), strokeWidth = limbW * 0.8f, cap = StrokeCap.Round)
        drawCircle(figure, radius = HEAD_R * scale, center = S(j.head))

        // near limbs
        seg(j.hipN, j.knN, Segment.THIGHS, false); seg(j.knN, j.anN, Segment.SHINS, false); seg(j.anN, j.toN, Segment.SHINS, false)
        seg(j.shN, j.elN, Segment.UPPER_ARMS, false); seg(j.elN, j.wrN, Segment.FOREARMS, false)

        drawWeight(effectiveWeight, pattern.view, j, scale, ::S, figure)

        // highlighted joints (mobility)
        val jointPos = mapOf(
            "j_shoulder" to j.shN, "j_scapula" to j.shN, "j_elbow" to j.elN, "j_wrist" to j.wrN,
            "j_hip" to j.hip, "j_knee" to j.knN, "j_ankle" to j.anN, "j_cervical" to j.neck,
            "j_thoracic" to (j.hip + (j.neck - j.hip) * 0.7f), "j_lumbar" to (j.hip + (j.neck - j.hip) * 0.25f),
        )
        joints.forEach { id ->
            jointPos[id]?.let { p ->
                drawCircle(accent.copy(alpha = 0.25f), radius = 0.06f * scale, center = S(p))
                drawCircle(accent, radius = 0.03f * scale, center = S(p))
            }
        }
    }
}

private fun DrawScope.drawWeight(w: Weight, view: View, j: Joints, scale: Float, S: (Offset) -> Offset, color: Color) {
    when (w) {
        Weight.NONE -> Unit
        Weight.BARBELL -> {
            if (view == View.FRONT) {
                val a = S(j.wrF); val b = S(j.wrN)
                val ext = Offset((b.x - a.x).coerceAtLeast(1f), 0f) * 0.6f
                drawLine(color, a - ext, b + ext, strokeWidth = 0.02f * scale, cap = StrokeCap.Round)
                listOf(a - ext, b + ext).forEach { drawRoundRect(color, it - Offset(0.015f * scale, 0.07f * scale), Size(0.03f * scale, 0.14f * scale), CornerRadius(4f)) }
            } else {
                drawCircle(color, radius = 0.075f * scale, center = S(j.wrN), style = Stroke(width = 0.025f * scale))
                drawCircle(color, radius = 0.015f * scale, center = S(j.wrN))
            }
        }
        Weight.DUMBBELL -> listOf(j.wrN, j.wrF).forEach { wr ->
            val c = S(wr)
            drawRoundRect(color, c - Offset(0.045f * scale, 0.022f * scale), Size(0.09f * scale, 0.044f * scale), CornerRadius(0.012f * scale))
        }
        Weight.KETTLEBELL -> listOf(j.wrN).forEach { wr ->
            drawCircle(color, radius = 0.04f * scale, center = S(wr) + Offset(0f, 0.045f * scale))
        }
    }
}

private fun DrawScope.drawProps(
    p: AnimPattern, j: Joints, frame: Frame, scale: Float, S: (Offset) -> Offset,
    figure: Color, accent: Color, t: Float,
) {
    val prop = figure.copy(alpha = 0.28f)
    val groundY = frame.ground?.let { S(Offset(0f, it)).y } ?: size.height
    p.props.forEach { pr ->
        when (pr) {
            Prop.BENCH -> {
                val a = S(j.hip); val b = S(j.neck)
                val top = max(a.y, b.y) + 0.03f * scale
                val left = min(a.x, b.x) - 0.04f * scale; val right = max(a.x, b.x) + 0.06f * scale
                drawRoundRect(prop, Offset(left, top), Size(right - left, 0.05f * scale), CornerRadius(6f))
                drawLine(prop, Offset((left + right) / 2, top), Offset((left + right) / 2, groundY), strokeWidth = 0.035f * scale)
            }
            Prop.SEAT -> {
                val h = S(j.hip)
                drawRoundRect(prop, Offset(h.x - 0.09f * scale, h.y + 0.03f * scale), Size(0.18f * scale, 0.05f * scale), CornerRadius(6f))
                drawLine(prop, Offset(h.x, h.y + 0.08f * scale), Offset(h.x, groundY), strokeWidth = 0.035f * scale)
            }
            Prop.DIP_BARS -> {
                val w = S(j.wrN)
                drawLine(prop, Offset(w.x - 0.12f * scale, w.y), Offset(w.x + 0.12f * scale, w.y), strokeWidth = 0.03f * scale, cap = StrokeCap.Round)
                drawLine(prop, Offset(w.x + 0.1f * scale, w.y), Offset(w.x + 0.1f * scale, size.height), strokeWidth = 0.025f * scale)
            }
            Prop.BAR_OVERHEAD -> {
                val y = S(j.wrN).y
                drawLine(figure.copy(alpha = 0.6f), Offset(size.width * 0.15f, y), Offset(size.width * 0.85f, y), strokeWidth = 0.028f * scale, cap = StrokeCap.Round)
            }
            Prop.CABLE_TOP -> {
                val w = S(j.wrN)
                val anchor = Offset(w.x + 0.05f * scale, 0f)
                drawLine(prop, w, anchor, strokeWidth = 0.01f * scale)
                drawCircle(prop, radius = 0.025f * scale, center = Offset(anchor.x, 0.03f * scale))
            }
            Prop.RAIL -> {
                val h = S(j.hip)
                drawLine(prop, Offset(h.x - 0.25f * scale, groundY - 0.02f * scale), Offset(h.x + 0.7f * scale, groundY - 0.02f * scale), strokeWidth = 0.03f * scale)
                drawRoundRect(prop, Offset(h.x - 0.08f * scale, h.y + 0.02f * scale), Size(0.16f * scale, 0.04f * scale), CornerRadius(4f))
            }
            Prop.SLED -> {
                val w = S(j.wrN)
                drawRoundRect(prop, Offset(w.x, w.y - 0.05f * scale), Size(0.22f * scale, groundY - w.y + 0.05f * scale), CornerRadius(6f))
            }
            Prop.BREATH -> {
                val c = S(j.hip + (j.neck - j.hip) * 0.6f)
                val phase = (sin(t * 2 * PI.toFloat()) + 1f) / 2f
                drawCircle(accent.copy(alpha = 0.10f + 0.12f * phase), radius = (0.14f + 0.06f * phase) * scale, center = c)
            }
            Prop.BIKE -> {
                val crank = S(Offset(0.06f, 0.37f))
                val r = 0.17f * scale
                val wheelY = groundY - r
                val rear = Offset(crank.x - 0.36f * scale, wheelY)
                val front = Offset(crank.x + 0.42f * scale, wheelY)
                listOf(rear, front).forEach { drawCircle(prop, radius = r, center = it, style = Stroke(width = 0.02f * scale)) }
                val seat = S(j.hip) + Offset(0f, 0.03f * scale)
                val bars = S(j.wrN)
                drawLine(prop, rear, crank, strokeWidth = 0.02f * scale)
                drawLine(prop, crank, seat, strokeWidth = 0.02f * scale)
                drawLine(prop, seat, rear, strokeWidth = 0.02f * scale)
                drawLine(prop, crank, bars, strokeWidth = 0.02f * scale)
                drawLine(prop, bars, front, strokeWidth = 0.02f * scale)
                drawCircle(prop, radius = 0.085f * scale, center = crank, style = Stroke(width = 0.012f * scale))
            }
            Prop.WATER -> {
                val y = S(j.hip).y - 0.04f * scale
                drawRect(Color(0xFF2EC4B6).copy(alpha = 0.10f), Offset(0f, y), Size(size.width, size.height - y))
                drawLine(Color(0xFF2EC4B6).copy(alpha = 0.45f), Offset(0f, y), Offset(size.width, y), strokeWidth = 0.012f * scale)
            }
            Prop.BALL -> {
                val c = (S(j.wrN) + S(j.wrF)) / 2f + Offset(0.03f * scale, -0.04f * scale)
                drawCircle(accent.copy(alpha = 0.85f), radius = 0.07f * scale, center = c)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Mapping exercise data → highlight
// ---------------------------------------------------------------------------------------------

object AnimMapping {
    private val segmentFor = mapOf(
        "mid_chest" to Segment.TORSO, "upper_chest" to Segment.TORSO, "lower_chest" to Segment.TORSO,
        "lats" to Segment.TORSO, "teres_major" to Segment.TORSO, "rhomboids" to Segment.TORSO, "mid_traps" to Segment.TORSO,
        "lower_traps" to Segment.TORSO, "upper_traps" to Segment.NECK, "erectors" to Segment.TORSO, "serratus" to Segment.TORSO,
        "rectus_abdominis" to Segment.TORSO, "obliques" to Segment.TORSO, "tva" to Segment.TORSO, "cardio_system" to Segment.TORSO,
        "front_delt" to Segment.UPPER_ARMS, "side_delt" to Segment.UPPER_ARMS, "rear_delt" to Segment.UPPER_ARMS, "rotator_cuff" to Segment.UPPER_ARMS,
        "biceps_long" to Segment.UPPER_ARMS, "biceps_short" to Segment.UPPER_ARMS, "brachialis" to Segment.UPPER_ARMS,
        "triceps_long" to Segment.UPPER_ARMS, "triceps_lateral" to Segment.UPPER_ARMS, "triceps_medial" to Segment.UPPER_ARMS,
        "brachioradialis" to Segment.FOREARMS, "forearm_flexors" to Segment.FOREARMS, "forearm_extensors" to Segment.FOREARMS, "grip" to Segment.FOREARMS,
        "glute_max" to Segment.THIGHS, "glute_med" to Segment.THIGHS, "hip_rotators" to Segment.THIGHS, "hip_flexors" to Segment.THIGHS,
        "adductors" to Segment.THIGHS, "quads" to Segment.THIGHS, "rectus_femoris" to Segment.THIGHS, "vastus_lateralis" to Segment.THIGHS,
        "vastus_medialis" to Segment.THIGHS, "hams_bf" to Segment.THIGHS, "hams_medial" to Segment.THIGHS,
        "gastrocnemius" to Segment.SHINS, "soleus" to Segment.SHINS, "tibialis" to Segment.SHINS, "neck" to Segment.NECK,
    )

    fun segments(primary: List<String>): Set<Segment> = primary.mapNotNull { segmentFor[it] }.toSet()

    fun joints(primary: List<String>): Set<String> = primary.filter { it.startsWith("j_") }.toSet()

    fun weight(equip: List<String>): Weight = when {
        "barbell" in equip -> Weight.BARBELL
        "dumbbell" in equip -> Weight.DUMBBELL
        "kettlebell" in equip -> Weight.KETTLEBELL
        else -> Weight.NONE
    }
}
