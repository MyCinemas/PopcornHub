package com.popcornhub.app.domain.model

data class ContentItem(
    val id: String,
    val title: String,
    val posterUrl: String,
    val backdropUrl: String = "",
    val overview: String = "",
    val year: Int? = null,
    val rating: String = "",
    val type: String = "movie",
    val genres: List<String> = emptyList(),
    val progress: Float? = null
)

data class ContentSection(
    val id: String,
    val title: String,
    val items: List<ContentItem>
)

data class HomeJson(
    val version: String = "",
    val header: HomeHeader = HomeHeader(),
    val hero: HomeHero = HomeHero(),
    val sections: List<HomeSection> = emptyList(),
    val featured: List<HomeItem> = emptyList()
)

data class HomeHeader(
    val logo: String = "",
    val title: String = "PopcornHub",
    val menu: List<HomeHeaderItem> = emptyList()
)

data class HomeHeaderItem(
    val label: String = "",
    val route: String = ""
)

data class HomeHero(
    val id: String = "",
    val title: String = "",
    val type: String = "",
    val poster: String = "",
    val description: String = ""
)

data class HomeSection(
    val id: String = "",
    val title: String = "",
    val see_all: String = "",
    val items: List<HomeItem> = emptyList()
)

data class HomeItem(
    val id: String = "",
    val title: String = "",
    val poster: String = "",
    val year: String = "",
    val rating: String = "",
    val type: String = ""
)

data class SearchJson(
    val header: SearchHeader = SearchHeader(),
    val sections: SearchSections = SearchSections(),
    val theme: SearchTheme = SearchTheme()
)

data class SearchHeader(
    val title: String = "Search",
    val subtitle: String = "",
    val placeholder: String = "Search titles..."
)

data class SearchSections(
    val trending: SearchSectionChips = SearchSectionChips(),
    val genres: SearchSectionChips = SearchSectionChips(),
    val results: SearchResultsSection = SearchResultsSection()
)

data class SearchSectionChips(
    val title: String = "",
    val chips: List<String> = emptyList()
)

data class SearchResultsSection(
    val title: String = "",
    val emptyMessage: String = ""
)

data class SearchTheme(
    val background: String = "#000000",
    val accent: String = "#FF7A1A",
    val inactive: String = "#C0C0C0",
    val textPrimary: String = "#FFFFFF",
    val textSecondary: String = "#CCCCCC"
)

data class SearchResultItem(
    val id: String = "",
    val title: String = "",
    val posterUrl: String = ""
)

data class SettingsJson(
    val profile: SettingsProfile = SettingsProfile(),
    val sections: List<SettingsSection> = emptyList()
)

data class SettingsProfile(
    val avatar: String = "default_avatar",
    val label: String = "Anonymous user",
    val action: String = "log_in_out"
)

data class SettingsSection(
    val section: String = "",
    val items: List<SettingsItem> = emptyList()
)

data class SettingsItem(
    val label: String = "",
    val icon: String = "",
    val route: String = "",
    val badge: Int = 0
)

data class TvSeriesJson(
    val seriesId: String = "",
    val seasons: List<SeasonMeta> = emptyList()
)

data class SeasonMeta(
    val seasonNumber: Int = 0,
    val episodes: Int = 0
)

data class EpisodeDynamic(
    val title: String = "",
    val description: String = "",
    val duration: String = "",
    val posterUrl: String = ""
)

data class AccountInfoJson(
    val header: String = "Account info",
    val fields: List<AccountField> = emptyList()
)

data class AccountField(
    val label: String = "",
    val value: String = "",
    val editable: Boolean = false
)
