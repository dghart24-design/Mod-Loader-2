package com.modloader.engine.companion

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CurrentGameManifestTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun manifest(
        gameId: String = "oblivion",
        stagingRootPath: String = ""
    ) = CurrentGameManifest(
        gameId = gameId,
        gameDisplayName = "Oblivion",
        gameRootPath = "/games/Oblivion",
        dataPath = "/games/Oblivion/Data",
        portPath = "/games/Oblivion/port",
        pluginsFolderPath = "/games/Oblivion/port/save/AppData/Local/Oblivion",
        updatedAtMillis = 1234L,
        stagingRootPath = stagingRootPath
    )

    @Test
    fun `serialises the documented schema`() {
        val json = JSONObject(manifest().toJson())

        assertEquals(1, json.getInt("schemaVersion"))
        assertEquals("com.modloader", json.getString("loaderPackage"))
        assertEquals("oblivion", json.getString("gameId"))
        assertEquals("Oblivion", json.getString("gameDisplayName"))
        assertEquals("/games/Oblivion", json.getString("gameRootPath"))
        assertEquals(
            "/games/Oblivion/port/save/AppData/Local/Oblivion",
            json.getString("pluginsFolderPath")
        )
    }

    @Test
    fun `writes the manifest to shared storage`() {
        val sharedRoot = temporaryFolder.newFolder("storage")

        assertTrue(CurrentGameManifest.write(sharedRoot, manifest()))

        val file = CurrentGameManifest.sharedFile(sharedRoot)
        assertTrue(file.isFile)
        assertEquals(".modloader2", CurrentGameManifest.SHARED_DIRECTORY_NAME)
        assertEquals(
            java.io.File(sharedRoot, ".modloader2/current-game.json"),
            file
        )
        assertEquals("oblivion", JSONObject(file.readText()).getString("gameId"))
        // The temporary file must not be left behind.
        assertEquals(false, file.resolveSibling("current-game.json.tmp").exists())
    }

    @Test
    fun `publishes the staging folder and keeps it empty when unset`() {
        assertEquals("", JSONObject(manifest().toJson()).getString("stagingRootPath"))
        assertEquals(
            "/storage/emulated/0/ML2",
            JSONObject(manifest(stagingRootPath = "/storage/emulated/0/ML2").toJson())
                .getString("stagingRootPath")
        )
    }

    @Test
    fun `signature changes when the staging folder changes`() {
        assertTrue(
            manifest().signature() !=
                manifest(stagingRootPath = "/storage/emulated/0/ML2").signature()
        )
    }

    @Test
    fun `signature changes only when game or folder changes`() {
        assertEquals(manifest("oblivion").signature(), manifest("oblivion").signature())
        assertTrue(manifest("oblivion").signature() != manifest("skyrim_le").signature())
    }
}
