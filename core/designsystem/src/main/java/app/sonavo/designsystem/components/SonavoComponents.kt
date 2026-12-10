package app.sonavo.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.sonavo.designsystem.R
import app.sonavo.designsystem.theme.AmbientBotanicalSage
import app.sonavo.designsystem.theme.AmbientMidnightViolet
import app.sonavo.designsystem.theme.AmbientWarmCoral
import app.sonavo.designsystem.theme.LocalIsDarkTheme
import app.sonavo.designsystem.theme.VinylEdgeSheen
import app.sonavo.designsystem.theme.VinylGrooveDark
import app.sonavo.designsystem.theme.VinylHighlightRing
import app.sonavo.model.AudioSource
import app.sonavo.model.Track
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import kotlin.math.PI
import kotlin.math.sin

fun fallbackCoverRes(accentIndex: Int): Int = when (Math.floorMod(accentIndex, 3)) {
    0 -> R.drawable.img_cover_warm
    1 -> R.drawable.img_cover_midnight
    else -> R.drawable.img_cover_sage
}

fun ambientTintFor(accentIndex: Int): Color = when (Math.floorMod(accentIndex, 3)) {
    0 -> AmbientWarmCoral
    1 -> AmbientMidnightViolet
    else -> AmbientBotanicalSage
}

@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    elevation: Dp = 12.dp,
    content: @Composable () -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    // Keep the surface translucent so artwork-backed frosted layers remain visible.
    val glassBg = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.68f)
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.64f)
    }
    val glassBorder = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.White.copy(alpha = 0.72f)
    }

    Surface(
        modifier = modifier.shadow(elevation = elevation, shape = shape, clip = false),
        shape = shape,
        color = glassBg,
        border = BorderStroke(1.dp, glassBorder),
        content = content,
    )
}

@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.85.sp,
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
fun ExpressiveFilterChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cornerRadius by animateDpAsState(
        targetValue = if (selected) 50.dp else 16.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 340f),
        label = "chipCorner",
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        label = "chipContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        label = "chipContent",
    )

    val chipShape = RoundedCornerShape(cornerRadius)
    Surface(
        onClick = onClick,
        shape = chipShape,
        color = containerColor,
        contentColor = contentColor,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier.minimumInteractiveComponentSize(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 9.dp),
        )
    }
}

@Composable
fun CoverArtImage(
    artworkUri: String?,
    accentIndex: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
) {
    val fallbackRes = remember(accentIndex) { fallbackCoverRes(accentIndex) }
    val context = LocalContext.current

    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        if (artworkUri.isNullOrBlank()) {
            Image(
                painter = painterResource(id = fallbackRes),
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            SubcomposeAsyncImage(
                model = remember(artworkUri) {
                    ImageRequest.Builder(context)
                        .data(artworkUri)
                        .crossfade(true)
                        .build()
                },
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                loading = {
                    Image(
                        painter = painterResource(id = fallbackRes),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                },
                error = {
                    Image(
                        painter = painterResource(id = fallbackRes),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                },
            )
        }
    }
}

@Composable
fun UserAvatarImage(
    avatarUri: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        if (avatarUri.isNullOrBlank()) {
            Image(
                painter = painterResource(id = R.drawable.img_user_avatar),
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            SubcomposeAsyncImage(
                model = remember(avatarUri) {
                    ImageRequest.Builder(context)
                        .data(avatarUri)
                        .crossfade(true)
                        .build()
                },
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                loading = {
                    Image(
                        painter = painterResource(id = R.drawable.img_user_avatar),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                },
                error = {
                    Image(
                        painter = painterResource(id = R.drawable.img_user_avatar),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                },
            )
        }
    }
}

@Composable
fun SpinningVinylDisc(
    isSpinning: Boolean,
    labelColor: Color,
    modifier: Modifier = Modifier,
) {
    val rotation = remember { Animatable(0f) }

    LaunchedEffect(isSpinning) {
        if (isSpinning) {
            while (true) {
                val target = rotation.value + 360f
                rotation.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = 5600, easing = LinearEasing),
                )
            }
        }
    }

    Canvas(
        modifier = modifier.graphicsLayer {
            rotationZ = rotation.value % 360f
        },
    ) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(VinylEdgeSheen, VinylGrooveDark, VinylEdgeSheen, VinylGrooveDark),
                center = center,
                radius = radius,
            ),
            radius = radius,
            center = center,
        )

        for (step in 4..9) {
            val r = radius * (step / 10f)
            drawCircle(
                color = VinylHighlightRing.copy(alpha = 0.34f),
                radius = r,
                center = center,
                style = Stroke(width = 1.2.dp.toPx()),
            )
        }

        drawArc(
            color = Color.White.copy(alpha = 0.08f),
            startAngle = -35f,
            sweepAngle = 55f,
            useCenter = true,
            size = size,
        )

        drawCircle(
            color = labelColor,
            radius = radius * 0.34f,
            center = center,
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.25f),
            radius = radius * 0.34f,
            center = center,
            style = Stroke(width = 1.5.dp.toPx()),
        )

        drawCircle(
            color = VinylGrooveDark,
            radius = radius * 0.085f,
            center = center,
        )
    }
}

@Composable
fun SquigglySeekBar(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    inactiveColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) {
    val safeDuration = durationMs.coerceAtLeast(1L)
    val rawProgress = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(rawProgress) }
    val displayFraction = if (isDragging) dragFraction else rawProgress

    val infiniteTransition = rememberInfiniteTransition(label = "wavePhase")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phase",
    )

    val waveAmplitude by animateDpAsState(
        targetValue = if (isPlaying && !isDragging) 3.dp else 0.dp,
        animationSpec = spring(),
        label = "amplitude",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .pointerInput(safeDuration) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSeek((fraction * safeDuration).toLong())
                }
            }
            .pointerInput(safeDuration) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        dragFraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        onSeek((dragFraction * safeDuration).toLong())
                        isDragging = false
                    },
                    onDragCancel = {
                        isDragging = false
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
        ) {
            val midY = size.height / 2f
            val totalW = size.width
            val activeW = (totalW * displayFraction).coerceIn(0f, totalW)
            val strokePx = 3.5.dp.toPx()

            if (activeW < totalW) {
                drawLine(
                    color = inactiveColor,
                    start = Offset(activeW, midY),
                    end = Offset(totalW, midY),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round,
                )
            }

            if (activeW > 0f) {
                val ampPx = waveAmplitude.toPx()
                if (ampPx < 0.5f) {
                    drawLine(
                        color = activeColor,
                        start = Offset(0f, midY),
                        end = Offset(activeW, midY),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round,
                    )
                } else {
                    val path = Path()
                    val stepPx = 3.dp.toPx()
                    val wavelengthPx = 28.dp.toPx()
                    var x = 0f
                    var started = false
                    while (x <= activeW) {
                        val angle = (x / wavelengthPx) * (2f * PI).toFloat() - wavePhase
                        val y = midY + sin(angle) * ampPx
                        if (!started) {
                            path.moveTo(x, y)
                            started = true
                        } else {
                            path.lineTo(x, y)
                        }
                        x += stepPx
                    }
                    val endAngle = (activeW / wavelengthPx) * (2f * PI).toFloat() - wavePhase
                    path.lineTo(activeW, midY + sin(endAngle) * ampPx)
                    drawPath(
                        path = path,
                        color = activeColor,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round),
                    )
                }
            }

            val thumbRadius = if (isDragging) 8.dp.toPx() else 6.dp.toPx()
            drawCircle(
                color = activeColor,
                radius = thumbRadius,
                center = Offset(activeW.coerceIn(thumbRadius, totalW - thumbRadius), midY),
            )
        }
    }
}

@Composable
fun AnimatedEqualizerBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val bar1 by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "b1",
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),
        label = "b2",
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(370), RepeatMode.Reverse),
        label = "b3",
    )

    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        val heights = if (isPlaying) listOf(bar1, bar2, bar3) else listOf(0.45f, 0.7f, 0.35f)
        heights.forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(14.dp * fraction)
                    .clip(RoundedCornerShape(2.dp))
                    .background(tint),
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            SectionLabel(text = title)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (actionLabel != null && onActionClick != null) {
            TextButton(
                onClick = onActionClick,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}

@Composable
fun TrackRow(
    track: Track,
    isCurrentTrack: Boolean,
    isPlaying: Boolean,
    isLiked: Boolean,
    onClick: () -> Unit,
    onToggleLike: (() -> Unit)? = null,
    onMoreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val containerColor by animateColorAsState(
        targetValue = if (isCurrentTrack) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        label = "trackRowBg",
    )

    val titleColor = if (isCurrentTrack) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val subColor = if (isCurrentTrack) {
        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val cornerRadius by animateDpAsState(
        targetValue = if (isCurrentTrack) 24.dp else 20.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 320f),
        label = "trackRowCorner",
    )
    val rowShape = RoundedCornerShape(cornerRadius)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .clip(rowShape)
            .clickable(onClick = onClick)
            .testTag("track_row_${track.id}"),
        color = containerColor,
        shape = rowShape,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverArtImage(
                artworkUri = track.artworkUri,
                accentIndex = track.accentIndex,
                contentDescription = "Capa de ${track.title}",
                modifier = Modifier.size(46.dp),
                shape = RoundedCornerShape(14.dp),
            )

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = subColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (track.source != AudioSource.LOCAL) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = CircleShape,
                        ) {
                            Text(
                                text = track.source.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
            }

            if (onToggleLike != null) {
                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = if (isLiked) "Remover curtida" else "Curtir faixa",
                        tint = if (isLiked) MaterialTheme.colorScheme.primary else subColor,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            if (isCurrentTrack && isPlaying) {
                Box(
                    modifier = Modifier.padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedEqualizerBars(
                        isPlaying = true,
                        tint = titleColor,
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = titleColor.copy(alpha = 0.85f),
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(20.dp),
                )
            }

            if (onMoreClick != null) {
                IconButton(
                    onClick = onMoreClick,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Mais opções para ${track.title}",
                        tint = subColor,
                    )
                }
            }
        }
    }
}
