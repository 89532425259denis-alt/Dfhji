package com.example.data

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

interface SupabaseApi {
    @GET("rest/v1/{table}")
    suspend fun getValue(
        @Path("table") table: String,
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Query("key") keyQuery: String,
        @Query("select") select: String = "value"
    ): List<Map<String, Any>>

    @POST("rest/v1/{table}")
    suspend fun upsertValue(
        @Path("table") table: String,
        @Header("apikey") apiKey: String,
        @Header("Authorization") authHeader: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=representation",
        @Body body: Map<String, Any>
    ): List<Map<String, Any>>
}

object SupabaseClient {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    fun getMoshi(): Moshi = moshi

    fun createApi(baseUrl: String): SupabaseApi? {
        if (baseUrl.isBlank()) return null
        val validatedUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
        
        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()

        return try {
            Retrofit.Builder()
                .baseUrl(validatedUrl)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(SupabaseApi::class.java)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
