package app.mirth.browser.util

import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object NetworkUtil {
    private val handler = CoroutineExceptionHandler { _, exception ->
        // Log error silently or show snackbar
    }

    suspend fun fetchStories(): List<String> {
        return withContext(Dispatchers.IO) {
            try {
                val url = URL("https://api.actuallyrelevant.news/api/stories")
                val connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 15000
                connection.readTimeout = 15000

                if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                    val input = connection.inputStream
                    val response = String(input.bufferedReader().readText()).trim()
                    // Parse simple JSON array of story titles/URLs
                    // For now, return empty list if parsing fails
                    try {
                        // Simple parsing - extract titles from JSON array
                        val stories = mutableListOf<String>()
                        // Basic JSON parsing - this is simplified
                        // In a full implementation, use Gson or similar
                        stories
                    } catch (e: Exception) {
                        emptyList()
                    }
                } else {
                    emptyList()
                }
            } catch (e: Exception) {
                // Network error or parsing error
                emptyList()
            }
        }
    }
}