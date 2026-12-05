package com.widgethub.app.ui

import android.content.Context

/**
 * Wallpapers gallery — file contract (v1.2).
 *
 * The 30 wallpaper JPGs live in the app bundle at:
 *     app/src/main/assets/wallpapers/
 * They are copied there from:
 *     ~/workspace/widgethub/wallpapers/*.jpg
 *     01_peach_mint_sky.jpg … 20_northern_lights_green.jpg
 *
 * The gallery reads them AT RUNTIME with AssetManager.list("wallpapers")
 * (see listWallpapers below) — NO code change is needed when the files
 * arrive, are replaced, or more are added. If the folder is empty or
 * missing (e.g. before the files are copied in), the gallery shows an
 * honest empty state instead of crashing or showing fake images.
 */
object WallpaperCatalog {

    const val ASSET_DIR = "wallpapers"

    /** Filenames in the assets folder, sorted. Empty list when the folder
     *  is missing or has no files yet — callers show the empty state. */
    fun listWallpapers(context: Context): List<String> {
        return try {
            context.assets.list(ASSET_DIR)
                ?.filter { it.endsWith(".jpg", ignoreCase = true) || it.endsWith(".png", ignoreCase = true) }
                ?.sorted()
                ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** "01_peach_mint_sky.jpg" -> "Peach Mint Sky". */
    fun prettifyName(filename: String): String {
        val base = filename.substringBeforeLast('.')
        val withoutNumber = base.replace(Regex("^\\d+_"), "")
        return withoutNumber.split('_', '-', ' ')
            .filter { it.isNotEmpty() }
            .joinToString(" ") { word ->
                word.replaceFirstChar { it.titlecase() }
            }
    }
}
