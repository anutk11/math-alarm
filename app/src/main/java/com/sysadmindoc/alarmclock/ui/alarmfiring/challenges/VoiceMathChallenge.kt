package com.sysadmindoc.alarmclock.ui.alarmfiring.challenges

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.sysadmindoc.alarmclock.R
import com.sysadmindoc.alarmclock.ui.components.AppButtonShape
import com.sysadmindoc.alarmclock.ui.components.AppInputShape
import com.sysadmindoc.alarmclock.ui.components.appOutlinedTextFieldColors
import com.sysadmindoc.alarmclock.ui.theme.AccentBlue
import com.sysadmindoc.alarmclock.ui.theme.AccentRed
import com.sysadmindoc.alarmclock.ui.theme.SurfaceCard
import com.sysadmindoc.alarmclock.ui.theme.TextPrimary
import com.sysadmindoc.alarmclock.ui.theme.TextSecondary
import com.sysadmindoc.alarmclock.ui.theme.accentForeground

// ─────────────────────────────────────────────────────────────────────────────
// מפענח מספרים בעברית: "שלוש מאות עשרים ושתיים" -> 322
// ─────────────────────────────────────────────────────────────────────────────

object HebrewNumberParser {
    private val words = mapOf(
        "אפס" to 0,
        "אחת" to 1, "אחד" to 1,
        "שתיים" to 2, "שתים" to 2, "שניים" to 2, "שנים" to 2, "שתי" to 2, "שני" to 2,
        "שלוש" to 3, "שלושה" to 3, "שלש" to 3, "שלשה" to 3,
        "ארבע" to 4, "ארבעה" to 4,
        "חמש" to 5, "חמישה" to 5, "חמשה" to 5,
        "שש" to 6, "שישה" to 6, "ששה" to 6,
        "שבע" to 7, "שבעה" to 7,
        "שמונה" to 8,
        "תשע" to 9, "תשעה" to 9,
        "עשרים" to 20, "שלושים" to 30, "ארבעים" to 40, "חמישים" to 50,
        "שישים" to 60, "שבעים" to 70, "שמונים" to 80, "תשעים" to 90,
        "מאה" to 100, "מאתיים" to 200
    )
    private val punctuation = Regex("[.,!?\"'׳״:;]")
    private val digits = Regex("-?\\d+")
    private val spaces = Regex("\\s+")

    fun parse(text: String): Int? {
        val cleaned = text.replace(punctuation, " ").trim()
        if (cleaned.isEmpty()) return null
        digits.find(cleaned)?.let { return it.value.toIntOrNull() }

        var total = 0
        var current = 0
        var hit = false
        var negative = false
        for (raw in cleaned.split(spaces)) {
            var w = raw
            if (w == "מינוס") { negative = true; continue }
            // "ושתיים" -> "שתיים"
            if (w !in words && !w.startsWith("עשר") && w.length > 1 && w.startsWith("ו")) {
                w = w.substring(1)
            }
            when {
                w == "מאות" && hit -> { total += current * 100; current = 0 }
                w == "אלף" -> { total += (if (current == 0) 1 else current) * 1000; current = 0; hit = true }
                w == "אלפיים" -> { total += 2000; hit = true }
                w == "עשר" || w == "עשרה" -> { current += 10; hit = true }
                w in words -> { current += words.getValue(w); hit = true }
            }
        }
        if (!hit) return null
        val value = total + current
        return if (negative) -value else value
    }

    /** הזיהוי מחזיר כמה ניחושים; לוקחים את הראשון שיש בו מספר. */
    fun parseAny(candidates: List<String>): Int? = candidates.firstNotNullOfOrNull { parse(it) }
}

// ─────────────────────────────────────────────────────────────────────────────
// תרגיל שעונים עליו בקול (או מקלידים)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
fun VoiceMathChallengeView(
    challenge: Challenge.VoiceMathChallenge,
    wrongAttempts: Int,
    onAnswer: (Int) -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val speechAvailable = remember(context) { SpeechRecognizer.isRecognitionAvailable(context) }
    var hasRecordPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var isListening by remember(challenge) { mutableStateOf(false) }
    var status by remember(challenge) { mutableStateOf("") }
    var typed by remember(challenge) { mutableStateOf("") }
    val latestOnAnswer by rememberUpdatedState(onAnswer)

    val speechRecognizer = remember(speechAvailable) {
        if (speechAvailable) SpeechRecognizer.createSpeechRecognizer(context) else null
    }

    fun startListening() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "he-IL")
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "he-IL")
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
        }
        runCatching {
            isListening = true
            status = resources.getString(R.string.voice_math_listening)
            speechRecognizer?.startListening(intent)
        }.onFailure {
            isListening = false
            status = resources.getString(R.string.voice_math_could_not_start)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasRecordPermission = granted
        if (granted) startListening()
        else status = resources.getString(R.string.voice_math_mic_denied)
    }

    DisposableEffect(speechRecognizer) {
        speechRecognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                status = resources.getString(R.string.voice_math_listening)
            }
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit

            override fun onError(error: Int) {
                isListening = false
                status = resources.getString(
                    when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> R.string.voice_math_no_match
                        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED,
                        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE -> R.string.voice_math_no_hebrew
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> R.string.voice_math_network
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> R.string.voice_math_mic_denied
                        else -> R.string.voice_math_could_not_start
                    }
                )
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (partial.isNotBlank()) {
                    status = resources.getString(R.string.voice_math_heard, partial)
                }
            }

            override fun onResults(results: Bundle?) {
                isListening = false
                val candidates = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    .orEmpty()
                val number = HebrewNumberParser.parseAny(candidates)
                if (number != null) {
                    status = resources.getString(R.string.voice_math_heard, number.toString())
                    latestOnAnswer(number)
                } else {
                    status = resources.getString(
                        R.string.voice_math_not_a_number,
                        candidates.firstOrNull().orEmpty()
                    )
                }
            }
        })
        onDispose {
            runCatching { speechRecognizer?.cancel() }
            runCatching { speechRecognizer?.destroy() }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 12.dp)
    ) {
        Text(
            text = stringResource(
                if (wrongAttempts > 0) R.string.voice_math_wrong_new_question
                else R.string.voice_math_support
            ),
            color = if (wrongAttempts > 0) AccentRed else TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            text = "${challenge.expression} = ?",
            color = TextPrimary,
            fontSize = 38.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            style = TextStyle(textDirection = TextDirection.Ltr),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceCard)
                .padding(vertical = 26.dp)
        )

        Button(
            onClick = {
                when {
                    !speechAvailable ->
                        status = resources.getString(R.string.voice_math_unavailable)
                    !hasRecordPermission ->
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    isListening -> {
                        runCatching { speechRecognizer?.stopListening() }
                    }
                    else -> startListening()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isListening) AccentRed else AccentBlue,
                contentColor = accentForeground(AccentBlue)
            ),
            shape = AppButtonShape
        ) {
            Text(
                text = stringResource(
                    if (isListening) R.string.voice_math_stop else R.string.voice_math_speak
                ),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        if (status.isNotBlank()) {
            Text(text = status, color = TextSecondary, textAlign = TextAlign.Center)
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = typed,
                onValueChange = { v -> typed = v.filter { it.isDigit() || it == '-' }.take(6) },
                placeholder = { Text(stringResource(R.string.voice_math_type_placeholder)) },
                singleLine = true,
                colors = appOutlinedTextFieldColors(),
                shape = AppInputShape,
                textStyle = TextStyle(fontSize = 22.sp, textDirection = TextDirection.Ltr),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = {
                    typed.toIntOrNull()?.let(onAnswer)
                }),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { typed.toIntOrNull()?.let(onAnswer) },
                enabled = typed.toIntOrNull() != null,
                shape = AppButtonShape,
                modifier = Modifier.height(56.dp)
            ) {
                Text(stringResource(R.string.voice_math_check))
            }
        }
    }
}
