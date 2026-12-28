package com.akifacar.catchthefish.content

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONArray

/** One problem of the book. [figure] is the asset id of a verified figure, or null when none is bundled. */
data class Problem(val id: String, val chapter: Int, val body: String, val answer: String, val figure: String?) {
    /** First sentence, shortened for list cards. */
    val snippet: String get() {
        val one = body.replace('\n', ' ').trim()
        return if (one.length <= 70) one else one.take(67).trimEnd() + "..."
    }
}

object ProblemBank {
    private var cache: List<Problem>? = null

    fun load(context: Context): List<Problem> = cache ?: run {
        val text = context.assets.open("problems.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(text)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val id = o.getString("id")
            Problem(
                id = id,
                chapter = id.substringBefore('.').toInt(),
                body = o.getString("body"),
                answer = o.optString("answer"),
                figure = if (o.isNull("figure")) null else o.getString("figure"),
            )
        }.also { cache = it }
    }

    fun forChapter(context: Context, chapter: Int) = load(context).filter { it.chapter == chapter }

    fun figure(context: Context, p: Problem): Bitmap? = p.figure?.let {
        try { context.assets.open("figures/$it.png").use(BitmapFactory::decodeStream) } catch (_: Throwable) { null }
    }
}
