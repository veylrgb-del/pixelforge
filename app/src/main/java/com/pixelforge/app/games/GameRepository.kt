package com.pixelforge.app.games

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import org.json.JSONArray
import org.json.JSONObject

object GameRepository {

    const val PROFILE_DEFAULT = "BALANCED"
    val PROFILES = listOf("POTATO", "MINECRAFT", "EXTREME_FPS", "BALANCED", "CUSTOM")

    private const val PREFS = "pixelforge_games"
    private const val KEY = "games"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadAll(ctx: Context): List<GameEntry> {
        val arr = JSONArray(prefs(ctx).getString(KEY, "[]") ?: "[]")
        val list = ArrayList<GameEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                GameEntry(
                    packageName = o.getString("pkg"),
                    label = o.getString("label"),
                    manual = o.optBoolean("manual", false),
                    favorite = o.optBoolean("favorite", false),
                    profile = o.optString("profile", PROFILE_DEFAULT)
                )
            )
        }
        return list.sortedWith(compareByDescending<GameEntry> { it.favorite }.thenBy { it.label.lowercase() })
    }

    private fun saveAll(ctx: Context, list: List<GameEntry>) {
        val arr = JSONArray()
        list.forEach { g ->
            arr.put(
                JSONObject()
                    .put("pkg", g.packageName)
                    .put("label", g.label)
                    .put("manual", g.manual)
                    .put("favorite", g.favorite)
                    .put("profile", g.profile)
            )
        }
        prefs(ctx).edit().putString(KEY, arr.toString()).apply()
    }

    fun add(ctx: Context, pkg: String, label: String, manual: Boolean): Boolean {
        val list = loadAll(ctx).toMutableList()
        if (list.any { it.packageName == pkg }) return false
        list.add(GameEntry(pkg, label, manual, false, PROFILE_DEFAULT))
        saveAll(ctx, list)
        return true
    }

    fun update(ctx: Context, pkg: String, transform: (GameEntry) -> GameEntry) {
        val list = loadAll(ctx).map { if (it.packageName == pkg) transform(it) else it }
        saveAll(ctx, list)
    }

    fun remove(ctx: Context, pkg: String) {
        saveAll(ctx, loadAll(ctx).filter { it.packageName != pkg })
    }

    fun labelOf(ctx: Context, pkg: String): String? = try {
        val pm = ctx.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (e: PackageManager.NameNotFoundException) {
        null
    }

    fun installedLaunchable(ctx: Context): List<Pair<String, String>> {
        val pm = ctx.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .filter { it.first != ctx.packageName }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
    }

    fun launch(ctx: Context, pkg: String): Boolean {
        val intent = ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(intent)
        return true
    }
}
