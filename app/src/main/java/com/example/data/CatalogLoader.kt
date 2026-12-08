package com.example.data

import android.content.Context
import android.util.Log
import com.example.model.ItemCategory
import com.example.model.ShopItem
import org.json.JSONObject

object CatalogLoader {
    private const val TAG = "CatalogLoader"

    fun loadCatalog(context: Context): List<ShopItem> {
        return try {
            val rawJson = context.assets.open("shop_catalog.json")
                .bufferedReader()
                .use { it.readText() }
            parseCatalogJson(rawJson)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read shop_catalog.json", e)
            emptyList()
        }
    }

    fun parseCatalogJson(rawJson: String): List<ShopItem> {
        val root = JSONObject(rawJson)
        val array = root.getJSONArray("items")
        val items = ArrayList<ShopItem>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            items.add(
                ShopItem(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    category = ItemCategory.fromRaw(obj.getString("category")),
                    price = obj.optInt("price", 0),
                    description = obj.optString("description", ""),
                    primaryColorHex = obj.optString("primaryColor", "#333333"),
                    secondaryColorHex = obj.optString("secondaryColor", "#999999"),
                    moodBonus = obj.optInt("moodBonus", 0),
                    energyBonus = obj.optInt("energyBonus", 0),
                    hungerBonus = obj.optInt("hungerBonus", 0),
                    sleepBonus = obj.optInt("sleepBonus", 0),
                    hygieneBonus = obj.optInt("hygieneBonus", 0),
                    comfortBonus = obj.optInt("comfortBonus", 0),
                    starter = obj.optBoolean("starter", false),
                    requiredKarma = obj.optInt("requiredKarma", 0),
                    streetCredTier = obj.optString("streetCredTier", ""),
                )
            )
        }
        return items
    }
}
