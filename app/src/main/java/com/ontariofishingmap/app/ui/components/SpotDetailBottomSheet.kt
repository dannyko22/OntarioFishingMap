package com.ontariofishingmap.app.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.model.LatLng
import com.ontariofishingmap.app.data.ConsumptionAdvisoryEntity
import com.ontariofishingmap.app.data.FishingSpotEntity
import com.ontariofishingmap.app.ui.AnglerFormatters
import com.ontariofishingmap.app.ui.POPULATION_GENERAL
import com.ontariofishingmap.app.ui.POPULATION_SENSITIVE
import com.ontariofishingmap.app.ui.SafetyTier
import com.ontariofishingmap.app.ui.theme.CautionAmber
import com.ontariofishingmap.app.ui.theme.DangerRed
import com.ontariofishingmap.app.ui.theme.LakeTeal
import com.ontariofishingmap.app.ui.theme.SafeGreen
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpotDetailBottomSheet(
    spot: FishingSpotEntity,
    userLocation: LatLng?,
    isFavorite: Boolean,
    advisories: List<ConsumptionAdvisoryEntity>,
    isLoadingAdvisories: Boolean,
    selectedPopulationType: String,
    selectedAdvisorySpecies: String?,
    onToggleFavorite: () -> Unit,
    onPopulationTypeSelected: (String) -> Unit,
    onAdvisorySpeciesSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

    val speciesList = remember(spot, advisories) {
        val fromSpot = spot.speciesList
        if (fromSpot.isNotEmpty()) fromSpot
        else advisories.map { it.species }.distinct().sorted()
    }

    val speciesSafetyMap = remember(advisories, selectedPopulationType) {
        AnglerFormatters.speciesBestSafetyTier(advisories, selectedPopulationType)
    }

    val distanceLabel = remember(spot, userLocation) {
        userLocation?.let { loc ->
            val km = AnglerFormatters.distanceKm(loc.latitude, loc.longitude, spot.latitude, spot.longitude)
            "${AnglerFormatters.formatDistanceKm(km)} away"
        }
    }

    val activeSpecies = selectedAdvisorySpecies ?: speciesList.firstOrNull()
    val displayedAdvisories = remember(advisories, activeSpecies, selectedPopulationType) {
        advisories.filter {
            it.species == activeSpecies && it.populationType.equals(selectedPopulationType, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = spot.name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (spot.location.isNotBlank() && spot.location != "N/A") {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = spot.location,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (distanceLabel != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = distanceLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%.4f° N, %.4f° W • %d Guide",
                                    spot.latitude,
                                    kotlin.math.abs(spot.longitude),
                                    spot.guideYear
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (isFavorite) "Remove from favorites" else "Save to favorites",
                            tint = if (isFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { openDirections(context, spot) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Directions,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Directions")
                    }

                    OutlinedButton(
                        onClick = { openAdvisoryUrl(context, spot.advisoryUrl) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.OpenInBrowser,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Official Guide")
                    }

                    FilledTonalIconButton(
                        onClick = { shareSpot(context, spot) }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share fishing spot"
                        )
                    }
                }
            }

            item {
                HorizontalDivider()
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Fish Species (${speciesList.size}) & ${spot.guideYear} Advisories",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Dot color shows best safe eating rating for each species",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (speciesList.isNotEmpty()) {
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(speciesList, key = { it }) { species ->
                            val safetyTier = speciesSafetyMap[species] ?: SafetyTier.UNKNOWN
                            FilterChip(
                                selected = species == activeSpecies,
                                onClick = { onAdvisorySpeciesSelected(species) },
                                leadingIcon = if (safetyTier != SafetyTier.UNKNOWN) {
                                    {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(safetyColorFor(safetyTier))
                                        )
                                    }
                                } else null,
                                label = { Text(species) }
                            )
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            listOf(POPULATION_GENERAL, POPULATION_SENSITIVE).forEachIndexed { index, pop ->
                                SegmentedButton(
                                    selected = selectedPopulationType == pop,
                                    onClick = { onPopulationTypeSelected(pop) },
                                    shape = SegmentedButtonDefaults.itemShape(index = index, count = 2)
                                ) {
                                    Text(if (pop == POPULATION_GENERAL) "General Population" else "Sensitive Group")
                                }
                            }
                        }
                        if (selectedPopulationType == POPULATION_SENSITIVE) {
                            Text(
                                text = "Sensitive group: children under 15 and people who are pregnant or may become pregnant.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (isLoadingAdvisories) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            } else if (displayedAdvisories.isEmpty()) {
                item {
                    Text(
                        text = "No offline advisory rows for this selection. Check the Official Guide for details.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(displayedAdvisories, key = { it.id }) { advisory ->
                    AdvisoryRowCard(advisory = advisory)
                }
            }
        }
    }
}

private fun safetyColorFor(tier: SafetyTier): Color = when (tier) {
    SafetyTier.GREAT -> SafeGreen
    SafetyTier.MODERATE -> LakeTeal
    SafetyTier.LIMITED -> CautionAmber
    SafetyTier.DO_NOT_EAT -> DangerRed
    SafetyTier.UNKNOWN -> LakeTeal
}

@Composable
private fun AdvisoryRowCard(advisory: ConsumptionAdvisoryEntity) {
    val tier = AnglerFormatters.safetyTierForMeals(advisory.mealsPerMonth)
    val badgeColor = safetyColorFor(tier)
    val mealsInt = advisory.mealsPerMonth.trim().toIntOrNull()
    val badgeLabel = when {
        mealsInt == null -> advisory.mealsPerMonth
        mealsInt <= 0 -> "Catch & Release (0/mo)"
        mealsInt == 1 -> "1 meal / mo"
        else -> "$mealsInt meals / mo"
    }
    val formattedLength = remember(advisory.lengthCategory) {
        AnglerFormatters.formatLengthWithInches(advisory.lengthCategory)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        tonalElevation = 1.dp,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formattedLength,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                if (advisory.cause.isNotBlank()) {
                    Text(
                        text = "Advisory cause: ${advisory.cause}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = badgeColor
            ) {
                Text(
                    text = badgeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

private fun openDirections(context: Context, spot: FishingSpotEntity) {
    val label = Uri.encode(spot.name)
    val geoUri = Uri.parse("geo:${spot.latitude},${spot.longitude}?q=${spot.latitude},${spot.longitude}($label)")
    val intent = Intent(Intent.ACTION_VIEW, geoUri)
    runCatching { context.startActivity(intent) }
}

private fun shareSpot(context: Context, spot: FishingSpotEntity) {
    val speciesPreview = spot.speciesList.take(8).joinToString(", ")
    val moreCount = (spot.speciesList.size - 8).coerceAtLeast(0)
    val speciesText = if (moreCount > 0) "$speciesPreview (+$moreCount more)" else speciesPreview
    val mapsUrl = "https://maps.google.com/?q=${spot.latitude},${spot.longitude}"
    val shareText = buildString {
        appendLine("Fishing Spot: ${spot.name}")
        if (spot.location.isNotBlank() && spot.location != "N/A") {
            appendLine(spot.location)
        }
        if (speciesText.isNotBlank()) {
            appendLine("Species: $speciesText")
        }
        append("Map: $mapsUrl")
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Ontario Fishing Spot: ${spot.name}")
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, "Share fishing spot")) }
}

private fun openAdvisoryUrl(context: Context, rawUrl: String) {
    val safeUrl = if (rawUrl.startsWith("http://")) {
        rawUrl.replaceFirst("http://", "https://")
    } else {
        rawUrl
    }
    val uri = Uri.parse(safeUrl)
    runCatching {
        CustomTabsIntent.Builder().build().launchUrl(context, uri)
    }.onFailure {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        }
    }
}
