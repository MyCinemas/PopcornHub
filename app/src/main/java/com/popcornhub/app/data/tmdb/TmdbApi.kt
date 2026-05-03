package com.popcornhub.app.data.tmdb

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL

data class TmdbResponse(
    @SerializedName("results")
    val results: List<TmdbMovie>
)

data class TmdbMovie(
    @SerializedName("id")
    val id: Int,
    @SerializedName("title")
    val title: String?,
    @SerializedName("name")
    val name: String?,
    @SerializedName("poster_path")
    val posterPath: String?,
    @SerializedName("backdrop_path")
    val backdropPath: String?,
    @SerializedName("overview")
    val overview: String?,
    @SerializedName("release_date")
    val releaseDate: String?,
    @SerializedName("first_air_date")
    val firstAirDate: String?,
    @SerializedName("vote_average")
    val voteAverage: Double?,
    @SerializedName("genre_ids")
    val genreIds: List<Int>?,
    @SerializedName("original_language")
    val originalLanguage: String?,
    @SerializedName("imdb_id")
    val imdbId: String?
)

object TmdbApi {
    private const val BASE_URL = "https://api.themoviedb.org/3"
    private const val API_KEY = "4fca5f8f9af02036405133e4d8b60073"
    private const val IMAGE_BASE_URL = "https://image.tmdb.org/t/p/w500"
    private val gson = Gson()

    val genreMap = mapOf(
        "Action" to 28,
        "Adventure" to 12,
        "Animation" to 16,
        "Comedy" to 35,
        "Crime" to 80,
        "Documentary" to 99,
        "Drama" to 18,
        "Family" to 10751,
        "Fantasy" to 14,
        "History" to 36,
        "Horror" to 27,
        "Music" to 10402,
        "Mystery" to 9648,
        "Romance" to 10749,
        "Science Fiction" to 878,
        "TV Movie" to 10770,
        "Thriller" to 53,
        "War" to 10752,
        "Western" to 37
    )

    suspend fun getPopularMovies(page: Int = 1): TmdbResponse = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/movie/popular?api_key=$API_KEY&page=$page"
        val json = URL(url).readText()
        gson.fromJson(json, TmdbResponse::class.java)
    }

    suspend fun getPopularSeries(page: Int = 1): TmdbResponse = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/tv/popular?api_key=$API_KEY&page=$page"
        val json = URL(url).readText()
        gson.fromJson(json, TmdbResponse::class.java)
    }

    suspend fun searchMovies(query: String, page: Int = 1): TmdbResponse = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/search/movie?api_key=$API_KEY&query=${java.net.URLEncoder.encode(query, "UTF-8")}&page=$page"
        val json = URL(url).readText()
        gson.fromJson(json, TmdbResponse::class.java)
    }

    suspend fun searchSeries(query: String, page: Int = 1): TmdbResponse = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/search/tv?api_key=$API_KEY&query=${java.net.URLEncoder.encode(query, "UTF-8")}&page=$page"
        val json = URL(url).readText()
        gson.fromJson(json, TmdbResponse::class.java)
    }

    suspend fun getMoviesByGenre(genreId: Int, page: Int = 1): TmdbResponse = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/discover/movie?api_key=$API_KEY&with_genres=$genreId&page=$page"
        val json = URL(url).readText()
        gson.fromJson(json, TmdbResponse::class.java)
    }

    suspend fun getSeriesByGenre(genreId: Int, page: Int = 1): TmdbResponse = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/discover/tv?api_key=$API_KEY&with_genres=$genreId&page=$page"
        val json = URL(url).readText()
        gson.fromJson(json, TmdbResponse::class.java)
    }

    suspend fun getTopRatedMovies(page: Int = 1): TmdbResponse = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/movie/top_rated?api_key=$API_KEY&page=$page"
        val json = URL(url).readText()
        gson.fromJson(json, TmdbResponse::class.java)
    }

    suspend fun getTopRatedSeries(page: Int = 1): TmdbResponse = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/tv/top_rated?api_key=$API_KEY&page=$page"
        val json = URL(url).readText()
        gson.fromJson(json, TmdbResponse::class.java)
    }

    suspend fun getNowPlayingMovies(page: Int = 1): TmdbResponse = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/movie/now_playing?api_key=$API_KEY&page=$page"
        val json = URL(url).readText()
        gson.fromJson(json, TmdbResponse::class.java)
    }

    suspend fun getTrendingMovies(page: Int = 1): TmdbResponse = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/trending/movie/day?api_key=$API_KEY&page=$page"
        val json = URL(url).readText()
        gson.fromJson(json, TmdbResponse::class.java)
    }

    suspend fun getTrendingSeries(page: Int = 1): TmdbResponse = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/trending/tv/day?api_key=$API_KEY&page=$page"
        val json = URL(url).readText()
        gson.fromJson(json, TmdbResponse::class.java)
    }

    suspend fun getDiscoverMovies(
        genreId: Int? = null,
        year: Int? = null,
        sortBy: String? = null,
        page: Int = 1
    ): TmdbResponse = withContext(Dispatchers.IO) {
        var url = "$BASE_URL/discover/movie?api_key=$API_KEY&page=$page"
        genreId?.let { url += "&with_genres=$it" }
        year?.let { url += "&primary_release_year=$it" }
        sortBy?.let { url += "&sort_by=$it" }
        val json = URL(url).readText()
        gson.fromJson(json, TmdbResponse::class.java)
    }

    suspend fun getDiscoverSeries(
        genreId: Int? = null,
        year: Int? = null,
        sortBy: String? = null,
        page: Int = 1
    ): TmdbResponse = withContext(Dispatchers.IO) {
        var url = "$BASE_URL/discover/tv?api_key=$API_KEY&page=$page"
        genreId?.let { url += "&with_genres=$it" }
        year?.let { url += "&first_air_date_year=$it" }
        sortBy?.let { url += "&sort_by=$it" }
        val json = URL(url).readText()
        gson.fromJson(json, TmdbResponse::class.java)
    }

    suspend fun getUpcomingMovies(page: Int = 1): TmdbResponse = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/movie/upcoming?api_key=$API_KEY&page=$page"
        val json = URL(url).readText()
        gson.fromJson(json, TmdbResponse::class.java)
    }

    suspend fun getMovieById(id: Int): TmdbMovie? = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/movie/$id?api_key=$API_KEY"
        val json = URL(url).readText()
        gson.fromJson(json, TmdbMovie::class.java)
    }

    suspend fun getSeriesById(id: Int): TmdbMovie? = withContext(Dispatchers.IO) {
        val url = "$BASE_URL/tv/$id?api_key=$API_KEY"
        val json = URL(url).readText()
        gson.fromJson(json, TmdbMovie::class.java)
    }

    fun getPosterUrl(posterPath: String?): String? {
        return if (posterPath != null) "$IMAGE_BASE_URL$posterPath" else null
    }

    fun getBackdropUrl(backdropPath: String?): String? {
        return if (backdropPath != null) "$IMAGE_BASE_URL$backdropPath" else null
    }

    fun toStremioMeta(movie: TmdbMovie, type: String = "movie"): com.popcornhub.app.data.stremio.StremioMeta {
        val id = if (type == "movie") "tmdb-movie-${movie.id}" else "tmdb-series-${movie.id}"
        val title = movie.title ?: movie.name ?: "Unknown"
        val year = movie.releaseDate?.takeIf { it.length >= 4 }?.substring(0, 4)
            ?: movie.firstAirDate?.takeIf { it.length >= 4 }?.substring(0, 4)
        return com.popcornhub.app.data.stremio.StremioMeta(
            id = id,
            name = title,
            type = type,
            poster = getPosterUrl(movie.posterPath),
            background = getBackdropUrl(movie.backdropPath),
            logo = null,
            description = movie.overview,
            releaseInfo = year,
            runtime = null,
            genres = movie.genreIds?.mapNotNull { genreId ->
                genreMap.entries.find { it.value == genreId }?.key
            },
            country = null,
            imdbRating = movie.voteAverage?.toString(),
            videos = null,
            year = year,
            rating = movie.voteAverage?.toString(),
            cast = null,
            director = null
        )
    }
}
