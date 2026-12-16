package eu.kanade.tachiyomi.ui.library

import eu.kanade.tachiyomi.ui.library.LibraryViewModel.Organization
import eu.kanade.tachiyomi.ui.library.LibraryViewModel.ScopeFilter
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.library.repository.ReadingStatus
import tachiyomi.domain.library.repository.Subcategory

class OrganizationTest {
    private val current = Category(1, "2026", 1, 0)
    private val previous = Category(2, "2025", 2, 0)
    private val years = mapOf(current to listOf(1L, 2L), previous to listOf(3L))

    @Test
    fun statusChangesApplyAcrossScopesWithoutMovingBooks() {
        val reading = ScopeFilter(status = ReadingStatus.READING)
        val before = Organization(reading, mapOf(1L to ReadingStatus.READING, 3L to ReadingStatus.READING))
        val after = before.copy(statuses = before.statuses + (1L to ReadingStatus.WAITING))
        val global = reading.copy(global = true)
        assertEquals(listOf(1L, 3L), before.copy(filter = global).visible(years).values.single())
        assertEquals(listOf(3L), after.copy(filter = global).visible(years).values.single())
        assertEquals(emptyList<Long>(), after.visible(years)[current])
        assertEquals(
            listOf(1L),
            after.copy(filter = ScopeFilter(status = ReadingStatus.WAITING)).visible(years)[current],
        )
        assertEquals(years, after.copy(filter = ScopeFilter()).visible(years))
    }

    @Test
    fun customGroupsOnlyFilterTheirParent() {
        val group = Subcategory(10, current.id, "Favoritas")
        val data = Organization(ScopeFilter(group = group), members = mapOf(10L to setOf(2L)))
        assertEquals(mapOf(current to listOf(2L), previous to listOf(3L)), data.visible(years))
    }

    @Test
    fun globalScopeCountsSharedBooksOnce() {
        val pages = years + (previous to listOf(3L, 1L))
        assertEquals(listOf(1L, 2L, 3L), Organization(ScopeFilter(global = true)).visible(pages).values.single())
    }
}
