package com.cruizp.tv.feature.home

import java.net.URI

/** Address entry opens an explicit web URL and never falls through to a search engine. */
internal fun websiteAddress(input: String): String? {
    val value = input.trim()
    if (value.isEmpty() || value.any { it.isISOControl() || it.isWhitespace() }) return null
    val uri = try {
        URI(value)
    } catch (_: java.net.URISyntaxException) {
        return null
    }
    if (!uri.scheme.equals("https", true) && !uri.scheme.equals("http", true)) return null
    if (uri.host.isNullOrEmpty() || uri.rawUserInfo != null || uri.rawAuthority.endsWith(':')) return null
    if (uri.port != -1 && uri.port !in 1..65535) return null
    return value
}
