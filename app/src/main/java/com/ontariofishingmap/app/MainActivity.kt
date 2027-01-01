package com.ontariofishingmap.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.model.LatLng
import com.ontariofishingmap.app.ui.FishingMapViewModel
import com.ontariofishingmap.app.ui.OntarioFishingMapApp
import com.ontariofishingmap.app.ui.theme.OntarioFishingTheme
import kotlinx.coroutines.tasks.await

class MainActivity : ComponentActivity() {

    private val viewModel: FishingMapViewModel by viewModels {
        FishingMapViewModel.factory((application as OntarioFishingApp).repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        setContent {
            OntarioFishingTheme {
                var hasLocationPermission by remember {
                    mutableStateOf(checkLocationPermission())
                }
                var userLocation by remember { mutableStateOf<LatLng?>(null) }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { permissions ->
                    hasLocationPermission =
                        permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
                }

                LaunchedEffect(Unit) {
                    if (!hasLocationPermission) {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                }

                LaunchedEffect(hasLocationPermission) {
                    if (hasLocationPermission) {
                        userLocation = fetchOntarioLocation(fusedLocationClient)
                    }
                }

                OntarioFishingMapApp(
                    viewModel = viewModel,
                    userLocation = userLocation,
                    hasLocationPermission = hasLocationPermission,
                    onRequestLocation = {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                )
            }
        }
    }

    private fun checkLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchOntarioLocation(
        fusedLocationClient: com.google.android.gms.location.FusedLocationProviderClient
    ): LatLng? {
        return runCatching {
            val location = fusedLocationClient.lastLocation.await() ?: return null
            if (isWithinOntario(location.latitude, location.longitude)) {
                LatLng(location.latitude, location.longitude)
            } else {
                null
            }
        }.getOrNull()
    }

    companion object {
        internal fun isWithinOntario(lat: Double, lon: Double): Boolean =
            lat in 41.0..58.0 && lon in -95.5..-74.0
    }
}
