package com.modloader.xtools.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Where MOD Loader 2 keeps things on shared storage: the mod folders it stages
 * the tools in, and the game folder it deploys to. Both can be overridden from
 * the advanced settings sheet; the profile state is the default.
 */
object ModRoots {

    val shared: File = File("/storage/emulated/0")
    val defaultModLoader: File = File(shared, "ModLoader2")

    /**
     * The folder holding MOD Loader 2's profiles and state: the one set in the
     * advanced settings, else the staging folder MOD Loader 2 published, else
     * the default name.
     */
    fun modLoader(context: Context): File =
        AppSettings.modLoaderRoot(context) ?: publishedStagingRoot() ?: defaultModLoader

    /** Every mod folder in every MOD Loader 2 profile. */
    fun mods(context: Context): List<File> {
        val profiles = File(modLoader(context), "profiles")
        if (!profiles.isDirectory) return emptyList()
        return profiles.listFiles().orEmpty()
            .filter { it.isDirectory }
            .flatMap { profile ->
                File(profile, "mods").listFiles().orEmpty().filter { it.isDirectory }.toList()
            }
    }

    /**
     * The game folder MOD Loader 2 deploys to, or the folder set in the
     * advanced settings. Detection reads the current-game manifest first, which
     * MOD Loader 2 publishes wherever its data folder is, then its profile state.
     */
    fun gameRoot(context: Context): File? {
        AppSettings.gameRoot(context)?.let { return it }
        publishedGameRoot()?.let { return it }

        val stateDir = File(modLoader(context), "state")
        val profiles = readProfiles(stateDir) ?: return null
        val activeId = readActiveProfileId(stateDir)

        val ordered = ArrayList<JSONObject>()
        if (!activeId.isNullOrEmpty()) {
            for (i in 0 until profiles.length()) {
                val entry = profiles.optJSONObject(i) ?: continue
                if (entry.optString("profileId") == activeId) ordered.add(entry)
            }
        }
        for (i in 0 until profiles.length()) profiles.optJSONObject(i)?.let { ordered.add(it) }

        for (entry in ordered) {
            val root = entry.optString("targetRootPath")
            if (root.isNotEmpty() && File(root).isDirectory) return File(root)

            val data = entry.optString("targetDataPath")
            if (data.isNotEmpty()) {
                val dataDir = File(data)
                if (dataDir.isDirectory) return dataDir.parentFile ?: dataDir
            }
        }
        return null
    }

    /** `.modloader2/current-game.json`, when MOD Loader 2 wrote a version this app understands. */
    private fun publishedManifest(): JSONObject? = runCatching {
        JSONObject(File(shared, ".modloader2/current-game.json").readText()).takeIf {
            it.optInt("schemaVersion") == 1 && it.optString("loaderPackage") == "com.modloader"
        }
    }.getOrNull()

    /** Game folder from the manifest, if it names Skyrim LE and still exists. */
    private fun publishedGameRoot(): File? {
        val json = publishedManifest() ?: return null
        if (json.optString("gameId") != "skyrim_le") return null
        return existingDir(json.optString("gameRootPath"))
    }

    /** MOD Loader 2's staging folder from the manifest, if it set one and it still exists. */
    private fun publishedStagingRoot(): File? =
        existingDir(publishedManifest()?.optString("stagingRootPath").orEmpty())

    private fun existingDir(path: String): File? =
        path.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.isDirectory }

    private fun readActiveProfileId(stateDir: File): String? {
        val file = File(stateDir, "app_setup.json")
        if (!file.isFile) return null
        return runCatching { JSONObject(file.readText()).optString("activeProfileId") }.getOrNull()
    }

    private fun readProfiles(stateDir: File): JSONArray? {
        val file = File(stateDir, "profiles.json")
        if (!file.isFile) return null
        return runCatching { JSONArray(file.readText()) }.getOrNull()
    }
}