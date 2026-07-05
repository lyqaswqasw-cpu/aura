package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import com.example.ui.components.GlassyCard
import com.example.ui.components.PremiumButton
import com.example.ui.theme.*
import com.example.viewmodel.CreatePostViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CreatePostScreen(
    viewModel: CreatePostViewModel,
    onPostCreated: () -> Unit,
    modifier: Modifier = Modifier
) {
    val caption by viewModel.caption.collectAsState()
    val selectedMedia by viewModel.selectedMediaUrl.collectAsState()
    val isGeneratingCaption by viewModel.isGeneratingCaption.collectAsState()

    var aiIdeaPrompt by remember { mutableStateOf("") }
    var uploadProgress by remember { mutableStateOf(0f) }
    var isUploading by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    // Preconfigured high-resolution luxury aesthetic imagery for direct creation
    val aestheticLibrary = remember {
        listOf(
            "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?w=800",
            "https://images.unsplash.com/photo-1600585154340-be6161a56a0c?w=800",
            "https://images.unsplash.com/photo-1547721064-da6cfb341d50?w=800",
            "https://images.unsplash.com/photo-1508739773434-c26b3d09e071?w=800",
            "https://images.unsplash.com/photo-1511512578047-dfb367046420?w=800",
            "https://images.unsplash.com/photo-1518005020951-eccb494ad742?w=800"
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Header Title
            Text(
                text = "NEW CREATION",
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                color = PureWhite,
                letterSpacing = 3.sp,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            // Crop Preview Card
            GlassyCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(280.dp)
            ) {
                AsyncImage(
                    model = selectedMedia,
                    contentDescription = "Selected Media Crop Preview",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // Aspect crop watermark marker overlay
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(1.5.dp, Color.White.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.BottomEnd
                ) {
                    Row(
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(topStart = 12.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Crop, contentDescription = null, tint = PureWhite, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("1:1 Standard", color = PureWhite, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Aesthetic selector Row
            Column {
                Text(
                    text = "SELECT PREMIUM MEDIA",
                    fontSize = 11.sp,
                    color = MutedGrey,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.padding(bottom = 10.dp)
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(aestheticLibrary) { url ->
                        val isSelected = url == selectedMedia
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) ElectricIndigo else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { viewModel.selectMedia(url) }
                        ) {
                            AsyncImage(
                                model = url,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }

            Divider(color = DarkGrey)

            // Gemini AI thinking Caption Generator Section
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "GEMINI COGNITIVE ASSISTANCE (THINKING HIGH)",
                    fontSize = 11.sp,
                    color = StoryGradientMiddle,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )

                OutlinedTextField(
                    value = aiIdeaPrompt,
                    onValueChange = { aiIdeaPrompt = it },
                    placeholder = { Text("What is this post about? (e.g. Luxury cyberpunk car in Tokyo rain)", color = MutedGrey, fontSize = 13.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricIndigo,
                        unfocusedBorderColor = DarkGrey,
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_caption_prompt_input"),
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = {
                        if (isGeneratingCaption) {
                            CircularProgressIndicator(
                                color = StoryGradientMiddle,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            IconButton(
                                onClick = {
                                    viewModel.generateAiCaption(aiIdeaPrompt)
                                },
                                enabled = aiIdeaPrompt.isNotBlank()
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = "AI Generate", tint = if (aiIdeaPrompt.isNotBlank()) StoryGradientMiddle else MutedGrey)
                            }
                        }
                    }
                )

                AnimatedVisibility(
                    visible = isGeneratingCaption,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkGrey.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = ElectricIndigo,
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Gemini is reflecting using deep thinking protocols...",
                            fontSize = 12.sp,
                            color = MutedGrey,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Caption Text Area
            OutlinedTextField(
                value = caption,
                onValueChange = { viewModel.updateCaption(it) },
                label = { Text("Caption text", color = MutedGrey) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricIndigo,
                    unfocusedBorderColor = DarkGrey,
                    focusedTextColor = PureWhite,
                    unfocusedTextColor = PureWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .testTag("caption_input_area"),
                shape = RoundedCornerShape(12.dp)
            )

            // Submit Action Row
            if (isUploading) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    LinearProgressIndicator(
                        progress = { uploadProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = ElectricIndigo,
                        trackColor = DarkGrey
                    )
                    Text(
                        text = "Uploading high-resolution matrices... ${(uploadProgress * 100).toInt()}%",
                        color = MutedGrey,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                PremiumButton(
                    onClick = {
                        coroutineScope.launch {
                            isUploading = true
                            uploadProgress = 0f
                            // Simulate high-speed upload architecture steps
                            while (uploadProgress < 1.0f) {
                                delay(120)
                                uploadProgress += 0.15f
                            }
                            uploadProgress = 1.0f
                            delay(200)
                            
                            viewModel.submitPost { success ->
                                isUploading = false
                                if (success) {
                                    aiIdeaPrompt = ""
                                    onPostCreated()
                                }
                            }
                        }
                    },
                    text = "Broadcast Post to Feed",
                    testTag = "submit_post_button"
                )
            }
            
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}
