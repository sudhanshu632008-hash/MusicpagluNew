package com.sudhanshu.musicpaglu.data

import com.sudhanshu.musicpaglu.data.model.SongMenu
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext

/** A place where the listener likes songs, for "Sync likes to library". */
enum class LikeSource(val label: String) {
    YOUTUBE("YouTube Music"),
    SPOTIFY("Spotify"),
    PLEX("Plex"),
    JELLYFIN("Jellyfin"),
}

/**
 * The work of Settings > Miscellaneous > "Sync likes to library": every
 * song the listener likes on YouTube Music, Spotify, Plex and Jellyfin is
 * added to the YouTube Music library. Only adds: it never removes a song and
 * never changes a like.
 *
 * No Android and no network here: the sources and the library come in as
 * [Source] and [Library], so the tests run it with fakes. The real ones, the
 * scope it runs in and its state are in [LikesLibrarySync].
 *
 * Per song: find it on YouTube Music (Spotify only; a Plex or Jellyfin song
 * uses the match its scan made, and one with no match is "not found"), skip
 * it when an earlier source had it, skip it when the library already lists
 * it, else read its menu ([SongLibrary]'s lookup) and send the add token. An
 * add counts only when YouTube confirms it ([SongLibrary.change]).
 *
 * Paced: a short gap after each lookup and each add. A rate limit (429) is
 * waited out and tried again. Each failed song waits longer than the one
 * before, and [Pace.maxFailuresInRow] failures in a row stop the sync.
 */
object LikesToLibrary {

    /**
     * One liked song of a source. [videoId] is the YouTube Music song when
     * the source knows it; else [Source.match] finds it from the names.
     */
    data class Liked(
        val key: String,
        val videoId: String?,
        val title: String = "",
        val artist: String = "",
        val album: String? = null,
        val durationSec: Int? = null,
        /** For the list of songs with no match: the row's length and cover. */
        val durationText: String? = null,
        val thumb: String? = null,
        /** The source's own song id (a Plex or Jellyfin row's), to link the song by hand. */
        val songId: String? = null,
    )

    class Source(
        val id: LikeSource,
        /** False: the listener has no account here. The source is skipped and not shown. */
        val connected: () -> Boolean,
        /** Every liked song. A throw is "could not read", shown for this source. */
        val read: suspend () -> List<Liked>,
        /** The YouTube Music song of a liked song: null is no match; a failure is a failed song. */
        val match: suspend (Liked) -> Result<String?> = { Result.success(it.videoId) },
    )

    /** The YouTube Music library, as the sync uses it. */
    interface Library {
        /** The ids of every song in the library now. Empty when the read fails: each song is then looked up. */
        suspend fun savedIds(): Set<String>

        /** The song's library state and tokens. */
        suspend fun lookup(videoId: String): Result<SongMenu>

        /** Sends [menu]'s add token; success only when YouTube confirms it. */
        suspend fun add(videoId: String, menu: SongMenu): Result<SongMenu>
    }

    /** What the sync did with one source's songs. */
    @kotlinx.serialization.Serializable
    data class Count(
        val added: Int = 0,
        val already: Int = 0,
        val notFound: Int = 0,
        val failed: Int = 0,
        /** The source's likes could not be read. */
        val readFailed: Boolean = false,
    ) {
        operator fun plus(other: Count) = Count(
            added + other.added,
            already + other.already,
            notFound + other.notFound,
            failed + other.failed,
            readFailed || other.readFailed,
        )
    }

    enum class Step {
        /** Reading the library, or a source's likes. */
        READING,

        /** Going through a source's songs: [State.done] of [State.total]. */
        CHECKING,

        /** Waiting after a failure or a rate limit before the next try. */
        WAITING,
    }

    enum class End { DONE, CANCELLED, TOO_MANY_ERRORS, NOT_SIGNED_IN }

    data class State(
        val running: Boolean = false,
        /** The source being read or checked; null while the library itself is read. */
        val source: LikeSource? = null,
        val step: Step? = null,
        val done: Int = 0,
        val total: Int = 0,
        /** One entry per connected source, in the order they ran. */
        val counts: Map<LikeSource, Count> = emptyMap(),
        val end: End? = null,
    ) {
        val totals: Count get() = counts.values.fold(Count()) { sum, count -> sum + count }
    }

    data class Pace(
        val lookupGapMs: Long = 150,
        val addGapMs: Long = 600,
        val firstBackoffMs: Long = 2_000,
        val maxBackoffMs: Long = 60_000,
        val maxFailuresInRow: Int = 5,
        /** Tries after a rate limit, for one request. */
        val rateLimitRetries: Int = 2,
    )

    /** What became of one song. */
    enum class Outcome { ADDED, ALREADY, NOT_FOUND, FAILED, DUPLICATE }

    /** The wait after the [failuresInRow]th failure in a row: doubles each time, to [Pace.maxBackoffMs]. */
    fun backoff(failuresInRow: Int, pace: Pace): Long {
        val doublings = (failuresInRow - 1).coerceIn(0, 20)
        return (pace.firstBackoffMs shl doublings).coerceIn(0, pace.maxBackoffMs)
    }

    /** Whether [failure] is YouTube or Spotify asking the app to slow down. */
    fun isRateLimit(failure: Throwable): Boolean {
        val message = failure.message ?: return false
        return "429" in message ||
            message.contains("too many requests", ignoreCase = true) ||
            message.contains("RESOURCE_EXHAUSTED", ignoreCase = true) ||
            message.contains("rate limit", ignoreCase = true)
    }

    /** [count] with one more [outcome]. A duplicate is not counted: the source that had it first counts it. */
    fun counted(count: Count, outcome: Outcome): Count = when (outcome) {
        Outcome.ADDED -> count.copy(added = count.added + 1)
        Outcome.ALREADY -> count.copy(already = count.already + 1)
        Outcome.NOT_FOUND -> count.copy(notFound = count.notFound + 1)
        Outcome.FAILED -> count.copy(failed = count.failed + 1)
        Outcome.DUPLICATE -> count
    }

    /** The songs of one source read, without the same song twice. */
    fun distinct(items: List<Liked>): List<Liked> = items.distinctBy { it.key }

    /**
     * Adds [videoId] to the library: reads its menu, sends the add token,
     * keeps it only when YouTube confirms it. Already there: nothing sent.
     * No add token (a video, an episode): [Outcome.NOT_FOUND].
     */
    suspend fun addOne(
        videoId: String,
        library: Library,
        pace: Pace = Pace(),
        retry: suspend (suspend () -> Result<SongMenu>) -> Result<SongMenu> = { it() },
    ): Outcome {
        val lookup = retry { library.lookup(videoId) }
        delay(pace.lookupGapMs)
        val menu = lookup.getOrNull() ?: return Outcome.FAILED
        if (menu.inLibrary) return Outcome.ALREADY
        if (menu.addToLibraryToken == null) return Outcome.NOT_FOUND
        val added = retry { library.add(videoId, menu) }
        delay(pace.addGapMs)
        val now = added.getOrNull() ?: return Outcome.FAILED
        return if (now.inLibrary) Outcome.ADDED else Outcome.FAILED
    }

    private class TooManyErrors : Exception()

    /**
     * Runs the sync and returns how it ended. [onState] has each change, the
     * last one included. A cancel stops it between requests; what it added
     * stays, and its last state says [End.CANCELLED].
     */
    suspend fun run(
        sources: List<Source>,
        library: Library,
        signedIn: Boolean,
        pace: Pace = Pace(),
        /** Each song's outcome, with its YouTube Music song where it was found. */
        onOutcome: (LikeSource, Liked, String?, Outcome) -> Unit = { _, _, _, _ -> },
        onState: (State) -> Unit,
    ): State {
        if (!signedIn) return State(end = End.NOT_SIGNED_IN).also(onState)
        return Run(library, pace, onState, onOutcome).go(sources)
    }

    private class Run(
        private val library: Library,
        private val pace: Pace,
        private val onState: (State) -> Unit,
        private val onOutcome: (LikeSource, Liked, String?, Outcome) -> Unit,
    ) {
        var state = State(running = true, step = Step.READING)
        var failuresInRow = 0
        val saved = HashSet<String>()
        val seen = HashSet<String>()

        fun emit(next: State) {
            state = next
            onState(next)
        }

        suspend fun go(sources: List<Source>): State {
            emit(state)
            try {
                saved += library.savedIds()
                for (source in sources) {
                    if (!runCatching { source.connected() }.getOrDefault(false)) continue
                    readAndCheck(source)
                }
                emit(state.copy(running = false, step = null, end = End.DONE))
            } catch (e: TooManyErrors) {
                emit(state.copy(running = false, step = null, end = End.TOO_MANY_ERRORS))
            } catch (e: CancellationException) {
                emit(state.copy(running = false, step = null, end = End.CANCELLED))
                throw e
            }
            return state
        }

        private suspend fun readAndCheck(source: Source) {
            emit(
                state.copy(
                    source = source.id, step = Step.READING, done = 0, total = 0,
                    counts = state.counts + (source.id to Count()),
                ),
            )
            val items = try {
                distinct(source.read())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                SongLibrary.log("sync likes: ${source.id} could not be read: ${e.message}")
                null
            }
            if (items == null) {
                emit(state.copy(counts = state.counts + (source.id to Count(readFailed = true))))
                return
            }
            emit(state.copy(step = Step.CHECKING, total = items.size))
            for ((index, item) in items.withIndex()) {
                coroutineContext.ensureActive()
                val (outcome, videoId) = one(source, item)
                onOutcome(source.id, item, videoId, outcome)
                val count = counted(state.counts[source.id] ?: Count(), outcome)
                emit(state.copy(done = index + 1, counts = state.counts + (source.id to count)))
                if (outcome == Outcome.FAILED) {
                    failuresInRow++
                    if (failuresInRow >= pace.maxFailuresInRow) throw TooManyErrors()
                    pause(backoff(failuresInRow, pace))
                } else if (outcome != Outcome.DUPLICATE) {
                    failuresInRow = 0
                }
            }
        }

        private suspend fun pause(millis: Long) {
            val before = state.step
            emit(state.copy(step = Step.WAITING))
            delay(millis)
            emit(state.copy(step = before))
        }

        /** [block], tried again after a rate limit, at most [Pace.rateLimitRetries] times. */
        private suspend fun <T> withRetry(block: suspend () -> Result<T>): Result<T> {
            var tries = 0
            while (true) {
                val result = try {
                    block()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    Result.failure(e)
                }
                val failure = result.exceptionOrNull()
                if (failure is CancellationException) throw failure
                if (failure == null || !isRateLimit(failure) || tries >= pace.rateLimitRetries) return result
                tries++
                pause(backoff(tries + failuresInRow, pace))
            }
        }

        /** What became of [item], and its YouTube Music song where one was found. */
        private suspend fun one(source: Source, item: Liked): Pair<Outcome, String?> {
            val videoId = item.videoId ?: run {
                val match = withRetry { source.match(item) }
                delay(pace.lookupGapMs)
                if (match.isFailure) return Outcome.FAILED to null
                match.getOrNull() ?: return Outcome.NOT_FOUND to null
            }
            return check(videoId) to videoId
        }

        private suspend fun check(videoId: String): Outcome {
            if (!seen.add(videoId)) return Outcome.DUPLICATE
            if (videoId in saved) return Outcome.ALREADY
            val outcome = addOne(videoId, library, pace) { withRetry(it) }
            if (outcome == Outcome.ADDED || outcome == Outcome.ALREADY) saved += videoId
            return outcome
        }
    }
}
