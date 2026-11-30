package com.example.rl_v1.screens

import com.example.rl_v1.model.Campsite
import com.example.rl_v1.ui.theme.components.campsiteFromQr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CampsiteFromQrTest {

    private val hinton = Campsite(id = "camp1", name = "Hinton Pines")
    private val lake = Campsite(id = "camp2", name = "Lake View")
    private val noId = Campsite(id = "", name = "Not saved yet")

    @Test fun matchingIdFindsTheCampsite() {
        assertEquals(hinton, campsiteFromQr("camp1", listOf(hinton, lake)))
    }

    @Test fun findsTheSecondCampsite() {
        assertEquals(lake, campsiteFromQr("camp2", listOf(hinton, lake)))
    }

    @Test fun unknownIdGivesNull() {
        assertNull(campsiteFromQr("camp9", listOf(hinton, lake)))
    }

    @Test fun noCampsitesGivesNull() {
        assertNull(campsiteFromQr("camp1", emptyList()))
    }

    @Test fun spacesAroundTheCodeAreIgnored() {
        assertEquals(hinton, campsiteFromQr("  camp1\n", listOf(hinton, lake)))
    }

    @Test fun emptyCodeDoesNotMatchACampsiteWithNoId() {
        assertNull(campsiteFromQr("", listOf(noId, hinton)))
    }

    @Test fun websiteQrCodeGivesNull() {
        assertNull(campsiteFromQr("https://example.com", listOf(hinton, lake)))
    }

    @Test fun idMustMatchExactly() {
        assertNull(campsiteFromQr("CAMP1", listOf(hinton, lake)))
        assertNull(campsiteFromQr("camp", listOf(hinton, lake)))
    }
}
