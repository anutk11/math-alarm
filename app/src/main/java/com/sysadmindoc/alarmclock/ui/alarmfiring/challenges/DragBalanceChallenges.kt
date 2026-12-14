package com.sysadmindoc.alarmclock.ui.alarmfiring.challenges

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.sysadmindoc.alarmclock.R
import com.sysadmindoc.alarmclock.ui.components.AppButtonShape
import com.sysadmindoc.alarmclock.ui.theme.AccentBlue
import com.sysadmindoc.alarmclock.ui.theme.AccentRed
import com.sysadmindoc.alarmclock.ui.theme.DismissGreen
import com.sysadmindoc.alarmclock.ui.theme.SnoozeYellow
import com.sysadmindoc.alarmclock.ui.theme.SurfaceCard
import com.sysadmindoc.alarmclock.ui.theme.TextPrimary
import com.sysadmindoc.alarmclock.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// ─────────────────────────────────────────────────────────────────────────────
// אתגרי גרירה ומאזניים
// ─────────────────────────────────────────────────────────────────────────────

/** ביטוי חשבוני עם התוצאה שלו. */
internal data class ArithmeticItem(val expression: String, val value: Int)

internal object DragBalanceGenerator {

    fun levelOf(type: ChallengeType): Int = when (type) {
        ChallengeType.DRAG_EASY, ChallengeType.BALANCE_EASY, ChallengeType.VOICE_MATH_EASY -> 0
        ChallengeType.DRAG_HARD, ChallengeType.BALANCE_HARD, ChallengeType.VOICE_MATH_HARD -> 2
        else -> 1
    }

    private fun rnd(from: Int, to: Int) = Random.nextInt(from, to + 1)

    fun arithmetic(level: Int): ArithmeticItem {
        val kind = Random.nextInt(3)
        return when (level) {
            0 -> when (kind) {
                0 -> { val a = rnd(2, 15); val b = rnd(2, 15); ArithmeticItem("$a + $b", a + b) }
                1 -> { val a = rnd(6, 20); val b = rnd(1, a - 1); ArithmeticItem("$a − $b", a - b) }
                else -> { val a = rnd(2, 5); val b = rnd(2, 6); ArithmeticItem("$a × $b", a * b) }
            }
            1 -> when (kind) {
                0 -> { val a = rnd(15, 79); val b = rnd(12, 59); ArithmeticItem("$a + $b", a + b) }
                1 -> { val a = rnd(40, 99); val b = rnd(11, a - 5); ArithmeticItem("$a − $b", a - b) }
                else -> { val a = rnd(3, 12); val b = rnd(3, 12); ArithmeticItem("$a × $b", a * b) }
            }
            else -> when (kind) {
                0 -> { val a = rnd(3, 9); val b = rnd(4, 12); val c = rnd(5, 30); ArithmeticItem("$a × $b + $c", a * b + c) }
                1 -> { val b = rnd(3, 9); val c = rnd(4, 15); ArithmeticItem("${b * c} ÷ $b", c) }
                else -> { val a = rnd(12, 29); val b = rnd(3, 8); ArithmeticItem("$a × $b", a * b) }
            }
        }
    }

    fun drag(type: ChallengeType): Challenge.DragAnswerChallenge {
        val item = arithmetic(levelOf(type))
        val v = item.value
        val pool = listOf(
            v + 1, v - 1, v + 2, v - 2, v + 10, v - 10, v + rnd(3, 6),
            v.toString().reversed().toIntOrNull() ?: (v + 3)
        )
        val choices = linkedSetOf(v)
        var guard = 0
        while (choices.size < 5 && guard < 50) {
            val c = if (guard < 30) pool.random() else v + rnd(3, 12)
            if (c >= 0) choices.add(c)
            guard++
        }
        return Challenge.DragAnswerChallenge(
            type = type,
            expression = item.expression,
            answer = v,
            choices = choices.toList().shuffled()
        )
    }

    fun voiceMath(type: ChallengeType): Challenge.VoiceMathChallenge {
        val item = arithmetic(levelOf(type))
        return Challenge.VoiceMathChallenge(type = type, expression = item.expression, answer = item.value)
    }

    fun balance(type: ChallengeType): Challenge.BalanceChallenge {
        val level = levelOf(type)
        val (label, target) = when (level) {
            0 -> rnd(4, 15).let { it.toString() to it }
            1 -> if (Random.nextBoolean()) {
                val a = rnd(3, 7); val b = rnd(3, 6); "$a × $b" to a * b
            } else {
                val a = rnd(8, 25); val b = rnd(6, 20); "$a + $b" to a + b
            }
            else -> {
                val a = rnd(4, 9); val b = rnd(5, 9); val c = rnd(3, 15)
                "$a × $b − $c" to a * b - c
            }
        }
        return Challenge.BalanceChallenge(
            type = type,
            leftLabel = label,
            target = target,
            weights = if (level == 0) listOf(1, 2, 5) else listOf(1, 2, 5, 10, 20)
        )
    }
}

private val LtrNumbers = TextStyle(textDirection = TextDirection.Ltr)

/**
 * מצב גרירה של "אסימון" אחד: היסט מהמקום המקורי והגבולות שלו על המסך.
 * שחרור ליד היעד (עם מרווח סלחני) נחשב פגיעה.
 */
@Composable
private fun DraggableToken(
    key: Any,
    label: String,
    width: androidx.compose.ui.unit.Dp,
    height: androidx.compose.ui.unit.Dp,
    color: Color,
    floatPhase: Int,
    floating: Boolean,
    onDropped: (Rect) -> Unit,
    onDragging: (Rect?) -> Unit = {}
) {
    var dragOffset by remember(key) { mutableStateOf(Offset.Zero) }
    var dragging by remember(key) { mutableStateOf(false) }
    var bounds by remember(key) { mutableStateOf<Rect?>(null) }
    val latestDrop by rememberUpdatedState(onDropped)
    val latestDragging by rememberUpdatedState(onDragging)

    val transition = rememberInfiniteTransition(label = "float")
    val bob by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600 + floatPhase * 230),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )
    val density = LocalDensity.current
    val bobPx = with(density) { 6.dp.toPx() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .zIndex(if (dragging) 1f else 0f)
            .offset { IntOffset(dragOffset.x.roundToInt(), dragOffset.y.roundToInt()) }
            .graphicsLayer {
                if (floating && !dragging) {
                    translationY = bob * bobPx
                    translationX = -bob * bobPx * 0.6f * (if (floatPhase % 2 == 0) 1 else -1)
                }
                if (dragging) {
                    scaleX = 1.08f
                    scaleY = 1.08f
                }
            }
            .size(width, height)
            .clip(RoundedCornerShape(14.dp))
            .background(color)
            .onGloballyPositioned { bounds = it.boundsInRoot() }
            .pointerInput(key) {
                detectDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = {
                        dragging = false
                        bounds?.let(latestDrop)
                        latestDragging(null)
                        dragOffset = Offset.Zero
                    },
                    onDragCancel = {
                        dragging = false
                        latestDragging(null)
                        dragOffset = Offset.Zero
                    }
                ) { change, amount ->
                    change.consume()
                    dragOffset += amount
                    latestDragging(bounds)
                }
            }
    ) {
        Text(
            text = label,
            color = Color(0xFF1A0D08),
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
            style = LtrNumbers
        )
    }
}

private fun Rect.hits(target: Rect?, slackPx: Float): Boolean {
    if (target == null) return false
    val c = center
    return c.x > target.left - slackPx && c.x < target.right + slackPx &&
        c.y > target.top - slackPx && c.y < target.bottom + slackPx
}

// ─────────────────────────────────────────────────────────────────────────────
// גרירת התשובה למשבצת
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun DragAnswerChallengeView(
    challenge: Challenge.DragAnswerChallenge,
    wrongAttempts: Int,
    onAnswer: (Int) -> Unit
) {
    var slotBounds by remember(challenge) { mutableStateOf<Rect?>(null) }
    var slotHot by remember(challenge) { mutableStateOf(false) }
    val slack = with(LocalDensity.current) { 40.dp.toPx() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 12.dp)
    ) {
        Text(
            text = stringResource(R.string.challenge_drag_support),
            color = if (wrongAttempts > 0) AccentRed else TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceCard)
                .padding(vertical = 22.dp)
        ) {
            Text(
                text = "${challenge.expression} =",
                color = TextPrimary,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                style = LtrNumbers
            )
            Box(
                modifier = Modifier
                    .size(width = 86.dp, height = 64.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (slotHot) AccentBlue.copy(alpha = 0.25f) else Color.Transparent)
                    .border(3.dp, AccentBlue, RoundedCornerShape(14.dp))
                    .onGloballyPositioned { slotBounds = it.boundsInRoot() }
            )
        }

        val rows = challenge.choices.chunked(3)
        Column(
            verticalArrangement = Arrangement.spacedBy(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) {
            rows.forEachIndexed { r, row ->
                Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    row.forEachIndexed { c, value ->
                        val index = r * 3 + c
                        DraggableToken(
                            key = challenge to value,
                            label = value.toString(),
                            width = 76.dp,
                            height = 62.dp,
                            color = SnoozeYellow,
                            floatPhase = index,
                            floating = true,
                            onDragging = { b -> slotHot = b?.hits(slotBounds, slack) == true },
                            onDropped = { b ->
                                slotHot = false
                                if (b.hits(slotBounds, slack)) onAnswer(value)
                            }
                        )
                    }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// מאזניים
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun BalanceChallengeView(
    challenge: Challenge.BalanceChallenge,
    onSolved: () -> Unit
) {
    val placed = remember(challenge) { mutableStateListOf<Int>() }
    var panBounds by remember(challenge) { mutableStateOf<Rect?>(null) }
    var panHot by remember(challenge) { mutableStateOf(false) }
    val sum = placed.sum()
    val target = challenge.target
    val slack = with(LocalDensity.current) { 30.dp.toPx() }
    val latestSolved by rememberUpdatedState(onSolved)

    val tilt by animateFloatAsState(
        targetValue = ((sum - target).toFloat() / maxOf(target, 1) * 24f).coerceIn(-12f, 12f),
        animationSpec = tween(450),
        label = "tilt"
    )

    LaunchedEffect(challenge, sum) {
        if (sum == target) {
            delay(600)
            latestSolved()
        }
    }

    val measurer = rememberTextMeasurer()
    val beamColor = TextSecondary
    val boxColor = Color(0xFF6C55B8)
    val weightColor = SnoozeYellow
    val panHotColor = AccentBlue

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 12.dp)
    ) {
        Text(
            text = stringResource(R.string.challenge_balance_support),
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(250.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceCard)
        ) {
            Canvas(modifier = Modifier.matchParentSizeCompat()) {
                val w = size.width
                val h = size.height
                val pivot = Offset(w / 2f, h * 0.30f)
                val half = w * 0.36f
                val rad = tilt * PI.toFloat() / 180f
                val dy = sin(rad) * half
                val leftEnd = Offset(pivot.x - half, pivot.y - dy)
                val rightEnd = Offset(pivot.x + half, pivot.y + dy)

                // עמוד ובסיס
                drawLine(beamColor, Offset(w / 2f, pivot.y), Offset(w / 2f, h - 16f), strokeWidth = 14f, cap = StrokeCap.Round)
                drawLine(beamColor, Offset(w / 2f - 70f, h - 14f), Offset(w / 2f + 70f, h - 14f), strokeWidth = 16f, cap = StrokeCap.Round)
                // קורה
                drawLine(beamColor, leftEnd, rightEnd, strokeWidth = 12f, cap = StrokeCap.Round)
                drawCircle(beamColor, radius = 12f, center = pivot)

                val panW = w * 0.32f
                val hang = h * 0.30f
                fun drawPan(end: Offset, hot: Boolean): Rect {
                    val plateY = end.y + hang
                    val color = if (hot) panHotColor else beamColor
                    drawLine(color, end, Offset(end.x - panW / 2f, plateY), strokeWidth = 3f)
                    drawLine(color, end, Offset(end.x + panW / 2f, plateY), strokeWidth = 3f)
                    drawLine(color, Offset(end.x - panW / 2f, plateY), Offset(end.x + panW / 2f, plateY), strokeWidth = 10f, cap = StrokeCap.Round)
                    return Rect(end.x - panW / 2f, plateY - hang * 0.9f, end.x + panW / 2f, plateY)
                }
                val leftPan = drawPan(leftEnd, false)
                drawPan(rightEnd, panHot)

                // הצד השמאלי: הקופסה עם המשקל
                val labelLayout = measurer.measure(
                    challenge.leftLabel,
                    style = TextStyle(
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        textDirection = TextDirection.Ltr
                    )
                )
                val boxW = labelLayout.size.width + 28f
                val boxH = labelLayout.size.height + 16f
                val boxTopLeft = Offset(leftPan.center.x - boxW / 2f, leftPan.bottom - boxH - 6f)
                drawRoundRect(boxColor, boxTopLeft, Size(boxW, boxH), CornerRadius(16f, 16f))
                drawText(labelLayout, topLeft = Offset(boxTopLeft.x + 14f, boxTopLeft.y + 8f))

                // הצד הימני: המשקולות שהונחו
                val wSize = Size(54f, 40f)
                val perRow = 4
                val rightBaseX = rightEnd.x
                val plateY = rightEnd.y + hang
                placed.forEachIndexed { i, weight ->
                    val row = i / perRow
                    val col = i % perRow
                    val inRow = minOf(perRow, placed.size - row * perRow)
                    val startX = rightBaseX - (inRow * (wSize.width + 4f)) / 2f
                    val topLeft = Offset(startX + col * (wSize.width + 4f), plateY - 8f - (row + 1) * (wSize.height + 4f))
                    drawRoundRect(weightColor, topLeft, wSize, CornerRadius(10f, 10f))
                    val t = measurer.measure(
                        weight.toString(),
                        style = TextStyle(color = Color(0xFF1A0D08), fontSize = 14.sp, fontWeight = FontWeight.Black)
                    )
                    drawText(
                        t,
                        topLeft = Offset(
                            topLeft.x + (wSize.width - t.size.width) / 2f,
                            topLeft.y + (wSize.height - t.size.height) / 2f
                        )
                    )
                }
            }
            // אזור השחרור: חצי ימין של המאזניים
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxWidth(0.5f)
                    .height(250.dp)
                    .onGloballyPositioned { panBounds = it.boundsInRoot() }
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            modifier = Modifier.fillMaxWidth()
        ) {
            challenge.weights.forEachIndexed { i, weight ->
                DraggableToken(
                    key = Triple(challenge, weight, placed.size),
                    label = weight.toString(),
                    width = 56.dp,
                    height = 50.dp,
                    color = weightColor,
                    floatPhase = i,
                    floating = false,
                    onDragging = { b -> panHot = b?.hits(panBounds, slack) == true },
                    onDropped = { b ->
                        panHot = false
                        if (b.hits(panBounds, slack) && placed.size < 16) placed.add(weight)
                    }
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.challenge_balance_sum, sum) +
                    if (sum > target) " " + stringResource(R.string.challenge_balance_too_heavy) else "",
                color = if (sum > target) AccentRed else if (sum == target) DismissGreen else TextSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { if (placed.isNotEmpty()) placed.removeAt(placed.lastIndex) },
                    shape = AppButtonShape
                ) { Text(stringResource(R.string.challenge_balance_undo)) }
                OutlinedButton(
                    onClick = { placed.clear() },
                    shape = AppButtonShape
                ) { Text(stringResource(R.string.challenge_balance_clear)) }
            }
        }
    }
}

/** Canvas שממלא את ה־Box שמעליו. */
private fun Modifier.matchParentSizeCompat(): Modifier = this
    .fillMaxWidth()
    .height(250.dp)
