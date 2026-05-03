package com.popcornhub.app.data.aws

import android.content.Context
import aws.sdk.kotlin.services.cognitoidentityprovider.CognitoIdentityProviderClient
import aws.sdk.kotlin.services.cognitoidentityprovider.model.AttributeType
import aws.sdk.kotlin.services.cognitoidentityprovider.model.AuthFlowType
import aws.sdk.kotlin.services.cognitoidentityprovider.model.ConfirmSignUpRequest
import aws.sdk.kotlin.services.cognitoidentityprovider.model.GlobalSignOutRequest
import aws.sdk.kotlin.services.cognitoidentityprovider.model.InitiateAuthRequest
import aws.sdk.kotlin.services.cognitoidentityprovider.model.NotAuthorizedException
import aws.sdk.kotlin.services.cognitoidentityprovider.model.SignUpRequest
import aws.sdk.kotlin.services.cognitoidentityprovider.model.UserNotConfirmedException
import aws.sdk.kotlin.services.cognitoidentityprovider.model.UserNotFoundException
import com.popcornhub.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object CognitoAuthService {

    private const val PREFS_NAME = "cognito_auth_prefs"
    private const val KEY_ACCESS_TOKEN = "access_token"
    private const val KEY_REFRESH_TOKEN = "refresh_token"
    private const val KEY_ID_TOKEN = "id_token"
    private const val KEY_USERNAME = "username"
    private const val KEY_ACCOUNT_TYPE = "account_type"

    // Fallback constants if BuildConfig is not populated
    private const val FALLBACK_USER_POOL_ID = "eu-west-2_dvo5kqOjy"
    private const val FALLBACK_CLIENT_ID = "4807dt5s1grm0fq33hc41tnhih"
    private const val FALLBACK_REGION = "eu-west-2"

    private val userPoolId: String
        get() = BuildConfig.COGNITO_USER_POOL_ID.takeIf { it.isNotBlank() } ?: FALLBACK_USER_POOL_ID

    private val clientId: String
        get() = BuildConfig.COGNITO_CLIENT_ID.takeIf { it.isNotBlank() } ?: FALLBACK_CLIENT_ID

    private val region: String
        get() = BuildConfig.COGNITO_REGION.takeIf { it.isNotBlank() } ?: FALLBACK_REGION

    private val isConfigured: Boolean
        get() = userPoolId.isNotBlank() && clientId.isNotBlank()

    private fun createClient(): CognitoIdentityProviderClient {
        return CognitoIdentityProviderClient {
            region = this@CognitoAuthService.region
        }
    }

    suspend fun signIn(context: Context, username: String, password: String): Result<SignInResult> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(Exception("Cognito is not configured"))
        try {
            createClient().use { client ->
                val response = client.initiateAuth(InitiateAuthRequest {
                    authFlow = AuthFlowType.UserPasswordAuth
                    clientId = this@CognitoAuthService.clientId
                    authParameters = mapOf(
                        "USERNAME" to username.lowercase().trim(),
                        "PASSWORD" to password
                    )
                })

                val authResult = response.authenticationResult
                    ?: return@withContext Result.failure(Exception("Authentication failed: no tokens returned"))

                storeTokens(
                    context,
                    accessToken = authResult.accessToken,
                    refreshToken = authResult.refreshToken,
                    idToken = authResult.idToken,
                    username = username.lowercase().trim()
                )

                Result.success(
                    SignInResult(
                        username = username.lowercase().trim(),
                        isNewUser = response.challengeName != null
                    )
                )
            }
        } catch (e: NotAuthorizedException) {
            Result.failure(Exception("Incorrect username or password"))
        } catch (e: UserNotConfirmedException) {
            Result.failure(Exception("Account not confirmed. Check your email for verification code."))
        } catch (e: UserNotFoundException) {
            Result.failure(Exception("User not found. Please sign up first."))
        } catch (e: Exception) {
            Result.failure(Exception("Sign in failed: ${e.message}"))
        }
    }

    suspend fun signUp(context: Context, username: String, password: String, email: String): Result<SignUpResult> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(Exception("Cognito is not configured"))
        try {
            createClient().use { client ->
                val response = client.signUp(SignUpRequest {
                    clientId = this@CognitoAuthService.clientId
                    this.username = username.lowercase().trim()
                    this.password = password
                    userAttributes = listOf(
                        AttributeType {
                            name = "email"
                            value = email.trim()
                        }
                    )
                })

                Result.success(
                    SignUpResult(
                        userConfirmed = response.userConfirmed == true,
                        userSub = response.userSub
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(Exception("Sign up failed: ${e.message}"))
        }
    }

    suspend fun confirmSignUp(username: String, code: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (!isConfigured) return@withContext Result.failure(Exception("Cognito is not configured"))
        try {
            createClient().use { client ->
                client.confirmSignUp(ConfirmSignUpRequest {
                    clientId = this@CognitoAuthService.clientId
                    this.username = username.lowercase().trim()
                    confirmationCode = code.trim()
                })
                Result.success(Unit)
            }
        } catch (e: Exception) {
            Result.failure(Exception("Confirmation failed: ${e.message}"))
        }
    }

    suspend fun signOut(context: Context): Result<Unit> = withContext(Dispatchers.IO) {
        val accessToken = getAccessToken(context)
        if (accessToken != null && isConfigured) {
            try {
                createClient().use { client ->
                    client.globalSignOut(GlobalSignOutRequest {
                        this.accessToken = accessToken
                    })
                }
            } catch (_: Exception) {
                // Ignore server-side errors, always clear local tokens
            }
        }
        clearTokens(context)
        Result.success(Unit)
    }

    fun isLoggedIn(context: Context): Boolean {
        return getAccessToken(context)?.isNotBlank() == true
    }

    fun getCurrentUsername(context: Context): String? {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_USERNAME, null)
    }

    fun getAccountType(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ACCOUNT_TYPE, "BASIC") ?: "BASIC"
    }

    fun setAccountType(context: Context, type: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_ACCOUNT_TYPE, type).apply()
    }

    private fun storeTokens(
        context: Context,
        accessToken: String?,
        refreshToken: String?,
        idToken: String?,
        username: String
    ) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().apply {
            putString(KEY_ACCESS_TOKEN, accessToken)
            putString(KEY_REFRESH_TOKEN, refreshToken)
            putString(KEY_ID_TOKEN, idToken)
            putString(KEY_USERNAME, username)
            apply()
        }
    }

    private fun clearTokens(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().apply {
            remove(KEY_ACCESS_TOKEN)
            remove(KEY_REFRESH_TOKEN)
            remove(KEY_ID_TOKEN)
            remove(KEY_USERNAME)
            apply()
        }
    }

    private fun getAccessToken(context: Context): String? {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ACCESS_TOKEN, null)
    }

    data class SignInResult(
        val username: String,
        val isNewUser: Boolean = false
    )

    data class SignUpResult(
        val userConfirmed: Boolean,
        val userSub: String? = null
    )
}
