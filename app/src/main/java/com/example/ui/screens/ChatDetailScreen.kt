package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.FirebaseManager
import com.example.model.Message
import com.example.model.User
import com.example.ui.theme.*
import com.example.viewmodel.ChatViewModel
import kotlinx.coroutines.launch

@Composable
fun ChatDetailScreen(
    chatId: String,
    viewModel: ChatViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeMessages by viewModel.activeMessages.collectAsState()
    val chats by viewModel.chats.collectAsState()
    val userProfiles by viewModel.userProfiles.collectAsState()
    val onlineStatus by viewModel.onlineStatus.collectAsState()
    val typingStatus by viewModel.typingStatus.collectAsState()

    var textInput by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val currentChat = remember(chatId, chats) { chats.find { it.chat_id == chatId } }
    val myUid = FirebaseManager.currentUserUid ?: ""
    val otherUserId = remember(currentChat) { currentChat?.participants_ids?.firstOrNull { it != myUid } ?: "" }
    val otherUser = remember(otherUserId, userProfiles) {
        userProfiles[otherUserId] ?: User(
            uid = otherUserId,
            username = "User",
            display_name = "User ${otherUserId.take(4)}"
        )
    }

    val isOnline = onlineStatus[otherUserId] ?: false
    val isTyping = typingStatus[otherUserId] ?: false

    // Scroll to bottom when new messages arrive
    LaunchedEffect(activeMessages.size, isTyping) {
        if (activeMessages.isNotEmpty()) {
            listState.animateScrollToItem(activeMessages.lastIndex)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Info Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PremiumSlate)
                    .padding(vertical = 10.dp, horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = PureWhite
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                // Profile Pic
                Box(contentAlignment = Alignment.BottomEnd) {
                    AsyncImage(
                        model = otherUser.profile_pic_url,
                        contentDescription = otherUser.username,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )

                    if (isOnline) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .background(Color(0xFF00E676), CircleShape)
                                .border(1.5.dp, PremiumSlate, CircleShape)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Name & Presence Status Subtitle
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = otherUser.display_name,
                            color = PureWhite,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (otherUser.is_verified) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = null,
                                tint = ElectricIndigo,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Text(
                        text = if (isTyping) "typing..." else if (isOnline) "Active now" else "Offline",
                        color = if (isTyping) StoryGradientMiddle else MutedGrey,
                        fontSize = 11.sp,
                        fontWeight = if (isTyping) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }

            Divider(color = DarkGrey)

            // Message scrolling feed
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(activeMessages, key = { it.message_id }) { message ->
                    val isMine = message.sender_id == myUid
                    MessageBubble(message = message, isMine = isMine)
                }

                // Pulsing Typing Indicator bubble
                if (isTyping) {
                    item {
                        TypingIndicatorBubble(profilePicUrl = otherUser.profile_pic_url)
                    }
                }
            }

            Divider(color = DarkGrey)

            // Message Composer Input Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    placeholder = { Text("Enter message securely...", color = MutedGrey, fontSize = 14.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricIndigo,
                        unfocusedBorderColor = DarkGrey,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_text"),
                    shape = RoundedCornerShape(24.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                IconButton(
                    onClick = {
                        if (textInput.isNotBlank()) {
                            viewModel.sendMessage(textInput.trim())
                            textInput = ""
                        }
                    },
                    enabled = textInput.isNotBlank(),
                    modifier = Modifier
                        .size(46.dp)
                        .background(
                            if (textInput.isNotBlank()) ElectricIndigo else DarkGrey,
                            CircleShape
                        )
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Send Message",
                        tint = PureWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MessageBubble(message: Message, isMine: Boolean) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        val bubbleShape = if (isMine) {
            RoundedCornerShape(18.dp, 18.dp, 2.dp, 18.dp)
        } else {
            RoundedCornerShape(18.dp, 18.dp, 18.dp, 2.dp)
        }

        val bubbleBrush = if (isMine) {
            Brush.horizontalGradient(colors = listOf(ElectricIndigo, ElectricIndigo.copy(alpha = 0.85f)))
        } else {
            Brush.horizontalGradient(colors = listOf(PremiumSlate, PremiumSlate))
        }

        Box(
            modifier = Modifier
                .clip(bubbleShape)
                .background(bubbleBrush)
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .widthIn(max = 260.dp)
        ) {
            Text(
                text = message.text,
                color = PureWhite,
                fontSize = 14.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
fun TypingIndicatorBubble(profilePicUrl: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 4.dp)
    ) {
        AsyncImage(
            model = profilePicUrl,
            contentDescription = null,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape),
            contentScale = ContentScale.Crop
        )

        Spacer(modifier = Modifier.width(8.dp))

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp, 14.dp, 14.dp, 2.dp))
                .background(PremiumSlate)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { index ->
                    val infiniteTransition = rememberInfiniteTransition(label = "dots")
                    val alpha by infiniteTransition.animateFloat(
                        initialValue = 0.2f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(600, delayMillis = index * 150),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "dotAlpha"
                    )

                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(StoryGradientMiddle.copy(alpha = alpha), CircleShape)
                    )
                }
            }
        }
    }
}
