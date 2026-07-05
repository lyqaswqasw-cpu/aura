package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.GlassyCard
import com.example.ui.components.PremiumButton
import com.example.ui.theme.*
import com.example.viewmodel.AuthState
import com.example.viewmodel.AuthViewModel

@Composable
fun OnboardingScreen(
    viewModel: AuthViewModel,
    modifier: Modifier = Modifier
) {
    val authState by viewModel.authState.collectAsState()
    var isRegisterMode by remember { mutableStateOf(false) }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    
    var passwordVisible by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack),
        contentAlignment = Alignment.Center
    ) {
        // Decorative glowing circles in background
        Box(
            modifier = Modifier
                .size(350.dp)
                .offset(y = (-200).dp)
                .blur(90.dp)
                .background(ElectricIndigo.copy(alpha = 0.22f), shape = RoundedCornerShape(175.dp))
        )
        Box(
            modifier = Modifier
                .size(250.dp)
                .offset(y = 200.dp)
                .blur(100.dp)
                .background(StoryGradientMiddle.copy(alpha = 0.15f), shape = RoundedCornerShape(125.dp))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp)
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Elegant Aura Logo
            Text(
                text = "A U R A",
                fontSize = 42.sp,
                fontWeight = FontWeight.ExtraBold,
                fontFamily = FontFamily.SansSerif,
                color = PureWhite,
                letterSpacing = 8.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            Text(
                text = "NEO-OBSIDIAN SOCIAL NETWORKING",
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MutedGrey,
                letterSpacing = 2.sp,
                modifier = Modifier.padding(bottom = 40.dp)
            )

            GlassyCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isRegisterMode) "Create Account" else "Welcome Back",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = PureWhite,
                        modifier = Modifier.padding(bottom = 24.dp)
                    )

                    if (authState is AuthState.Error) {
                        Text(
                            text = (authState as AuthState.Error).message,
                            color = Color(0xFFFF4081),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                    }

                    // Email Field
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address", color = MutedGrey) },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = MutedGrey) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricIndigo,
                            unfocusedBorderColor = DarkGrey,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("email_input")
                            .padding(bottom = 12.dp),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Password Field
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password", color = MutedGrey) },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = MutedGrey) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = null,
                                    tint = MutedGrey
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricIndigo,
                            unfocusedBorderColor = DarkGrey,
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("password_input")
                            .padding(bottom = if (isRegisterMode) 12.dp else 24.dp),
                        shape = RoundedCornerShape(12.dp)
                    )

                    // Registration Specific Fields
                    AnimatedVisibility(
                        visible = isRegisterMode,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column {
                            // Display Name Field
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                label = { Text("Display Name", color = MutedGrey) },
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = MutedGrey) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricIndigo,
                                    unfocusedBorderColor = DarkGrey,
                                    focusedTextColor = PureWhite,
                                    unfocusedTextColor = PureWhite
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("display_name_input")
                                    .padding(bottom = 12.dp),
                                shape = RoundedCornerShape(12.dp)
                            )

                            // Username Field
                            OutlinedTextField(
                                value = username,
                                onValueChange = { username = it },
                                label = { Text("Username", color = MutedGrey) },
                                leadingIcon = { Icon(Icons.Default.AlternateEmail, contentDescription = null, tint = MutedGrey) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricIndigo,
                                    unfocusedBorderColor = DarkGrey,
                                    focusedTextColor = PureWhite,
                                    unfocusedTextColor = PureWhite
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("username_input")
                                    .padding(bottom = 12.dp),
                                shape = RoundedCornerShape(12.dp)
                            )

                            // Bio Field
                            OutlinedTextField(
                                value = bio,
                                onValueChange = { bio = it },
                                label = { Text("Bio / Description (Optional)", color = MutedGrey) },
                                leadingIcon = { Icon(Icons.Default.Info, contentDescription = null, tint = MutedGrey) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricIndigo,
                                    unfocusedBorderColor = DarkGrey,
                                    focusedTextColor = PureWhite,
                                    unfocusedTextColor = PureWhite
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("bio_input")
                                    .padding(bottom = 24.dp),
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }

                    if (authState is AuthState.Loading) {
                        CircularProgressIndicator(
                            color = ElectricIndigo,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    } else {
                        // Submit Button
                        PremiumButton(
                            onClick = {
                                if (isRegisterMode) {
                                    viewModel.signUp(email, password, displayName, username, bio)
                                } else {
                                    viewModel.login(email, password)
                                }
                            },
                            text = if (isRegisterMode) "Create Premium Account" else "Authenticate Securely",
                            testTag = "auth_submit_button"
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))

                        // Seamless Guest entry option
                        Button(
                            onClick = { viewModel.signInGuest() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DarkGrey,
                                contentColor = PureWhite
                            ),
                            shape = RoundedCornerShape(27.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("guest_entry_button")
                        ) {
                            Icon(Icons.Default.FlashOn, contentDescription = null, tint = StoryGradientMiddle, modifier = Modifier.padding(end = 8.dp))
                            Text("Seamless Guest Entry", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Switch Login/Register Toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { isRegisterMode = !isRegisterMode }
            ) {
                Text(
                    text = if (isRegisterMode) "Already have a membership? " else "New to Aura? ",
                    color = MutedGrey,
                    fontSize = 14.sp
                )
                Text(
                    text = if (isRegisterMode) "Sign In" else "Register membership",
                    color = ElectricIndigo,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
