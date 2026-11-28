package com.cruizp.tv.feature.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WebsiteAddressTest {
    @Test fun opensExactAddressIncludingPathQueryAndFragment() {
        val url = "https://example.org:8443/Show?part=2&part=1#Episode"
        assertEquals(url, websiteAddress("  $url  "))
        assertEquals("http://127.0.0.1:45873/", websiteAddress("http://127.0.0.1:45873/"))
    }

    @Test fun rejectsInvalidInputWithoutSearching() {
        listOf("two words", "example.org", "file:///tmp/index.html", "https://", "https://user@host/",
            "https://example.org:65536/", "https://example.org:/", "https://example.org/a\nb").forEach {
            assertNull(it, websiteAddress(it))
        }
    }
}
