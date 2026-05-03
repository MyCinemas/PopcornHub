package com.popcornhub.app.ui.screens.login

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Card
import androidx.compose.material.Checkbox
import androidx.compose.material.Icon
import androidx.compose.material.Text
import androidx.compose.material.TextField
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.popcornhub.app.R
import com.popcornhub.app.auth.AccountManager
import com.popcornhub.app.locale.LocaleManager
import com.popcornhub.app.ui.theme.DarkCard
import com.popcornhub.app.ui.theme.Orange
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(navController: NavController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSignUp by remember { mutableStateOf(false) }
    var needsConfirmation by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var confirmationCode by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var infoMessage by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var stayLoggedIn by remember { mutableStateOf(true) }

    val emailFocus = remember { FocusRequester() }
    val passwordFocus = remember { FocusRequester() }
    val confirmPasswordFocus = remember { FocusRequester() }
    val confirmationCodeFocus = remember { FocusRequester() }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.background_image),
            contentDescription = "Background",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.7f))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(60.dp))

            Icon(
                painter = painterResource(id = R.drawable.popcornhub_logo),
                contentDescription = "Logo",
                tint = Orange,
                modifier = Modifier.size(80.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = if (isSignUp) "Create Account" else "Welcome Back",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (isSignUp) "Sign up to start streaming" else "Sign in to continue streaming",
                color = Color.Gray,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(32.dp))

            val canSubmit = when {
                needsConfirmation -> confirmationCode.isNotBlank()
                isSignUp -> email.isNotBlank() && password.isNotBlank() && password == confirmPassword
                else -> email.isNotBlank() && password.isNotBlank()
            }

            // Email
            AuthTextField(
                value = email,
                onValueChange = { email = it; errorMessage = "" },
                placeholder = "Email",
                icon = Icons.Default.Email,
                modifier = Modifier.focusRequester(emailFocus),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { passwordFocus.requestFocus() })
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Password
            AuthTextField(
                value = password,
                onValueChange = { password = it; errorMessage = "" },
                placeholder = "Password",
                icon = Icons.Default.Lock,
                isPassword = true,
                passwordVisible = passwordVisible,
                onToggleVisibility = { passwordVisible = !passwordVisible },
                modifier = Modifier.focusRequester(passwordFocus),
                keyboardOptions = if (isSignUp) KeyboardOptions(imeAction = ImeAction.Next) else KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = if (isSignUp) {
                    KeyboardActions(onNext = { confirmPasswordFocus.requestFocus() })
                } else {
                    KeyboardActions(onDone = {
                        if (canSubmit && !isLoading) {
                            isLoading = true
                            errorMessage = ""
                            infoMessage = ""
                            scope.launch {
                                val result = AccountManager.login(context, email, password)
                                result.onSuccess {
                                    navController.navigate("home") {
                                        popUpTo("login") { inclusive = true }
                                    }
                                }.onFailure {
                                    errorMessage = it.message ?: "Sign in failed"
                                    isLoading = false
                                }
                            }
                        }
                    })
                }
            )

            if (isSignUp) {
                Spacer(modifier = Modifier.height(12.dp))
                AuthTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; errorMessage = "" },
                    placeholder = "Confirm Password",
                    icon = Icons.Default.Lock,
                    isPassword = true,
                    passwordVisible = passwordVisible,
                    onToggleVisibility = { passwordVisible = !passwordVisible },
                    modifier = Modifier.focusRequester(confirmPasswordFocus),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { })
                )
            }

            if (needsConfirmation) {
                Spacer(modifier = Modifier.height(12.dp))
                AuthTextField(
                    value = confirmationCode,
                    onValueChange = { confirmationCode = it; errorMessage = "" },
                    placeholder = "Confirmation Code",
                    icon = Icons.Default.Email,
                    modifier = Modifier.focusRequester(confirmationCodeFocus),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { })
                )
            }

            if (errorMessage.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = errorMessage, color = Color(0xFFFF5555), fontSize = 14.sp)
            }
            if (infoMessage.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = infoMessage, color = Color(0xFF4CAF50), fontSize = 14.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Stay logged in checkbox (only for sign in)
            if (!isSignUp && !needsConfirmation) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = stayLoggedIn,
                        onCheckedChange = { stayLoggedIn = it },
                        colors = androidx.compose.material.CheckboxDefaults.colors(
                            checkedColor = Orange,
                            uncheckedColor = Color.Gray
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Stay logged in",
                        color = Color.White,
                        fontSize = 14.sp
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Primary Action Button
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clickable(
                        enabled = !isLoading && canSubmit
                    ) {
                        isLoading = true
                        errorMessage = ""
                        infoMessage = ""
                        scope.launch {
                            when {
                                needsConfirmation -> {
                                    val result = AccountManager.confirmSignUp(email, confirmationCode)
                                    result.onSuccess {
                                        infoMessage = "Account confirmed! Please sign in."
                                        needsConfirmation = false
                                        isSignUp = false
                                    }.onFailure {
                                        errorMessage = it.message ?: "Confirmation failed"
                                    }
                                    isLoading = false
                                }
                                isSignUp -> {
                                    val result = AccountManager.signUp(context, email, password, email)
                                    result.onSuccess { signUpResult ->
                                        if (signUpResult.userConfirmed) {
                                            infoMessage = "Account created! Signing you in..."
                                            // Auto sign in after confirmed sign up
                                            val loginResult = AccountManager.login(context, email, password)
                                            loginResult.onSuccess {
                                                navController.navigate("home") {
                                                    popUpTo("login") { inclusive = true }
                                                }
                                            }.onFailure {
                                                errorMessage = it.message ?: "Auto sign in failed"
                                                isLoading = false
                                            }
                                        } else {
                                            infoMessage = "Check your email for confirmation code"
                                            needsConfirmation = true
                                            isLoading = false
                                        }
                                    }.onFailure {
                                        errorMessage = it.message ?: "Sign up failed"
                                        isLoading = false
                                    }
                                }
                                else -> {
                                    val result = AccountManager.login(context, email, password)
                                    result.onSuccess {
                                        navController.navigate("home") {
                                            popUpTo("login") { inclusive = true }
                                        }
                                    }.onFailure {
                                        errorMessage = it.message ?: "Sign in failed"
                                        isLoading = false
                                    }
                                }
                            }
                        }
                    },
                shape = RoundedCornerShape(16.dp),
                backgroundColor = if (canSubmit) Orange else DarkCard,
                elevation = if (canSubmit) 8.dp else 4.dp
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = when {
                                isLoading -> "Please wait..."
                                needsConfirmation -> "Confirm Account"
                                isSignUp -> "Sign Up"
                                else -> "Sign In"
                            },
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (!isLoading) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Toggle Sign In / Sign Up
            if (!needsConfirmation) {
                Text(
                    text = if (isSignUp) "Already have an account? Sign In" else "Don't have an account? Sign Up",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable {
                        isSignUp = !isSignUp
                        errorMessage = ""
                        infoMessage = ""
                    }
                )
            } else {
                Text(
                    text = "Back to Sign In",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.clickable {
                        needsConfirmation = false
                        isSignUp = false
                        errorMessage = ""
                        infoMessage = ""
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Need help button - chat with support (placeholder for future AWS chat integration)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        // TODO: Launch AWS-powered support chat
                        // Options: Amazon Connect Chat, API Gateway + Lambda + DynamoDB, or AppSync
                        infoMessage = "Support chat coming soon!"
                    }
                    .padding(12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_chat),
                    contentDescription = "Support Chat",
                    tint = Orange,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Need help?",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onToggleVisibility: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        backgroundColor = DarkCard,
        elevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = placeholder,
                tint = Orange,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            TextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = { Text(placeholder, color = Color.Gray) },
                visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
                colors = TextFieldDefaults.textFieldColors(
                    backgroundColor = Color.Transparent,
                    textColor = Color.White,
                    placeholderColor = Color.Gray,
                    cursorColor = Orange,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                singleLine = true,
                keyboardOptions = keyboardOptions,
                keyboardActions = keyboardActions,
                modifier = Modifier.weight(1f).then(modifier),
                trailingIcon = if (isPassword && onToggleVisibility != null) {
                    {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            tint = Color.Gray,
                            modifier = Modifier.clickable { onToggleVisibility() }
                        )
                    }
                } else null
            )
        }
    }
}
