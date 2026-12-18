package com.sudhanshu.musicpaglu.data.podcasts

import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.StringReader
import java.net.URI
import java.text.SimpleDateFormat
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import org.xml.sax.InputSource

/** A podcast read from its own RSS (or Atom) feed: the show and its episodes, newest first. */
data class RssShow(
    val feedUrl: String,
    val title: String,
    val author: String?,
    val imageUrl: String?,
    val description: String?,
    val episodes: List<RssEpisode>,
)

/** One episode of an [RssShow]: its audio file (the enclosure) and what the feed says of it. */
data class RssEpisode(
    val id: String,
    val title: String,
    val audioUrl: String,
    val audioType: String?,
    val lengthBytes: Long?,
    /** When it came out, in milliseconds since the epoch; null where the feed gives no date it can be read from. */
    val published: Long?,
    val durationSeconds: Int?,
    val description: String?,
    val imageUrl: String?,
    val episodeNumber: Int?,
    val seasonNumber: Int?,
)

/** Why a feed could not be added or read. */
class RssException(val reason: Reason, message: String? = null) : Exception(message ?: reason.name) {
    enum class Reason { NOT_A_FEED, NO_EPISODES, NETWORK, NOT_SECURE }
}

/**
 * Reads RSS 2.0 (with the iTunes tags most podcasts carry) and Atom feeds:
 * the show's title, author, picture and description, and each episode with
 * an audio enclosure. Relative picture and audio links are made absolute
 * against the feed's own address. Pure, for the tests.
 */
object RssParser {
    private const val ITUNES = "http://www.itunes.com/dtds/podcast-1.0.dtd"

    fun parse(xml: String, feedUrl: String): RssShow {
        val doc = runCatching {
            val factory = DocumentBuilderFactory.newInstance().apply {
                isNamespaceAware = true
                // No outside files or doctypes: a feed is data, nothing more.
                runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
                runCatching { setFeature("http://xml.org/sax/features/external-general-entities", false) }
                runCatching { setFeature("http://xml.org/sax/features/external-parameter-entities", false) }
                isExpandEntityReferences = false
            }
            factory.newDocumentBuilder().parse(InputSource(StringReader(xml.trimStart('﻿', ' ', '\n', '\r', '\t'))))
        }.getOrElse { throw RssException(RssException.Reason.NOT_A_FEED, it.message) }
        val root = doc.documentElement ?: throw RssException(RssException.Reason.NOT_A_FEED)
        val show = when (root.localName ?: root.nodeName) {
            "rss" -> parseRss(root, feedUrl)
            "feed" -> parseAtom(root, feedUrl)
            else -> throw RssException(RssException.Reason.NOT_A_FEED)
        }
        if (show.episodes.isEmpty()) throw RssException(RssException.Reason.NO_EPISODES)
        return show
    }

    private fun parseRss(root: Element, feedUrl: String): RssShow {
        val channel = root.child("channel") ?: throw RssException(RssException.Reason.NOT_A_FEED)
        val showImage = channel.child("image", ITUNES)?.getAttribute("href")?.ifBlank { null }
            ?: channel.child("image")?.child("url")?.text()
        val episodes = channel.children("item").mapNotNull { item ->
            val enclosure = item.child("enclosure") ?: return@mapNotNull null
            val audio = enclosure.getAttribute("url").ifBlank { null } ?: return@mapNotNull null
            val title = item.child("title")?.text() ?: return@mapNotNull null
            RssEpisode(
                id = item.child("guid")?.text() ?: audio,
                title = title,
                audioUrl = absolute(audio, feedUrl),
                audioType = enclosure.getAttribute("type").ifBlank { null },
                lengthBytes = enclosure.getAttribute("length").toLongOrNull()?.takeIf { it > 0 },
                published = item.child("pubDate")?.text()?.let(::rfc822),
                durationSeconds = item.child("duration", ITUNES)?.text()?.let(::durationSeconds),
                description = (item.child("summary", ITUNES) ?: item.child("description"))?.text()?.let(::plain),
                imageUrl = item.child("image", ITUNES)?.getAttribute("href")?.ifBlank { null }?.let { absolute(it, feedUrl) },
                episodeNumber = item.child("episode", ITUNES)?.text()?.toIntOrNull(),
                seasonNumber = item.child("season", ITUNES)?.text()?.toIntOrNull(),
            )
        }
        return RssShow(
            feedUrl = feedUrl,
            title = channel.child("title")?.text() ?: feedUrl,
            author = channel.child("author", ITUNES)?.text(),
            imageUrl = showImage?.let { absolute(it, feedUrl) },
            description = (channel.child("summary", ITUNES) ?: channel.child("description"))?.text()?.let(::plain),
            episodes = episodes.sortedByDescending { it.published ?: Long.MIN_VALUE },
        )
    }

    private fun parseAtom(root: Element, feedUrl: String): RssShow {
        val episodes = root.children("entry").mapNotNull { entry ->
            val link = entry.children("link").firstOrNull { it.getAttribute("rel") == "enclosure" } ?: return@mapNotNull null
            val audio = link.getAttribute("href").ifBlank { null } ?: return@mapNotNull null
            RssEpisode(
                id = entry.child("id")?.text() ?: audio,
                title = entry.child("title")?.text() ?: return@mapNotNull null,
                audioUrl = absolute(audio, feedUrl),
                audioType = link.getAttribute("type").ifBlank { null },
                lengthBytes = link.getAttribute("length").toLongOrNull()?.takeIf { it > 0 },
                published = (entry.child("published") ?: entry.child("updated"))?.text()?.let(::iso8601),
                durationSeconds = null,
                description = (entry.child("summary") ?: entry.child("content"))?.text()?.let(::plain),
                imageUrl = null,
                episodeNumber = null,
                seasonNumber = null,
            )
        }
        return RssShow(
            feedUrl = feedUrl,
            title = root.child("title")?.text() ?: feedUrl,
            author = root.child("author")?.child("name")?.text(),
            imageUrl = (root.child("logo") ?: root.child("icon"))?.text()?.let { absolute(it, feedUrl) },
            description = root.child("subtitle")?.text()?.let(::plain),
            episodes = episodes.sortedByDescending { it.published ?: Long.MIN_VALUE },
        )
    }

    /** "1:02:03", "62:03" or "3723" as seconds. */
    fun durationSeconds(text: String): Int? {
        val parts = text.trim().split(":").map { it.trim().toIntOrNull() ?: return null }
        if (parts.isEmpty() || parts.size > 3) return null
        return parts.fold(0) { total, part -> total * 60 + part }.takeIf { it > 0 }
    }

    private fun rfc822(text: String): Long? = listOf("EEE, dd MMM yyyy HH:mm:ss Z", "EEE, dd MMM yyyy HH:mm:ss z", "dd MMM yyyy HH:mm:ss Z", "EEE, dd MMM yyyy HH:mm Z")
        .firstNotNullOfOrNull { pattern -> runCatching { SimpleDateFormat(pattern, Locale.US).parse(text.trim())?.time }.getOrNull() }

    private fun iso8601(text: String): Long? = runCatching { java.time.OffsetDateTime.parse(text.trim()).toInstant().toEpochMilli() }.getOrNull()

    private fun absolute(link: String, base: String): String =
        runCatching { URI(base).resolve(link.trim()).toString() }.getOrDefault(link.trim())

    /** A description's words without its HTML. */
    private fun plain(html: String): String? =
        html.replace(Regex("<[^>]+>"), " ").replace("&nbsp;", " ").replace("&amp;", "&")
            .replace(Regex("\\s+"), " ").trim().ifBlank { null }

    private fun Element.children(name: String, ns: String? = null): List<Element> {
        val out = ArrayList<Element>()
        val nodes = childNodes
        for (i in 0 until nodes.length) {
            val n = nodes.item(i)
            if (n.nodeType != Node.ELEMENT_NODE) continue
            val e = n as Element
            val local = e.localName ?: e.nodeName.substringAfter(':')
            if (local != name) continue
            if (ns == null && e.namespaceURI != null && e.namespaceURI != "http://www.w3.org/2005/Atom") continue
            if (ns != null && e.namespaceURI != ns) continue
            out += e
        }
        return out
    }

    private fun Element.child(name: String, ns: String? = null): Element? = children(name, ns).firstOrNull()

    private fun Element.text(): String? = textContent?.trim()?.ifBlank { null }
}
