package com.iptvapp.data.repository

import com.iptvapp.data.api.SessionManager
import com.iptvapp.data.api.XtreamApiService
import com.iptvapp.data.models.*
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

sealed class Result<out T> {
    data class Success<T>(val data: T) : Result<T>()
    data class Error(val message: String) : Result<Nothing>()
    object Loading : Result<Nothing>()
}

@Singleton
class IPTVRepository @Inject constructor(
    private val apiService: XtreamApiService,
    private val sessionManager: SessionManager
) {
    private val serverUrl = "http://streamsv.com:8080"

    suspend fun authenticate(username: String, password: String): Result<AuthResponse> {
        return try {
            val response = apiService.authenticate(username, password)
            if (response.isSuccessful && response.body() != null) {
                val auth = response.body()!!
                if (auth.userInfo?.status == "Active") {
                    sessionManager.saveCredentials(username, password)
                    Result.Success(auth)
                } else {
                    Result.Error("Invalid credentials or inactive account")
                }
            } else {
                Result.Error("Authentication failed: ${response.code()}")
            }
        } catch (e: Exception) {
            Result.Error("Connection error: ${e.message}")
        }
    }

    suspend fun getLiveCategories(): Result<List<Category>> {
        val (user, pass) = getCredentials() ?: return Result.Error("Not authenticated")
        return try {
            val response = apiService.getLiveCategories(user, pass)
            if (response.isSuccessful) Result.Success(response.body() ?: emptyList())
            else Result.Error("Failed: ${response.code()}")
        } catch (e: Exception) {
            Result.Error(e.message ?: "Unknown error")
        }
    }

    suspend fun getLiveStreams(categoryId: String? = null): Result<List<LiveStream>> {
        val (user, pass) = getCredentials() ?: return Result.Error("Not authenticated")
        return try {
            val response = apiService.getLiveStreams(user, pass, categoryId = categoryId)
            if (response.isSuccessful) Result.Success(response.body() ?: emptyList())
            else Result.Error("Failed: ${response.code()}")
        } catch (e: Exception) {
            Result.Error(e.message ?: "Unknown error")
        }
    }

    suspend fun getVodCategories(): Result<List<Category>> {
        val (user, pass) = getCredentials() ?: return Result.Error("Not authenticated")
        return try {
            val response = apiService.getVodCategories(user, pass)
            if (response.isSuccessful) Result.Success(response.body() ?: emptyList())
            else Result.Error("Failed: ${response.code()}")
        } catch (e: Exception) {
            Result.Error(e.message ?: "Unknown error")
        }
    }

    suspend fun getVodStreams(categoryId: String? = null): Result<List<VodStream>> {
        val (user, pass) = getCredentials() ?: return Result.Error("Not authenticated")
        return try {
            val response = apiService.getVodStreams(user, pass, categoryId = categoryId)
            if (response.isSuccessful) Result.Success(response.body() ?: emptyList())
            else Result.Error("Failed: ${response.code()}")
        } catch (e: Exception) {
            Result.Error(e.message ?: "Unknown error")
        }
    }

    suspend fun getVodInfo(vodId: String): Result<VodInfo> {
        val (user, pass) = getCredentials() ?: return Result.Error("Not authenticated")
        return try {
            val response = apiService.getVodInfo(user, pass, vodId = vodId)
            if (response.isSuccessful && response.body() != null)
                Result.Success(response.body()!!)
            else Result.Error("Failed: ${response.code()}")
        } catch (e: Exception) {
            Result.Error(e.message ?: "Unknown error")
        }
    }

    suspend fun getSeriesCategories(): Result<List<Category>> {
        val (user, pass) = getCredentials() ?: return Result.Error("Not authenticated")
        return try {
            val response = apiService.getSeriesCategories(user, pass)
            if (response.isSuccessful) Result.Success(response.body() ?: emptyList())
            else Result.Error("Failed: ${response.code()}")
        } catch (e: Exception) {
            Result.Error(e.message ?: "Unknown error")
        }
    }

    suspend fun getSeries(categoryId: String? = null): Result<List<SeriesItem>> {
        val (user, pass) = getCredentials() ?: return Result.Error("Not authenticated")
        return try {
            val response = apiService.getSeries(user, pass, categoryId = categoryId)
            if (response.isSuccessful) Result.Success(response.body() ?: emptyList())
            else Result.Error("Failed: ${response.code()}")
        } catch (e: Exception) {
            Result.Error(e.message ?: "Unknown error")
        }
    }

    suspend fun getSeriesInfo(seriesId: String): Result<SeriesInfo> {
        val (user, pass) = getCredentials() ?: return Result.Error("Not authenticated")
        return try {
            val response = apiService.getSeriesInfo(user, pass, seriesId = seriesId)
            if (response.isSuccessful && response.body() != null)
                Result.Success(response.body()!!)
            else Result.Error("Failed: ${response.code()}")
        } catch (e: Exception) {
            Result.Error(e.message ?: "Unknown error")
        }
    }

    fun buildLiveStreamUrl(streamId: Int): String {
        val creds = sessionManager.username.toString()
        return "$serverUrl/live/${getCredentialsSync()?.first}/${getCredentialsSync()?.second}/$streamId.m3u8"
    }

    fun buildVodStreamUrl(streamId: Int, containerExtension: String): String {
        return "$serverUrl/movie/${getCredentialsSync()?.first}/${getCredentialsSync()?.second}/$streamId.$containerExtension"
    }

    fun buildSeriesEpisodeUrl(episodeId: String, containerExtension: String): String {
        return "$serverUrl/series/${getCredentialsSync()?.first}/${getCredentialsSync()?.second}/$episodeId.$containerExtension"
    }

    fun buildStreamUrl(username: String, password: String, streamId: Int, extension: String = "m3u8"): String {
        return "$serverUrl/live/$username/$password/$streamId.$extension"
    }

    fun buildMovieUrl(username: String, password: String, streamId: Int, extension: String): String {
        return "$serverUrl/movie/$username/$password/$streamId.$extension"
    }

    fun buildEpisodeUrl(username: String, password: String, episodeId: String, extension: String): String {
        return "$serverUrl/series/$username/$password/$episodeId.$extension"
    }

    private suspend fun getCredentials(): Pair<String, String>? {
        val username = sessionManager.username.first() ?: return null
        val password = sessionManager.password.first() ?: return null
        return Pair(username, password)
    }

    private fun getCredentialsSync(): Pair<String, String>? = null
}
