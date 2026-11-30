package com.samiy.financemanager.data.remote

import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface GasApiService {
    @GET("exec")
    suspend fun getAction(
        @Query("action") action: String,
        @Query("_t") timestamp: Long = System.currentTimeMillis(),
        @Query("_nonce") nonce: String = java.util.UUID.randomUUID().toString().substring(0, 8)
    ): Response<ResponseBody>

    @POST("exec")
    suspend fun postAction(
        @Body body: RequestBody,
        @Query("_t") timestamp: Long = System.currentTimeMillis()
    ): Response<ResponseBody>
}
