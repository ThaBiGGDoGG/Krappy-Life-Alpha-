package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

@Composable
fun PixelConsumableObjectIcon(
    itemId: String,
    primaryHex: String = "#FF9800",
    secondaryHex: String = "#D32F2F",
    modifier: Modifier = Modifier,
) {
    val primary = parseHexColor(primaryHex)
    val secondary = parseHexColor(secondaryHex)
    Canvas(modifier = modifier) {
        val s = minOf(size.width, size.height) * 0.86f
        drawConsumablePixelSprite(
            itemId = itemId,
            center = Offset(size.width * 0.5f, size.height * 0.5f),
            sizePx = s,
            primaryOverride = primary,
            secondaryOverride = secondary,
        )
    }
}

fun DrawScope.drawConsumablePixelSprite(
    itemId: String,
    center: Offset,
    sizePx: Float,
    primaryOverride: Color? = null,
    secondaryOverride: Color? = null,
) {
    val half = sizePx * 0.5f
    val left = center.x - half
    val top = center.y - half
    val u = sizePx / 16f
    val outline = Color(0xFF0B0D12)

    when (itemId) {
        "food_dollar_slice" -> {
            // Golden crust & melted cheddar pepperoni triangle
            val cheese = Path().apply {
                moveTo(center.x - 5.5f * u, top + 2.5f * u)
                lineTo(center.x + 5.5f * u, top + 2.5f * u)
                lineTo(center.x, top + 14.5f * u)
                close()
            }
            drawPath(cheese, Color(0xFFFFCA28))
            drawPath(cheese, outline, style = Stroke(width = 1.1f * u))
            drawRoundRect(
                color = Color(0xFFD9822B),
                topLeft = Offset(center.x - 6f * u, top + 1.5f * u),
                size = Size(12f * u, 2.5f * u),
                cornerRadius = CornerRadius(1.2f * u, 1.2f * u),
            )
            drawCircle(Color(0xFFD32F2F), 1.35f * u, Offset(center.x - 2f * u, top + 6.2f * u))
            drawCircle(Color(0xFFD32F2F), 1.35f * u, Offset(center.x + 1.8f * u, top + 6.8f * u))
            drawCircle(Color(0xFFD32F2F), 1.2f * u, Offset(center.x, top + 10.2f * u))
        }

        "food_chopped_cheese" -> {
            // Toasted bodega hero roll with lettuce & melted cheese
            drawRoundRect(
                color = Color(0xFFD49A56),
                topLeft = Offset(left + 1.5f * u, center.y - 3.6f * u),
                size = Size(13f * u, 7.4f * u),
                cornerRadius = CornerRadius(3f * u, 3f * u),
            )
            drawRect(Color(0xFF43A047), Offset(left + 2.5f * u, center.y - 0.8f * u), Size(11f * u, 1.4f * u))
            drawRect(Color(0xFF5D4037), Offset(left + 2.2f * u, center.y + 0.3f * u), Size(11.6f * u, 1.8f * u))
            drawRect(Color(0xFFFFD54F), Offset(left + 3.5f * u, center.y - 1.3f * u), Size(9f * u, 1.5f * u))
            drawRoundRect(
                color = outline,
                topLeft = Offset(left + 1.5f * u, center.y - 3.6f * u),
                size = Size(13f * u, 7.4f * u),
                cornerRadius = CornerRadius(3f * u, 3f * u),
                style = Stroke(width = 0.9f * u),
            )
        }

        "food_cold_brew" -> {
            // Iced coffee cup with dome lid + green straw + ice cubes
            val cup = Path().apply {
                moveTo(center.x - 4.2f * u, top + 4.5f * u)
                lineTo(center.x + 4.2f * u, top + 4.5f * u)
                lineTo(center.x + 3.2f * u, top + 14.5f * u)
                lineTo(center.x - 3.2f * u, top + 14.5f * u)
                close()
            }
            drawPath(cup, Color(0xFF4E342E))
            drawRect(Color(0xFFD7CCC8), Offset(center.x - 3.2f * u, top + 5.5f * u), Size(6.4f * u, 2.2f * u))
            drawRect(Color(0xFFE1F5FE).copy(alpha = 0.7f), Offset(center.x - 2f * u, top + 6f * u), Size(1.6f * u, 1.6f * u))
            drawRect(Color(0xFFE1F5FE).copy(alpha = 0.7f), Offset(center.x + 0.6f * u, top + 6.3f * u), Size(1.5f * u, 1.5f * u))
            drawPath(cup, outline, style = Stroke(width = 0.9f * u))
            drawRoundRect(
                color = Color(0xFFECEFF1),
                topLeft = Offset(center.x - 4.6f * u, top + 3f * u),
                size = Size(9.2f * u, 2f * u),
                cornerRadius = CornerRadius(1f * u, 1f * u),
            )
            drawLine(
                color = Color(0xFF00E676),
                start = Offset(center.x + 1.2f * u, top + 3.2f * u),
                end = Offset(center.x + 3.2f * u, top + 0.6f * u),
                strokeWidth = 1.2f * u,
                cap = StrokeCap.Round,
            )
        }

        "food_bodega_burrito" -> {
            // Foil-wrapped burrito with spicy filling peeking out
            drawRoundRect(
                color = Color(0xFFCFD8DC),
                topLeft = Offset(left + 2f * u, center.y - 3.5f * u),
                size = Size(12f * u, 7f * u),
                cornerRadius = CornerRadius(2.4f * u, 2.4f * u),
            )
            drawRect(Color(0xFF90A4AE), Offset(left + 4f * u, center.y - 3.2f * u), Size(1.1f * u, 6.4f * u))
            drawRect(Color(0xFF90A4AE), Offset(left + 9.5f * u, center.y - 3.2f * u), Size(1.1f * u, 6.4f * u))
            drawCircle(Color(0xFFD84315), 1.8f * u, Offset(left + 12.6f * u, center.y))
            drawCircle(Color(0xFFFFD54F), 1.1f * u, Offset(left + 12.2f * u, center.y - 0.6f * u))
            drawRoundRect(
                color = outline,
                topLeft = Offset(left + 2f * u, center.y - 3.5f * u),
                size = Size(12f * u, 7f * u),
                cornerRadius = CornerRadius(2.4f * u, 2.4f * u),
                style = Stroke(width = 0.9f * u),
            )
        }

        "food_ramen_cup" -> {
            // Red/cream noodle cup with yellow wavy noodles + chopsticks
            val bowl = Path().apply {
                moveTo(center.x - 5.2f * u, top + 5.4f * u)
                lineTo(center.x + 5.2f * u, top + 5.4f * u)
                lineTo(center.x + 3.8f * u, top + 14.2f * u)
                lineTo(center.x - 3.8f * u, top + 14.2f * u)
                close()
            }
            drawPath(bowl, Color(0xFFFFF8E1))
            drawRect(Color(0xFFE53935), Offset(center.x - 4.4f * u, top + 7.5f * u), Size(8.8f * u, 3.2f * u))
            drawPath(bowl, outline, style = Stroke(width = 0.9f * u))
            drawRoundRect(Color(0xFFFFD54F), Offset(center.x - 4.6f * u, top + 3.6f * u), Size(9.2f * u, 2.2f * u), CornerRadius(1f * u, 1f * u))
            drawLine(Color(0xFF8D6E63), Offset(center.x - 1f * u, top + 4.4f * u), Offset(center.x + 5.2f * u, top + 1.2f * u), strokeWidth = 1.1f * u, cap = StrokeCap.Round)
            drawLine(Color(0xFF8D6E63), Offset(center.x + 0.2f * u, top + 4.8f * u), Offset(center.x + 5.8f * u, top + 2.4f * u), strokeWidth = 1.1f * u, cap = StrokeCap.Round)
        }

        "food_chicken_plate" -> {
            // Dark takeout container with white rice & orange glazed chicken
            drawRoundRect(
                color = Color(0xFF263238),
                topLeft = Offset(left + 2f * u, top + 4.5f * u),
                size = Size(12f * u, 9.5f * u),
                cornerRadius = CornerRadius(2f * u, 2f * u),
            )
            drawRoundRect(Color(0xFFFAFAFA), Offset(left + 3f * u, top + 5.6f * u), Size(5.2f * u, 7f * u), CornerRadius(1.2f * u, 1.2f * u))
            drawRoundRect(Color(0xFFFF8F00), Offset(left + 8.6f * u, top + 5.6f * u), Size(4.4f * u, 7f * u), CornerRadius(1.2f * u, 1.2f * u))
            drawCircle(Color(0xFFD84315), 1.1f * u, Offset(left + 10.6f * u, top + 8f * u))
            drawCircle(Color(0xFF43A047), 0.9f * u, Offset(left + 11.4f * u, top + 10.6f * u))
            drawRoundRect(
                color = outline,
                topLeft = Offset(left + 2f * u, top + 4.5f * u),
                size = Size(12f * u, 9.5f * u),
                cornerRadius = CornerRadius(2f * u, 2f * u),
                style = Stroke(width = 0.9f * u),
            )
        }

        "drink_energy_can" -> {
            // Matte black tallboy can with bright neon lime bolt
            drawRoundRect(
                color = Color(0xFF1A1E26),
                topLeft = Offset(center.x - 3.6f * u, top + 2.2f * u),
                size = Size(7.2f * u, 12.2f * u),
                cornerRadius = CornerRadius(1.6f * u, 1.6f * u),
            )
            drawRect(Color(0xFFCFD8DC), Offset(center.x - 3.2f * u, top + 1.8f * u), Size(6.4f * u, 1.4f * u))
            drawRect(Color(0xFF76FF03), Offset(center.x - 3.6f * u, top + 4f * u), Size(7.2f * u, 1.2f * u))
            val bolt = Path().apply {
                moveTo(center.x + 0.8f * u, top + 6f * u)
                lineTo(center.x - 1.6f * u, top + 9.2f * u)
                lineTo(center.x + 0.2f * u, top + 9.2f * u)
                lineTo(center.x - 1.0f * u, top + 12.6f * u)
                lineTo(center.x + 1.9f * u, top + 8.6f * u)
                lineTo(center.x + 0.2f * u, top + 8.6f * u)
                close()
            }
            drawPath(bolt, Color(0xFF76FF03))
            drawRoundRect(
                color = outline,
                topLeft = Offset(center.x - 3.6f * u, top + 2.2f * u),
                size = Size(7.2f * u, 12.2f * u),
                cornerRadius = CornerRadius(1.6f * u, 1.6f * u),
                style = Stroke(width = 0.9f * u),
            )
        }

        "drink_electrolyte_bottle" -> {
            // Glacier blue electrolyte bottle with sports cap
            drawRoundRect(
                color = Color(0xFF00B0FF),
                topLeft = Offset(center.x - 3.8f * u, top + 4.4f * u),
                size = Size(7.6f * u, 10f * u),
                cornerRadius = CornerRadius(2f * u, 2f * u),
            )
            drawRect(Color(0xFFE1F5FE), Offset(center.x - 3.8f * u, top + 7.4f * u), Size(7.6f * u, 2.8f * u))
            drawRect(Color(0xFF01579B), Offset(center.x - 1.8f * u, top + 2.6f * u), Size(3.6f * u, 2f * u))
            drawRoundRect(Color(0xFFCFD8DC), Offset(center.x - 2f * u, top + 1.4f * u), Size(4f * u, 1.6f * u), CornerRadius(0.6f * u, 0.6f * u))
            drawRoundRect(
                color = outline,
                topLeft = Offset(center.x - 3.8f * u, top + 4.4f * u),
                size = Size(7.6f * u, 10f * u),
                cornerRadius = CornerRadius(2f * u, 2f * u),
                style = Stroke(width = 0.9f * u),
            )
        }

        "drink_mango_smoothie" -> {
            val cup = Path().apply {
                moveTo(center.x - 4.4f * u, top + 5f * u)
                lineTo(center.x + 4.4f * u, top + 5f * u)
                lineTo(center.x + 3.2f * u, top + 14.5f * u)
                lineTo(center.x - 3.2f * u, top + 14.5f * u)
                close()
            }
            drawPath(cup, Color(0xFFFFB300))
            drawRect(Color(0xFFFF5722), Offset(center.x - 4f * u, top + 5f * u), Size(8f * u, 1.6f * u))
            drawPath(cup, outline, style = Stroke(width = 0.9f * u))
            drawLine(
                color = Color(0xFFFF3D00),
                start = Offset(center.x + 0.5f * u, top + 5f * u),
                end = Offset(center.x + 2.4f * u, top + 1f * u),
                strokeWidth = 1.2f * u,
                cap = StrokeCap.Round,
            )
        }

        "drink_soda_sixpack" -> {
            // Orange fizz soda can
            drawRoundRect(
                color = Color(0xFFFF6D00),
                topLeft = Offset(center.x - 3.8f * u, top + 3.2f * u),
                size = Size(7.6f * u, 10.8f * u),
                cornerRadius = CornerRadius(1.6f * u, 1.6f * u),
            )
            drawRect(Color(0xFFFFF3E0), Offset(center.x - 3.8f * u, top + 7f * u), Size(7.6f * u, 2.5f * u))
            drawRect(Color(0xFFCFD8DC), Offset(center.x - 3.3f * u, top + 2.6f * u), Size(6.6f * u, 1.3f * u))
            drawRoundRect(
                color = outline,
                topLeft = Offset(center.x - 3.8f * u, top + 3.2f * u),
                size = Size(7.6f * u, 10.8f * u),
                cornerRadius = CornerRadius(1.6f * u, 1.6f * u),
                style = Stroke(width = 0.9f * u),
            )
        }

        "care_soap_bar" -> {
            // Mint soap bar + soap bubbles
            drawRoundRect(
                color = Color(0xFF4DD0E1),
                topLeft = Offset(left + 2.2f * u, center.y - 3.2f * u),
                size = Size(11.6f * u, 6.8f * u),
                cornerRadius = CornerRadius(3.2f * u, 3.2f * u),
            )
            drawRoundRect(Color(0xFFB2EBF2), Offset(left + 4f * u, center.y - 1.6f * u), Size(8f * u, 3.2f * u), CornerRadius(1.4f * u, 1.4f * u))
            drawCircle(Color(0xFFE0F7FA), 1.4f * u, Offset(left + 12.8f * u, center.y - 3.6f * u))
            drawCircle(Color(0xFFE0F7FA), 1.0f * u, Offset(left + 3.6f * u, center.y - 4.2f * u))
            drawRoundRect(
                color = outline,
                topLeft = Offset(left + 2.2f * u, center.y - 3.2f * u),
                size = Size(11.6f * u, 6.8f * u),
                cornerRadius = CornerRadius(3.2f * u, 3.2f * u),
                style = Stroke(width = 0.9f * u),
            )
        }

        "clean_dish_soap" -> {
            // Yellow citrus squeeze bottle
            drawRoundRect(
                color = Color(0xFFFDD835),
                topLeft = Offset(center.x - 4f * u, top + 4.4f * u),
                size = Size(8f * u, 9.8f * u),
                cornerRadius = CornerRadius(2.4f * u, 2.4f * u),
            )
            drawRect(Color(0xFFFFFFFF), Offset(center.x - 2.6f * u, top + 7f * u), Size(5.2f * u, 3.8f * u))
            drawRect(Color(0xFF43A047), Offset(center.x - 1.5f * u, top + 2.4f * u), Size(3f * u, 2f * u))
            drawRect(Color(0xFFFFFFFF), Offset(center.x - 0.8f * u, top + 1.2f * u), Size(1.6f * u, 1.4f * u))
            drawRoundRect(
                color = outline,
                topLeft = Offset(center.x - 4f * u, top + 4.4f * u),
                size = Size(8f * u, 9.8f * u),
                cornerRadius = CornerRadius(2.4f * u, 2.4f * u),
                style = Stroke(width = 0.9f * u),
            )
        }

        "clean_bleach_spray" -> {
            // Trigger spray bottle
            drawRoundRect(
                color = Color(0xFFECEFF1),
                topLeft = Offset(center.x - 3.6f * u, top + 5.8f * u),
                size = Size(7.2f * u, 8.6f * u),
                cornerRadius = CornerRadius(1.8f * u, 1.8f * u),
            )
            drawRect(Color(0xFF29B6F6), Offset(center.x - 3.6f * u, top + 8.5f * u), Size(7.2f * u, 3f * u))
            drawRect(Color(0xFF29B6F6), Offset(center.x - 1.4f * u, top + 2.6f * u), Size(5.2f * u, 2.2f * u))
            drawLine(Color(0xFF0288D1), Offset(center.x + 2.2f * u, top + 4.8f * u), Offset(center.x + 3.4f * u, top + 6.4f * u), strokeWidth = 1.2f * u)
            drawCircle(Color(0xFF81D4FA), 0.8f * u, Offset(center.x + 5.2f * u, top + 3.0f * u))
            drawRoundRect(
                color = outline,
                topLeft = Offset(center.x - 3.6f * u, top + 5.8f * u),
                size = Size(7.2f * u, 8.6f * u),
                cornerRadius = CornerRadius(1.8f * u, 1.8f * u),
                style = Stroke(width = 0.9f * u),
            )
        }

        "clean_pine_floor" -> {
            // Jumbo emerald pine cleaner jug with handle
            drawRoundRect(
                color = Color(0xFF2E7D32),
                topLeft = Offset(center.x - 4.6f * u, top + 3.8f * u),
                size = Size(9.2f * u, 10.6f * u),
                cornerRadius = CornerRadius(2f * u, 2f * u),
            )
            drawRect(Color(0xFFA5D6A7), Offset(center.x - 3.2f * u, top + 7f * u), Size(6.4f * u, 4f * u))
            drawRect(Color(0xFFFFFFFF), Offset(center.x - 1.8f * u, top + 1.8f * u), Size(3.6f * u, 2f * u))
            drawRect(Color(0xFF1B5E20), Offset(center.x + 2f * u, top + 4.8f * u), Size(1.6f * u, 3.2f * u))
            drawRoundRect(
                color = outline,
                topLeft = Offset(center.x - 4.6f * u, top + 3.8f * u),
                size = Size(9.2f * u, 10.6f * u),
                cornerRadius = CornerRadius(2f * u, 2f * u),
                style = Stroke(width = 0.9f * u),
            )
        }

        "clean_mop_bucket" -> {
            // Yellow bucket + wooden/steel mop handle sticking up
            drawLine(
                color = Color(0xFF90A4AE),
                start = Offset(center.x + 2.4f * u, top + 10.5f * u),
                end = Offset(center.x + 4.2f * u, top + 1.2f * u),
                strokeWidth = 1.4f * u,
                cap = StrokeCap.Round,
            )
            val bucket = Path().apply {
                moveTo(center.x - 5.2f * u, top + 6.4f * u)
                lineTo(center.x + 4.2f * u, top + 6.4f * u)
                lineTo(center.x + 3.2f * u, top + 14.2f * u)
                lineTo(center.x - 4.2f * u, top + 14.2f * u)
                close()
            }
            drawPath(bucket, Color(0xFFFBC02D))
            drawRect(Color(0xFF455A64), Offset(center.x - 5.2f * u, top + 6.4f * u), Size(3.4f * u, 3.2f * u))
            drawPath(bucket, outline, style = Stroke(width = 0.9f * u))
        }

        "clean_air_freshener" -> {
            // Teal aerosol can + mist sparkle
            drawRoundRect(
                color = Color(0xFF00ACC1),
                topLeft = Offset(center.x - 3.2f * u, top + 4f * u),
                size = Size(6.4f * u, 10.4f * u),
                cornerRadius = CornerRadius(1.4f * u, 1.4f * u),
            )
            drawRoundRect(Color(0xFFE0F7FA), Offset(center.x - 2.2f * u, top + 1.8f * u), Size(4.4f * u, 2.4f * u), CornerRadius(0.8f * u, 0.8f * u))
            drawCircle(Color(0xFFE0F7FA), 1.0f * u, Offset(center.x + 4.6f * u, top + 2.6f * u))
            drawCircle(Color(0xFFB2EBF2), 0.7f * u, Offset(center.x + 5.8f * u, top + 4.2f * u))
            drawRoundRect(
                color = outline,
                topLeft = Offset(center.x - 3.2f * u, top + 4f * u),
                size = Size(6.4f * u, 10.4f * u),
                cornerRadius = CornerRadius(1.4f * u, 1.4f * u),
                style = Stroke(width = 0.9f * u),
            )
        }

        else -> {
            // Fallback stylized pixel snack / drink / cleaner object
            val c1 = primaryOverride ?: Color(0xFFFF9800)
            val c2 = secondaryOverride ?: Color(0xFFD32F2F)
            when {
                itemId.startsWith("drink_") -> {
                    drawRoundRect(c1, Offset(center.x - 3.5f * u, top + 3.2f * u), Size(7f * u, 11f * u), CornerRadius(1.6f * u, 1.6f * u))
                    drawRect(c2, Offset(center.x - 3.5f * u, top + 6.5f * u), Size(7f * u, 2.5f * u))
                }
                itemId.startsWith("clean_") || itemId.startsWith("care_") -> {
                    drawRoundRect(c1, Offset(center.x - 4f * u, top + 4.5f * u), Size(8f * u, 9.5f * u), CornerRadius(2f * u, 2f * u))
                    drawRect(c2, Offset(center.x - 1.5f * u, top + 2f * u), Size(3f * u, 2.5f * u))
                }
                else -> {
                    drawRoundRect(c1, Offset(left + 2.5f * u, center.y - 3.5f * u), Size(11f * u, 7f * u), CornerRadius(2.5f * u, 2.5f * u))
                    drawRect(c2, Offset(left + 3.2f * u, center.y - 0.8f * u), Size(9.6f * u, 2.2f * u))
                }
            }
        }
    }
}
