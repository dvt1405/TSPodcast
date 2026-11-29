package tss.t.shared.blacklist

import tss.t.shared.model.Episode
import tss.t.shared.model.Feed
import tss.t.shared.model.LiveEpisode
import tss.t.shared.model.LiveResponse
import tss.t.shared.model.Podcast
import tss.t.shared.model.SearchResponse
import tss.t.shared.model.TrendingPodcastRes

/*
 * Which fields each endpoint checks, taken from Android (the union of what
 * PodcastsRepositoryImpl and the use case on top of it filter, M0 §3.4):
 *
 * | Endpoint          | Blocked when                                               |
 * |-------------------|------------------------------------------------------------|
 * | E1 trending       | id or feedId listed, or a keyword in title or description  |
 * | E2 live           | feedId listed, or a keyword in title or description        |
 * | E5 recent/feeds   | id listed, or a keyword in title or description            |
 * | E6, E7, E8        | feed.id listed, or a keyword in title (not description)    |
 * | E9, E10, E11      | not filtered                                               |
 *
 * M6 (N1 lite, §3.5) adds the host and author lists on top, on every URL and name each model
 * carries: E1/E5 `url`, `enclosureUrl`, `author`; E2 `enclosureUrl` (a live item has no feed
 * URL); E6–E8 `url`, `originalUrl`, `author`, `ownerName`.
 *
 * Every `isBlockedSource` also applies [GamblingSpam] (casino brands and phrases in titles and
 * names, casino brands in hosts), which the Remote Config keyword list alone does not catch.
 *
 * `count` always becomes the number of items left.
 */

/** E1 `podcasts/trending`. */
internal fun TrendingPodcastRes.filterTrending(blacklist: BlacklistRepository): TrendingPodcastRes {
    val kept = items.filterNot { podcast ->
        blacklist.isInBlacklist(podcast.id.toString()) ||
            podcast.feedId?.let { blacklist.isInBlacklist(it.toString()) } == true ||
            blacklist.isContainKeywordsBlacklist(podcast.title) ||
            blacklist.isContainKeywordsBlacklist(podcast.description) ||
            podcast.isBlockedSource(blacklist)
    }
    return copy(count = kept.size, items = kept)
}

/** E5 `recent/feeds`. */
internal fun TrendingPodcastRes.filterRecentFeeds(blacklist: BlacklistRepository): TrendingPodcastRes {
    val kept = items.filterNot { podcast ->
        blacklist.isInBlacklist(podcast.id.toString()) ||
            blacklist.isContainKeywordsBlacklist(podcast.title) ||
            blacklist.isContainKeywordsBlacklist(podcast.description) ||
            podcast.isBlockedSource(blacklist)
    }
    return copy(count = kept.size, items = kept)
}

/** E2 `episodes/live`. */
internal fun LiveResponse.filterLive(blacklist: BlacklistRepository): LiveResponse {
    val kept = items.filterNot { episode ->
        blacklist.isInBlacklist(episode.feedId.toString()) ||
            blacklist.isContainKeywordsBlacklist(episode.title) ||
            blacklist.isContainKeywordsBlacklist(episode.description) ||
            episode.isBlockedSource(blacklist)
    }
    return copy(count = kept.size, items = kept)
}

/** E7 `search/byterm` and E8 `search/music/byterm`. */
internal fun SearchResponse.filterFeeds(blacklist: BlacklistRepository): SearchResponse {
    val kept = feeds.filterNot { it.isBlocked(blacklist) }
    return copy(count = kept.size, feeds = kept)
}

/** E6 `podcasts/bymedium`, and every feed-shaped result (E7, E8). */
internal fun Feed.isBlocked(blacklist: BlacklistRepository): Boolean =
    blacklist.isInBlacklist(id.toString()) ||
        blacklist.isContainKeywordsBlacklist(title) ||
        isBlockedSource(blacklist)

/**
 * Feed URL, original URL (before a redirect), author or owner on the host/author lists, or casino
 * spam ([GamblingSpam]) in the title, author, owner or the feed/website host.
 */
internal fun Feed.isBlockedSource(blacklist: BlacklistRepository): Boolean =
    blacklist.isBlockedHost(url) ||
        blacklist.isBlockedHost(originalUrl) ||
        blacklist.isBlockedAuthor(author) ||
        blacklist.isBlockedAuthor(ownerName) ||
        listOf(title, author, ownerName).any(GamblingSpam::looksLikeGambling) ||
        listOf(url, originalUrl, link).any(GamblingSpam::hostLooksLikeGambling)

/** Feed URL, enclosure URL or author of an E1/E5 podcast (or a saved one) on the lists, or spam. */
internal fun Podcast.isBlockedSource(blacklist: BlacklistRepository): Boolean =
    blacklist.isBlockedHost(url) ||
        blacklist.isBlockedHost(enclosureUrl) ||
        blacklist.isBlockedAuthor(author) ||
        listOf(title, feedTitle, author).any(GamblingSpam::looksLikeGambling) ||
        listOf(url, link).any(GamblingSpam::hostLooksLikeGambling)

/** E2 items only carry the audio URL, the titles and the website. */
internal fun LiveEpisode.isBlockedSource(blacklist: BlacklistRepository): Boolean =
    blacklist.isBlockedHost(enclosureUrl) ||
        listOf(title, feedTitle).any(GamblingSpam::looksLikeGambling) ||
        GamblingSpam.hostLooksLikeGambling(link)

/** Audio URL or feed URL of an episode (E12, deep links), or casino spam in its title/hosts. */
internal fun Episode.isBlockedSource(blacklist: BlacklistRepository): Boolean =
    blacklist.isBlockedHost(enclosureUrl) || blacklist.isBlockedHost(feedUrl) ||
        GamblingSpam.looksLikeGambling(title) ||
        listOf(feedUrl, link).any(GamblingSpam::hostLooksLikeGambling)
