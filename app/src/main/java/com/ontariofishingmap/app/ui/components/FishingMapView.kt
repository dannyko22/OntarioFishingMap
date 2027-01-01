package com.ontariofishingmap.app.ui.components

import android.content.Context
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.maps.android.clustering.Cluster
import com.google.maps.android.clustering.ClusterItem
import com.google.maps.android.clustering.ClusterManager
import com.google.maps.android.clustering.algo.NonHierarchicalViewBasedAlgorithm
import com.google.maps.android.clustering.view.DefaultClusterRenderer
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapEffect
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.MapsComposeExperimentalApi
import com.ontariofishingmap.app.data.FishingSpotEntity
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

data class FishingSpotClusterItem(
    val spot: FishingSpotEntity,
    val isFavorite: Boolean
) : ClusterItem {
    private val latLng = LatLng(spot.latitude, spot.longitude)
    val speciesCount: Int = spot.speciesList.size

    override fun getPosition(): LatLng = latLng
    override fun getTitle(): String = spot.name
    override fun getSnippet(): String = spot.location
    override fun getZIndex(): Float = if (isFavorite) 2f else 1f
}

private class FishingClusterRenderer(
    context: Context,
    map: GoogleMap,
    clusterManager: ClusterManager<FishingSpotClusterItem>,
    private val iconCache: FishingMarkerIconCache
) : DefaultClusterRenderer<FishingSpotClusterItem>(context, map, clusterManager) {

    init {
        minClusterSize = 4
    }

    override fun onBeforeClusterItemRendered(
        item: FishingSpotClusterItem,
        markerOptions: MarkerOptions
    ) {
        markerOptions
            .icon(iconCache.getSpotIcon(item.speciesCount, item.isFavorite))
            .anchor(0.5f, 1.0f)
            .zIndex(if (item.isFavorite) 2f else 1f)
    }

    override fun onClusterItemUpdated(item: FishingSpotClusterItem, marker: Marker) {
        marker.setIcon(iconCache.getSpotIcon(item.speciesCount, item.isFavorite))
        marker.zIndex = if (item.isFavorite) 2f else 1f
    }

    override fun onBeforeClusterRendered(
        cluster: Cluster<FishingSpotClusterItem>,
        markerOptions: MarkerOptions
    ) {
        markerOptions
            .icon(iconCache.getClusterIcon(cluster.size))
            .anchor(0.5f, 0.5f)
    }

    override fun onClusterUpdated(cluster: Cluster<FishingSpotClusterItem>, marker: Marker) {
        marker.setIcon(iconCache.getClusterIcon(cluster.size))
    }

    override fun shouldRenderAsCluster(cluster: Cluster<FishingSpotClusterItem>): Boolean =
        cluster.size >= 4
}

@OptIn(MapsComposeExperimentalApi::class)
@Composable
fun FishingMapView(
    spots: List<FishingSpotEntity>,
    favoriteIds: Set<String>,
    cameraPositionState: CameraPositionState,
    mapType: MapType,
    hasLocationPermission: Boolean,
    onSpotClick: (FishingSpotEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val currentOnSpotClick by rememberUpdatedState(onSpotClick)
    val iconCache = remember(context) { FishingMarkerIconCache(context) }

    var clusterManager by remember { mutableStateOf<ClusterManager<FishingSpotClusterItem>?>(null) }

    val clusterItems = remember(spots, favoriteIds) {
        spots.map { spot ->
            FishingSpotClusterItem(
                spot = spot,
                isFavorite = spot.id in favoriteIds
            )
        }
    }

    val mapProperties = remember(mapType, hasLocationPermission) {
        MapProperties(
            isMyLocationEnabled = hasLocationPermission,
            mapType = mapType
        )
    }

    val mapUiSettings = remember {
        MapUiSettings(
            compassEnabled = true,
            myLocationButtonEnabled = false,
            zoomControlsEnabled = false,
            mapToolbarEnabled = false,
            tiltGesturesEnabled = false
        )
    }

    // Re-cluster cleanly when filtered items or favorites change
    LaunchedEffect(clusterManager, clusterItems) {
        val manager = clusterManager ?: return@LaunchedEffect
        manager.clearItems()
        manager.addItems(clusterItems)
        manager.cluster()
    }

    // Trigger viewport clustering only when camera finishes moving (keeps pan/zoom 60 FPS)
    LaunchedEffect(clusterManager, cameraPositionState) {
        val manager = clusterManager ?: return@LaunchedEffect
        snapshotFlow { cameraPositionState.isMoving }
            .distinctUntilChanged()
            .filter { !it }
            .collect {
                manager.onCameraIdle()
            }
    }

    DisposableEffect(Unit) {
        onDispose {
            clusterManager?.clearItems()
            clusterManager = null
        }
    }

    GoogleMap(
        modifier = modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        properties = mapProperties,
        uiSettings = mapUiSettings
    ) {
        MapEffect(Unit) { googleMap ->
            val metrics = context.resources.displayMetrics
            val manager = ClusterManager<FishingSpotClusterItem>(context, googleMap).apply {
                // Viewport-aware algorithm: only clusters items near the visible screen
                algorithm = NonHierarchicalViewBasedAlgorithm<FishingSpotClusterItem>(
                    metrics.widthPixels,
                    metrics.heightPixels
                )
                renderer = FishingClusterRenderer(context, googleMap, this, iconCache).apply {
                    setAnimation(false)
                }
                setOnClusterClickListener { cluster ->
                    val targetZoom = (cameraPositionState.position.zoom + 2f).coerceAtMost(16f)
                    coroutineScope.launch {
                        cameraPositionState.animate(
                            update = CameraUpdateFactory.newLatLngZoom(cluster.position, targetZoom),
                            durationMs = 350
                        )
                    }
                    true
                }
                setOnClusterItemClickListener { item ->
                    currentOnSpotClick(item.spot)
                    true
                }
            }
            googleMap.setOnMarkerClickListener(manager)
            clusterManager = manager
        }
    }
}
