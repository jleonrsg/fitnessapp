package com.appfitness.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Open Food Facts — base de datos abierta de alimentos (licencia ODbL).
 * Se consume en vivo (decisión Sprint 2/4 del agent.md). Base URL propia
 * (https://world.openfoodfacts.org/) vía Retrofit @Named("offRetrofit").
 */
interface OpenFoodFactsApi {

    @GET("api/v2/product/{barcode}")
    suspend fun getProductByBarcode(
        @Path("barcode") barcode: String,
        @Query("fields") fields: String = "code,product_name,brands,nutriments"
    ): OffProductResponse

    @GET("cgi/search.pl")
    suspend fun searchProducts(
        @Query("search_terms") query: String,
        @Query("search_simple") simple: Int = 1,
        @Query("action") action: String = "process",
        @Query("json") json: Int = 1,
        @Query("page_size") pageSize: Int = 20,
        @Query("fields") fields: String = "code,product_name,brands,nutriments"
    ): OffSearchResponse
}

data class OffProductResponse(
    val status: Int,
    val product: OffProduct?
)

data class OffSearchResponse(
    val count: Int,
    val products: List<OffProduct>
)

data class OffProduct(
    val code: String?,
    @SerializedName("product_name") val productName: String?,
    val brands: String?,
    val nutriments: OffNutriments?
)

data class OffNutriments(
    @SerializedName("energy-kcal_100g") val kcalPer100g: Float?,
    @SerializedName("proteins_100g") val proteinPer100g: Float?,
    @SerializedName("carbohydrates_100g") val carbsPer100g: Float?,
    @SerializedName("fat_100g") val fatPer100g: Float?
)
