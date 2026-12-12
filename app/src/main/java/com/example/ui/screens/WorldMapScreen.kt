package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Deck
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.KrappySave
import com.example.simulation.BillboardData
import com.example.simulation.BillboardsEngine
import com.example.simulation.DailyMissionEngine
import com.example.simulation.NeighborhoodLocation
import com.example.simulation.SurvivalEngine
import com.example.simulation.WorldMapEngine
import com.example.ui.components.PixelPanel
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AshGrey
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.BrickDark
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.RainCyan
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber

@Composable
fun WorldMapScreen(
    save: KrappySave,
    onSelectLocation: (String) -> Unit,
    billboards: List<BillboardData> = BillboardsEngine.BILLBOARDS,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltBlack)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PixelPanel(borderColor = StreetAmber) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.Explore, contentDescription = null, tint = StreetAmber)
                    Column {
                        Text(
                            text = "LOS ANGELES NEIGHBORHOOD MAP",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ChalkWhite,
                        )
                        Text(
                            text = "${WorldMapEngine.LOCATIONS.size} LA LOCATIONS • TAP TO TRAVEL & EXPLORE",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = AshGrey,
                        )
                    }
                }
                Surface(
                    color = SteelPanel,
                    shape = RoundedCornerShape(4.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, RainCyan),
                ) {
                    Text(
                        text = "LA DISTRICTS",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                        color = RainCyan,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    )
                }
            }
        }

        // Dynamic Admin-Managed Neighborhood Billboards
        if (billboards.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                items(billboards, key = { it.id }) { bb ->
                    val accent = parseHexColor(bb.accentColorHex)
                    Surface(
                        color = BrickDark,
                        shape = RoundedCornerShape(6.dp),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, accent),
                        modifier = Modifier
                            .width(235.dp)
                            .clickable { onSelectLocation(bb.locationId) },
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "BILLBOARD • ${bb.sponsor}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = bb.message,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.5.sp),
                                color = ChalkWhite,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(WorldMapEngine.LOCATIONS, key = { it.id }) { loc ->
                LocationCard(
                    location = loc,
                    onClick = { onSelectLocation(loc.id) },
                )
            }
        }
    }
}

@Composable
private fun LocationCard(
    location: NeighborhoodLocation,
    onClick: () -> Unit,
) {
    val icon = when (location.iconName) {
        "Home" -> Icons.Default.Home
        "Delete" -> Icons.Default.Delete
        "Storefront" -> Icons.Default.Storefront
        "Build" -> Icons.Default.Build
        "Fastfood" -> Icons.Default.Fastfood
        "Mic" -> Icons.Default.Mic
        "LocalLaundryService" -> Icons.Default.LocalLaundryService
        "FitnessCenter" -> Icons.Default.FitnessCenter
        "Train" -> Icons.Default.Train
        "LocalPolice" -> Icons.Default.LocalPolice
        "LocalDining" -> Icons.Default.LocalDining
        "Deck" -> Icons.Default.Deck
        "Shield" -> Icons.Default.Security
        else -> Icons.Default.LocationCity
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = BrickDark),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(118.dp)
            .border(1.dp, BorderPixel, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag("map_loc_${location.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = StreetAmber, modifier = Modifier.size(20.dp))
                Text(
                    text = location.areaCode,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = AshGrey,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = location.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                    color = ChalkWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = location.description,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 9.5.sp, lineHeight = 12.sp),
                    color = ChalkWhite.copy(alpha = 0.75f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
