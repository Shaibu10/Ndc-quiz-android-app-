package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.local.AnnouncementEntity
import com.example.ui.viewmodel.QuizViewModel
import kotlin.math.roundToInt

/**
 * Validates external CTA links so only http/https URLs can be launched.
 * Auto-prefixes "https://" for bare domains without a scheme.
 */
fun sanitizeBannerUrl(raw: String?): String? {
    val trimmed = raw?.trim().orEmpty()
    if (trimmed.isEmpty()) return null
    val lower = trimmed.lowercase()
    return when {
        lower.startsWith("https://") || lower.startsWith("http://") -> trimmed
        lower.contains("://") || lower.startsWith("javascript:") || lower.startsWith("data:") || lower.startsWith("file:") -> null
        trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
        else -> null
    }
}

@Composable
fun HomeBannerCard(
    banner: AnnouncementEntity,
    modifier: Modifier = Modifier,
    badgeText: String = "FEATURED",
    interactive: Boolean = true
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val safeUrl = remember(banner.linkUrl) { sanitizeBannerUrl(banner.linkUrl) }
    val hasImage = !banner.imageUrl.isNullOrBlank()

    Card(
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                listOf(NDCGold.copy(alpha = 0.65f), NDCGreen.copy(alpha = 0.65f))
            )
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 176.dp)
            .testTag("home_banner_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 176.dp)
        ) {
            // Background art: image or rich obsidian-emerald-gold gradient
            if (hasImage) {
                AsyncImage(
                    model = banner.imageUrl,
                    contentDescription = banner.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize()
                )
                // Dark scrim so headline and CTA remain sharp on any photo
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF070D19).copy(alpha = 0.35f),
                                    Color(0xFF070D19).copy(alpha = 0.78f),
                                    Color(0xFF070D19).copy(alpha = 0.94f)
                                )
                            )
                        )
                )
            } else {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF0B3B25),
                                    Color(0xFF0F223A),
                                    Color(0xFF1A1426)
                                )
                            )
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = if (banner.active) NDCGold.copy(alpha = 0.22f) else Color.Gray.copy(alpha = 0.28f),
                        border = BorderStroke(
                            1.dp,
                            if (banner.active) NDCGold.copy(alpha = 0.65f) else Color.Gray.copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Campaign,
                                contentDescription = null,
                                tint = if (banner.active) NDCGold else Color.LightGray,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = badgeText,
                                color = if (banner.active) NDCGold else Color.LightGray,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = banner.title.ifBlank { "Your Banner Headline" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = NDCOffWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = banner.content.ifBlank { "Add a short message or announcement for home page visitors." },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFD1DCEB),
                    lineHeight = 18.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                if (safeUrl != null || !banner.linkLabel.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (interactive && safeUrl != null) {
                                try {
                                    uriHandler.openUri(safeUrl)
                                } catch (_: Exception) {
                                    Toast.makeText(context, "Could not open link", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                        enabled = interactive && safeUrl != null,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NDCGreen,
                            disabledContainerColor = NDCGreen.copy(alpha = 0.65f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_banner_cta_button")
                    ) {
                        Text(
                            text = banner.linkLabel?.takeIf { it.isNotBlank() }?.uppercase() ?: "LEARN MORE",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.ArrowOutward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HomeBannerCarousel(
    banners: List<AnnouncementEntity>,
    slideIntervalSeconds: Int = 5,
    modifier: Modifier = Modifier
) {
    if (banners.isEmpty()) return

    val safeInterval = if (slideIntervalSeconds <= 0) 0 else slideIntervalSeconds.coerceIn(2, 60)
    val isAutoSlideActive = banners.size > 1 && safeInterval > 0
    val pagerState = rememberPagerState(pageCount = { banners.size })
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()
    val progress = remember { Animatable(0f) }

    // Advance smoothly after the configured interval. Keyed on settledPage and isDragged
    // (NOT isScrollInProgress) so programmatic animateScrollToPage() is never cancelled mid-slide.
    LaunchedEffect(banners.size, safeInterval, pagerState.settledPage, isDragged) {
        progress.snapTo(0f)
        if (isAutoSlideActive && !isDragged) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = safeInterval * 1000,
                    easing = LinearEasing
                )
            )
            val nextPage = (pagerState.settledPage + 1) % banners.size
            pagerState.animateScrollToPage(
                page = nextPage,
                animationSpec = tween(durationMillis = 480)
            )
        }
    }

    Column(modifier = modifier.fillMaxWidth().testTag("home_banner_carousel")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Campaign,
                    contentDescription = null,
                    tint = NDCGold,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "FEATURED BANNERS",
                    style = MaterialTheme.typography.labelMedium,
                    color = NDCGold,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
            if (banners.size > 1) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = if (isAutoSlideActive) NDCGreen.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (isAutoSlideActive) NDCGreen.copy(alpha = 0.45f) else NDCBorder
                        ),
                        shape = RoundedCornerShape(99.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Timer,
                                contentDescription = null,
                                tint = if (isAutoSlideActive) NDCGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isAutoSlideActive) "${safeInterval}s" else "Manual",
                                color = if (isAutoSlideActive) NDCGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = "${pagerState.currentPage + 1} / ${banners.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val banner = banners[page]
            Box(modifier = Modifier.fillMaxWidth()) {
                HomeBannerCard(
                    banner = banner,
                    badgeText = if (banners.size > 1) "HIGHLIGHT ${page + 1}" else "FEATURED"
                )
                if (isAutoSlideActive && page == pagerState.currentPage) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .height(3.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(Color.White.copy(alpha = 0.25f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                                .clip(RoundedCornerShape(99.dp))
                                .background(
                                    Brush.horizontalGradient(listOf(NDCGreen, NDCGold))
                                )
                        )
                    }
                }
            }
        }

        if (banners.size > 1) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(banners.size) { index ->
                    val isSelected = pagerState.currentPage == index
                    val width by animateDpAsState(
                        targetValue = if (isSelected) 22.dp else 7.dp,
                        animationSpec = spring(),
                        label = "banner_indicator_width"
                    )
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .height(7.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(if (isSelected) NDCGold else MaterialTheme.colorScheme.outline)
                    )
                }
            }
        }
    }
}

data class BannerEditorState(
    val editingId: String? = null,
    val title: String = "",
    val content: String = "",
    val imageUrl: String = "",
    val linkUrl: String = "",
    val linkLabel: String = "",
    val active: Boolean = true,
    val filter: String = "All" // All, Live, Hidden
)

@Composable
fun BannerStatTile(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        color = NDCCharcoal,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                color = accent,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BannerTimerControlCard(
    savedIntervalSeconds: Int,
    liveBannerCount: Int,
    onSaveInterval: (Int, (Result<Int>) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val normalizedSaved = if (savedIntervalSeconds <= 0) 0 else savedIntervalSeconds.coerceIn(2, 60)
    var draftSeconds by remember(normalizedSaved) { mutableIntStateOf(normalizedSaved) }
    var lastEnabledSeconds by remember { mutableIntStateOf(if (normalizedSaved > 0) normalizedSaved else 5) }
    var isSaving by remember { mutableStateOf(false) }

    val presets = listOf(0, 3, 5, 8, 10, 15, 30)
    val isEnabled = draftSeconds > 0
    val hasUnsavedChanges = draftSeconds != normalizedSaved

    Card(
        colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
        border = BorderStroke(1.dp, if (hasUnsavedChanges) NDCGold.copy(alpha = 0.65f) else NDCBorder),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("banner_timer_control_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = NDCGold,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "AUTO-SLIDE TIMER",
                            color = NDCOffWhite,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = "Rotates when 2+ banners are live",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }
                }
                Surface(
                    color = if (isEnabled) NDCGreen.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(
                        1.dp,
                        if (isEnabled) NDCGreen.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.2f)
                    ),
                    shape = RoundedCornerShape(99.dp)
                ) {
                    Text(
                        text = if (isEnabled) "Every ${draftSeconds}s" else "Off (Manual)",
                        color = if (isEnabled) NDCGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Enable/Disable Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Enable automatic sliding",
                    color = NDCOffWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Switch(
                    checked = isEnabled,
                    onCheckedChange = { checked ->
                        draftSeconds = if (checked) lastEnabledSeconds.coerceIn(2, 60) else 0
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = NDCGreen
                    ),
                    modifier = Modifier.testTag("banner_timer_enable_switch")
                )
            }

            // Quick preset chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presets.forEach { preset ->
                    val isSelected = draftSeconds == preset
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (preset > 0) lastEnabledSeconds = preset
                            draftSeconds = preset
                        },
                        label = {
                            Text(
                                text = if (preset == 0) "Off" else "${preset}s",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (preset == 0) NDCRed.copy(alpha = 0.25f) else NDCGreen.copy(alpha = 0.25f),
                            selectedLabelColor = NDCOffWhite,
                            containerColor = NDCDarkBg,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = NDCBorder,
                            selectedBorderColor = if (preset == 0) NDCRed else NDCGreen
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("banner_timer_preset_$preset")
                    )
                }
            }

            // Fine-tune stepper and slider when enabled
            if (isEnabled) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Slide Interval",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    val next = (draftSeconds - 1).coerceAtLeast(2)
                                    draftSeconds = next
                                    lastEnabledSeconds = next
                                },
                                enabled = draftSeconds > 2,
                                modifier = Modifier.testTag("banner_timer_decrease_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Remove,
                                    contentDescription = "Decrease timer by 1 second",
                                    tint = if (draftSeconds > 2) NDCOffWhite else Color.Gray
                                )
                            }
                            Text(
                                text = "${draftSeconds}s",
                                color = NDCGold,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            IconButton(
                                onClick = {
                                    val next = (draftSeconds + 1).coerceAtMost(60)
                                    draftSeconds = next
                                    lastEnabledSeconds = next
                                },
                                enabled = draftSeconds < 60,
                                modifier = Modifier.testTag("banner_timer_increase_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Increase timer by 1 second",
                                    tint = if (draftSeconds < 60) NDCOffWhite else Color.Gray
                                )
                            }
                        }
                    }

                    Slider(
                        value = draftSeconds.coerceIn(2, 30).toFloat(),
                        onValueChange = { value ->
                            val rounded = value.roundToInt().coerceIn(2, 30)
                            draftSeconds = rounded
                            lastEnabledSeconds = rounded
                        },
                        valueRange = 2f..30f,
                        steps = 27,
                        colors = SliderDefaults.colors(
                            thumbColor = NDCGold,
                            activeTrackColor = NDCGreen,
                            inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("banner_timer_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("2s (Fast)", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                        Text("Up to 60s via +", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                        Text("30s (Slow)", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                    }
                }
            }

            if (liveBannerCount < 2) {
                Text(
                    text = "Tip: You have $liveBannerCount live banner(s). Auto-slide activates automatically once 2 or more banners are live.",
                    color = NDCGold.copy(alpha = 0.9f),
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }

            Button(
                onClick = {
                    isSaving = true
                    onSaveInterval(draftSeconds) { result ->
                        isSaving = false
                        result.fold(
                            onSuccess = { saved ->
                                val msg = if (saved == 0) {
                                    "Banner auto-slide turned off (manual swipe only)."
                                } else {
                                    "Banner auto-slide timer set to ${saved}s."
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            },
                            onFailure = { err ->
                                Toast.makeText(
                                    context,
                                    err.message ?: "Could not save banner timer.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        )
                    }
                },
                enabled = !isSaving,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (hasUnsavedChanges) NDCGreen else NDCSurfaceElevated,
                    contentColor = if (hasUnsavedChanges) Color.White else MaterialTheme.colorScheme.onSurface
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("save_banner_timer_button")
            ) {
                val buttonInk = if (hasUnsavedChanges) Color.White else MaterialTheme.colorScheme.onSurface
                if (isSaving) {
                    CircularProgressIndicator(
                        color = buttonInk,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Saving Timer…", color = buttonInk, fontWeight = FontWeight.Bold)
                } else {
                    Icon(
                        imageVector = Icons.Default.Timer,
                        contentDescription = null,
                        tint = buttonInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (hasUnsavedChanges) "SAVE SLIDE TIMER" else "TIMER SYNCED (${if (normalizedSaved == 0) "OFF" else "${normalizedSaved}s"})",
                        color = buttonInk,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
fun AdminBannerManagerForm(
    banners: List<AnnouncementEntity>,
    state: BannerEditorState,
    onStateChange: (BannerEditorState) -> Unit,
    quizViewModel: QuizViewModel,
    slideIntervalSeconds: Int = 5
) {
    val context = LocalContext.current
    var pendingDeleteBanner by remember { mutableStateOf<AnnouncementEntity?>(null) }

    // Play-policy compliant zero-permission Android Photo Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        uri?.let { onStateChange(state.copy(imageUrl = it.toString())) }
    }

    val liveCount = banners.count { it.active }
    val hiddenCount = banners.size - liveCount
    val imageCount = banners.count { !it.imageUrl.isNullOrBlank() }

    val linkError = remember(state.linkUrl) {
        if (state.linkUrl.isBlank()) null
        else if (sanitizeBannerUrl(state.linkUrl) == null) "Enter a valid http:// or https:// URL"
        else null
    }

    val isLocalImageUri = state.imageUrl.startsWith("content://")

    val previewBanner = remember(state) {
        AnnouncementEntity(
            id = state.editingId ?: "preview",
            title = state.title,
            content = state.content,
            imageUrl = state.imageUrl.ifBlank { null },
            linkUrl = sanitizeBannerUrl(state.linkUrl),
            linkLabel = state.linkLabel.ifBlank { null },
            active = state.active
        )
    }

    val filteredBanners = remember(banners, state.filter) {
        when (state.filter) {
            "Live" -> banners.filter { it.active }
            "Hidden" -> banners.filter { !it.active }
            else -> banners
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Column {
            Text(
                text = "HOME PAGE BANNER & ALERT MANAGER",
                fontWeight = FontWeight.Bold,
                color = NDCGold,
                fontSize = 14.sp,
                letterSpacing = 0.6.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Create, preview, edit, set slide timing, and toggle banners shown in the Home screen carousel and live broadcast alerts. Changes sync to Firebase for all signed-in users.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )
        }

        // Stats Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BannerStatTile("Total", banners.size.toString(), NDCOffWhite, Modifier.weight(1f))
            BannerStatTile("Live", liveCount.toString(), NDCGreen, Modifier.weight(1f))
            BannerStatTile("Hidden", hiddenCount.toString(), MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f))
            BannerStatTile("Images", imageCount.toString(), NDCGold, Modifier.weight(1f))
        }

        // Configurable Carousel Slide Timer
        BannerTimerControlCard(
            savedIntervalSeconds = slideIntervalSeconds,
            liveBannerCount = liveCount,
            onSaveInterval = { seconds, onDone ->
                quizViewModel.updateBannerSlideSeconds(seconds, onDone)
            }
        )

        // Live Preview Card
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "LIVE HOME PAGE PREVIEW",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            HomeBannerCard(
                banner = previewBanner,
                badgeText = if (state.active) "LIVE PREVIEW" else "HIDDEN DRAFT",
                interactive = false
            )
        }

        // Create / Edit Form
        Card(
            colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
            border = BorderStroke(
                1.dp,
                if (state.editingId != null) NDCGold.copy(alpha = 0.65f) else NDCBorder
            ),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (state.editingId != null) "EDIT HOME BANNER" else "CREATE NEW BANNER",
                        fontWeight = FontWeight.Bold,
                        color = if (state.editingId != null) NDCGold else NDCOffWhite,
                        fontSize = 13.sp
                    )
                    if (state.editingId != null) {
                        TextButton(
                            onClick = { onStateChange(state.copy(editingId = null, title = "", content = "", imageUrl = "", linkUrl = "", linkLabel = "", active = true)) },
                            modifier = Modifier.testTag("cancel_edit_banner_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Cancel", color = Color.LightGray, fontSize = 12.sp)
                        }
                    }
                }

                // Quick starter templates (convenient editable drafts)
                if (state.editingId == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistChip(
                            onClick = {
                                onStateChange(
                                    state.copy(
                                        title = "Featured Quiz Challenge",
                                        content = "Test your knowledge today and climb the national leaderboard.",
                                        linkLabel = "Explore Now"
                                    )
                                )
                            },
                            label = { Text("Quiz Promo", fontSize = 11.sp) },
                            leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp), tint = NDCGold) }
                        )
                        AssistChip(
                            onClick = {
                                onStateChange(
                                    state.copy(
                                        title = "Important Notice",
                                        content = "Check the latest updates and scheduled quiz windows right here.",
                                        linkLabel = "Learn More"
                                    )
                                )
                            },
                            label = { Text("Notice", fontSize = 11.sp) },
                            leadingIcon = { Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(14.dp), tint = NDCGreen) }
                        )
                    }
                }

                OutlinedTextField(
                    value = state.title,
                    onValueChange = { onStateChange(state.copy(title = it.take(200))) },
                    label = { Text("Banner Headline *") },
                    placeholder = { Text("e.g. National Quiz Week is Live!") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("banner_title_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NDCSurfaceElevated,
                        unfocusedContainerColor = NDCDarkBg,
                        focusedTextColor = NDCOffWhite,
                        unfocusedTextColor = NDCOffWhite,
                        focusedBorderColor = NDCGreen,
                        unfocusedBorderColor = NDCBorder
                    )
                )

                OutlinedTextField(
                    value = state.content,
                    onValueChange = { onStateChange(state.copy(content = it.take(2000))) },
                    label = { Text("Message / Subtitle *") },
                    placeholder = { Text("Short description shown on the banner card...") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("banner_content_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NDCSurfaceElevated,
                        unfocusedContainerColor = NDCDarkBg,
                        focusedTextColor = NDCOffWhite,
                        unfocusedTextColor = NDCOffWhite,
                        focusedBorderColor = NDCGreen,
                        unfocusedBorderColor = NDCBorder
                    )
                )

                OutlinedTextField(
                    value = state.imageUrl,
                    onValueChange = { onStateChange(state.copy(imageUrl = it.take(1000))) },
                    label = { Text("Banner Image URL (Recommended for all users)") },
                    placeholder = { Text("https://example.com/banner.jpg") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Image, contentDescription = null, tint = NDCGold) },
                    trailingIcon = {
                        if (state.imageUrl.isNotEmpty()) {
                            IconButton(onClick = { onStateChange(state.copy(imageUrl = "")) }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear image", tint = Color.LightGray)
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("banner_image_url_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NDCSurfaceElevated,
                        unfocusedContainerColor = NDCDarkBg,
                        focusedTextColor = NDCOffWhite,
                        unfocusedTextColor = NDCOffWhite,
                        focusedBorderColor = NDCGreen,
                        unfocusedBorderColor = NDCBorder
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        border = BorderStroke(1.dp, NDCGreen.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NDCGreen),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("pick_banner_image_button")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Local Image", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = if (isLocalImageUri) {
                            "Local image previews on this device only. Paste an HTTPS URL so all users see it."
                        } else {
                            "Optional. Without an image, a branded gradient is used."
                        },
                        color = if (isLocalImageUri) NDCGold else Color(0xFF94A3B8),
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = state.linkUrl,
                    onValueChange = { onStateChange(state.copy(linkUrl = it.take(1000))) },
                    label = { Text("Action Button Link (Optional)") },
                    placeholder = { Text("https://example.com/details") },
                    singleLine = true,
                    isError = linkError != null,
                    supportingText = linkError?.let { msg -> { Text(msg, color = NDCRed) } },
                    leadingIcon = { Icon(Icons.Default.Link, contentDescription = null, tint = NDCGold) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("banner_link_url_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NDCSurfaceElevated,
                        unfocusedContainerColor = NDCDarkBg,
                        focusedTextColor = NDCOffWhite,
                        unfocusedTextColor = NDCOffWhite,
                        focusedBorderColor = NDCGreen,
                        unfocusedBorderColor = NDCBorder
                    )
                )

                OutlinedTextField(
                    value = state.linkLabel,
                    onValueChange = { onStateChange(state.copy(linkLabel = it.take(120))) },
                    label = { Text("Button Label (Optional)") },
                    placeholder = { Text("LEARN MORE") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("banner_link_label_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NDCSurfaceElevated,
                        unfocusedContainerColor = NDCDarkBg,
                        focusedTextColor = NDCOffWhite,
                        unfocusedTextColor = NDCOffWhite,
                        focusedBorderColor = NDCGreen,
                        unfocusedBorderColor = NDCBorder
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Visible on Home Screen", color = NDCOffWhite, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (state.active) "Live immediately for users" else "Saved as hidden draft",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = state.active,
                        onCheckedChange = { onStateChange(state.copy(active = it)) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = NDCGreen
                        ),
                        modifier = Modifier.testTag("banner_active_switch")
                    )
                }

                Button(
                    onClick = {
                        val trimmedTitle = state.title.trim()
                        val trimmedContent = state.content.trim()
                        if (trimmedTitle.isEmpty() || trimmedContent.isEmpty()) {
                            Toast.makeText(context, "Headline and message are required.", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (linkError != null) {
                            Toast.makeText(context, linkError, Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val sanitizedLink = sanitizeBannerUrl(state.linkUrl)
                        val cleanImage = state.imageUrl.trim().ifBlank { null }
                        val cleanLabel = state.linkLabel.trim().ifBlank { null }

                        val editingId = state.editingId
                        if (editingId != null) {
                            quizViewModel.updateAnnouncement(
                                id = editingId,
                                title = trimmedTitle,
                                content = trimmedContent,
                                imageUrl = cleanImage,
                                linkUrl = sanitizedLink,
                                linkLabel = cleanLabel,
                                active = state.active
                            ) { result ->
                                result.fold(
                                    onSuccess = {
                                        Toast.makeText(context, "Banner updated!", Toast.LENGTH_SHORT).show()
                                        onStateChange(BannerEditorState(filter = state.filter))
                                    },
                                    onFailure = { err ->
                                        Toast.makeText(context, err.message ?: "Could not update banner", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        } else {
                            quizViewModel.createAnnouncement(
                                title = trimmedTitle,
                                content = trimmedContent,
                                imageUrl = cleanImage,
                                linkUrl = sanitizedLink,
                                linkLabel = cleanLabel,
                                active = state.active
                            ) { result ->
                                result.fold(
                                    onSuccess = {
                                        val msg = if (state.active) "Banner published to Home Screen!" else "Draft banner saved."
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        onStateChange(BannerEditorState(filter = state.filter))
                                    },
                                    onFailure = { err ->
                                        Toast.makeText(context, err.message ?: "Could not save banner", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NDCGreen),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("save_banner_button")
                ) {
                    Text(
                        text = when {
                            state.editingId != null -> "SAVE BANNER CHANGES"
                            state.active -> "PUBLISH BANNER"
                            else -> "SAVE AS HIDDEN DRAFT"
                        },
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Saved Banners List Header + Filter Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "MANAGE BANNERS (${filteredBanners.size})",
                fontWeight = FontWeight.Bold,
                color = NDCOffWhite,
                fontSize = 13.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("All", "Live", "Hidden").forEach { option ->
                    val selected = state.filter == option
                    FilterChip(
                        selected = selected,
                        onClick = { onStateChange(state.copy(filter = option)) },
                        label = { Text(option, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NDCGreen.copy(alpha = 0.25f),
                            selectedLabelColor = NDCGreen
                        )
                    )
                }
            }
        }

        if (filteredBanners.isEmpty()) {
            Card(
                colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                border = BorderStroke(1.dp, NDCBorder.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Campaign, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(32.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (banners.isEmpty()) "No home banners yet. Create your first banner above." else "No banners match the '${state.filter}' filter.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            filteredBanners.forEach { banner ->
                val isEditingThis = state.editingId == banner.id
                Card(
                    colors = CardDefaults.cardColors(containerColor = NDCCharcoal),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        when {
                            isEditingThis -> NDCGold
                            banner.active -> NDCGreen.copy(alpha = 0.45f)
                            else -> NDCBorder.copy(alpha = 0.5f)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            if (!banner.imageUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = banner.imageUrl,
                                    contentDescription = "Banner Thumbnail",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(58.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(NDCDarkBg)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = banner.title,
                                        color = NDCOffWhite,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                if (banner.active) NDCGreen.copy(alpha = 0.2f) else Color.Gray.copy(alpha = 0.25f),
                                                RoundedCornerShape(6.dp)
                                            )
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (banner.active) "LIVE" else "HIDDEN",
                                            color = if (banner.active) NDCGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = banner.content,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.5.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!banner.linkUrl.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .background(NDCGreen.copy(alpha = 0.1f), RoundedCornerShape(6.dp))
                                            .border(1.dp, NDCGreen.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 3.dp)
                                    ) {
                                        Icon(Icons.Default.Link, contentDescription = null, tint = NDCGreen, modifier = Modifier.size(11.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${banner.linkLabel?.takeIf { it.isNotBlank() }?.uppercase() ?: "LEARN MORE"}: ${banner.linkUrl}",
                                            color = NDCGreen,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(
                            color = NDCBorder.copy(alpha = 0.4f),
                            modifier = Modifier.padding(vertical = 8.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    onStateChange(
                                        state.copy(
                                            editingId = banner.id,
                                            title = banner.title,
                                            content = banner.content,
                                            imageUrl = banner.imageUrl.orEmpty(),
                                            linkUrl = banner.linkUrl.orEmpty(),
                                            linkLabel = banner.linkLabel.orEmpty(),
                                            active = banner.active
                                        )
                                    )
                                },
                                modifier = Modifier.testTag("edit_banner_button")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit banner", tint = NDCGold, modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = { quizViewModel.toggleAnnouncementActive(banner.id) },
                                modifier = Modifier.testTag("toggle_banner_visibility_button")
                            ) {
                                Icon(
                                    imageVector = if (banner.active) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = if (banner.active) "Hide banner" else "Show banner",
                                    tint = if (banner.active) NDCGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = { pendingDeleteBanner = banner },
                                modifier = Modifier.testTag("delete_banner_button")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete banner", tint = NDCRed, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteBanner?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteBanner = null },
            containerColor = NDCCharcoal,
            title = { Text("Delete Banner?", color = NDCOffWhite, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Remove \"${target.title}\" from the Home screen and broadcast alerts?",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        quizViewModel.deleteAnnouncement(target.id)
                        if (state.editingId == target.id) {
                            onStateChange(BannerEditorState(filter = state.filter))
                        }
                        pendingDeleteBanner = null
                        Toast.makeText(context, "Banner deleted", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NDCRed)
                ) {
                    Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteBanner = null }) {
                    Text("Cancel", color = Color.LightGray)
                }
            }
        )
    }
}
