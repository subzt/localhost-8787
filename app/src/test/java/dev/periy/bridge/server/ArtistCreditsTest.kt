package dev.periy.bridge.server

import org.junit.Assert.assertEquals
import org.junit.Test

class ArtistCreditsTest {
    @Test fun featuringIsOneSeparatorInsteadOfLeavingAPhantomArtist() {
        assertEquals(listOf("Snoop Dogg", "Akon"), artistParts("Snoop Dogg Featuring Akon"))
        assertEquals(listOf("JAY-Z", "Kanye West"), artistParts("JAY-Z featuring Kanye West"))
    }

    @Test fun abbreviatedFeatureCreditsWorkWithAndWithoutPeriods() {
        listOf("feat.", "feat", "ft.", "ft", "FEAT.").forEach { credit ->
            assertEquals(listOf("Artist", "Guest"), artistParts("Artist $credit Guest"))
        }
        assertEquals(listOf("Artist", "Guest"), artistParts("Artist feat.Guest"))
    }

    @Test fun artistNamesStartingWithFeatAreNotTruncated() {
        assertEquals(listOf("Feather"), artistParts("Feather"))
        assertEquals(listOf("The Features"), artistParts("The Features"))
        assertEquals(listOf("Within Temptation"), artistParts("Within Temptation"))
    }

    @Test fun existingWholeActsAndCommaNamesRemainIntact() {
        assertEquals(listOf("Tyler, The Creator", "Guest"), artistParts("Tyler, The Creator feat. Guest", setOf("tylerthecreator")))
        assertEquals(listOf("Young T & Bugsey"), artistParts("Young T & Bugsey", setOf("youngtbugsey")))
    }
}
