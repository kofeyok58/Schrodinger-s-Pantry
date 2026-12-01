package com.example.schrdingerspantry.data.remote

import com.google.gson.annotations.SerializedName

data class OpenFoodFactsResponse(
    val status: Int,
    val product: ProductData?,
)

data class ProductData(
    @SerializedName("product_name")
    val productName: String?,
    val brands: String?,
    @SerializedName("image_front_small_url")
    val imageUrl: String?,
)
