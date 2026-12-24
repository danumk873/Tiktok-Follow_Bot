package com.danu.ttfollow.api

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.POST
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface TikTokApi {
    @FormUrlEncoded
    @POST("aweme/v1/commit/follow/user/")
    suspend fun follow(
        @Query("aid") aid: String = "1233",
        @Query("device_id") deviceId: String,
        @Query("iid") iid: String,
        @Query("X-Bogus") xBogus: String,
        @Query("X-Gnarly") xGnarly: String,
        @Query("msToken") msToken: String,
        @Query("device_platform") platform: String = "android",
        @Query("os") os: String = "android",
        @Query("version_code") versionCode: String = "350804",
        @Field("user_id") userId: String,
        @Field("sec_user_id") secUserId: String,
        @Field("type") type: Int = 1,
        @Field("from") from: Int = 0,
        @Field("from_pre") fromPre: Int = 0,
        @Field("aweme_id") awemeId: String = ""
    ): FollowResponse
}

data class FollowResponse(
    val status_code: Int = -1,
    val status_msg: String = "",
    val follow_status: Int = -1
)

object ApiClient {
    fun create(): TikTokApi {
        val client = OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl("https://api16-normal-c-useast1a.tiktokv.com/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TikTokApi::class.java)
    }
}
