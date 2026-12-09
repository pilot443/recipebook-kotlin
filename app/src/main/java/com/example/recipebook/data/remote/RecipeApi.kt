// REST API: Не менее 1 реального внешнего источника. Использовать TheMealDB API.

package com.example.recipebook.data.remote

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import retrofit2.http.GET
import retrofit2.http.Query

interface RecipeApi {

    @GET("categories.php")
    suspend fun categories(): CategoriesResponse

    @GET("filter.php")
    suspend fun byCategory(@Query("c") category: String): PreviewsResponse

    @GET("filter.php")
    suspend fun byIngredient(@Query("i") ingredient: String): PreviewsResponse

    @GET("search.php")
    suspend fun search(@Query("s") query: String): MealsResponse

    @GET("lookup.php")
    suspend fun lookup(@Query("i") id: String): MealsResponse

    @GET("random.php")
    suspend fun random(): MealsResponse
}

@Serializable
data class CategoriesResponse(
    val categories: List<CategoryDto> = emptyList()
)

@Serializable
data class CategoryDto(
    val idCategory: String,
    val strCategory: String,
    val strCategoryThumb: String,
    val strCategoryDescription: String = ""
)

@Serializable
data class PreviewsResponse(
    val meals: List<PreviewDto>? = null
)

@Serializable
data class PreviewDto(
    val idMeal: String,
    val strMeal: String,
    val strMealThumb: String
)

@Serializable
data class MealsResponse(
    val meals: List<JsonObject>? = null
)
