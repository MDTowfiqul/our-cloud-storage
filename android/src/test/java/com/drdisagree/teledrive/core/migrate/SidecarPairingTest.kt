package com.drdisagree.teledrive.core.migrate

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SidecarPairingTest {

    private fun sidecar(title: String) = TakeoutSidecar(title = title)

    @Test
    fun `exact and supplemental-metadata names pair`() {
        val result = SidecarPairing.pair(
            mediaNames = listOf("IMG_1.jpg", "IMG_2.jpg"),
            sidecars = mapOf(
                "IMG_1.jpg.json" to sidecar("IMG_1.jpg"),
                "IMG_2.jpg.supplemental-metadata.json" to sidecar("IMG_2.jpg")
            )
        )
        assertEquals("IMG_1.jpg.json", result.pairs["IMG_1.jpg"])
        assertEquals("IMG_2.jpg.supplemental-metadata.json", result.pairs["IMG_2.jpg"])
        assertTrue(result.unpairedSidecars.isEmpty())
    }

    @Test
    fun `duplicate suffix migrated across the extension pairs`() {
        val result = SidecarPairing.pair(
            mediaNames = listOf("IMG.jpg", "IMG(1).jpg"),
            sidecars = mapOf(
                "IMG.jpg.json" to sidecar("IMG.jpg"),
                "IMG.jpg(1).json" to sidecar("IMG(1).jpg")
            )
        )
        assertEquals("IMG.jpg.json", result.pairs["IMG.jpg"])
        assertEquals("IMG.jpg(1).json", result.pairs["IMG(1).jpg"])
    }

    @Test
    fun `duplicate suffix on the sidecar only pairs back`() {
        val result = SidecarPairing.pair(
            mediaNames = listOf("IMG.jpg"),
            sidecars = mapOf("IMG(1).jpg.json" to sidecar("IMG.jpg"))
        )
        assertEquals("IMG(1).jpg.json", result.pairs["IMG.jpg"])
    }

    @Test
    fun `truncated sidecar name pairs by title`() {
        val media = "PXL_20240101_123456789.PORTRAIT.ORIGINAL.with.a.very.long.name.jpg"
        val truncated = "PXL_20240101_123456789.PORTRAIT.ORIGINAL.wi.json"
        val result = SidecarPairing.pair(
            mediaNames = listOf(media),
            sidecars = mapOf(truncated to sidecar(media))
        )
        assertEquals(truncated, result.pairs[media])
    }

    @Test
    fun `truncated supplemental suffix pairs by prefix`() {
        val media = "IMG_20240101_123456.jpg"
        val truncated = "IMG_20240101_123456.jpg.supplemental-metadat.json"
        val result = SidecarPairing.pair(
            mediaNames = listOf(media),
            sidecars = mapOf(truncated to null)
        )
        assertEquals(truncated, result.pairs[media])
    }

    @Test
    fun `edited version shares the original sidecar`() {
        val result = SidecarPairing.pair(
            mediaNames = listOf("IMG_1.jpg", "IMG_1-edited.jpg"),
            sidecars = mapOf("IMG_1.jpg.json" to sidecar("IMG_1.jpg"))
        )
        assertEquals("IMG_1.jpg.json", result.pairs["IMG_1.jpg"])
        assertEquals("IMG_1.jpg.json", result.pairs["IMG_1-edited.jpg"])
        assertTrue(result.unpairedSidecars.isEmpty())
    }

    @Test
    fun `ambiguous title is left unpaired with a warning`() {
        val result = SidecarPairing.pair(
            mediaNames = listOf("IMG_1.jpg"),
            sidecars = mapOf(
                "a.json" to sidecar("IMG_1.jpg"),
                "b.json" to sidecar("IMG_1.jpg")
            )
        )
        assertTrue(result.pairs.isEmpty())
        assertEquals(1, result.warnings)
        assertEquals(2, result.unpairedSidecars.size)
    }

    @Test
    fun `unpaired sidecar is reported not fatal`() {
        val result = SidecarPairing.pair(
            mediaNames = listOf("IMG_1.jpg"),
            sidecars = mapOf("OTHER.jpg.json" to sidecar("OTHER.jpg"))
        )
        assertTrue(result.pairs.isEmpty())
        assertEquals(listOf("OTHER.jpg.json"), result.unpairedSidecars)
    }
}
