package de.zeroxion.einkaufsliste.ui

import de.zeroxion.einkaufsliste.data.Category
import de.zeroxion.einkaufsliste.data.ShoppingItem
import org.junit.Assert.assertEquals
import org.junit.Test

class GroupCollapseTest {

    private val dairy = groupKey(Category.DAIRY, null)
    private val drinks = groupKey(Category.DRINKS, null)
    private val soup = groupKey(Category.OTHER, "Suppe")

    private fun item(id: String, category: Category, recipe: String? = null, checked: Boolean = false) =
        ShoppingItem(id = id, name = id, category = category, checked = checked, createdAt = 0, recipe = recipe)

    @Test
    fun toggleCollapsesAndExpands() {
        val existing = setOf(dairy, drinks)
        val collapsed = toggleGroup(emptySet(), dairy, existing)
        assertEquals(setOf(dairy), collapsed)
        assertEquals(setOf(dairy, drinks), toggleGroup(collapsed, drinks, existing))
        assertEquals(emptySet<String>(), toggleGroup(collapsed, dairy, existing))
    }

    @Test
    fun toggleForgetsGroupsThatAreGone() {
        assertEquals(setOf(dairy), toggleGroup(setOf(soup), dairy, setOf(dairy, drinks)))
    }

    @Test
    fun recipeAndSectionWithTheSameNameAreDifferentGroups() {
        assertEquals(false, groupKey(Category.DAIRY, "DAIRY") == dairy)
    }

    @Test
    fun newProductOpensOnlyItsGroup() {
        val before = listOf(item("Milch", Category.DAIRY), item("Cola", Category.DRINKS))
        assertEquals(setOf(dairy), groupsWithNewItems(before, before + item("Butter", Category.DAIRY)))
        assertEquals(
            setOf(soup),
            groupsWithNewItems(before, before + item("Lauch", Category.PRODUCE, recipe = "Suppe")),
        )
    }

    @Test
    fun uncheckedOrMovedProductOpensItsGroup() {
        assertEquals(
            setOf(dairy),
            groupsWithNewItems(
                listOf(item("Milch", Category.DAIRY, checked = true)),
                listOf(item("Milch", Category.DAIRY)),
            ),
        )
        assertEquals(
            setOf(drinks),
            groupsWithNewItems(listOf(item("Milch", Category.DAIRY)), listOf(item("Milch", Category.DRINKS))),
        )
    }

    @Test
    fun otherChangesKeepGroupsCollapsed() {
        val before = listOf(item("Milch", Category.DAIRY), item("Butter", Category.DAIRY))
        val amount = listOf(before[0].copy(amount = 3.0), before[1])
        val checked = listOf(before[0].copy(checked = true), before[1])
        assertEquals(emptySet<String>(), groupsWithNewItems(before, before))
        assertEquals(emptySet<String>(), groupsWithNewItems(before, amount))
        assertEquals(emptySet<String>(), groupsWithNewItems(before, checked))
        assertEquals(emptySet<String>(), groupsWithNewItems(before, before.drop(1)))
    }
}
