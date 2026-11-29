package dev.ramondantas.habitus.data.repository

import dev.ramondantas.habitus.data.local.CustomViewDao
import dev.ramondantas.habitus.data.local.CustomViewEntity
import dev.ramondantas.habitus.domain.model.CustomView
import dev.ramondantas.habitus.domain.model.ViewCompletionMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class CustomViewRepository(
    private val customViewDao: CustomViewDao
) {
    fun observeViews(): Flow<List<CustomView>> {
        return customViewDao.observeViews().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun getDefaultView(): CustomView? {
        return observeViews().first().firstOrNull { it.isDefault }
    }

    suspend fun saveView(view: CustomView): CustomView {
        val sanitized = view.copy(
            name = view.name.trim(),
            filterTags = view.filterTags.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        )
        if (sanitized.isDefault) {
            customViewDao.clearDefaultFlags()
        }
        customViewDao.upsertView(sanitized.toEntity())
        return sanitized
    }

    suspend fun deleteView(viewId: String) {
        customViewDao.deleteView(viewId)
    }

    suspend fun setDefaultView(viewId: String?) {
        customViewDao.clearDefaultFlags()
        if (viewId == null) return
        val existing = customViewDao.observeViews().first().find { it.id == viewId } ?: return
        customViewDao.upsertView(existing.copy(isDefault = true))
    }

    suspend fun updateCompletionMode(viewId: String, mode: ViewCompletionMode) {
        val existing = customViewDao.observeViews().first().find { it.id == viewId } ?: return
        customViewDao.upsertView(existing.copy(completionMode = mode.name))
    }

    suspend fun reorderViews(orderedIds: List<String>) {
        val existingById = customViewDao.observeViews().first().associateBy { it.id }
        orderedIds.forEachIndexed { index, id ->
            val entity = existingById[id] ?: return@forEachIndexed
            if (entity.sortOrder != index) {
                customViewDao.upsertView(entity.copy(sortOrder = index))
            }
        }
    }
}

private fun CustomViewEntity.toDomain(): CustomView {
    val parsedMode = runCatching { ViewCompletionMode.valueOf(completionMode) }
        .getOrDefault(ViewCompletionMode.ORDERED)
    val parsedTags = filterTagsCsv
        .split(",")
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()

    return CustomView(
        id = id,
        name = name,
        filterTags = parsedTags,
        completionMode = parsedMode,
        sortOrder = sortOrder,
        isDefault = isDefault
    )
}

private fun CustomView.toEntity(): CustomViewEntity {
    return CustomViewEntity(
        id = id,
        name = name,
        filterTagsCsv = filterTags.joinToString(","),
        completionMode = completionMode.name,
        sortOrder = sortOrder,
        isDefault = isDefault
    )
}
