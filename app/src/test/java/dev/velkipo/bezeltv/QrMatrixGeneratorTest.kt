package dev.velkipo.bezeltv

import dev.velkipo.bezeltv.data.qr.QrMatrixGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QrMatrixGeneratorTest {

    @Test
    fun encodesOfficialWebsiteIntoValidVersion2Matrix() {
        val matrix = QrMatrixGenerator.encode("https://bezeltv.app/")
        assertEquals(25, matrix.size)
        assertEquals(25, matrix[0].size)

        // Top-left finder outer border + center 3x3
        assertTrue(matrix[0][0])
        assertTrue(matrix[0][6])
        assertTrue(matrix[6][0])
        assertTrue(matrix[3][3])
        assertFalse(matrix[1][1])

        // Top-right finder & bottom-left finder
        assertTrue(matrix[0][18])
        assertTrue(matrix[18][0])
        // Always-dark module
        assertTrue(matrix[25 - 8][8])
    }
}
