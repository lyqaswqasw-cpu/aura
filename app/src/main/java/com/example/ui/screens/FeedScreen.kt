package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.FirebaseManager
import com.example.model.Comment
import com.example.model.Post
import com.example.model.Story
import com.example.model.User
import com.example.ui.components.GlassyCard
import com.example.ui.components.HeartBurstAnimation
import com.example.ui.components.StoryRing
import com.example.ui.theme.*
import com.example.viewmodel.FeedViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun FeedScreen(
    viewModel: FeedViewModel,
    currentUser: User,
    onNavigateToChats: () -> Unit,
    modifier: Modifier = Modifier
) {
    val posts by viewModel.posts.collectAsState()
    val stories by viewModel.stories.collectAsState()
    val creatorProfiles by viewModel.creatorProfiles.collectAsState()

    var activeStoryList by remember { mutableStateOf<List<Story>?>(null) }
    var activeStoryIndex by remember { mutableStateOf(0) }
    var showStoryViewer by remember { mutableStateOf(false) }

    var activeCommentPostId by remember { mutableStateOf<String?>(null) }
    var showCommentsSheet by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Elegant Aura Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "A U R A",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    color = PureWhite,
                    letterSpacing = 4.sp
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            // Quick premium add story simulator
                            val mockStories = listOf(
                                "https://images.unsplash.com/photo-1549490349-8643362247b5?w=500",
                                "https://images.unsplash.com/photo-1526047932273-341f2a7631f9?w=500",
                                "https://images.unsplash.com/photo-1502602898657-3e91760cbb34?w=500"
                            )
                            viewModel.addStory(mockStories.random()) { }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.AddCircleOutline,
                            contentDescription = "Add Story",
                            tint = PureWhite,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(onClick = onNavigateToChats) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Direct Messages",
                            tint = PureWhite,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            // Screen Content
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 90.dp)
            ) {
                // Stories Horizontal Container
                item {
                    StoriesRow(
                        stories = stories,
                        currentUser = currentUser,
                        creatorProfiles = creatorProfiles,
                        onStorySelected = { selectedStories, index ->
                            activeStoryList = selectedStories
                            activeStoryIndex = index
                            showStoryViewer = true
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Divider(color = DarkGrey, thickness = 1.dp)
                }

                // Feed List
                items(posts, key = { it.post_id }) { post ->
                    val creator = creatorProfiles[post.user_id] ?: User(
                        uid = post.user_id,
                        username = "loading...",
                        display_name = "User ${post.user_id.take(5)}",
                        profile_pic_url = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=100&h=100&fit=crop"
                    )

                    PostCard(
                        post = post,
                        creator = creator,
                        onLikeToggle = { viewModel.toggleLike(post.post_id) },
                        onCommentClick = {
                            activeCommentPostId = post.post_id
                            showCommentsSheet = true
                        }
                    )
                }
            }
        }

        // Story Viewer Modal Dialog
        if (showStoryViewer && !activeStoryList.isNullOrEmpty()) {
            StoryViewerDialog(
                stories = activeStoryList!!,
                initialIndex = activeStoryIndex,
                creatorProfiles = creatorProfiles,
                onDismiss = { showStoryViewer = false }
            )
        }

        // Comments Drawer Sheet
        if (showCommentsSheet && activeCommentPostId != null) {
            CommentsDrawer(
                postId = activeCommentPostId!!,
                viewModel = viewModel,
                currentUser = currentUser,
                creatorProfiles = creatorProfiles,
                onDismiss = { showCommentsSheet = false }
            )
        }
    }
}

// --- SUB-COMPONENTS ---

@Composable
fun StoriesRow(
    stories: List<Story>,
    currentUser: User,
    creatorProfiles: Map<String, User>,
    onStorySelected: (List<Story>, Int) -> Unit
) {
    // Group active stories by user
    val storiesByUser = stories.groupBy { it.user_id }

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Current User Add/View Story Slot
        item {
            val myStories = storiesByUser[currentUser.uid] ?: emptyList()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable {
                    if (myStories.isNotEmpty()) {
                        onStorySelected(myStories, 0)
                    }
                }
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    StoryRing(hasUnviewed = myStories.isNotEmpty()) {
                        AsyncImage(
                            model = currentUser.profile_pic_url,
                            contentDescription = "My Profile",
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }
                    if (myStories.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .background(ElectricIndigo, shape = CircleShape)
                                .border(1.5.dp, ObsidianBlack, shape = CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = PureWhite,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "My Story",
                    fontSize = 11.sp,
                    color = PureWhite,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // Other Users Stories
        val otherUsersWithStories = storiesByUser.keys.filter { it != currentUser.uid }
        items(otherUsersWithStories) { uid ->
            val userStories = storiesByUser[uid] ?: emptyList()
            val user = creatorProfiles[uid] ?: User(
                uid = uid,
                username = "loading...",
                profile_pic_url = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=100&h=100&fit=crop"
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable {
                    onStorySelected(userStories, 0)
                }
            ) {
                StoryRing(hasUnviewed = true) {
                    AsyncImage(
                        model = user.profile_pic_url,
                        contentDescription = user.username,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = user.username,
                    fontSize = 11.sp,
                    color = MutedGrey,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.width(68.dp)
                )
            }
        }
    }
}

@Composable
fun PostCard(
    post: Post,
    creator: User,
    onLikeToggle: () -> Unit,
    onCommentClick: () -> Unit
) {
    var isLikedLocal by remember(post.post_id) { mutableStateOf(false) }
    var likesCountLocal by remember(post.post_id) { mutableStateOf(post.likes_count) }
    var showHeartBurst by remember { mutableStateOf(false) }

    LaunchedEffect(post.post_id) {
        // Real-time double-check if user liked
        val myUid = FirebaseManager.currentUserUid
        if (myUid != null) {
            FirebaseManager.db.collection("posts").document(post.post_id)
                .collection("likes").document(myUid).get()
                .addOnSuccessListener { doc ->
                    isLikedLocal = doc.exists()
                }
        }
    }

    GlassyCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("post_item_card_${post.post_id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Profile Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(
                        model = creator.profile_pic_url,
                        contentDescription = creator.username,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .border(1.dp, ElectricIndigo.copy(alpha = 0.5f), CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = creator.username,
                                color = PureWhite,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (creator.is_verified) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = "Verified Creator",
                                    tint = ElectricIndigo,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = creator.display_name,
                            color = MutedGrey,
                            fontSize = 11.sp
                        )
                    }
                }

                IconButton(onClick = {}) {
                    Icon(imageVector = Icons.Default.MoreVert, contentDescription = null, tint = MutedGrey)
                }
            }

            // Double Tap Image Container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .pointerInput(post.post_id) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (!isLikedLocal) {
                                    isLikedLocal = true
                                    likesCountLocal += 1
                                    onLikeToggle()
                                }
                                showHeartBurst = true
                            },
                            onTap = { }
                        )
                    }
            ) {
                AsyncImage(
                    model = post.media_urls.firstOrNull(),
                    contentDescription = "Aura Post Media",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // Heart Burst Animation
                HeartBurstAnimation(
                    visible = showHeartBurst,
                    onAnimationEnd = { showHeartBurst = false }
                )
            }

            // Quick Interactive Controls Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Like Button
                    IconButton(
                        onClick = {
                            isLikedLocal = !isLikedLocal
                            if (isLikedLocal) likesCountLocal += 1 else likesCountLocal = (likesCountLocal - 1).coerceAtLeast(0)
                            onLikeToggle()
                        }
                    ) {
                        Icon(
                            imageVector = if (isLikedLocal) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Like",
                            tint = if (isLikedLocal) HeartRed else PureWhite,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Comment Button
                    IconButton(onClick = onCommentClick) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Comment",
                            tint = PureWhite,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                IconButton(onClick = {}) {
                    Icon(
                        imageVector = Icons.Outlined.BookmarkBorder,
                        contentDescription = "Bookmark",
                        tint = PureWhite,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Text, Likes & Comments Block
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
            ) {
                Text(
                    text = "$likesCountLocal likes",
                    color = PureWhite,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "${creator.username} ",
                        color = PureWhite,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = post.caption,
                        color = NeonSilver,
                        fontSize = 13.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (post.comments_count > 0) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "View all ${post.comments_count} comments",
                        color = MutedGrey,
                        fontSize = 12.sp,
                        modifier = Modifier
                            .clickable { onCommentClick() }
                            .padding(vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StoryViewerDialog(
    stories: List<Story>,
    initialIndex: Int,
    creatorProfiles: Map<String, User>,
    onDismiss: () -> Unit
) {
    var currentIndex by remember { mutableStateOf(initialIndex) }
    val currentStory = stories.getOrNull(currentIndex) ?: return
    val creator = creatorProfiles[currentStory.user_id] ?: User()

    var progress by remember { mutableStateOf(0f) }
    var isPaused by remember { mutableStateOf(false) }

    LaunchedEffect(currentIndex) {
        progress = 0f
        while (progress < 1f) {
            if (!isPaused) {
                delay(50)
                progress += 0.01f
            } else {
                delay(100)
            }
        }
        if (currentIndex < stories.lastIndex) {
            currentIndex++
        } else {
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            isPaused = true
                            tryAwaitRelease()
                            isPaused = false
                        },
                        onTap = { offset ->
                            val width = size.width
                            if (offset.x < width / 3) {
                                // Tap left: back
                                if (currentIndex > 0) {
                                    currentIndex--
                                }
                            } else {
                                // Tap right: forward
                                if (currentIndex < stories.lastIndex) {
                                    currentIndex++
                                } else {
                                    onDismiss()
                                }
                            }
                        }
                    )
                }
        ) {
            // Full screen Image Story Content
            AsyncImage(
                model = currentStory.media_url,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )

            // Header overlays (creator metadata)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // Segmented Progress Bars
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    stories.forEachIndexed { idx, _ ->
                        val barProgress = when {
                            idx < currentIndex -> 1f
                            idx == currentIndex -> progress
                            else -> 0f
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .background(Color.White.copy(alpha = 0.3f), RoundedCornerShape(1.5.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(barProgress)
                                    .fillMaxHeight()
                                    .background(PureWhite, RoundedCornerShape(1.5.dp))
                            )
                        }
                    }
                }

                // Profile Info
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = creator.profile_pic_url,
                            contentDescription = creator.username,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = creator.username,
                            color = PureWhite,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = PureWhite)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsDrawer(
    postId: String,
    viewModel: FeedViewModel,
    currentUser: User,
    creatorProfiles: Map<String, User>,
    onDismiss: () -> Unit
) {
    val commentsFlow = remember(postId) { viewModel.getComments(postId) }
    val comments by commentsFlow.collectAsState(initial = emptyList())
    var commentText by remember { mutableStateOf("") }
    val coroutineScope = rememberCoroutineScope()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = PremiumSlate,
        contentColor = PureWhite,
        dragHandle = { BottomSheetDefaults.DragHandle(color = DarkGrey) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.7f)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Text(
                text = "Comments",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .align(Alignment.CenterHorizontally)
            )

            Divider(color = DarkGrey)

            // Comments List
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (comments.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "No comments yet. Elevate the post.", color = MutedGrey, fontSize = 14.sp)
                        }
                    }
                } else {
                    items(comments, key = { it.comment_id }) { comment ->
                        val commCreator = creatorProfiles[comment.user_id] ?: User(
                            uid = comment.user_id,
                            username = "commenter",
                            profile_pic_url = "https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=100&h=100&fit=crop"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            AsyncImage(
                                model = commCreator.profile_pic_url,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = commCreator.username,
                                        color = PureWhite,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    if (commCreator.is_verified) {
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(
                                            imageVector = Icons.Default.Verified,
                                            contentDescription = null,
                                            tint = ElectricIndigo,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = comment.comment_text,
                                    color = NeonSilver,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            Divider(color = DarkGrey)

            // Comment Input Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = currentUser.profile_pic_url,
                    contentDescription = null,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop
                )

                Spacer(modifier = Modifier.width(10.dp))

                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    placeholder = { Text("Add comment...", color = MutedGrey, fontSize = 14.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricIndigo,
                        unfocusedBorderColor = DarkGrey,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite
                    ),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = {
                        if (commentText.isNotBlank()) {
                            val originalText = commentText
                            commentText = ""
                            viewModel.addComment(postId, originalText) { }
                        }
                    },
                    enabled = commentText.isNotBlank()
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Post Comment",
                        tint = if (commentText.isNotBlank()) ElectricIndigo else MutedGrey,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}
