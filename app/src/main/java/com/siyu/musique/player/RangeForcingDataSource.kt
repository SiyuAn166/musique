package com.siyu.musique.player

import android.net.Uri
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import java.io.IOException

/**
 * Wraps the player's upstream HTTP data source and applies
 * [RangeRequestPolicy]: a request that would go out with no
 * Range header at all (a fresh start, position 0, unset length)
 * gets "Range: bytes=0-" written into its spec, because the
 * Bilibili CDN rejects headerless plain GETs with 403/567.
 * Every other request passes through untouched; Media3's own
 * computed range overrides the spec value whenever it has one.
 *
 * Android layer glue around the pure policy: it needs Media3
 * types, so the unit suite covers the policy, not this wrapper.
 */
class RangeForcingDataSource(private val upstream: DataSource) : DataSource {

    override fun addTransferListener(transferListener: TransferListener) {
        upstream.addTransferListener(transferListener)
    }

    @Throws(IOException::class)
    override fun open(dataSpec: DataSpec): Long {
        val forced = RangeRequestPolicy.forcedRangeHeader(
            position = dataSpec.position,
            length = dataSpec.length,
            existingRange = dataSpec.httpRequestHeaders[RangeRequestPolicy.HEADER_NAME],
        ) ?: return upstream.open(dataSpec)
        val headers = HashMap(dataSpec.httpRequestHeaders)
        headers[RangeRequestPolicy.HEADER_NAME] = forced
        return upstream.open(dataSpec.buildUpon().setHttpRequestHeaders(headers).build())
    }

    override fun getUri(): Uri? = upstream.uri

    override fun getResponseHeaders(): Map<String, List<String>> = upstream.responseHeaders

    @Throws(IOException::class)
    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        upstream.read(buffer, offset, length)

    @Throws(IOException::class)
    override fun close() {
        upstream.close()
    }

    /** Creates one wrapper per upstream data source the cache asks for. */
    class Factory(private val upstreamFactory: DataSource.Factory) : DataSource.Factory {
        override fun createDataSource(): DataSource =
            RangeForcingDataSource(upstreamFactory.createDataSource())
    }
}
