package com.popcornhub.app.auth

import android.content.Context
import com.popcornhub.app.data.aws.CognitoAuthService

object AccountManager {

    data class Account(
        val username: String,
        val accountType: AccountType
    )

    enum class AccountType {
        BASIC,
        PREMIUM
    }

    suspend fun login(context: Context, username: String, password: String): Result<Account> {
        val result = CognitoAuthService.signIn(context, username, password)
        return result.map {
            val type = try {
                AccountType.valueOf(CognitoAuthService.getAccountType(context))
            } catch (_: IllegalArgumentException) {
                AccountType.BASIC
            }
            Account(it.username, type)
        }
    }

    suspend fun signUp(context: Context, username: String, password: String, email: String): Result<CognitoAuthService.SignUpResult> {
        return CognitoAuthService.signUp(context, username, password, email)
    }

    suspend fun confirmSignUp(username: String, code: String): Result<Unit> {
        return CognitoAuthService.confirmSignUp(username, code)
    }

    suspend fun logout(context: Context) {
        CognitoAuthService.signOut(context)
    }

    fun isLoggedIn(context: Context): Boolean {
        return CognitoAuthService.isLoggedIn(context)
    }

    fun getCurrentAccount(context: Context): Account? {
        if (!isLoggedIn(context)) return null
        val username = CognitoAuthService.getCurrentUsername(context) ?: return null
        val type = try {
            AccountType.valueOf(CognitoAuthService.getAccountType(context))
        } catch (e: IllegalArgumentException) {
            AccountType.BASIC
        }
        return Account(username, type)
    }
}

