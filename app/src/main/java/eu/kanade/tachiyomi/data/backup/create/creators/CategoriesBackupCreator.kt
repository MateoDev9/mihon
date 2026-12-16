package eu.kanade.tachiyomi.data.backup.create.creators

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.data.backup.models.BackupCategory
import eu.kanade.tachiyomi.data.backup.models.BackupGroup
import eu.kanade.tachiyomi.data.backup.models.backupCategoryMapper
import kotlinx.coroutines.flow.first
import tachiyomi.domain.category.interactor.GetCategories
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.library.repository.LibraryOrganizationRepository

@Inject
class CategoriesBackupCreator(
    private val organization: LibraryOrganizationRepository,
    private val getCategories: GetCategories,
) {

    suspend operator fun invoke(): List<BackupCategory> {
        val groups = organization.subcategories().first().groupBy { it.categoryId }
        return getCategories.await()
            .filterNot(Category::isSystemCategory)
            .map { category ->
                backupCategoryMapper(category).apply {
                    atlasGroups = groups[category.id].orEmpty().map { BackupGroup(it.id, it.name) }
                }
            }
    }
}
