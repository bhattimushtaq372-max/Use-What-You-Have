package com.dreamedge.usewhatyouhave.domain.engine

import com.dreamedge.usewhatyouhave.domain.model.Category
import com.dreamedge.usewhatyouhave.domain.model.Item
import com.dreamedge.usewhatyouhave.domain.model.ItemSource
import com.dreamedge.usewhatyouhave.domain.model.Material
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Names taken verbatim from `catalogue.json`, qualifiers and all — "Old side table",
 * "Wobbly coffee table". The guesser has to strip those on both sides or a user typing
 * "old table" scores no better against the right answer than against the wrong one.
 */
class KindGuesserTest {

    private fun item(id: String, name: String, category: Category, material: Material) = Item(
        id = id,
        name = name,
        category = category,
        material = material,
        colorIndex = 0,
        iconKey = "box",
        quantity = 0,
        photoUri = null,
        source = ItemSource.CATALOGUE,
        kindOf = null,
        createdAt = 0,
        updatedAt = 0,
    )

    private val catalogue = listOf(
        item("side_table", "Old side table", Category.WOOD, Material.WOOD),
        item("coffee_table", "Wobbly coffee table", Category.WOOD, Material.WOOD),
        item("bedside_table", "Bedside table", Category.WOOD, Material.WOOD),
        item("kitchen_chair", "Old kitchen chair", Category.WOOD, Material.WOOD),
        item("garden_chair", "Broken garden chair", Category.PLASTIC, Material.RIGID_PLASTIC),
        item("glass_jar", "Glass jar", Category.GLASS, Material.GLASS),
        item("wooden_stool", "Wooden stool", Category.WOOD, Material.WOOD),
        item("plastic_stool", "Plastic stool", Category.PLASTIC, Material.RIGID_PLASTIC),
    )

    @Test
    fun `a bare noun resolves to the most generic thing of that name`() {
        // Three tables qualify; the one with the fewest surplus words and shortest name wins.
        assertEquals("bedside_table", KindGuesser.guess("Old table", catalogue))
    }

    @Test
    fun `qualifiers on the typed name are ignored`() {
        assertEquals(
            KindGuesser.guess("chair", catalogue),
            KindGuesser.guess("my old broken chair", catalogue),
        )
    }

    @Test
    fun `an adjective the catalogue also uses narrows the answer`() {
        assertEquals("plastic_stool", KindGuesser.guess("plastic stool", catalogue))
        assertEquals("wooden_stool", KindGuesser.guess("wooden stool", catalogue))
    }

    @Test
    fun `a plural still matches`() {
        assertEquals("kitchen_chair", KindGuesser.guess("old kitchen chairs", catalogue))
    }

    @Test
    fun `an exact catalogue name matches itself`() {
        assertEquals("glass_jar", KindGuesser.guess("Glass jar", catalogue))
    }

    @Test
    fun `nothing recognisable stays unclassified`() {
        // Being asked one question beats silently behaving like something you are not.
        assertNull(KindGuesser.guess("Zorblat", catalogue))
        assertNull(KindGuesser.guess("old", catalogue))
        assertNull(KindGuesser.guess("   ", catalogue))
    }

    @Test
    fun `a word the catalogue does not have disqualifies the match`() {
        // "garden table" shares "table" with three rows but none of them is a garden table.
        assertNull(KindGuesser.guess("garden table", catalogue))
    }

    @Test
    fun `an everyday class word resolves through the alias table`() {
        // "old clothes" names a pile, not a garment, and the catalogue lists garments.
        // Without the alias this was unclassified and therefore unusable.
        val withShirt = catalogue + item("shirt", "Old t-shirt", Category.FABRIC, Material.TEXTILE)
        assertEquals("shirt", KindGuesser.guess("old clothes", withShirt))
        assertEquals("shirt", KindGuesser.guess("Clothing", withShirt))
    }

    @Test
    fun `an alias pointing at nothing falls back to asking`() {
        // The catalogue here has no `shirt`, so the alias must not resolve to a dead id.
        assertNull(KindGuesser.guess("old clothes", catalogue))
    }

    @Test
    fun `a name match still wins when no class word is present`() {
        assertEquals("kitchen_chair", KindGuesser.guess("old kitchen chair", catalogue))
    }

    @Test
    fun `the same name always resolves the same way`() {
        val once = KindGuesser.guess("old table", catalogue)
        val again = KindGuesser.guess("old table", catalogue.reversed())
        assertEquals(once, again)
    }
}
