package com.dreamedge.usewhatyouhave.domain.scan

import com.dreamedge.usewhatyouhave.domain.model.DetectedItem
import com.dreamedge.usewhatyouhave.domain.model.ItemId

/**
 * Turns raw recogniser labels into catalogue items.
 *
 * Pure and Android-free so the confidence policy can be tested without a camera. The
 * label map is many-to-one — "Bottle", "Plastic bottle" and "Water bottle" all land on
 * `bottle` — and matching is case-insensitive.
 *
 * Confidence policy, straight from CODE PRD §6.1:
 * - `>= 0.80` → mapped, auto-ticked, named.
 * - `0.50 .. 0.79` → included but **unticked**, shown as "Needs a name".
 * - `< 0.50` → discarded silently. A wrong guess is worse than no guess.
 */
class DetectionMapper(
    private val labelToItemId: Map<String, ItemId>,
    private val nameOf: (ItemId) -> String?,
) {

    /**
     * @param raw label/confidence pairs as the recogniser produced them.
     * @param threshold minimum confidence to keep at all. The single-object "shoot it on
     *   its own" path raises this, because framing one thing should be more certain.
     */
    fun map(
        raw: List<RawDetection>,
        threshold: Float = DISCARD_BELOW,
    ): List<DetectedItem> = raw
        .asSequence()
        .filter { it.confidence >= threshold }
        // Keep only the best sighting of each label — one jar, not four boxes round a jar.
        .groupBy { it.label.lowercase().trim() }
        .mapNotNull { (label, group) -> group.maxByOrNull { it.confidence }?.let { label to it } }
        .mapNotNull { (label, best) ->
            val itemId = labelToItemId[label]
            when {
                itemId == null -> DetectedItem.Unknown(best.label, best.confidence)
                else -> {
                    val name = nameOf(itemId)
                    if (name == null) {
                        // The map points at an id the catalogue does not have. The seed
                        // test makes this unshippable, but never crash a live scan over it.
                        DetectedItem.Unknown(best.label, best.confidence)
                    } else {
                        DetectedItem.Known(itemId, name, best.confidence)
                    }
                }
            }
        }
        // Deduplicate again by resolved item: two labels can map to the same catalogue id.
        .distinctBy { detected ->
            when (detected) {
                is DetectedItem.Known -> detected.itemId
                is DetectedItem.Unknown -> detected.rawLabel.lowercase()
            }
        }
        .sortedByDescending { it.confidence }
        .toList()

    /** True when a detection is confident enough to be ticked without the user confirming. */
    fun isAutoSelected(item: DetectedItem): Boolean =
        item is DetectedItem.Known && item.confidence >= AUTO_SELECT_AT

    companion object {
        const val AUTO_SELECT_AT = 0.80f
        const val DISCARD_BELOW = 0.50f

        /** Framing a single object should clear a higher bar than a cluttered shelf. */
        const val SINGLE_OBJECT_THRESHOLD = 0.65f
    }
}

/** One label as the recogniser produced it, before any catalogue knowledge is applied. */
data class RawDetection(
    val label: String,
    val confidence: Float,
    /** Bounding box in image coordinates, when the detector supplied one. */
    val box: DetectionBox? = null,
)

data class DetectionBox(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
)
