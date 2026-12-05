package dev.periy.bridge.server

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class ArtistPhotoLookupTest {
    @get:Rule val temporary = TemporaryFolder()

    @Test fun unavailableCatalogueDoesNotBecomeAConfirmedMissingPhoto() {
        val failures = mutableListOf<Int>()
        try {
            resolveArtistPhoto(listOf({ throw IOException("HTTP 429") }, { null }, { null })) { i, _ -> failures += i }
            fail("An incomplete search must be retried, not negative-cached")
        } catch (_: IOException) { assertEquals(listOf(0), failures) }
    }

    @Test fun aLaterCatalogueCanRecoverFromAnEarlierFailure() {
        val photo = byteArrayOf(1, 2, 3)
        assertArrayEquals(photo, resolveArtistPhoto(listOf({ throw IOException("offline") }, { photo })) { _, _ -> })
    }

    @Test fun onlySuccessfulEmptySearchesConfirmThatNoPhotoExists() {
        assertTrue(resolveArtistPhoto(listOf({ null }, { null }, { null })) { _, _ -> }.isEmpty())
    }

    @Test fun aFailedImageDownloadAlsoLeavesTheArtistRetryable() {
        try {
            resolveArtistPhoto(listOf({ null }, { throw IOException("image timeout") }, { null })) { _, _ -> }
            fail("Image transport errors must not suppress retries")
        } catch (_: IOException) { }
    }

    @Test fun visibleArtistIsPromotedAheadOfExistingBulkRequests() {
        val queue = ArtistPhotoQueue<String> { it.lowercase() }
        listOf("A", "B", "C", "D").forEach { queue.offer(it, false) }
        queue.offer("C", true)
        assertEquals("C", queue.poll())
        assertEquals("A", queue.poll())
        assertEquals("B", queue.poll())
        assertEquals("D", queue.poll())
        assertNull(queue.poll())
    }

    @Test fun repeatedRequestsDoNotDuplicateAnInFlightLookupAndFailureCanRetry() {
        val queue = ArtistPhotoQueue<String> { it.lowercase() }
        queue.offer("Artist", false)
        assertEquals("Artist", queue.poll())
        assertFalse(queue.offer("ARTIST", true))
        assertNull(queue.poll())
        queue.finish("Artist")
        assertTrue(queue.offer("Artist", true))
        assertEquals("Artist", queue.poll())
    }

    @Test fun visibleRequestsRetainTheirArrivalOrder() {
        val queue = ArtistPhotoQueue<String> { it }
        queue.offer("background", false)
        queue.offer("visible-one", true)
        queue.offer("visible-two", true)
        assertEquals("visible-one", queue.poll())
        assertEquals("visible-two", queue.poll())
        assertEquals("background", queue.poll())
    }

    @Test fun missesWrittenByTheRejectedFaceFilteringPolicyAreRechecked() {
        val marker = temporary.newFile()
        marker.writeText("")
        assertFalse(artistPhotoMissIsFresh(marker, marker.lastModified() + 1000))
        marker.writeText(ARTIST_PHOTO_MISS_VERSION)
        assertTrue(artistPhotoMissIsFresh(marker, marker.lastModified() + 1000))
    }

    @Test fun realMissesExpireAndAClockChangeDoesNotMakeThemPermanent() {
        val marker = temporary.newFile().apply { writeText(ARTIST_PHOTO_MISS_VERSION) }
        assertFalse(artistPhotoMissIsFresh(marker, marker.lastModified() + 24L * 3600 * 1000))
        assertFalse(artistPhotoMissIsFresh(marker, marker.lastModified() - 1))
    }

    @Test fun catalogueNamesMatchCommonSpellingAndAccentVariations() {
        assertEquals(artistCatalogueKey("Ty Dolla \$ign"), artistCatalogueKey("Ty Dolla Sign"))
        assertEquals(artistCatalogueKey("P!nk"), artistCatalogueKey("Pink"))
        assertEquals(artistCatalogueKey("A\$AP Rocky"), artistCatalogueKey("ASAP Rocky"))
        assertEquals(artistCatalogueKey("Sơn Tùng M-TP"), artistCatalogueKey("Son Tung MTP"))
        assertNotEquals(artistCatalogueKey("Drake"), artistCatalogueKey("Drake Bell"))
    }
}
