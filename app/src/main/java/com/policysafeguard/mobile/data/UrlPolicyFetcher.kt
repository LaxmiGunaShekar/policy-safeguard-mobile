package com.policysafeguard.mobile.data

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class FetchedPolicy(val text: String, val title: String, val finalUrl: String)

object UrlPolicyFetcher {
    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun fetch(rawUrl: String): Result<FetchedPolicy> = withContext(Dispatchers.IO) {
        runCatching {
            val normalized = rawUrl.trim().let {
                if (it.startsWith("http://", true) || it.startsWith("https://", true)) it else "https://$it"
            }
            val request = Request.Builder()
                .url(normalized)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0 Mobile Safari/537.36"
                )
                .build()

            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("HTTP ${resp.code}: could not fetch URL")
                }
                val html = resp.body?.string().orEmpty()
                if (html.isBlank()) error("Empty response from server")

                val titleMatch = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                    .find(html)
                val host = runCatching { Uri.parse(resp.request.url.toString()).host }.getOrNull().orEmpty()
                val title = decodeEntities(titleMatch?.groupValues?.get(1).orEmpty()).trim()
                    .ifBlank { host.ifBlank { "Fetched Policy" } }

                val text = htmlToPlainText(html)
                if (text.length < 40) {
                    error("Could not extract readable text (site may require JavaScript). Try opening it in Chrome and using the Floating Pill or Screenshot OCR.")
                }
                FetchedPolicy(text = text.take(50_000), title = title.take(80), finalUrl = resp.request.url.toString())
            }
        }
    }

    private fun htmlToPlainText(html: String): String {
        var s = html
        // Remove non-content blocks
        val stripTags = listOf("script", "style", "noscript", "svg", "nav", "header", "footer", "aside", "button", "form", "select")
        for (tag in stripTags) {
            s = s.replace(
                Regex("""<$tag\b[^>]*>.*?</$tag>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)),
                " "
            )
        }
        // Preserve basic sentence separation across block tags
        s = s.replace(Regex("""</?(?:p|div|li|br|h[1-6]|tr|section|article)\b[^>]*>""", RegexOption.IGNORE_CASE), "\n")
        s = s.replace(Regex("""<[^>]+>"""), " ")
        s = decodeEntities(s)
        return s.replace(Regex("""[ \t]+"""), " ")
            .replace(Regex("""\n\s*\n+"""), "\n")
            .trim()
    }

    private fun decodeEntities(input: String): String = input
        .replace("&nbsp;", " ")
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace(Regex("""&#(\d+);""")) { m ->
            m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: " "
        }
}
