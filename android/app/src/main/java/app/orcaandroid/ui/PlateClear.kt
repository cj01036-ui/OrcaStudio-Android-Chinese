package app.orcaandroid.ui

import app.orcaandroid.core.Scene

internal enum class ClearPlateRefusal {
    NOT_READY,
    SLICE_RUNNING,
    FOCUS_ROOM_OPEN,
    NO_ACTIVE_PLATE,
    OPERATION_IN_PROGRESS,
}

/** Pure plan for clearActivePlate; the controller sends only [Ready.items] to native deleteItems. */
internal sealed interface ClearPlatePlan {
    data class Ready(val plate: Int, val items: List<Pair<Int, Int>>) : ClearPlatePlan
    data object Empty : ClearPlatePlan
    data class Refused(val reason: ClearPlateRefusal) : ClearPlatePlan
}

/** Outcome of clearing the active plate. A failure never claims that the scene changed. */
internal sealed interface ClearPlateResult {
    data class Cleared(val plate: Int, val count: Int) : ClearPlateResult
    data object Empty : ClearPlateResult
    data class Refused(val reason: ClearPlateRefusal) : ClearPlateResult
    data class Failed(val message: String) : ClearPlateResult
}

internal fun UiState.clearPlatePlan(): ClearPlatePlan {
    if (chrome.phase != Phase.READY) return ClearPlatePlan.Refused(ClearPlateRefusal.NOT_READY)
    if (slicing.slice != SliceStatus.Idle) return ClearPlatePlan.Refused(ClearPlateRefusal.SLICE_RUNNING)
    if (workspace.focus != null) return ClearPlatePlan.Refused(ClearPlateRefusal.FOCUS_ROOM_OPEN)
    val plate = workspace.activePlate
    if (workspace.scene.plates.getOrNull(plate) == null)
        return ClearPlatePlan.Refused(ClearPlateRefusal.NO_ACTIVE_PLATE)
    val items = workspace.scene.objects.flatMap { obj ->
        obj.instances.filter { it.plate == plate }.map { obj.index to it.index }
    }
    return if (items.isEmpty()) ClearPlatePlan.Empty else ClearPlatePlan.Ready(plate, items)
}

/**
 * State half of a successful clearActivePlate: adopt the native scene while dropping only the
 * cleared plate's cached slice result/delta/error. Selection, multi-selection and the active
 * tool are cleared because native deleteItems compacts object/instance indices.
 */
internal fun UiState.withClearedPlate(plate: Int, scene: Scene, dirty: Boolean = true): UiState {
    val active = workspace.activePlate.coerceIn(0, (scene.plates.size - 1).coerceAtLeast(0))
    return copy(
        workspace = workspace.copy(
            scene = scene,
            activePlate = active,
            selection = null,
            multiSelection = emptyList(),
            tool = Tool.None,
            projectDirty = workspace.projectDirty || dirty,
        ),
        slicing = slicing.copy(
            results = slicing.results - plate,
            sliceDelta = slicing.sliceDelta?.takeIf { it.plate != plate },
            sliceError = slicing.sliceError?.takeIf { it.first != plate },
        ),
    )
}
