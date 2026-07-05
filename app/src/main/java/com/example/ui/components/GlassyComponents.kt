package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

@Composable
fun GlassyCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        PremiumSlate.copy(alpha = 0.85f),
                        PremiumSlate.copy(alpha = 0.65f)
                    )
                )
            )
            .border(
                width = borderWidth,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.12f),
                        Color.White.copy(alpha = 0.03f)
                    )
                ),
                shape = RoundedCornerShape(cornerRadius)
            )
    ) {
        content()
    }
}

@Composable
fun PremiumButton(
    onClick: () -> Unit,
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    testTag: String = ""
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag(testTag),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = Color.White,
            disabledContainerColor = DarkGrey.copy(alpha = 0.5f),
            disabledContentColor = MutedGrey
        ),
        contentPadding = PaddingValues(),
        shape = RoundedCornerShape(27.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (enabled) {
                        Brush.horizontalGradient(
                            colors = listOf(ElectricIndigo, StoryGradientMiddle)
                        )
                    } else {
                        Brush.horizontalGradient(
                            colors = listOf(DarkGrey, DarkGrey)
                        )
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
        }
    }
}

@Composable
fun StoryRing(
    modifier: Modifier = Modifier,
    hasUnviewed: Boolean = true,
    avatarSize: Dp = 68.dp,
    content: @Composable () -> Unit
) {
    val gradientBrush = remember {
        Brush.sweepGradient(
            colors = listOf(
                StoryGradientStart,
                StoryGradientMiddle,
                StoryGradientEnd,
                StoryGradientStart
            )
        )
    }

    val borderModifier = if (hasUnviewed) {
        Modifier.border(
            width = 2.5.dp,
            brush = gradientBrush,
            shape = CircleShape
        )
    } else {
        Modifier.border(
            width = 1.dp,
            color = MutedGrey.copy(alpha = 0.3f),
            shape = CircleShape
        )
    }

    Box(
        modifier = modifier
            .size(avatarSize + 8.dp)
            .padding(3.dp)
            .then(borderModifier)
            .padding(4.dp)
            .clip(CircleShape)
            .background(ObsidianBlack),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun HeartBurstAnimation(
    visible: Boolean,
    onAnimationEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (visible) {
        val transition = rememberInfiniteTransition(label = "heart")
        val scale by transition.animateFloat(
            initialValue = 0.3f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(
                animation = tween(400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "scale"
        )
        val alpha by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0f,
            animationSpec = infiniteRepeatable(
                animation = tween(450, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "alpha"
        )

        // Reset after duration
        LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(650)
            onAnimationEnd()
        }

        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = "Liked",
                tint = HeartRed.copy(alpha = alpha),
                modifier = Modifier
                    .size(110.dp)
                    .scale(scale)
            )
        }
    }
}
