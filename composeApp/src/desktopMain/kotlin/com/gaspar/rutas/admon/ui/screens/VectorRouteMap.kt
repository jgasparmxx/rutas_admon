package com.gaspar.rutas.admon.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
actual fun VectorRouteMap(
    trail: List<TrailPoint>,
    points: List<RoutePoint>,
    modifier: Modifier,
    onPointClick: ((RoutePoint) -> Unit)?
) {
    RouteCanvasMap(
        trail = trail,
        points = points,
        modifier = modifier,
        onPointClick = onPointClick
    )
}
