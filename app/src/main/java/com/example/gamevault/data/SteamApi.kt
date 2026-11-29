package com.example.gamevault.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

// biblioteca do usuário
data class OwnedGamesResponse(val response: OwnedGamesBody)

data class OwnedGamesBody(
    val game_count: Int?,
    val games: List<SteamGame>?
)

data class SteamGame(
    val appid: Int,
    val name: String?,
    val playtime_forever: Int?
)

// jogos mais jogados agora
data class MostPlayedResponse(val response: MostPlayedBody)

data class MostPlayedBody(val ranks: List<MostPlayedEntry>?)

data class MostPlayedEntry(
    val appid: Int,
    val rank: Int?,
    val peak_in_game: Int?
)

interface SteamApi {
    @GET("IPlayerService/GetOwnedGames/v1/")
    suspend fun getOwnedGames(
        @Query("key") key: String,
        @Query("steamid") steamId: String,
        @Query("include_appinfo") includeAppInfo: Int = 1,
        @Query("format") format: String = "json"
    ): OwnedGamesResponse

    @GET("ISteamChartsService/GetMostPlayedGames/v1/")
    suspend fun mostPlayedGames(): MostPlayedResponse
}

object SteamClient {
    val api: SteamApi = Retrofit.Builder()
        .baseUrl("https://api.steampowered.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(SteamApi::class.java)
}

// busca na loja
data class StoreSearchResponse(
    val total: Int?,
    val items: List<StoreSearchItem>?
)

data class StoreSearchItem(
    val id: Int,
    val name: String?,
    val type: String?,
    val tiny_image: String?
)

interface SteamStoreApi {
    @GET("api/storesearch/")

    suspend fun search(
        @Query("term") term: String,
        @Query("l") language: String = "portuguese",
        @Query("cc") country: String = "BR"
    ): StoreSearchResponse

    @GET("api/appdetails")
    suspend fun appDetails(
        @Query("appids") appId: Int,
        @Query("filters") filters: String = "basic"
    ): Map<String, AppDetailsEntry>

    @GET("api/featuredcategories/")
    suspend fun featuredCategories(
        @Query("l") language: String = "portuguese",
        @Query("cc") country: String = "BR"
    ): FeaturedCategoriesResponse

}

object SteamStoreClient {
    val api: SteamStoreApi = Retrofit.Builder()
        .baseUrl("https://store.steampowered.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(SteamStoreApi::class.java)
}

fun steamHeaderUrl(appId: Int) =
    "https://cdn.cloudflare.steamstatic.com/steam/apps/$appId/header.jpg"

data class AppDetailsEntry(val success: Boolean?, val data: AppDetailsData?)

data class AppDetailsData(
    val name: String?,
    val header_image: String?,
    val short_description: String?,
    val recommendations: AppRecommendations?
)

data class AppRecommendations(val total: Int?)

// jogos em destaque na loja (aba Buscar)
data class FeaturedCategoriesResponse(
    val top_sellers: FeaturedCategory?,
    val new_releases: FeaturedCategory?,
    val specials: FeaturedCategory?
)

data class FeaturedCategory(val items: List<FeaturedGame>?)

data class FeaturedGame(
    val id: Int,
    val name: String? = null,
    val small_capsule_image: String? = null,
    val large_capsule_image: String? = null,
    val header_image: String? = null,
    val final_price: Int? = null,
    val original_price: Int? = null,
    val discount_percent: Int? = null,
    val currency: String? = null,
    val subtitle: String? = null
)