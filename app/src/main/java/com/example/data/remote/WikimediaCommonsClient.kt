package com.example.data.remote

import android.text.Html
import android.util.Log
import com.example.data.model.LicensedImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

private const val TAG = "WikimediaCommons"

/**
 * Fetches openly licensed (Public Domain / Creative Commons) educational images from
 * Wikimedia Commons with author, license, and source page attribution. No API key required.
 */
class WikimediaCommonsClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "SaboortyTutorAndroid/1.0 (Educational App)")
                .build()
            chain.proceed(request)
        }
        .build(),
) {
    suspend fun searchImages(queries: List<String>, limitPerQuery: Int = 4): List<LicensedImage> =
        withContext(Dispatchers.IO) {
            val results = mutableListOf<LicensedImage>()
            val seenUrls = mutableSetOf<String>()

            for (rawQuery in queries.take(3)) {
                val query = rawQuery.trim()
                if (query.isBlank()) continue
                try {
                    val encoded = URLEncoder.encode("$query filetype:bitmap", "UTF-8")
                    val url = "https://commons.wikimedia.org/w/api.php" +
                        "?action=query&format=json&generator=search" +
                        "&gsrsearch=$encoded&gsrnamespace=6&gsrlimit=$limitPerQuery" +
                        "&prop=imageinfo&iiprop=url|extmetadata|mime&iiurlwidth=640"

                    val request = Request.Builder().url(url).get().build()
                    httpClient.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) return@use
                        val body = response.body?.string().orEmpty()
                        parseWikimediaJson(body).forEach { img ->
                            if (seenUrls.add(img.thumbnailUrl)) {
                                results.add(img)
                            }
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Wikimedia search failed for '$query': ${e.message}")
                }
            }
            results.take(8)
        }

    internal fun parseWikimediaJson(jsonText: String): List<LicensedImage> {
        if (jsonText.isBlank()) return emptyList()
        val root = JSONObject(jsonText)
        val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()
        val list = mutableListOf<LicensedImage>()

        val keys = pages.keys()
        while (keys.hasNext()) {
            val page = pages.optJSONObject(keys.next()) ?: continue
            val imageInfoArray = page.optJSONArray("imageinfo") ?: continue
            if (imageInfoArray.length() == 0) continue
            val info = imageInfoArray.optJSONObject(0) ?: continue

            val mime = info.optString("mime", "")
            if (!mime.startsWith("image/") || mime.contains("svg")) continue

            val thumb = info.optString("thumburl", info.optString("url", ""))
            val full = info.optString("url", thumb)
            if (thumb.isBlank()) continue

            val meta = info.optJSONObject("extmetadata")
            val license = meta?.optJSONObject("LicenseShortName")?.optString("value")
                ?.let(::stripHtml)
                ?.takeIf { it.isNotBlank() }
                ?: "Creative Commons / Public Domain"

            val author = meta?.optJSONObject("Artist")?.optString("value")
                ?.let(::stripHtml)
                ?.takeIf { it.isNotBlank() }
                ?.take(80)
                ?: "مساهم في ويكيميديا كومنز"

            val sourceUrl = info.optString("descriptionurl", full)
            val title = page.optString("title", "")
                .removePrefix("File:")
                .substringBeforeLast('.')
                .replace('_', ' ')
                .ifBlank { "صورة توضيحية تعليمية" }

            list.add(
                LicensedImage(
                    title = title,
                    thumbnailUrl = thumb,
                    fullUrl = full,
                    author = author,
                    license = license,
                    sourceUrl = sourceUrl,
                )
            )
        }
        return list
    }

    private fun stripHtml(raw: String): String =
        Html.fromHtml(raw, Html.FROM_HTML_MODE_COMPACT).toString().trim()
}
