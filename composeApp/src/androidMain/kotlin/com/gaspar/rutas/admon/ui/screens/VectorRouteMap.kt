package com.gaspar.rutas.admon.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.intOrNull
import org.maplibre.compose.map.MaplibreMap
import org.maplibre.compose.camera.CameraPosition
import org.maplibre.compose.camera.rememberCameraState
import org.maplibre.compose.layers.CircleLayer
import org.maplibre.compose.layers.LineLayer
import org.maplibre.compose.sources.GeoJsonData
import org.maplibre.compose.sources.rememberGeoJsonSource
import org.maplibre.compose.style.BaseStyle
import org.maplibre.compose.expressions.dsl.const
import org.maplibre.compose.expressions.value.LineCap
import org.maplibre.compose.expressions.value.LineJoin
import org.maplibre.compose.util.ClickResult
import org.maplibre.spatialk.geojson.Feature
import org.maplibre.spatialk.geojson.FeatureCollection
import org.maplibre.spatialk.geojson.LineString
import org.maplibre.spatialk.geojson.Point
import org.maplibre.spatialk.geojson.Position

@Composable
actual fun VectorRouteMap(
    trail: List<TrailPoint>,
    points: List<RoutePoint>,
    modifier: Modifier,
    onPointClick: ((RoutePoint) -> Unit)?
) {
    if (trail.isEmpty()) return

    // Calcular el punto medio de la trayectoria para centrar la cámara
    val centerLat = remember(trail) { trail.map { it.latitud }.average() }
    val centerLon = remember(trail) { trail.map { it.longitud }.average() }

    // 1. Configurar el estado inicial de la cámara con zoom 21.0
    val cameraState = rememberCameraState(
        firstPosition = CameraPosition(
            target = Position(longitude = centerLon, latitude = centerLat),
            zoom = 21.0
        )
    )

    // 2. Crear la geometría de la línea de trayectoria (LineString)
    val trailPositions = remember(trail) {
        trail.sortedBy { it.orden }.map {
            Position(longitude = it.longitud, latitude = it.latitud)
        }
    }
    val lineGeometry = remember(trailPositions) { LineString(trailPositions) }

    // 3. Crear los puntos de marcadores (Puntos de baches/interés) con sus propiedades serializadas
    val markerFeatures = remember(points) {
        points.mapIndexed { index, pt ->
            Feature(
                geometry = Point(Position(longitude = pt.longitud, latitude = pt.latitud)),
                properties = buildJsonObject {
                    put("index", index)
                }
            )
        }
    }

    // 4. Componente principal MaplibreMap usando el estilo Liberty gratuito de OpenFreeMap
    MaplibreMap(
        modifier = modifier.fillMaxSize(),
        cameraState = cameraState,
        baseStyle = BaseStyle.Uri("https://tiles.openfreemap.org/styles/liberty")
    ) {
        val lineSource = rememberGeoJsonSource(
            data = GeoJsonData.Features(
                FeatureCollection(
                    listOf(
                        Feature(
                            geometry = lineGeometry,
                            properties = buildJsonObject {} // Especificar objeto JSON para inferencia de tipo
                        )
                    )
                )
            )
        )

        val markerSource = rememberGeoJsonSource(
            data = GeoJsonData.Features(FeatureCollection(markerFeatures))
        )

        // A. Capa de la línea de la trayectoria verde con parámetros correctos de v0.12.0
        LineLayer(
            id = "route-trail-line-layer",
            source = lineSource,
            color = const(Color(0xFF2E7D32)), // Verde oscuro
            width = const(6.dp),
            cap = const(LineCap.Round),
            join = const(LineJoin.Round)
        )

        // B. Capa de marcadores de baches (círculos rojos con detector de clics)
        CircleLayer(
            id = "route-points-circle-layer",
            source = markerSource,
            color = const(Color(0xFFC62828)), // Rojo oscuro
            radius = const(8.dp),
            strokeColor = const(Color.White),
            strokeWidth = const(2.dp),
            onClick = { features ->
                val clickedFeature = features.firstOrNull()
                val index = clickedFeature?.properties?.get("index")?.jsonPrimitive?.intOrNull
                if (index != null && index in points.indices) {
                    onPointClick?.invoke(points[index])
                }
                ClickResult.Consume // Retorna ClickResult en vez de Boolean
            }
        )
    }
}
