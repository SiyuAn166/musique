package com.siyu.musique.player

/**
 * Decides whether an upstream HTTP request needs the app to add
 * a Range header itself. Pure logic, no Media3 imports, so the
 * unit suite can pin the rule (the length sentinel mirrors
 * Media3's C.LENGTH_UNSET).
 *
 * Media3's HTTP data source computes its own Range header from
 * the request position and length, but returns none when the
 * position is 0 and the length is unset (proven in the
 * media3-datasource 1.11.1 bytecode of
 * HttpUtil.buildRangeRequestHeader): a fresh playback start
 * therefore goes out as a plain GET. Bilibili's CDN rejects
 * plain GETs on play URLs (403 on the Akamai mirror, 567 on the
 * Shenzhen COS mirror, both proven live), which is the same
 * rejection the downloader hit before it learned to send Range
 * (fix ce1dd06). Forcing "bytes=0-" for exactly that one case
 * is safe: whenever Media3 computes a header of its own (a seek
 * position, or a bounded cache span) the computed value is set
 * after the spec headers and wins, so only the otherwise
 * headerless request changes.
 */
object RangeRequestPolicy {

    /** Mirrors androidx.media3.common.C.LENGTH_UNSET. */
    const val LENGTH_UNSET: Long = -1L

    const val HEADER_NAME: String = "Range"

    const val FULL_RANGE: String = "bytes=0-"

    /**
     * The Range header value to force onto a request, or null to
     * leave the request exactly as Media3 built it: a header is
     * forced only when the caller set none, the position is the
     * start of the file, and the length is unset.
     */
    fun forcedRangeHeader(position: Long, length: Long, existingRange: String?): String? =
        if (existingRange == null && position == 0L && length == LENGTH_UNSET) FULL_RANGE else null
}
