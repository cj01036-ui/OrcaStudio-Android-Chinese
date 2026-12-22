package app.orcaandroid.ui

import app.orcaandroid.core.Instance
import app.orcaandroid.core.Plate
import app.orcaandroid.core.Scene
import app.orcaandroid.core.SceneObject
import app.orcaandroid.core.SliceResult
import app.orcaandroid.core.Vec3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlateClearTest {
    private fun instance(index: Int, plate: Int) = Instance(
        index, plate, Vec3(0f, 0f, 0f), Vec3(0f, 0f, 0f), Vec3(1f, 1f, 1f), Vec3(0f, 0f, 0f),
        Vec3(10f, 10f, 10f), Vec3(0f, 0f, 0f),
    )

    private fun obj(index: Int, vararg plates: Int) = SceneObject(
        index, "object-$index", 12, emptyMap(), emptyList(),
        plates.mapIndexed { i, plate -> instance(i, plate) }, emptyList(), false,
    )

    private fun scene(plates: Int, vararg objects: SceneObject) = Scene(
        plates = (0 until plates).map { Plate(it, 0f, 0f, "", 0, emptyList(), null) },
        objects = objects.toList(),
    )

    private fun ready(
        scene: Scene,
        active: Int = 0,
        slicing: SliceState = SliceState(slice = SliceStatus.Idle),
        selection: Selection? = null,
        multi: List<Selection> = emptyList(),
        tool: Tool = Tool.None,
        focus: FocusRoom? = null,
        dirty: Boolean = false,
    ) = UiState(
        workspace = SceneState(scene = scene, activePlate = active, selection = selection, multiSelection = multi, tool = tool, focus = focus, projectDirty = dirty),
        slicing = slicing,
        chrome = ChromeState(phase = Phase.READY),
    )

    private fun sliceResult(name: String) = SliceResult(
        gcodeFile = "$name.gcode", previewDir = name, printTimeSeconds = 1.0, filamentMm = 1.0, filamentGrams = 1.0,
        cost = 1.0, warnings = emptyList(), originX = 0f, originY = 0f, layers = emptyList(), roles = emptyList(),
        travelTime = 1f, ranges = emptyMap(), filamentUse = emptyList(),
    )

    @Test fun planTargetsOnlyTheActivePlateInstances() {
        val s = scene(
            2,
            obj(0, 0, 1),
            obj(1, 0),
            obj(2, 1),
        )
        val p0 = ready(s, active = 0).clearPlatePlan() as ClearPlatePlan.Ready
        assertEquals(0, p0.plate)
        assertEquals(listOf(0 to 0, 1 to 0), p0.items)
        val p1 = ready(s, active = 1).clearPlatePlan() as ClearPlatePlan.Ready
        assertEquals(1, p1.plate)
        assertEquals(listOf(0 to 1, 2 to 0), p1.items)
        assertTrue(ready(scene(2, obj(0, 1)), active = 0).clearPlatePlan() is ClearPlatePlan.Empty)
    }

    @Test fun planRefusesNotReadySlicingFocusAndMissingActivePlate() {
        val s = scene(1, obj(0, 0))
        assertEquals(ClearPlateRefusal.NOT_READY, (ready(s).copy(chrome = ChromeState(phase = Phase.LOADING)).clearPlatePlan() as ClearPlatePlan.Refused).reason)
        val running = SliceState(slice = SliceStatus.Running(0, 10, "sl"))
        assertEquals(ClearPlateRefusal.SLICE_RUNNING, (ready(s, slicing = running).clearPlatePlan() as ClearPlatePlan.Refused).reason)
        val focus = FocusRoom(0, "object-0", RoomTool.entries.first())
        assertEquals(ClearPlateRefusal.FOCUS_ROOM_OPEN, (ready(s, focus = focus).clearPlatePlan() as ClearPlatePlan.Refused).reason)
        assertEquals(ClearPlateRefusal.NO_ACTIVE_PLATE, (ready(Scene()).clearPlatePlan() as ClearPlatePlan.Refused).reason)
    }

    @Test fun clearedStateDropsOnlyTargetPlateSliceDataAndClearsSelectionAndTool() {
        val s = scene(2, obj(0, 0), obj(1, 1))
        val after = scene(2, obj(0, 1))
        val result0 = sliceResult("zero")
        val result1 = sliceResult("one")
        val before = ready(
            s, active = 0, selection = Selection(0), multi = listOf(Selection(0)), tool = Tool.Paint("f", 0, 1f),
            slicing = SliceState(
                slice = SliceStatus.Idle, results = mapOf(0 to result0, 1 to result1),
                sliceDelta = SliceDelta(0, 1.0, 2.0), sliceError = 0 to "bad",
            ),
        )
        val cleared = before.withClearedPlate(0, after)
        assertEquals(listOf(1), cleared.slicing.results.keys.toList())
        assertEquals(result1, cleared.slicing.results[1])
        assertNull(cleared.slicing.sliceDelta)
        assertNull(cleared.slicing.sliceError)
        assertNull(cleared.workspace.selection)
        assertTrue(cleared.workspace.multiSelection.isEmpty())
        assertEquals(Tool.None, cleared.workspace.tool)
        assertTrue(cleared.workspace.projectDirty)
        assertEquals(0, cleared.workspace.activePlate)

        val untouched = before.withClearedPlate(1, after)
        assertTrue(untouched.slicing.results.containsKey(0))
        assertFalse(untouched.slicing.results.containsKey(1))
        assertEquals(SliceDelta(0, 1.0, 2.0), untouched.slicing.sliceDelta)
        assertEquals(0 to "bad", untouched.slicing.sliceError)
    }
}
