package com.widgethub.app.ui

import android.content.Context

/**
 * Wallpapers gallery — file contract (v1.2, categories added v1.4).
 *
 * The 33 wallpaper JPGs live in the app bundle at:
 *     app/src/main/assets/wallpapers/
 * They are copied there from:
 *     ~/workspace/widgethub/wallpapers/ (01_peach_mint_sky.jpg … 33_minimal_3d_geometric.jpg)
 *
 * The gallery reads them AT RUNTIME with AssetManager.list("wallpapers")
 * (see listWallpapers below) — NO code change is needed when the files
 * arrive, are replaced, or more are added. If the folder is empty or
 * missing (e.g. before the files are copied in), the gallery shows an
 * honest empty state instead of crashing or showing fake images.
 *
 * Categories (v1.4): each file's leading number decides its category,
 * so a file can never be dropped from the gallery by a typo — anything
 * without a recognised number lands in MORE and still shows up.
 *     01–05  Pastel          (peach mint, lavender, sunset peach …)
 *     06–10  Dark            (midnight aurora, neon city, marble …)
 *     11–15  Light Creative  (line art, floral, geometric pastel …)
 *     16–20  Vibrant         (tropical palm, cosmic nebula, cherry …)
 *     21–25  Cars            (sports car sunset, vintage, supercar …)
 *     26–30  Nature          (mountain lake, forest fog, beach …)
 *     31–33  3D Premium      (glass ribbons, aurora mesh, 3D geometric)
 */
object WallpaperCatalog {

    const val ASSET_DIR = "wallpapers"

    /** One gallery category. `range` is the inclusive file-number range
     *  that belongs to it; null (MORE) is the catch-all for files whose
     *  leading number is missing or outside every range. */
    enum class WallpaperCategory(
        val title: String,
        val subtitle: String,
        val range: IntRange?,
    ) {
        PASTEL("Pastel", "Soft bokeh pastels", 1..5),
        DARK("Dark", "Night, neon & marble", 6..10),
        LIGHT_CREATIVE("Light Creative", "Minimal, floral & line art", 11..15),
        VIBRANT("Vibrant", "Bold colour & nature pops", 16..20),
        CARS("Cars", "Supercars & road trips", 21..25),
        NATURE("Nature", "Mountains, forests & sea", 26..30),
        PREMIUM_3D("3D Premium", "Glass, mesh & 3D depth", 31..33),
        MORE("More", "Everything else", null),
    }

    /** All categories in gallery order (MORE last). */
    val categories: List<WallpaperCategory> = WallpaperCategory.values().toList()

    /** Which category a file belongs to, from its leading number
     *  ("01_peach_mint_sky.jpg" -> PASTEL). Unnumbered or out-of-range
     *  files go to MORE — never dropped. */
    fun categoryOf(filename: String): WallpaperCategory {
        val number = filename.substringBefore('_').toIntOrNull()
            ?: filename.substringBefore('.').toIntOrNull()
        if (number != null) {
            WallpaperCategory.values()
                .firstOrNull { it.range?.contains(number) == true }
                ?.let { return it }
        }
        return WallpaperCategory.MORE
    }

    /** Wallpapers grouped by category, in gallery order, skipping empty
     *  categories. Empty list when the folder is missing or has no
     *  files yet — callers show the empty state. */
    fun groupedWallpapers(context: Context): List<Pair<WallpaperCategory, List<String>>> {
        val files = listWallpapers(context)
        if (files.isEmpty()) return emptyList()
        return WallpaperCategory.values()
            .map { category -> category to files.filter { categoryOf(it) == category } }
            .filter { it.second.isNotEmpty() }
    }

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
