package net.magnum.ui

import android.content.Context
import org.json.JSONObject

/** One lunar mansion as al-Buni's books give it: the mansion's own data from Shams al-Ma'arif, and what Usul 'Ilm al-Huruf says of its LETTER. See tools/gen_mansions_buni.py. */
data class BuniMansion(val n: Int, val name: String, val letter: String, val letterName: String, val value: Int, val sign: String, val nature: String, val quality: String, val works: String,
                       val incense: String, val angel: String, val page: String, val letterElement: String, val letterAngel: String, val letterQualities: String, val letterPage: String)

/** Reads assets/mansions_buni.json; a missing or damaged file gives an empty list (the screens then simply show no al-Buni layer). */
fun loadBuniMansions(ctx: Context): List<BuniMansion> = runCatching {
    val a = JSONObject(ctx.assets.open("mansions_buni.json").bufferedReader().use { it.readText() }).getJSONArray("mansions")
    List(a.length()) { a.getJSONObject(it).let { j -> BuniMansion(j.getInt("n"), j.getString("name"), j.getString("letter"), j.optString("letter_name"), j.getInt("value"), j.optString("sign"), j.optString("nature"),
        j.optString("quality"), j.optString("works"), j.optString("incense"), j.optString("angel"), j.optString("page"), j.optString("letter_element"), j.optString("letter_angel"), j.optString("letter_qualities"), j.optString("letter_page")) } }
}.getOrDefault(emptyList())
