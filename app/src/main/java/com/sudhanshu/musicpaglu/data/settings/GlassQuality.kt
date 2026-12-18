package com.sudhanshu.musicpaglu.data.settings

/**
 * Settings, Performance, "Glass quality": how sharp the picture behind the
 * glass is drawn, as a share of the screen's own resolution. The glass reads
 * that picture, saturates and bends it on every frame it changes, so half the
 * resolution is a quarter of the pixels to do that to.
 */
enum class GlassQuality(val resolution: Float) {
    LOW(0.5f),
    MEDIUM(0.75f),
    HIGH(1f),
    ;

    /**
     * The resolution for a glass that is made at [own]: this quality's, unless
     * the glass is drawn coarser than that already (Classic glass and Frost,
     * which blur enough to be drawn at a third).
     */
    fun scaleFor(own: Float): Float = minOf(own, resolution)

    companion object {
        /** What a device has until someone picks: it looks all but the same as [HIGH]. */
        val DEFAULT = LOW

        /** The quality saved as [name]; [DEFAULT] where nothing, or nothing known, was saved. */
        fun fromSaved(name: String?): GlassQuality = entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}
