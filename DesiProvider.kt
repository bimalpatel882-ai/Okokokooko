package com.mukesh

import com.lagradost.cloudstream3.*
import com.lagradost.cloudstream3.utils.*
import org.jsoup.nodes.Element

class DesiProvider : MainAPI() {

    override var mainUrl = "https://example.com"

    override var name = "DesiProvider"

    override var lang = "en"

    override val supportedTypes =
        setOf(TvType.TvSeries)

    override val hasMainPage = true

    override val mainPage = mainPageOf(
        "$mainUrl/category/drama" to "Drama",
        "$mainUrl/category/serials" to "Serials"
    )

    // Homepage
    override suspend fun getMainPage(
        page: Int,
        request: MainPageRequest
    ): HomePageResponse {

        val document =
            app.get(request.data).document

        val home = document
            .select(".post")
            .mapNotNull {
                toSearchResult(it)
            }

        return newHomePageResponse(
            request.name,
            home
        )
    }

    // Search
    override suspend fun search(
        query: String
    ): List<SearchResponse> {

        val document =
            app.get("$mainUrl/?s=$query").document

        return document
            .select(".post")
            .mapNotNull {
                toSearchResult(it)
            }
    }

    // Convert HTML → SearchResponse
    private fun toSearchResult(
        element: Element
    ): SearchResponse? {

        val title =
            element.selectFirst("h2")
                ?.text()
                ?: return null

        val href =
            element.selectFirst("a")
                ?.attr("href")
                ?: return null

        val poster =
            element.selectFirst("img")
                ?.attr("src")

        return newTvSeriesSearchResponse(
            title,
            href
        ) {
            this.posterUrl = poster
        }
    }

    // Load serial details + episodes
    override suspend fun load(
        url: String
    ): LoadResponse {

        val document =
            app.get(url).document

        val title =
            document.selectFirst("h1")
                ?.text()
                ?: "Unknown"

        val poster =
            document.selectFirst("img")
                ?.attr("src")

        val episodes =
            document.select(".episode")
                .mapIndexed { index, ep ->

                    Episode(
                        data = ep
                            .selectFirst("a")
                            ?.attr("href")
                            ?: "",

                        name = ep.text(),

                        episode = index + 1
                    )
                }

        return newTvSeriesLoadResponse(
            title,
            url,
            TvType.TvSeries,
            episodes
        ) {
            posterUrl = poster
        }
    }

    // Video links
    override suspend fun loadLinks(
        data: String,
        isCasting: Boolean,
        subtitleCallback: (SubtitleFile) -> Unit,
        callback: (ExtractorLink) -> Unit
    ): Boolean {

        val document =
            app.get(data).document

        val iframe =
            document.selectFirst("iframe")
                ?.attr("src")
                ?: return false

        loadExtractor(
            iframe,
            data,
            subtitleCallback,
            callback
        )

        return true
    }
}