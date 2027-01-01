package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.LeaderboardEntity

sealed interface RankChange {
    data class Up(val delta: Int) : RankChange
    data class Down(val delta: Int) : RankChange
    data object New : RankChange
    data object Same : RankChange
}

private data class MedalPalette(
    val gradientStart: Color,
    val gradientMid: Color,
    val gradientEnd: Color,
    val halo: Color,
    val border: Color,
    val ink: Color,
    val label: String
)

private fun medalPaletteFor(rank: Int): MedalPalette = when (rank) {
    1 -> MedalPalette(
        gradientStart = Color(0xFFFFE57F),
        gradientMid = Color(0xFFF5C518),
        gradientEnd = Color(0xFFB8860B),
        halo = Color(0xFFF5C518),
        border = Color(0xFFFFF3B0),
        ink = Color(0xFF332200),
        label = "GOLD"
    )
    2 -> MedalPalette(
        gradientStart = Color(0xFFF1F5F9),
        gradientMid = Color(0xFFCBD5E1),
        gradientEnd = Color(0xFF64748B),
        halo = Color(0xFF94A3B8),
        border = Color(0xFFE2E8F0),
        ink = Color(0xFF1E293B),
        label = "SILVER"
    )
    else -> MedalPalette(
        gradientStart = Color(0xFFF6C28B),
        gradientMid = Color(0xFFCD7F32),
        gradientEnd = Color(0xFF7C3F0E),
        halo = Color(0xFFCD7F32),
        border = Color(0xFFFDE6C4),
        ink = Color(0xFF2B1300),
        label = "BRONZE"
    )
}

@Composable
fun LiveStatusPill(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "live_dot")
    val dotScale by transition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_dot_scale"
    )
    val dotAlpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_dot_alpha"
    )

    Surface(
        color = NDCGreen.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, NDCGreen.copy(alpha = 0.45f)),
        shape = RoundedCornerShape(99.dp),
        modifier = modifier.testTag("leaderboard_live_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .scale(dotScale)
                    .clip(CircleShape)
                    .background(NDCGreen.copy(alpha = dotAlpha))
            )
            Text(
                text = "LIVE",
                color = NDCGreen,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp
            )
        }
    }
}

@Composable
fun AnimatedMedalBadge(
    rank: Int,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    if (rank > 3) {
        Box(
            modifier = modifier
                .size(size)
                .background(NDCSurfaceElevated, CircleShape)
                .border(1.dp, NDCBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$rank",
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.36f).sp
            )
        }
        return
    }

    val palette = medalPaletteFor(rank)
    val transition = rememberInfiniteTransition(label = "medal_anim_$rank")

    val shimmerProgress by transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (rank) {
                    1 -> 2200
                    2 -> 2800
                    else -> 3200
                },
                delayMillis = (rank - 1) * 300,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "medal_shimmer_$rank"
    )

    val pulseScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = if (rank == 1) 1.07f else 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (rank == 1) 1400 else 1900,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "medal_pulse_$rank"
    )

    val haloAlpha by transition.animateFloat(
        initialValue = if (rank == 1) 0.22f else 0.12f,
        targetValue = if (rank == 1) 0.52f else 0.26f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "medal_halo_$rank"
    )

    val iconVector = when (rank) {
        1 -> Icons.Default.EmojiEvents
        2 -> Icons.Default.WorkspacePremium
        else -> Icons.Default.MilitaryTech
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size + 10.dp)
            .testTag("animated_medal_rank_$rank")
    ) {
        // Soft pulsing outer halo ring
        Box(
            modifier = Modifier
                .size(size + 8.dp)
                .scale(pulseScale)
                .clip(CircleShape)
                .background(palette.halo.copy(alpha = haloAlpha))
        )

        // Metallic medal face with animated diagonal shimmer
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(size)
                .scale(pulseScale)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            palette.gradientStart,
                            palette.gradientMid,
                            palette.gradientEnd
                        )
                    )
                )
                .drawWithContent {
                    drawContent()
                    val bandWidth = this.size.width * 0.42f
                    val startX = shimmerProgress * (this.size.width + bandWidth) - bandWidth
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.55f),
                                Color.Transparent
                            ),
                            start = Offset(startX, 0f),
                            end = Offset(startX + bandWidth, this.size.height)
                        )
                    )
                }
                .border(1.5.dp, palette.border, CircleShape)
        ) {
            Icon(
                imageVector = iconVector,
                contentDescription = "${palette.label} Medal (#$rank)",
                tint = palette.ink,
                modifier = Modifier.size(size * 0.56f)
            )
        }
    }
}

@Composable
fun RankChangeBadge(
    change: RankChange,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = change,
        transitionSpec = {
            (fadeIn(animationSpec = tween(220)) + scaleIn(
                initialScale = 0.72f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f)
            )).togetherWith(fadeOut(animationSpec = tween(140)))
        },
        label = "rank_change_badge",
        modifier = modifier
    ) { state ->
        when (state) {
            is RankChange.Up -> {
                val bounce = rememberInfiniteTransition(label = "rank_up_bounce")
                val offsetY by bounce.animateFloat(
                    initialValue = 1.5f,
                    targetValue = -1.5f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(650, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "rank_up_y"
                )
                Surface(
                    color = NDCGreen.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, NDCGreen.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(99.dp),
                    modifier = Modifier.testTag("rank_change_up")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowDropUp,
                            contentDescription = "Moved up ${state.delta} places",
                            tint = NDCGreen,
                            modifier = Modifier
                                .size(15.dp)
                                .graphicsLayer { translationY = offsetY }
                        )
                        Text(
                            text = "+${state.delta}",
                            color = NDCGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
            is RankChange.Down -> {
                Surface(
                    color = NDCRed.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, NDCRed.copy(alpha = 0.42f)),
                    shape = RoundedCornerShape(99.dp),
                    modifier = Modifier.testTag("rank_change_down")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Moved down ${state.delta} places",
                            tint = NDCRed,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "-${state.delta}",
                            color = NDCRed,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
            RankChange.New -> {
                Surface(
                    color = NDCGold.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, NDCGold.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(99.dp),
                    modifier = Modifier.testTag("rank_change_new")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "New on leaderboard",
                            tint = NDCGold,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = "NEW",
                            color = NDCGold,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
            RankChange.Same -> {
                Icon(
                    imageVector = Icons.Default.Remove,
                    contentDescription = "No rank change",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier
                        .size(14.dp)
                        .padding(horizontal = 2.dp)
                )
            }
        }
    }
}

@Composable
fun TopScorersPodium(
    entries: List<LeaderboardEntity>,
    rankChanges: Map<String, RankChange>,
    modifier: Modifier = Modifier
) {
    if (entries.isEmpty()) return
    val first = entries.getOrNull(0)
    val second = entries.getOrNull(1)
    val third = entries.getOrNull(2)

    Card(
        colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
        border = BorderStroke(1.dp, NDCGold.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("top_scorers_podium")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            NDCGold.copy(alpha = 0.11f),
                            NDCGreen.copy(alpha = 0.06f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 12.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = NDCGold,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "TOP SCORERS PODIUM",
                    color = NDCGold,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                if (second != null) {
                    PodiumSlot(
                        rank = 2,
                        entry = second,
                        rankChange = rankChanges[second.userId.ifBlank { second.id }] ?: RankChange.Same,
                        pedestalHeight = 56.dp,
                        medalSize = 42.dp,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                if (first != null) {
                    PodiumSlot(
                        rank = 1,
                        entry = first,
                        rankChange = rankChanges[first.userId.ifBlank { first.id }] ?: RankChange.Same,
                        pedestalHeight = 76.dp,
                        medalSize = 54.dp,
                        modifier = Modifier.weight(1.15f)
                    )
                }

                if (third != null) {
                    PodiumSlot(
                        rank = 3,
                        entry = third,
                        rankChange = rankChanges[third.userId.ifBlank { third.id }] ?: RankChange.Same,
                        pedestalHeight = 44.dp,
                        medalSize = 38.dp,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PodiumSlot(
    rank: Int,
    entry: LeaderboardEntity,
    rankChange: RankChange,
    pedestalHeight: Dp,
    medalSize: Dp,
    modifier: Modifier = Modifier
) {
    val palette = medalPaletteFor(rank)
    val floatTransition = rememberInfiniteTransition(label = "podium_float_$rank")
    val floatOffset by floatTransition.animateFloat(
        initialValue = 0f,
        targetValue = if (rank == 1) -4f else -2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (rank == 1) 1800 else 2300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "podium_float_y_$rank"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (rankChange != RankChange.Same) {
            RankChangeBadge(
                change = rankChange,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        } else {
            Spacer(modifier = Modifier.height(18.dp))
        }

        AnimatedMedalBadge(
            rank = rank,
            size = medalSize,
            modifier = Modifier.graphicsLayer { translationY = floatOffset }
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = entry.userFullName,
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = if (rank == 1) 12.5.sp else 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        Text(
            text = "${entry.score} Pts",
            color = if (rank == 1) NDCGold else NDCGreen,
            fontSize = if (rank == 1) 12.sp else 11.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Spacer(modifier = Modifier.height(6.dp))

        // Metallic pedestal base
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(pedestalHeight)
                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            palette.gradientMid.copy(alpha = 0.30f),
                            palette.gradientEnd.copy(alpha = 0.14f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    color = palette.gradientMid.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "#$rank",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = if (rank == 1) 20.sp else 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${entry.completionTimeSeconds}s",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
