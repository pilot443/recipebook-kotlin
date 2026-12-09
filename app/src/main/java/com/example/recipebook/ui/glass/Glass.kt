// Интерфейс: стеклянный слой навигации и управления (Liquid Glass, DESIGN.md, разделы 5 и 6).

package com.example.recipebook.ui.glass

import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.recipebook.ui.theme.Capsule
import com.example.recipebook.ui.theme.LocalDark
import com.example.recipebook.ui.theme.LocalMatte
import com.example.recipebook.ui.theme.appColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

enum class GlassOver { Surface, Photo }

val photoInk = Color(0xFFFFFFFF)

@Composable
fun Modifier.glass(
    haze: HazeState?,
    shape: Shape,
    over: GlassOver = GlassOver.Surface,
    elevation: Dp = 10.dp,
    flat: Boolean = false
): Modifier {
    val colors = appColors
    val dark = LocalDark.current
    val matte = LocalMatte.current
    val blur = !matte && haze != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val tint = if (over == GlassOver.Photo) colors.photoGlass else colors.glassTint
    val dense = if (over == GlassOver.Photo) Color(0xE60F1A14) else colors.glassDense
    val sheen = remember(dark, over) {
        val top = if (over == GlassOver.Photo) 0.16f else if (dark) 0.10f else 0.28f
        val bottom = if (over == GlassOver.Photo) 0.03f else if (dark) 0.02f else 0.06f
        Brush.verticalGradient(listOf(Color.White.copy(alpha = top), Color.White.copy(alpha = bottom)))
    }
    val rim = remember(dark, over) {
        val strong = if (dark || over == GlassOver.Photo) 0.38f else 0.85f
        val soft = if (dark || over == GlassOver.Photo) 0.06f else 0.18f
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = strong),
                Color.White.copy(alpha = soft),
                Color.White.copy(alpha = soft),
                Color.White.copy(alpha = strong * 0.7f)
            )
        )
    }
    return this
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.10f),
            spotColor = Color.Black.copy(alpha = 0.20f)
        )
        .clip(shape)
        .then(
            if (blur) {
                Modifier.hazeEffect(haze!!) {
                    blurRadius = 24.dp
                    noiseFactor = 0.02f
                    tints = listOf(HazeTint(tint))
                }
            } else if (flat && !matte) {
                Modifier.background(if (dark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.55f))
            } else {
                Modifier.background(dense)
            }
        )
        .background(sheen)
        .border(1.dp, rim, shape)
}

@Composable
fun Modifier.pressScale(source: MutableInteractionSource): Modifier {
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "press"
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun AmbientBackground(modifier: Modifier = Modifier) {
    val colors = appColors
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    listOf(colors.ambientTop, colors.ambientMid, colors.ambientBottom)
                )
            )
            .drawBehind {
                drawRect(
                    Brush.radialGradient(
                        listOf(colors.blobGreen, Color.Transparent),
                        center = Offset(size.width * 0.05f, size.height * 0.08f),
                        radius = size.width * 0.95f
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        listOf(colors.blobWarm, Color.Transparent),
                        center = Offset(size.width * 0.98f, size.height * 0.92f),
                        radius = size.width * 1.05f
                    )
                )
            }
    )
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    haze: HazeState?,
    modifier: Modifier = Modifier,
    over: GlassOver = GlassOver.Surface,
    tint: Color? = null
) {
    val source = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(48.dp)
            .pressScale(source)
            .glass(haze, CircleShape, over, elevation = 8.dp, flat = haze == null)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint ?: if (over == GlassOver.Photo) photoInk else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    haze: HazeState?,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    over: GlassOver = GlassOver.Surface,
    enabled: Boolean = true
) {
    val source = remember { MutableInteractionSource() }
    val ink = if (over == GlassOver.Photo) photoInk else MaterialTheme.colorScheme.onSurface
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .pressScale(source)
            .glass(haze, Capsule, over, elevation = 8.dp, flat = haze == null)
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 20.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
        }
        Text(
            text = text,
            color = ink,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = if (icon != null) 8.dp else 0.dp)
        )
    }
}

@Composable
fun TintedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true
) {
    val source = remember { MutableInteractionSource() }
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    val fill = remember(primary) {
        Brush.verticalGradient(listOf(lighten(primary, 0.14f), primary))
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .pressScale(source)
            .shadow(
                elevation = 10.dp,
                shape = Capsule,
                clip = false,
                ambientColor = primary.copy(alpha = 0.25f),
                spotColor = primary.copy(alpha = 0.35f)
            )
            .clip(Capsule)
            .background(fill)
            .border(
                1.dp,
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.08f))
                ),
                Capsule
            )
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 24.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = onPrimary, modifier = Modifier.size(20.dp))
        }
        Text(
            text = text,
            color = onPrimary,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = if (icon != null) 8.dp else 0.dp)
        )
    }
}

fun lighten(color: Color, amount: Float): Color = Color(
    red = color.red + (1f - color.red) * amount,
    green = color.green + (1f - color.green) * amount,
    blue = color.blue + (1f - color.blue) * amount,
    alpha = color.alpha
)
