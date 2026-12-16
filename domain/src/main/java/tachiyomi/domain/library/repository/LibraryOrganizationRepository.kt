package tachiyomi.domain.library.repository

import kotlinx.coroutines.flow.Flow

data class Subcategory(val id: Long, val categoryId: Long, val name: String)

data class SubcategoryMembership(val mangaId: Long, val categoryId: Long, val subcategoryId: Long)

enum class ReadingStatus(val key: String) {
    READING("reading"),
    WAITING("waiting"),
    PLANNED("planned"),
    COMPLETED("completed"),
    DROPPED("dropped"),
}

interface LibraryOrganizationRepository {
    fun subcategories(): Flow<List<Subcategory>>

    fun memberships(): Flow<List<SubcategoryMembership>>

    fun statuses(): Flow<Map<Long, ReadingStatus>>

    suspend fun create(categoryId: Long, name: String)

    suspend fun rename(id: Long, name: String)

    suspend fun delete(id: Long)

    suspend fun setMembership(membership: SubcategoryMembership, assigned: Boolean)

    suspend fun setStatus(mangaId: Long, status: ReadingStatus?)
}
