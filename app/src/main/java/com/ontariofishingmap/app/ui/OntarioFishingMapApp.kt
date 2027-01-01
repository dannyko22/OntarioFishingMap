package com.ontariofishingmap.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.rememberCameraPositionState
import com.ontariofishingmap.app.ui.components.AboutDialog
import com.ontariofishingmap.app.ui.components.AdMobBanner
import com.ontariofishingmap.app.ui.components.FishingMapView
import com.ontariofishingmap.app.ui.components.NearbyAndFavoritesBottomSheet
import com.ontariofishingmap.app.ui.components.SearchAndFilterOverlay
import com.ontariofishingmap.app.ui.components.SpotDetailBottomSheet
import com.ontariofishingmap.app.ui.theme.LakeTeal
import com.ontariofishingmap.app.ui.theme.PineGreen
import com.ontariofishingmap.app.ui.theme.SunsetAmber
import kotlinx.coroutines.launch

val DEFAULT_ONTARIO_LOCATION = LatLng(44.000559, -79.484977)

@Composable
fun OntarioFishingMapApp(
    viewModel: FishingMapViewModel,
    userLocation: LatLng?,
    hasLocationPermission: Boolean,
    onRequestLocation: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()

    var showListSheet by remember { mutableStateOf(false) }
    var listSheetInitialTab by remember { mutableIntStateOf(0) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showLegendDialog by remember { mutableStateOf(false) }
    var showLayerMenu by remember { mutableStateOf(false) }
    var hasCenteredOnUser by remember { mutableStateOf(false) }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(DEFAULT_ONTARIO_LOCATION, 8f)
    }

    LaunchedEffect(userLocation) {
        if (userLocation != null && !hasCenteredOnUser) {
            hasCenteredOnUser = true
            cameraPositionState.animate(
                update = CameraUpdateFactory.newLatLngZoom(userLocation, 9f),
                durationMs = 600
            )
        }
    }

    val hasActiveFilter = uiState.selectedSpecies != null || uiState.favoritesOnly

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Surface(
                tonalElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                AdMobBanner()
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            FishingMapView(
                spots = uiState.filteredSpots,
                favoriteIds = uiState.favoriteIds,
                cameraPositionState = cameraPositionState,
                mapType = uiState.mapType,
                hasLocationPermission = hasLocationPermission,
                onSpotClick = { spot -> viewModel.onSpotSelected(spot) }
            )

            // Top search bar + species filter chips
            SearchAndFilterOverlay(
                searchQuery = uiState.searchQuery,
                selectedSpecies = uiState.selectedSpecies,
                favoritesOnly = uiState.favoritesOnly,
                favoriteIds = uiState.favoriteIds,
                availableSpecies = uiState.availableSpecies,
                filteredSpots = uiState.filteredSpots,
                onSearchQueryChange = viewModel::onSearchQueryChanged,
                onSpeciesSelected = viewModel::onSpeciesSelected,
                onFavoritesOnlyToggled = viewModel::onFavoritesOnlyToggled,
                onSpotResultClick = { spot ->
                    viewModel.onSearchQueryChanged("")
                    viewModel.onSpotSelected(spot)
                    coroutineScope.launch {
                        cameraPositionState.animate(
                            update = CameraUpdateFactory.newLatLngZoom(
                                LatLng(spot.latitude, spot.longitude),
                                12f
                            ),
                            durationMs = 550
                        )
                    }
                },
                onAboutClick = { showAboutDialog = true },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
            )

            // Bottom-left: Nearby button + Interactive spot count / filter pill
            if (!uiState.isLoading) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            listSheetInitialTab = 0
                            showListSheet = true
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Explore,
                                contentDescription = null
                            )
                        },
                        text = { Text("Nearby") },
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary
                    )

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        shadowElevation = 4.dp,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                        modifier = Modifier.clickable {
                            if (hasActiveFilter) viewModel.onClearFilters()
                            else showLegendDialog = true
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (hasActiveFilter) SunsetAmber else PineGreen)
                            )
                            Text(
                                text = if (hasActiveFilter) {
                                    "${uiState.filteredSpots.size} matching • Clear"
                                } else {
                                    "${uiState.totalSpotCount} spots • Legend"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium
                            )
                            if (hasActiveFilter) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear filters",
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom-right: Map layer picker, Saved Favorites, My Location
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.End
            ) {
                Box {
                    SmallFloatingActionButton(
                        onClick = { showLayerMenu = true },
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = "Select map layer"
                        )
                    }
                    DropdownMenu(
                        expanded = showLayerMenu,
                        onDismissRequest = { showLayerMenu = false }
                    ) {
                        val layers = listOf(
                            MapType.NORMAL to "Standard Map",
                            MapType.TERRAIN to "Terrain (Contours)",
                            MapType.HYBRID to "Satellite + Labels"
                        )
                        layers.forEach { (type, label) ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (uiState.mapType == type) "✓ $label" else label,
                                        fontWeight = if (uiState.mapType == type) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    viewModel.onMapTypeSelected(type)
                                    showLayerMenu = false
                                }
                            )
                        }
                    }
                }

                SmallFloatingActionButton(
                    onClick = {
                        listSheetInitialTab = 1
                        showListSheet = true
                    },
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    BadgedBox(
                        badge = {
                            if (uiState.favoriteIds.isNotEmpty()) {
                                Badge { Text("${uiState.favoriteIds.size}") }
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bookmarks,
                            contentDescription = "Saved favorites"
                        )
                    }
                }

                FloatingActionButton(
                    onClick = {
                        if (hasLocationPermission && userLocation != null) {
                            coroutineScope.launch {
                                cameraPositionState.animate(
                                    update = CameraUpdateFactory.newLatLngZoom(userLocation, 10f),
                                    durationMs = 500
                                )
                            }
                        } else {
                            onRequestLocation()
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Center on my location"
                    )
                }
            }

            if (uiState.isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }

    val selectedSpot = uiState.selectedSpot
    if (selectedSpot != null) {
        SpotDetailBottomSheet(
            spot = selectedSpot,
            userLocation = userLocation,
            isFavorite = selectedSpot.id in uiState.favoriteIds,
            advisories = uiState.selectedSpotAdvisories,
            isLoadingAdvisories = uiState.isLoadingAdvisories,
            selectedPopulationType = uiState.selectedPopulationType,
            selectedAdvisorySpecies = uiState.selectedAdvisorySpecies,
            onToggleFavorite = { viewModel.onToggleFavorite(selectedSpot.id) },
            onPopulationTypeSelected = viewModel::onPopulationTypeSelected,
            onAdvisorySpeciesSelected = viewModel::onAdvisorySpeciesSelected,
            onDismiss = viewModel::onDismissSpotDetail
        )
    }

    if (showListSheet) {
        val referenceLocation = userLocation ?: cameraPositionState.position.target
        val referenceLabel = if (userLocation != null) "your location" else "map center"
        NearbyAndFavoritesBottomSheet(
            initialTab = listSheetInitialTab,
            referenceLocation = referenceLocation,
            referenceLabel = referenceLabel,
            filteredSpots = uiState.filteredSpots,
            favoriteSpots = uiState.favoriteSpots,
            favoriteIds = uiState.favoriteIds,
            onSpotClick = { spot ->
                showListSheet = false
                viewModel.onSpotSelected(spot)
                coroutineScope.launch {
                    cameraPositionState.animate(
                        update = CameraUpdateFactory.newLatLngZoom(
                            LatLng(spot.latitude, spot.longitude),
                            12f
                        ),
                        durationMs = 550
                    )
                }
            },
            onToggleFavorite = viewModel::onToggleFavorite,
            onDismiss = { showListSheet = false }
        )
    }

    if (showLegendDialog) {
        MapLegendDialog(onDismiss = { showLegendDialog = false })
    }

    if (showAboutDialog) {
        AboutDialog(
            totalSpotCount = uiState.totalSpotCount,
            onDismiss = { showAboutDialog = false }
        )
    }
}

@Composable
private fun MapLegendDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Map Pin Legend") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Each fish pin shows the number of recorded sport fish species at that waterbody.",
                    style = MaterialTheme.typography.bodyMedium
                )
                LegendRow(color = LakeTeal, title = "Standard Fishing Spot", subtitle = "1–7 recorded fish species")
                LegendRow(color = PineGreen, title = "High-Diversity Spot", subtitle = "8+ recorded fish species")
                LegendRow(color = SunsetAmber, title = "Saved Favorite", subtitle = "Bookmarked for quick offline access")
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Got it")
            }
        }
    )
}

@Composable
private fun LegendRow(color: Color, title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
