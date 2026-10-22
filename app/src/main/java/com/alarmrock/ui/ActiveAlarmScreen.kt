package com.alarmrock.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.alarmrock.domain.ChallengeDifficulty
import com.alarmrock.domain.ChallengeEngine

@Composable
fun ActiveAlarmScreen(
    alarmId: Long,
    challengeType: String,
    challengeCount: Int,
    difficulty: String,
    onComplete: () -> Unit
) {
    val engine = remember { ChallengeEngine() }
    val parsedDifficulty = remember(difficulty) {
        runCatching { ChallengeDifficulty.valueOf(difficulty.uppercase()) }
            .getOrDefault(ChallengeDifficulty.MEDIUM)
    }
    val questions = remember(parsedDifficulty, challengeCount) {
        List(challengeCount.coerceAtLeast(1)) {
            engine.generateMathQuestion(parsedDifficulty)
        }
    }
    var answerText by remember { mutableStateOf(TextFieldValue()) }
    var questionIndex by remember { mutableStateOf(0) }
    var completed by remember { mutableStateOf(false) }
    var invalidAnswer by remember { mutableStateOf(false) }
    val question = questions[questionIndex]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text("WakeLock", style = MaterialTheme.typography.headlineLarge)
        Text("Challenge $alarmId: complete the task before dismissing.", style = MaterialTheme.typography.bodyLarge)

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("$challengeType challenge", style = MaterialTheme.typography.titleLarge)
                Text("Round ${questionIndex + 1} of ${questions.size}")
                Text("${question.left} ${question.operator} ${question.right} = ?")
                OutlinedTextField(
                    value = answerText,
                    onValueChange = {
                        answerText = it
                        invalidAnswer = false
                    },
                    label = { Text("Your answer") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val answer = answerText.text.toIntOrNull()
                        if (answer != null && engine.validateMathAnswer(question, answer)) {
                            if (questionIndex == questions.lastIndex) {
                                completed = true
                                onComplete()
                            } else {
                                questionIndex++
                                answerText = TextFieldValue()
                            }
                        } else {
                            invalidAnswer = true
                        }
                    },
                    enabled = !completed,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (questionIndex == questions.lastIndex) "Dismiss alarm" else "Submit answer")
                }
                if (invalidAnswer) {
                    Text("Enter the correct numeric answer.", color = MaterialTheme.colorScheme.error)
                }
            }
        }

        if (completed) {
            Text("Challenge complete — alarm dismissed.")
        }
    }
}
