package app.sonavo.designsystem.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring

/**
 * Tokens de movimento do Material 3 Expressive.
 * - Espacial (posição, tamanho, forma): mola com leve overshoot.
 * - Efeitos (cor, alpha): mola crítica, sem balanço.
 */
object SonavoMotion {
    fun <T> spatial(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.80f, stiffness = 380f)
    fun <T> spatialSlow(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.82f, stiffness = 280f)
    fun <T> spatialFast(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.70f, stiffness = 520f)
    fun <T> effects(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 1600f)
}
