package com.example.domain.usecase

import com.example.data.local.dao.BoxDao
import com.example.data.local.dao.ItemDao
import com.example.data.local.entity.BoxEntity

sealed class MoveBoxResult {
    data object Success : MoveBoxResult()
    data class Error(val message: String) : MoveBoxResult()
}

class MoveBoxUseCase(
    private val boxDao: BoxDao,
    private val itemDao: ItemDao? = null,
    private val transactionRunner: suspend (suspend () -> MoveBoxResult) -> MoveBoxResult = { block -> block() },
    private val zoneResolver: suspend (String?) -> String? = { raw -> sanitizeZone(raw) }
) {

    companion object {
        const val BATCH_CHUNK_SIZE = 500

        fun sanitizeZone(rawZone: String?): String? =
            rawZone?.trim()?.takeIf {
                it.isNotBlank() &&
                    !it.equals("null", ignoreCase = true) &&
                    !it.equals("none", ignoreCase = true) &&
                    !it.equals("sin zona", ignoreCase = true) &&
                    !it.equals("sin zona asignada", ignoreCase = true)
            }
    }

    /**
     * Checks whether moving [boxId] to [targetParentBoxId] is valid without creating a cycle.
     * Guards against infinite loops if a pre-existing cycle exists in [allBoxes].
     */
    fun isValidMove(boxId: String, targetParentBoxId: String?, allBoxes: List<BoxEntity>): Pair<Boolean, String?> {
        if (targetParentBoxId == null) {
            return Pair(true, null)
        }

        if (boxId == targetParentBoxId) {
            return Pair(false, "No puedes mover una caja dentro de sí misma.")
        }

        val boxMap = allBoxes.associateBy { it.id }
        val visited = mutableSetOf<String>()
        var currentParentId: String? = targetParentBoxId

        while (currentParentId != null) {
            if (!visited.add(currentParentId)) {
                return Pair(
                    false,
                    "Operación inválida: se detectó un ciclo jerárquico preexistente en la caja destino."
                )
            }
            if (currentParentId == boxId) {
                return Pair(
                    false,
                    "Operación inválida: la caja destino es una subcaja de esta caja (crearía un ciclo jerárquico)."
                )
            }
            currentParentId = boxMap[currentParentId]?.parentBoxId
        }

        return Pair(true, null)
    }

    /**
     * Collects [rootBoxId] and all descendant boxes across arbitrary depth using BFS with cycle protection.
     */
    fun collectSubtreeBoxes(rootBoxId: String, allBoxes: List<BoxEntity>): List<BoxEntity> {
        val byId = allBoxes.associateBy { it.id }
        val root = byId[rootBoxId] ?: return emptyList()
        val childrenByParent = allBoxes.groupBy { it.parentBoxId }
        val result = mutableListOf<BoxEntity>()
        val queue = ArrayDeque<BoxEntity>()
        val visited = mutableSetOf<String>()
        queue.add(root)

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            if (!visited.add(current.id)) continue
            result.add(current)
            childrenByParent[current.id].orEmpty().forEach { child ->
                if (child.id !in visited) {
                    queue.add(child)
                }
            }
        }
        return result
    }

    suspend fun execute(
        boxId: String,
        targetParentBoxId: String?,
        targetZone: String? = null
    ): MoveBoxResult = transactionRunner {
        val allBoxes = boxDao.getAllBoxesSync()
        val boxesById = allBoxes.associateBy { it.id }
        val sourceBox = boxesById[boxId]
            ?: boxDao.getBoxById(boxId)
            ?: return@transactionRunner MoveBoxResult.Error("La caja que intentas mover no existe.")

        val destinationZone: String? = if (targetParentBoxId == null) {
            val explicitZone = sanitizeZone(targetZone)
            val rawZone = explicitZone ?: sanitizeZone(sourceBox.zone)
            zoneResolver(rawZone)
        } else {
            if (boxId == targetParentBoxId) {
                return@transactionRunner MoveBoxResult.Error("No se puede mover una caja dentro de sí misma.")
            }

            val targetBox = boxesById[targetParentBoxId]
                ?: boxDao.getBoxById(targetParentBoxId)
                ?: return@transactionRunner MoveBoxResult.Error("La caja destino no existe.")

            val (isValid, errorMessage) = isValidMove(boxId, targetParentBoxId, allBoxes)
            if (!isValid) {
                return@transactionRunner MoveBoxResult.Error(errorMessage ?: "Movimiento no permitido.")
            }

            zoneResolver(targetBox.zone)
        }

        val subtreeBoxes = collectSubtreeBoxes(sourceBox.id, allBoxes).ifEmpty { listOf(sourceBox) }
        val subtreeBoxIds = subtreeBoxes.map { it.id }.distinct()
        val descendantBoxIds = subtreeBoxIds.filter { it != sourceBox.id }

        boxDao.updateBox(
            sourceBox.copy(
                parentBoxId = targetParentBoxId,
                zone = destinationZone
            )
        )

        if (descendantBoxIds.isNotEmpty()) {
            descendantBoxIds.chunked(BATCH_CHUNK_SIZE).forEach { chunk ->
                boxDao.updateBoxesZone(chunk, destinationZone)
            }
        }

        if (itemDao != null && subtreeBoxIds.isNotEmpty()) {
            subtreeBoxIds.chunked(BATCH_CHUNK_SIZE).forEach { chunk ->
                itemDao.syncItemsZoneForBoxes(chunk, destinationZone)
            }
        }

        MoveBoxResult.Success
    }
}

