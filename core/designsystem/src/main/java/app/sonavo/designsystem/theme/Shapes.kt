package app.sonavo.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

val SonavoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/** Formas extras do Material 3 Expressive, usadas onde o estado muda a forma (dock, botão de tocar, capa). */
object SonavoExpressiveShapes {
    val Pill = RoundedCornerShape(percent = 50)
    val Squircle = RoundedCornerShape(28.dp)
    val SoftSquare = RoundedCornerShape(20.dp)
    val Cookie = RoundedCornerShape(36.dp)
}
