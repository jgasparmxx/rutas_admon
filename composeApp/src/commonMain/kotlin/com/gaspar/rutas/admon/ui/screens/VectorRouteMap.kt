package com.gaspar.rutas.admon.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
expect fun VectorRouteMap(
    trail: List<TrailPoint>,
    points: List<RoutePoint>,
    modifier: Modifier = Modifier,
    onPointClick: ((RoutePoint) -> Unit)? = null
)
