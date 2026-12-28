package app.mirth.browser.util

import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object NetworkUtil {

    suspend fun fetchStories(): List<String> {
        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null

            try {
                val url = URL("https://api.actuallyrelevant.news/api/stories")

                connection = url.openConnection() as HttpURLConnection
                connection.requestMethod = "GET"
                connection.connectTimeout = 15000
                connection.readTimeout = 15000
                connection.setRequestProperty(
                    "Accept",
                    "application/json"
                )

                if (connection.responseCode == HttpURLConnection.HTTP_OK) {

                    val response = connection.inputStream
                        .bufferedReader()
                        .use { it.readText() }
                        .trim()

                    when {
                        response.startsWith("[") -> {
                            val array = JSONArray(response)

                            (0 until array.length()).mapNotNull { i ->
                                val item = array.opt(i)

                                when (item) {
                                    is String -> item
                                    is JSONObject -> item.optString("title")
                                        .takeIf { it.isNotBlank() }
                                    else -> null
                                }
                            }
                        }

                        response.startsWith("{") -> {
                            val json = JSONObject(response)
                            val array = json.optJSONArray("stories")
                                ?: json.optJSONArray("data")

                            if (array != null) {
                                (0 until array.length()).mapNotNull { i ->
                                    val item = array.opt(i)

                                    when (item) {
                                        is String -> item
                                        is JSONObject -> item.optString("title")
                                            .takeIf { it.isNotBlank() }
                                        else -> null
                                    }
                                }
                            } else {
                                emptyList()
                            }
                        }

                        else -> emptyList()
                    }

                } else {
                    emptyList()
                }

            } catch (e: Exception) {
                emptyList()
            } finally {
                connection?.disconnect()
            }
        }
    }
}