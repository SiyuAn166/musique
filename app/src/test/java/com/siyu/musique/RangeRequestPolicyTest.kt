package com.siyu.musique

import com.siyu.musique.player.RangeRequestPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RangeRequestPolicyTest {

    @Test
    fun `fresh start with unset length forces the full range`() {
        assertEquals(
            "bytes=0-",
            RangeRequestPolicy.forcedRangeHeader(
                position = 0L,
                length = RangeRequestPolicy.LENGTH_UNSET,
                existingRange = null,
            ),
        )
    }

    @Test
    fun `an existing range header is always respected`() {
        assertNull(
            RangeRequestPolicy.forcedRangeHeader(
                position = 0L,
                length = RangeRequestPolicy.LENGTH_UNSET,
                existingRange = "bytes=10-",
            ),
        )
    }

    @Test
    fun `a seek position is left to Media3`() {
        assertNull(
            RangeRequestPolicy.forcedRangeHeader(
                position = 100L,
                length = RangeRequestPolicy.LENGTH_UNSET,
                existingRange = null,
            ),
        )
    }

    @Test
    fun `a bounded span from zero is left to Media3`() {
        assertNull(
            RangeRequestPolicy.forcedRangeHeader(
                position = 0L,
                length = 500L,
                existingRange = null,
            ),
        )
    }

    @Test
    fun `a bounded span mid file is left to Media3`() {
        assertNull(
            RangeRequestPolicy.forcedRangeHeader(
                position = 100L,
                length = 500L,
                existingRange = null,
            ),
        )
    }
}
