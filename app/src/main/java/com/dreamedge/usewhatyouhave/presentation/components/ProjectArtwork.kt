package com.dreamedge.usewhatyouhave.presentation.components

import androidx.annotation.DrawableRes
import com.dreamedge.usewhatyouhave.R
import com.dreamedge.usewhatyouhave.domain.model.ProjectTags

/**
 * A photo for a project card, chosen by the project's category.
 *
 * **This is category imagery, not a picture of the result.** There are ~180 projects and no
 * per-project photography, so every garden project shows the same planters and every
 * storage project the same box. That was a deliberate call — the alternative was drawing
 * the artwork from the user's own item icons, which would have been literally accurate but
 * less appealing.
 *
 * Two things keep the cost of that honest:
 *
 * 1. A tag only appears here when a photo genuinely depicts that category. `kids`, `gift`,
 *    `repair` and `quick` have no matching image, so their projects fall back to the
 *    generated artwork rather than being forced under a picture of something they are not.
 * 2. The image is decorative — the title, time, difficulty and saving underneath are what
 *    actually describe the project, and the photo carries no `contentDescription`, so a
 *    screen reader never announces a jar for a project that has nothing to do with jars.
 *
 * Order matters: projects carry several tags (`gift, quick, storage`), and the first match
 * wins, so the most visually specific categories are listed first.
 */
object ProjectArtwork {

    private val BY_TAG: List<Pair<String, Int>> = listOf(
        ProjectTags.LIGHTING to R.drawable.img_whatif_lantern,
        ProjectTags.GARDEN to R.drawable.img_today_planters,
        ProjectTags.STORAGE to R.drawable.img_combine_box,
        ProjectTags.ORGANISE to R.drawable.img_hero_basket,
    )

    /** The photo for these tags, or `null` to keep the generated artwork. */
    @DrawableRes
    fun forTags(tags: List<String>): Int? =
        BY_TAG.firstOrNull { (tag, _) -> tag in tags }?.second
}
