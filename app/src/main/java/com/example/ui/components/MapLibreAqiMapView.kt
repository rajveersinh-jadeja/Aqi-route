package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.AirQualitySnapshot
import com.example.domain.AqiCategory
import com.example.domain.AqiRouteOption
import com.example.domain.MonitoredLocation
import com.example.ui.theme.AppleSystemBlue
import com.example.ui.theme.AqiGoodColor
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import kotlin.math.abs

private const val ROUTE_ALT_SOURCE = "airpulse-route-alt-source"
private const val ROUTE_MAIN_SOURCE = "airpulse-route-main-source"
private const val ROUTE_ENDPOINTS_SOURCE = "airpulse-route-endpoints-source"
private const val AQI_PINS_SOURCE = "airpulse-aqi-pins-source"

private const val ROUTE_ALT_CASING_LAYER = "airpulse-route-alt-casing"
private const val ROUTE_ALT_LAYER = "airpulse-route-alt-layer"
private const val ROUTE_MAIN_CASING_LAYER = "airpulse-route-main-casing"
private const val ROUTE_MAIN_LAYER = "airpulse-route-main-layer"
private const val ROUTE_ENDPOINTS_LAYER = "airpulse-route-endpoints-layer"
private const val AQI_PINS_LAYER = "airpulse-aqi-pins-layer"

// 100% free, open-source OpenStreetMap vector style from OpenFreeMap — NO API key required.
// All text & POI SymbolLayers are stripped once loaded so the map stays clean & label-free like Apple Maps.
private const val OPENFREEMAP_LIBERTY_STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"

@Composable
fun MapLibreAqiMapView(
    centerLat: Double,
    centerLon: Double,
    zoom: Float,
    cameraMoveToken: Long,
    zoomCommand: Pair<Long, Float>?,
    savedLocations: List<MonitoredLocation>,
    savedSnapshots: Map<String, AirQualitySnapshot>,
    activeLocation: MonitoredLocation,
    activeAqi: Int?,
    isRouteMode: Boolean,
    routeOrigin: MonitoredLocation?,
    routeDestination: MonitoredLocation?,
    routeOptions: List<AqiRouteOption>,
    selectedRouteIndex: Int,
    onMapTap: (Double, Double) -> Unit,
    onSelectSavedLocation: (MonitoredLocation) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current

    val latestOnMapTap by rememberUpdatedState(onMapTap)
    val latestOnSelectSaved by rememberUpdatedState(onSelectSavedLocation)
    val latestSavedLocations by rememberUpdatedState(savedLocations)

    val mapView = remember(context) {
        MapLibre.getInstance(context.applicationContext)
        MapView(context).apply {
            setBackgroundColor(android.graphics.Color.parseColor("#F3F1EB"))
            onCreate(null)
        }
    }

    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var mapStyle by remember { mutableStateOf<Style?>(null) }

    // Bind MapView cleanly to Android lifecycle
    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            mapView.onStart()
        }
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            mapView.onResume()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    // Initialize MapLibreMap once
    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            map.uiSettings.apply {
                isCompassEnabled = false
                isLogoEnabled = false
                isAttributionEnabled = false
                isTiltGesturesEnabled = true
                isRotateGesturesEnabled = true
            }
            map.cameraPosition = CameraPosition.Builder()
                .target(LatLng(centerLat, centerLon))
                .zoom(zoom.toDouble())
                .build()

            map.setStyle(Style.Builder().fromUri(OPENFREEMAP_LIBERTY_STYLE_URL)) { style ->
                // Strip every basemap text/label/POI SymbolLayer so the OpenStreetMap map has ZERO text
                style.layers
                    .filterIsInstance<SymbolLayer>()
                    .forEach { symbolLayer ->
                        style.removeLayer(symbolLayer)
                    }
                installOverlaySourcesAndLayers(style)
                mapStyle = style
            }

            map.addOnMapClickListener { latLng ->
                val screenPoint = map.projection.toScreenLocation(latLng)
                val hitFeatures = map.queryRenderedFeatures(screenPoint, AQI_PINS_LAYER)
                val hitId = hitFeatures.firstOrNull()?.getStringProperty("locId")
                if (hitId != null) {
                    val matched = latestSavedLocations.firstOrNull { it.id == hitId }
                    if (matched != null) {
                        latestOnSelectSaved(matched)
                        return@addOnMapClickListener true
                    }
                }
                latestOnMapTap(latLng.latitude, latLng.longitude)
                true
            }

            mapLibreMap = map
        }
    }

    // Smooth in-place zoom when user taps + / - buttons
    LaunchedEffect(mapLibreMap, zoomCommand) {
        val map = mapLibreMap ?: return@LaunchedEffect
        val delta = zoomCommand?.second ?: return@LaunchedEffect
        map.animateCamera(CameraUpdateFactory.zoomBy(delta.toDouble()), 260)
    }

    // Smooth camera animation when location or route bounds change
    LaunchedEffect(mapLibreMap, cameraMoveToken, routeOptions, selectedRouteIndex, isRouteMode) {
        val map = mapLibreMap ?: return@LaunchedEffect
        val activeRoute = if (isRouteMode) {
            routeOptions.getOrNull(selectedRouteIndex) ?: routeOptions.firstOrNull()
        } else {
            null
        }

        if (activeRoute != null && activeRoute.points.size >= 2) {
            val boundsBuilder = LatLngBounds.Builder()
            activeRoute.points.forEach { pt ->
                boundsBuilder.include(LatLng(pt.latitude, pt.longitude))
            }
            val horizPad = with(density) { 48.dp.roundToPx() }
            val topPad = with(density) { 210.dp.roundToPx() }
            val bottomPad = with(density) { 210.dp.roundToPx() }
            runCatching {
                map.animateCamera(
                    CameraUpdateFactory.newLatLngBounds(
                        boundsBuilder.build(),
                        horizPad,
                        topPad,
                        horizPad,
                        bottomPad
                    ),
                    550
                )
            }
        } else {
            map.animateCamera(
                CameraUpdateFactory.newCameraPosition(
                    CameraPosition.Builder()
                        .target(LatLng(centerLat, centerLon))
                        .zoom(zoom.toDouble())
                        .build()
                ),
                450
            )
        }
    }

    // Update native MapLibre GeoJSON sources for clean AQI pins and OSRM route polylines
    LaunchedEffect(
        mapStyle,
        savedLocations,
        savedSnapshots,
        activeLocation,
        activeAqi,
        isRouteMode,
        routeOrigin,
        routeDestination,
        routeOptions,
        selectedRouteIndex
    ) {
        val style = mapStyle ?: return@LaunchedEffect

        // 1. Update Route Polylines & Endpoints
        val altFeatures = mutableListOf<Feature>()
        val mainFeatures = mutableListOf<Feature>()
        val endpointFeatures = mutableListOf<Feature>()

        if (isRouteMode) {
            routeOptions.forEachIndexed { idx, opt ->
                if (opt.points.size >= 2) {
                    val line = LineString.fromLngLats(
                        opt.points.map { Point.fromLngLat(it.longitude, it.latitude) }
                    )
                    if (idx == selectedRouteIndex) {
                        mainFeatures.add(Feature.fromGeometry(line))
                    } else {
                        altFeatures.add(Feature.fromGeometry(line))
                    }
                }
            }
            routeOrigin?.let { orig ->
                val f = Feature.fromGeometry(Point.fromLngLat(orig.longitude, orig.latitude))
                f.addStringProperty("color", colorToHex(AqiGoodColor.toArgb()))
                endpointFeatures.add(f)
            }
            routeDestination?.let { dest ->
                val f = Feature.fromGeometry(Point.fromLngLat(dest.longitude, dest.latitude))
                f.addStringProperty("color", colorToHex(AppleSystemBlue.toArgb()))
                endpointFeatures.add(f)
            }
        }

        style.getSourceAs<GeoJsonSource>(ROUTE_ALT_SOURCE)
            ?.setGeoJson(FeatureCollection.fromFeatures(altFeatures))
        style.getSourceAs<GeoJsonSource>(ROUTE_MAIN_SOURCE)
            ?.setGeoJson(FeatureCollection.fromFeatures(mainFeatures))
        style.getSourceAs<GeoJsonSource>(ROUTE_ENDPOINTS_SOURCE)
            ?.setGeoJson(FeatureCollection.fromFeatures(endpointFeatures))

        // 2. Update Single Clean AQI Pin per actual location (never duplicate pins in one city)
        val pinFeatures = mutableListOf<Feature>()
        if (!isRouteMode) {
            savedLocations.forEach { loc ->
                val isActive = loc.id == activeLocation.id ||
                    (abs(loc.latitude - activeLocation.latitude) < 0.03 &&
                        abs(loc.longitude - activeLocation.longitude) < 0.03)
                if (!isActive) {
                    val aqi = savedSnapshots[loc.id]?.usAqi ?: return@forEach
                    val iconId = ensurePinBitmap(
                        mapStyle = style,
                        context = context,
                        aqi = aqi,
                        highlighted = false
                    )
                    val feature = Feature.fromGeometry(Point.fromLngLat(loc.longitude, loc.latitude))
                    feature.addStringProperty("iconId", iconId)
                    feature.addStringProperty("locId", loc.id)
                    pinFeatures.add(feature)
                }
            }

            if (activeAqi != null) {
                val iconId = ensurePinBitmap(
                    mapStyle = style,
                    context = context,
                    aqi = activeAqi,
                    highlighted = true
                )
                val feature = Feature.fromGeometry(
                    Point.fromLngLat(activeLocation.longitude, activeLocation.latitude)
                )
                feature.addStringProperty("iconId", iconId)
                feature.addStringProperty("locId", activeLocation.id)
                pinFeatures.add(feature)
            }
        }

        style.getSourceAs<GeoJsonSource>(AQI_PINS_SOURCE)
            ?.setGeoJson(FeatureCollection.fromFeatures(pinFeatures))
    }

    AndroidView(
        factory = { mapView },
        modifier = modifier.testTag("maplibre_aqi_map_view")
    )
}

private fun installOverlaySourcesAndLayers(style: Style) {
    style.addSource(GeoJsonSource(ROUTE_ALT_SOURCE))
    style.addSource(GeoJsonSource(ROUTE_MAIN_SOURCE))
    style.addSource(GeoJsonSource(ROUTE_ENDPOINTS_SOURCE))
    style.addSource(GeoJsonSource(AQI_PINS_SOURCE))

    // Alternate route (white casing + soft gray line)
    style.addLayer(
        LineLayer(ROUTE_ALT_CASING_LAYER, ROUTE_ALT_SOURCE).withProperties(
            PropertyFactory.lineColor("#FFFFFF"),
            PropertyFactory.lineWidth(9f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
            PropertyFactory.lineOpacity(0.85f)
        )
    )
    style.addLayer(
        LineLayer(ROUTE_ALT_LAYER, ROUTE_ALT_SOURCE).withProperties(
            PropertyFactory.lineColor("#9CA3AF"),
            PropertyFactory.lineWidth(5.5f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
        )
    )

    // Primary selected route (Apple Maps blue with crisp white casing)
    style.addLayer(
        LineLayer(ROUTE_MAIN_CASING_LAYER, ROUTE_MAIN_SOURCE).withProperties(
            PropertyFactory.lineColor("#FFFFFF"),
            PropertyFactory.lineWidth(10.5f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
        )
    )
    style.addLayer(
        LineLayer(ROUTE_MAIN_LAYER, ROUTE_MAIN_SOURCE).withProperties(
            PropertyFactory.lineColor("#007AFF"),
            PropertyFactory.lineWidth(6.5f),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND)
        )
    )

    // Route start & destination circle markers
    style.addLayer(
        CircleLayer(ROUTE_ENDPOINTS_LAYER, ROUTE_ENDPOINTS_SOURCE).withProperties(
            PropertyFactory.circleRadius(8f),
            PropertyFactory.circleColor(Expression.get("color")),
            PropertyFactory.circleStrokeWidth(3f),
            PropertyFactory.circleStrokeColor("#FFFFFF")
        )
    )

    // Clean circular AQI badges rendered natively on GPU
    style.addLayer(
        SymbolLayer(AQI_PINS_LAYER, AQI_PINS_SOURCE).withProperties(
            PropertyFactory.iconImage(Expression.get("iconId")),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true)
        )
    )
}

private fun ensurePinBitmap(
    mapStyle: Style,
    context: Context,
    aqi: Int,
    highlighted: Boolean
): String {
    val iconId = "aqi_badge_${aqi}_${if (highlighted) "lg" else "sm"}"
    if (mapStyle.getImage(iconId) != null) return iconId

    val density = context.resources.displayMetrics.density
    val sizeDp = if (highlighted) 46f else 38f
    val sizePx = (sizeDp * density).toInt().coerceAtLeast(48)
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val center = sizePx / 2f
    val pad = 3.5f * density
    val radius = center - pad
    val fillColor = AqiCategory.fromUsAqi(aqi).accentColor.toArgb()

    // Subtle soft drop shadow
    val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(42, 0, 0, 0)
        this.style = Paint.Style.FILL
    }
    canvas.drawCircle(center, center + 1.5f * density, radius + 0.5f * density, shadowPaint)

    // Crisp white Apple-style outer border
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        this.style = Paint.Style.FILL
    }
    canvas.drawCircle(center, center, radius, borderPaint)

    // Colored AQI circle interior
    val strokePx = (if (highlighted) 3.0f else 2.2f) * density
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        this.style = Paint.Style.FILL
    }
    canvas.drawCircle(center, center, radius - strokePx, fillPaint)

    // Crisp centered AQI number
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textAlign = Paint.Align.CENTER
        textSize = (if (highlighted) 14f else 12f) * density
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val textY = center - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(aqi.toString(), center, textY, textPaint)

    mapStyle.addImage(iconId, bitmap)
    return iconId
}

private fun colorToHex(argb: Int): String {
    return String.format("#%06X", 0xFFFFFF and argb)
}
