package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.GridOn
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
import com.example.model.Post
import com.example.model.User
import com.example.ui.components.GlassyCard
import com.example.ui.theme.*
import com.example.viewmodel.AuthViewModel
import com.example.viewmodel.FeedViewModel

@Composable
fun ProfileScreen(
    authViewModel: AuthViewModel,
    feedViewModel: FeedViewModel,
    currentUser: User,
    modifier: Modifier = Modifier
) {
    val posts by feedViewModel.posts.collectAsState()
    val myPosts = remember(posts, currentUser.uid) {
        posts.filter { it.user_id == currentUser.uid }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = currentUser.username.uppercase(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = PureWhite,
                        letterSpacing = 2.sp
                    )
                    if (currentUser.is_verified) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = "Verified Member",
                            tint = ElectricIndigo,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                IconButton(
                    onClick = { authViewModel.signOut() },
                    modifier = Modifier
                        .size(40.dp)
                        .background(PremiumSlate, CircleShape)
                        .testTag("sign_out_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ExitToApp,
                        contentDescription = "Log Out",
                        tint = HeartRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Divider(color = DarkGrey)

            // Scrollable Content
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Bio & Stats Info Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Profile Pic Avatar
                    AsyncImage(
                        model = currentUser.profile_pic_url,
                        contentDescription = "Avatar",
                        modifier = Modifier
                            .size(86.dp)
                            .clip(CircleShape)
                            .border(2.dp, ElectricIndigo, CircleShape),
                        contentScale = ContentScale.Crop
                    )

                    Spacer(modifier = Modifier.width(24.dp))

                    // Premium Stats Grid Columns
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ProfileStatItem(count = "${myPosts.size}", label = "Posts")
                        ProfileStatItem(count = "${currentUser.followers_count}", label = "Followers")
                        ProfileStatItem(count = "${currentUser.following_count}", label = "Following")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Bio Description Text block
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = currentUser.display_name,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = currentUser.bio,
                        color = NeonSilver,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Grid Layout Section Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.GridOn, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "MY TRANSMISSIONS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        letterSpacing = 2.sp
                    )
                }

                Divider(color = DarkGrey)

                Spacer(modifier = Modifier.height(12.dp))

                // Lazy vertical grid for posts
                if (myPosts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 60.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No transmissions Broadcasted yet.",
                            color = MutedGrey,
                            fontSize = 13.sp
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(bottom = 70.dp)
                    ) {
                        items(myPosts, key = { it.post_id }) { post ->
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { }
                            ) {
                                AsyncImage(
                                    model = post.media_urls.firstOrNull(),
                                    contentDescription = "Post Card",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileStatItem(count: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count,
            color = PureWhite,
            fontWeight = FontWeight.Black,
            fontSize = 18.sp
        )
        Text(
            text = label,
            color = MutedGrey,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
