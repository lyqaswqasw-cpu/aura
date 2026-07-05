package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.FirebaseManager
import com.example.model.Chat
import com.example.model.User
import com.example.ui.components.GlassyCard
import com.example.ui.theme.*
import com.example.viewmodel.ChatViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ChatListScreen(
    viewModel: ChatViewModel,
    onChatSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val chats by viewModel.chats.collectAsState()
    val userProfiles by viewModel.userProfiles.collectAsState()
    val onlineStatus by viewModel.onlineStatus.collectAsState()
    val typingStatus by viewModel.typingStatus.collectAsState()

    var showCreateChatDialog by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Elegant Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MESSAGES",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = PureWhite,
                    letterSpacing = 3.sp
                )

                IconButton(
                    onClick = { showCreateChatDialog = true },
                    modifier = Modifier
                        .size(40.dp)
                        .background(PremiumSlate, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddComment,
                        contentDescription = "New Conversation",
                        tint = ElectricIndigo,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Divider(color = DarkGrey)

            if (chats.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "No transmissions found.", color = MutedGrey, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { showCreateChatDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricIndigo)
                        ) {
                            Text("Initiate Connection", color = PureWhite)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 90.dp)
                ) {
                    items(chats, key = { it.chat_id }) { chat ->
                        val myUid = FirebaseManager.currentUserUid
                        val otherUserId = chat.participants_ids.firstOrNull { it != myUid } ?: ""
                        val otherUser = userProfiles[otherUserId] ?: User(
                            uid = otherUserId,
                            username = "connecting...",
                            profile_pic_url = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=100&h=100&fit=crop"
                        )

                        val isOnline = onlineStatus[otherUserId] ?: false
                        val isTyping = typingStatus[otherUserId] ?: false

                        ChatListItem(
                            chat = chat,
                            otherUser = otherUser,
                            isOnline = isOnline,
                            isTyping = isTyping,
                            onClick = {
                                viewModel.selectChat(chat.chat_id)
                                onChatSelected(chat.chat_id)
                            }
                        )
                    }
                }
            }
        }

        // New Chat Creation Dialog Modal
        if (showCreateChatDialog) {
            NewChatDialog(
                viewModel = viewModel,
                onDismiss = { showCreateChatDialog = false },
                onChatCreated = { chatId ->
                    showCreateChatDialog = false
                    onChatSelected(chatId)
                }
            )
        }
    }
}

@Composable
fun ChatListItem(
    chat: Chat,
    otherUser: User,
    isOnline: Boolean,
    isTyping: Boolean,
    onClick: () -> Unit
) {
    val timeFormat = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Avatar stack with real-time online green orb
        Box(contentAlignment = Alignment.BottomEnd) {
            AsyncImage(
                model = otherUser.profile_pic_url,
                contentDescription = otherUser.username,
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, if (isOnline) ElectricIndigo else Color.Transparent, CircleShape),
                contentScale = ContentScale.Crop
            )

            if (isOnline) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .background(Color(0xFF00E676), CircleShape)
                        .border(2.dp, ObsidianBlack, CircleShape)
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        // Name, text previews and typing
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

            Spacer(modifier = Modifier.height(4.dp))

            if (isTyping) {
                Text(
                    text = "Reflecting / Typing...",
                    color = StoryGradientMiddle,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            } else {
                Text(
                    text = chat.last_message,
                    color = MutedGrey,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Time indicator
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = timeFormat.format(Date(chat.last_message_time)),
                color = DarkGrey,
                fontSize = 11.sp
            )
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = DarkGrey,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
fun NewChatDialog(
    viewModel: ChatViewModel,
    onDismiss: () -> Unit,
    onChatCreated: (String) -> Unit
) {
    // Standard curated elite creators in database
    val premiumCandidates = remember {
        listOf(
            Pair("nova_creator", "Nova • AI Creator"),
            Pair("kai_design", "Kai • Design Architect"),
            Pair("elena_tech", "Elena • Tech Leader")
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Secure Matrix Connection",
                color = PureWhite,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Choose an elite profile to initiate direct communications:",
                    color = NeonSilver,
                    fontSize = 13.sp
                )

                premiumCandidates.forEach { candidate ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkGrey.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                            .clickable {
                                viewModel.createOrGetChat(candidate.first, onChatCreated)
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(ElectricIndigo, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = candidate.second.take(1),
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = candidate.second,
                            color = PureWhite,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Dismiss", color = StoryGradientMiddle)
            }
        },
        containerColor = PremiumSlate,
        shape = RoundedCornerShape(16.dp)
    )
}
