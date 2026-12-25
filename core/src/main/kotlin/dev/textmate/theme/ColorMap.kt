package dev.textmate.theme

/**
 * Maps theme color strings to compact numeric IDs used in token metadata.
 *
 * ID 0 is reserved for "no color"; real colors start at 1. Colors are normalized
 * to uppercase and stored at the index matching their ID.
 */
public class ColorMap(colorMap: List<String>? = null) {
    private val isFrozen: Boolean
    private var lastColorId = 0
    private val id2color = mutableListOf("")
    private val color2id = mutableMapOf<String, Int>()

    init {
        if (colorMap != null) {
            isFrozen = true
            id2color.clear()
            id2color.addAll(colorMap)
            for ((index, color) in colorMap.withIndex()) {
                color2id[color] = index
            }
            lastColorId = colorMap.lastIndex
        } else {
            isFrozen = false
        }
    }

    /**
     * Returns the ID for [color]. A null color maps to 0.
     *
     * Allocates a new ID when the map is mutable, or throws when the map is
     * frozen and does not contain the color.
     */
    public fun getId(color: String?): Int {
        return if (color == null) {
            0
        } else {
            val normalized = color.uppercase()
            val existing = color2id[normalized]
            when {
                existing != null -> existing
                else -> {
                    require(!isFrozen) { "Missing color in color map - $normalized" }
                    val value = ++lastColorId
                    color2id[normalized] = value
                    while (id2color.size <= value) {
                        id2color.add("")
                    }
                    id2color[value] = normalized
                    value
                }
            }
        }
    }

    /** Returns the color string for [colorId], or null for the reserved ID 0 and unknown IDs. */
    public fun getColor(colorId: Int): String? {
        if (colorId <= 0) return null
        return id2color.getOrNull(colorId)?.takeIf { it.isNotEmpty() }
    }

    /** Returns a copy of the color table indexed by color ID. Index 0 is an empty sentinel. */
    public fun getColorMap(): List<String> = id2color.toList()
}
