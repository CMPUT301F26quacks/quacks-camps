package com.example.quackapp

import com.example.quackapp.Model.Campsite
import com.example.quackapp.Model.CampsiteOwner
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for QR Code generation and attachment of campsite IDs.
 */
class QRCodeTests {

    /**
     * generating a QR code for a campsite correctly attaches the campsite ID format (campsite/{campId}) encoded in the URL.
     */
    @Test
    fun testQRCodeGenerationAttachesCampsiteId() {
        val campsite = Campsite(campId = "123", name = "test")
        val qrUrl = CampsiteOwner.generateQRCode(campsite)

        // Verify that the QR server API URL contains the expected base URL and encoded campsite ID format
        assertTrue(qrUrl.startsWith("https://api.qrserver.com/v1/create-qr-code/"))
        assertTrue(qrUrl.contains("campsite") && qrUrl.contains("123"))
    }
}
