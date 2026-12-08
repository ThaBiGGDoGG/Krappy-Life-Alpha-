package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocalAtm
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AuctionItem
import com.example.model.KrappySave
import com.example.simulation.AuctionHouseEngine
import com.example.ui.components.PixelPanel
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.BrickDark
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.SteelPanel
import com.example.ui.theme.StreetAmber

@Composable
fun AuctionHouseScreen(
    save: KrappySave,
    onBidAuction: (AuctionItem, Long) -> Unit,
    onBuyoutAuction: (AuctionItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    var auctions by remember { mutableStateOf(AuctionHouseEngine.INITIAL_AUCTIONS) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltBlack)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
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
                ) {
                    Icon(Icons.Default.Gavel, contentDescription = null, tint = StreetAmber)
                    Text(
                        text = "MULTIPLAYER AUCTION HOUSE",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = ChalkWhite,
                    )
                }
                Text(
                    text = "CASH: $${save.coins}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = BodegaGreen,
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(auctions) { item ->
                AuctionItemCard(
                    item = item,
                    playerCoins = save.coins,
                    onBid = {
                        val (updatedSave, updatedItem) = AuctionHouseEngine.placeBid(save, item, item.currentBid + 50L)
                        if (updatedItem != null) {
                            auctions = auctions.map { if (it.id == item.id) updatedItem else it }
                            onBidAuction(updatedItem, updatedItem.currentBid)
                        }
                    },
                    onBuyout = {
                        val (updatedSave, _) = AuctionHouseEngine.buyoutAuction(save, item)
                        auctions = auctions.filter { it.id != item.id }
                        onBuyoutAuction(item)
                    },
                )
            }
        }
    }
}

@Composable
private fun AuctionItemCard(
    item: AuctionItem,
    playerCoins: Long,
    onBid: () -> Unit,
    onBuyout: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = BrickDark),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.5.dp, BorderPixel, RoundedCornerShape(8.dp)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = item.itemName.uppercase(),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = ChalkWhite,
                )
                Text(
                    text = "Seller: ${item.sellerName} • Top Bid: ${item.topBidderName}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                    color = ChalkWhite.copy(alpha = 0.75f),
                )
                Text(
                    text = "Current Bid: \$${item.currentBid} | Buyout: \$${item.buyoutPrice}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = StreetAmber,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.End) {
                Button(
                    onClick = onBid,
                    enabled = playerCoins >= item.currentBid + 50L,
                    colors = ButtonDefaults.buttonColors(containerColor = StreetAmber, contentColor = AsphaltBlack),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(text = "BID \$${item.currentBid + 50}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp))
                }
                Button(
                    onClick = onBuyout,
                    enabled = playerCoins >= item.buyoutPrice,
                    colors = ButtonDefaults.buttonColors(containerColor = BodegaGreen, contentColor = AsphaltBlack),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(text = "BUY \$${item.buyoutPrice}", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}
