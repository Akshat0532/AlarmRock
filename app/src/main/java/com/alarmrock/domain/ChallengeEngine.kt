package com.alarmrock.domain

import com.alarmrock.data.AlarmEntity
import kotlin.math.abs
import kotlin.random.Random

enum class ChallengeDifficulty { EASY, MEDIUM, HARD }
enum class ChallengeKind { MATH, EXERCISE, QR, MEMORY }

data class MathQuestion(
    val left: Int,
    val right: Int,
    val operator: Char,
    val answer: Int
)

data class ChallengeConfiguration(
    val type: ChallengeKind,
    val count: Int,
    val difficulty: ChallengeDifficulty
) {
    companion object {
        fun from(alarm: AlarmEntity): ChallengeConfiguration {
            val type = runCatching { ChallengeKind.valueOf(alarm.challengeType.uppercase()) }
                .getOrDefault(ChallengeKind.MATH)
            val difficulty = runCatching {
                ChallengeDifficulty.valueOf(alarm.difficulty.uppercase())
            }.getOrDefault(ChallengeDifficulty.MEDIUM)
            return ChallengeConfiguration(
                type = type,
                count = alarm.challengeCount.coerceAtLeast(1),
                difficulty = difficulty
            )
        }
    }
}

class ChallengeEngine {
    fun generateMathQuestion(difficulty: ChallengeDifficulty): MathQuestion {
        return when (difficulty) {
            ChallengeDifficulty.EASY -> {
                val left = Random.nextInt(1, 12)
                val right = Random.nextInt(1, 12)
                val op = listOf('+', '-').random()
                val answer = if (op == '+') left + right else left - right
                MathQuestion(left, right, op, answer)
            }
            ChallengeDifficulty.MEDIUM -> {
                val left = Random.nextInt(5, 40)
                val right = Random.nextInt(2, 15)
                val op = listOf('+', '-', '*', '/').random()
                if (op == '/') {
                    val divisor = right
                    val quotient = Random.nextInt(2, 10)
                    val dividend = divisor * quotient
                    MathQuestion(dividend, divisor, '/', quotient)
                } else {
                    val answer = when (op) {
                        '+' -> left + right
                        '-' -> left - right
                        '*' -> left * right
                        else -> left + right
                    }
                    MathQuestion(left, right, op, answer)
                }
            }
            ChallengeDifficulty.HARD -> {
                val a = Random.nextInt(3, 29)
                val b = Random.nextInt(2, 18)
                val op = listOf('+', '-', '*', '/').random()
                if (op == '/') {
                    val divisor = b.coerceAtLeast(1)
                    val quotient = Random.nextInt(2, 12)
                    MathQuestion(divisor * quotient, divisor, '/', quotient)
                } else {
                    val answer = when (op) {
                        '+' -> a + b
                        '-' -> a - b
                        '*' -> a * b
                        else -> a + b
                    }
                    MathQuestion(a, b, op, answer)
                }
            }
        }
    }

    fun validateMathAnswer(question: MathQuestion, answer: Int): Boolean {
        return question.answer == answer
    }

    fun nextChallengeSequence(challengeKinds: List<ChallengeKind>, count: Int): List<ChallengeKind> {
        val source = if (challengeKinds.isEmpty()) listOf(ChallengeKind.MATH) else challengeKinds
        return List(count.coerceAtLeast(1)) { source[it % source.size] }
    }

    fun validateMemorySequence(expected: List<Int>, entered: List<Int>): Boolean {
        return expected == entered
    }

    fun buildStepGoal(targetSteps: Int): Int = abs(targetSteps)
}
