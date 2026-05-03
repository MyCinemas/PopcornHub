package com.popcornhub.app.data.aws

import com.popcornhub.app.BuildConfig
import aws.sdk.kotlin.services.dynamodb.DynamoDbClient
import aws.sdk.kotlin.runtime.auth.credentials.StaticCredentialsProvider

object AwsConfig {

    val isConfigured: Boolean
        get() = BuildConfig.AWS_ACCESS_KEY_ID.isNotBlank() && BuildConfig.AWS_SECRET_ACCESS_KEY.isNotBlank()

    fun createDynamoDbClient(): DynamoDbClient? {
        if (!isConfigured) return null
        return DynamoDbClient {
            region = BuildConfig.AWS_REGION
            credentialsProvider = StaticCredentialsProvider {
                accessKeyId = BuildConfig.AWS_ACCESS_KEY_ID
                secretAccessKey = BuildConfig.AWS_SECRET_ACCESS_KEY
            }
        }
    }

    val tableName: String
        get() = BuildConfig.AWS_DYNAMODB_TABLE
}
