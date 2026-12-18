package com.soleilxstudio.warmlight

import androidx.compose.ui.unit.dp
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.foundation.dsl.*
import com.soleilxstudio.warmlight.content.*

// Three true WindowContainers sharing one state: desk produces, wall demands,
// town keeps the permanent result. Placement is relative to the desk when the
// system reports it; otherwise the system default placement applies and the
// game is fully playable in any arrangement (logic is position-independent).
fun mainApp(scope: SpatialAppScope) = with(scope) {
    Store.init(context)
    DefaultWindowContainer { PicoTheme { DeskSurface() } }
    WindowContainer(
        id = "WarmlightWall", form = Form.Planar,
        defaultSize = WindowContainerSize(680.dp, 560.dp, 10.dp),
        placement = { containers.firstOrNull { it.id == "WarmlightDesk" }?.let { Placement.top(it, 48.dp) } ?: Placement.none() }
    ) { PicoTheme { WallSurface() } }
    WindowContainer(
        id = "WarmlightTown", form = Form.Planar,
        defaultSize = WindowContainerSize(880.dp, 500.dp, 10.dp),
        placement = { containers.firstOrNull { it.id == "WarmlightDesk" }?.let { Placement.bottom(it, 48.dp) } ?: Placement.none() }
    ) { PicoTheme { TownSurface() } }
}
