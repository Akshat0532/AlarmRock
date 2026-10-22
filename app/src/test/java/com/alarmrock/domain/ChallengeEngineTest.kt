package com.alarmrock.domain

import com.alarmrock.data.AlarmEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChallengeEngineTest {
    private val engine = ChallengeEngine()

    @Test
    fun generateMathQuestionProducesValidAnswer() {
        val question = engine.generateMathQuestion(ChallengeDifficulty.EASY)
        assertExpressionMatchesAnswer(question)
    }

    @Test
    fun allDifficultiesProduceDisplayedExpressionsWithMatchingAnswers() {
        ChallengeDifficulty.entries.forEach { difficulty ->
            repeat(100) {
                assertExpressionMatchesAnswer(engine.generateMathQuestion(difficulty))
            }
        }
    }

    @Test
    fun validateMathAnswerHandlesCorrectAndIncorrectValues() {
        val question = MathQuestion(7, 3, '+', 10)
        assertTrue(engine.validateMathAnswer(question, 10))
        assertFalse(engine.validateMathAnswer(question, 11))
    }

    @Test
    fun sequenceLengthMatchesRequestedCount() {
        val result = engine.nextChallengeSequence(listOf(ChallengeKind.MATH, ChallengeKind.QR), 5)
        assertEquals(5, result.size)
    }

    @Test
    fun validationForMemorySequenceWorks() {
        val expected = listOf(3, 1, 4, 2)
        assertTrue(engine.validateMemorySequence(expected, listOf(3, 1, 4, 2)))
        assertFalse(engine.validateMemorySequence(expected, listOf(3, 1, 2, 4)))
    }

    @Test
    fun challengeConfigurationLoadsAndSanitizesAlarmSettings() {
        val configuration = ChallengeConfiguration.from(
            AlarmEntity(
                challengeType = "math",
                challengeCount = 0,
                difficulty = "hard"
            )
        )

        assertEquals(ChallengeKind.MATH, configuration.type)
        assertEquals(1, configuration.count)
        assertEquals(ChallengeDifficulty.HARD, configuration.difficulty)
    }

    private fun assertExpressionMatchesAnswer(question: MathQuestion) {
        val expected = when (question.operator) {
            '+' -> question.left + question.right
            '-' -> question.left - question.right
            '*' -> question.left * question.right
            '/' -> {
                assertEquals(0, question.left % question.right)
                question.left / question.right
            }
            else -> error("Unsupported operator")
        }
        assertEquals(expected, question.answer)
    }
}
