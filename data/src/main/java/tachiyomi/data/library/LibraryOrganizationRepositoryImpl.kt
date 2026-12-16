package tachiyomi.data.library

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.map
import tachiyomi.data.Database
import tachiyomi.data.subscribeToList
import tachiyomi.domain.library.repository.LibraryOrganizationRepository
import tachiyomi.domain.library.repository.ReadingStatus
import tachiyomi.domain.library.repository.Subcategory
import tachiyomi.domain.library.repository.SubcategoryMembership

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class)
class LibraryOrganizationRepositoryImpl(database: Database) : LibraryOrganizationRepository {
    private val queries = database.library_organizationQueries

    override fun subcategories(categoryId: Long) =
        queries.subcategories(categoryId, ::Subcategory).subscribeToList()

    override fun memberships(categoryId: Long) =
        queries.memberships(categoryId, ::SubcategoryMembership).subscribeToList()

    override fun statuses() = queries.readingStatuses { mangaId, key ->
        mangaId to ReadingStatus.entries.first { it.key == key }
    }.subscribeToList().map { it.toMap() }

    override suspend fun create(categoryId: Long, name: String) {
        queries.createSubcategory(categoryId, name.trim())
    }

    override suspend fun rename(id: Long, name: String) {
        queries.renameSubcategory(name = name.trim(), id = id)
    }

    override suspend fun delete(id: Long) {
        queries.deleteSubcategory(id)
    }

    override suspend fun setMembership(membership: SubcategoryMembership, assigned: Boolean) {
        val (mangaId, categoryId, subcategoryId) = membership
        if (assigned) {
            queries.assign(mangaId, categoryId, subcategoryId)
        } else {
            queries.unassign(mangaId, categoryId, subcategoryId)
        }
    }

    override suspend fun setStatus(mangaId: Long, status: ReadingStatus?) {
        if (status == null) {
            queries.clearReadingStatus(mangaId)
        } else {
            queries.setReadingStatus(mangaId, status.key)
        }
    }
}
