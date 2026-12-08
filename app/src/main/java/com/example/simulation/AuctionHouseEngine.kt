package com.example.simulation

import com.example.model.AuctionItem
import com.example.model.KrappySave

object AuctionHouseEngine {

    val INITIAL_AUCTIONS = listOf(
        AuctionItem(
            id = "auc_1",
            sellerId = "sys_player_1",
            sellerName = "DTLA_Kingpin",
            itemName = "Gold Diamond Rolex Chain",
            itemCategory = "GEAR",
            currentBid = 350L,
            buyoutPrice = 650L,
            topBidderName = "SkidRowBoss",
            expiresAtEpochMs = System.currentTimeMillis() + 3600_000L,
        ),
        AuctionItem(
            id = "auc_2",
            sellerId = "sys_player_2",
            sellerName = "ShatterProof99",
            itemName = "Armored Steel Window Glazing",
            itemCategory = "APARTMENT",
            currentBid = 120L,
            buyoutPrice = 250L,
            topBidderName = "ThaBiGGDoGG",
            expiresAtEpochMs = System.currentTimeMillis() + 7200_000L,
        ),
        AuctionItem(
            id = "auc_3",
            sellerId = "sys_player_3",
            sellerName = "AluottoPD",
            itemName = "LAPD Tactical Riot Helmet",
            itemCategory = "HATS",
            currentBid = 500L,
            buyoutPrice = 999L,
            topBidderName = "Anonymous",
            expiresAtEpochMs = System.currentTimeMillis() + 1800_000L,
        ),
        AuctionItem(
            id = "auc_4",
            sellerId = "sys_player_4",
            sellerName = "DoorSmashFan",
            itemName = "Cyberpunk Neon Loft Blueprint",
            itemCategory = "APARTMENT",
            currentBid = 800L,
            buyoutPrice = 1500L,
            topBidderName = "KrappyKing",
            expiresAtEpochMs = System.currentTimeMillis() + 5400_000L,
        ),
    )

    fun placeBid(save: KrappySave, auction: AuctionItem, bidAmount: Long): Pair<KrappySave, AuctionItem?> {
        if (save.coins < bidAmount || bidAmount <= auction.currentBid) {
            return Pair(save, null)
        }
        val updatedSave = save.copy(
            coins = save.coins - bidAmount,
            totalSpent = save.totalSpent + bidAmount,
        )
        val updatedAuction = auction.copy(
            currentBid = bidAmount,
            topBidderName = "You (Krappy)",
        )
        return Pair(updatedSave, updatedAuction)
    }

    fun buyoutAuction(save: KrappySave, auction: AuctionItem): Pair<KrappySave, AuctionItem?> {
        if (save.coins < auction.buyoutPrice) {
            return Pair(save, null)
        }
        val updatedSave = save.copy(
            coins = save.coins - auction.buyoutPrice,
            totalSpent = save.totalSpent + auction.buyoutPrice,
        )
        return Pair(updatedSave, null)
    }
}
