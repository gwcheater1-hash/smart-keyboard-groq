package com.smartkeyboard.groq.ai

import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Streaming
import java.util.concurrent.TimeUnit

private const val BASE_URL = "https://api.groq.com/openai/v1/"

interface GroqService {

    @POST("chat/completions")
    @Streaming
    suspend fun streamChat(
        @Header("Authorization") authorization: String,
        @Body request: ChatRequest
    ): ResponseBody

    @POST("chat/completions")
    suspend fun chat(
        @Header("Authorization") authorization: String,
        @Body request: ChatRequest
    ): SimpleChatResponse

    @GET("models")
    suspend fun models(@Header("Authorization") authorization: String): ModelList
}

object GroqApiClient {

    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttp)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val service: GroqService = retrofit.create(GroqService::class.java)

    fun authorization(apiKey: String): String = "Bearer $apiKey"
}
