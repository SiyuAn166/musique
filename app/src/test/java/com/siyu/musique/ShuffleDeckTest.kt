package com.siyu.musique

import com.siyu.musique.model.Track
import com.siyu.musique.player.ShuffleDeck
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShuffleDeckTest {

    private fun track(id: String) = Track(
        id = id,
        cid = "cid-$id",
        title = id,
        artist = "A",
        cover = "",
        duration = 200.seconds,
    )

    private val twelve = (1..12).map { track("BV$it") }

    @Test
    fun `a round covers every track exactly once`() {
        val deck = ShuffleDeck(Random(7))
        deck.reset(twelve.first())
        val played = mutableListOf(twelve.first())
        repeat(11) {
            played += deck.next(twelve, played.last())!!
        }
        assertEquals(12, played.size)
        assertEquals(twelve.map { it.key }.toSet(), played.map { it.key }.toSet())
    }

    @Test
    fun `the next round repeats only after full coverage and never back to back`() {
        val deck = ShuffleDeck(Random(7))
        deck.reset(twelve.first())
        var current = twelve.first()
        val rounds = mutableListOf<List<Track>>()
        repeat(4) {
            val round = mutableListOf(current)
            repeat(11) {
                current = deck.next(twelve, current)!!
                round += current
            }
            rounds += round
            current = deck.next(twelve, current)!!
        }
        for (round in rounds) {
            assertEquals(twelve.map { it.key }.toSet(), round.map { it.key }.toSet())
        }
        for (i in 0 until rounds.size - 1) {
            assertNotEquals(rounds[i].last().key, rounds[i + 1].first().key)
        }
    }

    @Test
    fun `previous walks back and next replays forward before drawing`() {
        val deck = ShuffleDeck(Random(3))
        val queue = twelve.take(5)
        deck.reset(queue[0])
        val second = deck.next(queue, queue[0])!!
        val third = deck.next(queue, second)!!
        assertEquals(second.key, deck.previous()?.key)
        assertEquals(third.key, deck.next(queue, second)?.key)
        assertEquals(second.key, deck.previous()?.key)
        assertEquals(queue[0].key, deck.previous()?.key)
        assertNull(deck.previous())
    }

    @Test
    fun `tracks appended mid-round join the round`() {
        val deck = ShuffleDeck(Random(11))
        val start = twelve.take(4)
        deck.reset(start.first())
        var current = start.first()
        val played = mutableListOf(current)
        repeat(2) {
            current = deck.next(start, current)!!
            played += current
        }
        val grown = twelve.take(7)
        repeat(4) {
            current = deck.next(grown, current)!!
            played += current
        }
        assertEquals(7, played.size)
        assertEquals(grown.map { it.key }.toSet(), played.map { it.key }.toSet())
    }

    @Test
    fun `reset restarts coverage from the tapped track`() {
        val deck = ShuffleDeck(Random(5))
        deck.reset(twelve.first())
        var current = twelve.first()
        repeat(5) { current = deck.next(twelve, current)!! }
        deck.reset(twelve[3])
        val played = mutableListOf(twelve[3])
        repeat(11) {
            played += deck.next(twelve, played.last())!!
        }
        assertEquals(twelve.map { it.key }.toSet(), played.map { it.key }.toSet())
        assertEquals(played[10].key, deck.previous()?.key)
    }

    @Test
    fun `a one-track queue replays the track`() {
        val deck = ShuffleDeck(Random(1))
        val only = twelve.first()
        deck.reset(only)
        repeat(3) {
            assertEquals(only.key, deck.next(listOf(only), only)?.key)
        }
    }

    @Test
    fun `an empty queue has no next`() {
        val deck = ShuffleDeck(Random(1))
        deck.reset(twelve.first())
        assertNull(deck.next(emptyList(), twelve.first()))
    }

    @Test
    fun `clear drops the walk-back history`() {
        val deck = ShuffleDeck(Random(2))
        deck.reset(twelve.first())
        deck.next(twelve, twelve.first())
        deck.clear()
        assertNull(deck.previous())
        assertTrue(deck.next(twelve, twelve.first()) != null)
    }
}
