package com.siyu.musique.player

import com.siyu.musique.model.Track
import kotlin.random.Random

/**
 * Shuffle order for a queue, in rounds: each round plays every
 * queue track exactly once, in random order, so a round of
 * twelve songs covers all twelve before any of them repeats.
 * When a round is exhausted the next advance opens a fresh
 * round (repeats are allowed again), except that the track
 * which just ended a round never opens the next one when the
 * queue has a choice, so playback never repeats back to back.
 * Rounds keep coming: shuffle does not stop at a round's end,
 * whatever the repeat mode.
 *
 * Previous and next walk a history of what actually played:
 * previous steps back through it, and next replays the way
 * forward before drawing anything new. The pool is computed
 * from the live queue on every draw, so tracks appended to the
 * queue mid-round (search pagination) join the current round
 * and are covered before it ends.
 *
 * Pure logic over [Track] keys, no Android imports, so the
 * unit suite can pin the coverage rule. The ViewModel owns one
 * deck and resets it when a new queue is adopted, a track is
 * tapped, or shuffle is switched on.
 */
class ShuffleDeck(private val random: Random) {

    /** What has played, oldest first; [cursor] is the current entry. */
    private val history: ArrayDeque<Track> = ArrayDeque()

    private var cursor: Int = -1

    /** Keys already played in the current round. */
    private val playedThisRound: MutableSet<String> = mutableSetOf()

    /** Starts a fresh round at [current], which counts as played. */
    fun reset(current: Track) {
        history.clear()
        history.addLast(current)
        cursor = 0
        playedThisRound.clear()
        playedThisRound.add(current.key)
    }

    /** Drops all shuffle state (shuffle switched off). */
    fun clear() {
        history.clear()
        cursor = -1
        playedThisRound.clear()
    }

    /**
     * The next track to play from [queue] while [current] is
     * playing, or null for an empty queue. Replays forward
     * through the history first when the user had walked back;
     * otherwise draws from the tracks not yet played this
     * round, opening a new round when none are left.
     */
    fun next(queue: List<Track>, current: Track): Track? {
        if (queue.isEmpty()) return null
        if (cursor < history.size - 1) {
            cursor++
            return history[cursor]
        }
        var pool = queue.filter { it.key !in playedThisRound }
        if (pool.isEmpty()) {
            playedThisRound.clear()
            pool = queue.filter { it.key != current.key }
            if (pool.isEmpty()) pool = queue
        }
        val picked = pool.random(random)
        playedThisRound.add(picked.key)
        history.addLast(picked)
        cursor = history.size - 1
        while (history.size > HISTORY_LIMIT) {
            history.removeFirst()
            cursor--
        }
        return picked
    }

    /**
     * The track a previous press should play, walking back
     * through the history, or null at its start (the caller
     * falls through to sequential previous there).
     */
    fun previous(): Track? {
        if (cursor <= 0) return null
        cursor--
        return history[cursor]
    }

    private companion object {
        /** Cap on the walk-back history, so endless shuffle cannot grow it forever. */
        const val HISTORY_LIMIT = 200
    }
}
