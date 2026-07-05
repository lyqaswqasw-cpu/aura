package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.User
import com.example.ui.theme.*
import com.example.viewmodel.*
import kotlinx.coroutines.launch

enum class AppTab {
    FEED, REELS, CREATE, CHATS, PROFILE
}

@Composable
fun MainAppScreen(
    currentUser: User,
    authViewModel: AuthViewModel,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(AppTab.FEED) }
    var activeChatId by remember { mutableStateOf<String?>(null) }

    // Instantiate ViewModels
    val feedViewModel: FeedViewModel = viewModel()
    val reelsViewModel: ReelsViewModel = viewModel()
    val createPostViewModel: CreatePostViewModel = viewModel()
    val chatViewModel: ChatViewModel = viewModel()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        // Render Active Screen content
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f)) {
                when (activeTab) {
                    AppTab.FEED -> {
                        FeedScreen(
                            viewModel = feedViewModel,
                            currentUser = currentUser,
                            onNavigateToChats = {
                                activeTab = AppTab.CHATS
                            }
                        )
                    }
                    AppTab.REELS -> {
                        ReelsScreen(viewModel = reelsViewModel)
                    }
                    AppTab.CREATE -> {
                        CreatePostScreen(
                            viewModel = createPostViewModel,
                            onPostCreated = {
                                activeTab = AppTab.FEED
                            }
                        )
                    }
                    AppTab.CHATS -> {
                        if (activeChatId != null) {
                            ChatDetailScreen(
                                chatId = activeChatId!!,
                                viewModel = chatViewModel,
                                onBack = { activeChatId = null }
                            )
                        } else {
                            ChatListScreen(
                                viewModel = chatViewModel,
                                onChatSelected = { chatId ->
                                    activeChatId = chatId
                                }
                            )
                        }
                    }
                    AppTab.PROFILE -> {
                        ProfileScreen(
                            authViewModel = authViewModel,
                            feedViewModel = feedViewModel,
                            currentUser = currentUser
                        )
                    }
                }
            }
        }

        // Floating Glassmorphic Bottom Navigation Panel (only when not in active chat room details)
        if (activeChatId == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = 20.dp, start = 16.dp, end = 16.dp)
                    .navigationBarsPadding(),
                contentAlignment = Alignment.BottomCenter
            ) {
                // Glass panel surface
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .clip(RoundedCornerShape(34.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    PremiumSlate.copy(alpha = 0.94f),
                                    PremiumSlate.copy(alpha = 0.88f)
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.12f),
                                    Color.White.copy(alpha = 0.02f)
                                )
                            ),
                            shape = RoundedCornerShape(34.dp)
                        )
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BottomNavTabItem(
                        icon = if (activeTab == AppTab.FEED) Icons.Filled.Home else Icons.Outlined.Home,
                        isSelected = activeTab == AppTab.FEED,
                        onClick = { activeTab = AppTab.FEED },
                        testTag = "nav_tab_feed"
                    )

                    BottomNavTabItem(
                        icon = if (activeTab == AppTab.REELS) Icons.Filled.VideoLibrary else Icons.Outlined.VideoLibrary,
                        isSelected = activeTab == AppTab.REELS,
                        onClick = { activeTab = AppTab.REELS },
                        testTag = "nav_tab_reels"
                    )

                    // Creative Add button with glowing orb
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(ElectricIndigo, StoryGradientMiddle)
                                )
                            )
                            .clickable { activeTab = AppTab.CREATE }
                            .testTag("nav_tab_create"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "New Post",
                            tint = PureWhite,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    BottomNavTabItem(
                        icon = if (activeTab == AppTab.CHATS) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline,
                        isSelected = activeTab == AppTab.CHATS,
                        onClick = { activeTab = AppTab.CHATS },
                        testTag = "nav_tab_chats"
                    )

                    BottomNavTabItem(
                        icon = if (activeTab == AppTab.PROFILE) Icons.Filled.Person else Icons.Outlined.PersonOutline,
                        isSelected = activeTab == AppTab.PROFILE,
                        onClick = { activeTab = AppTab.PROFILE },
                        testTag = "nav_tab_profile"
                    )
                }
            }
        }
    }
}

@Composable
fun BottomNavTabItem(
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val scale = remember { androidx.compose.animation.core.Animatable(1f) }
    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    coroutineScope.launch {
                        scale.animateTo(0.85f)
                        scale.animateTo(1f)
                    }
                    onClick()
                }
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) ElectricIndigo else MutedGrey,
                modifier = Modifier
                    .size(24.dp)
                    .scale(scale.value)
            )

            if (isSelected) {
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .background(ElectricIndigo, CircleShape)
                )
            }
        }
    }
}
