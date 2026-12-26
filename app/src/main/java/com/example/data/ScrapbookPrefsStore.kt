package com.example.data

import android.content.SharedPreferences

/**
 * Per-child, per-scene storage for Papan Stiker (Scrapbook) placements.
 *
 * Previously all scenes shared one key (`scrapbook_items_<cloudKey>`), so stickers placed in
 * Sawah remained visible on Pantai. This store isolates each scene under
 * `scrapbook_items_<cloudKey>_<sceneId>` and migrates legacy single-board data once into
 * the child's active scene so existing stickers are never lost.
 */
object ScrapbookPrefsStore {
    const val DEFAULT_SCENE_ID = "kebun"

    private fun scenePrefKey(cloudKey: Long): String = "scrapbook_scene_$cloudKey"
    private fun legacyItemsPrefKey(cloudKey: Long): String = "scrapbook_items_$cloudKey"
    private fun sceneItemsPrefKey(cloudKey: Long, sceneId: String): String =
        "scrapbook_items_${cloudKey}_${sceneId.ifBlank { DEFAULT_SCENE_ID }}"

    fun activeSceneFor(prefs: SharedPreferences, cloudKey: Long): String =
        prefs.getString(scenePrefKey(cloudKey), DEFAULT_SCENE_ID).orEmpty().ifBlank { DEFAULT_SCENE_ID }

    fun setActiveScene(prefs: SharedPreferences, cloudKey: Long, sceneId: String) {
        val cleanScene = sceneId.ifBlank { DEFAULT_SCENE_ID }
        prefs.edit().putString(scenePrefKey(cloudKey), cleanScene).apply()
    }

    fun placementsFor(
        prefs: SharedPreferences,
        cloudKey: Long,
        sceneId: String
    ): List<ScrapbookPlacement> {
        val cleanScene = sceneId.ifBlank { DEFAULT_SCENE_ID }
        val key = sceneItemsPrefKey(cloudKey, cleanScene)
        val existing = prefs.getString(key, null)
        if (existing != null) {
            return ScrapbookCatalog.decodePlacements(existing)
        }
        // Migrate legacy single-board stickers once into the child's last active scene.
        val legacyKey = legacyItemsPrefKey(cloudKey)
        val legacyJson = prefs.getString(legacyKey, null)
        val currentScene = activeSceneFor(prefs, cloudKey)
        if (legacyJson != null && cleanScene == currentScene) {
            prefs.edit()
                .putString(key, legacyJson)
                .remove(legacyKey)
                .apply()
            return ScrapbookCatalog.decodePlacements(legacyJson)
        }
        return emptyList()
    }

    fun savePlacements(
        prefs: SharedPreferences,
        cloudKey: Long,
        sceneId: String,
        placements: List<ScrapbookPlacement>
    ) {
        val cleanScene = sceneId.ifBlank { DEFAULT_SCENE_ID }
        prefs.edit()
            .putString(sceneItemsPrefKey(cloudKey, cleanScene), ScrapbookCatalog.encodePlacements(placements))
            .remove(legacyItemsPrefKey(cloudKey))
            .apply()
    }
}
