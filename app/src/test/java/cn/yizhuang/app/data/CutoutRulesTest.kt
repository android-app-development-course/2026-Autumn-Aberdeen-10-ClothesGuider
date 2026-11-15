package cn.yizhuang.app.data

import org.junit.Assert.*
import org.junit.Test

class CutoutRulesTest {
    @Test fun removesEdgeWhiteWithoutErasingEnclosedWhiteFabric() {
        val white = 0xFFFFFFFF.toInt(); val dark = 0xFF3C332B.toInt()
        val pixels = intArrayOf(white, white, white, white, white,
            white, dark, dark, dark, white,
            white, dark, white, dark, white,
            white, dark, dark, dark, white,
            white, white, white, white, white)
        val result = CutoutRules.removeWhiteEdgeBackground(pixels, 5, 5)
        assertEquals(0, result[0] ushr 24)
        assertEquals(white, result[12])
        assertEquals(dark, result[6])
        assertEquals(white, pixels[0])
    }
    @Test fun nonWhiteBackgroundAndTransparentInputRemainUsable() {
        val original = intArrayOf(0xFFB28E70.toInt(), 0xFF53412F.toInt(), 0x00000000, 0xFF292522.toInt())
        val result = CutoutRules.removeWhiteEdgeBackground(original, 2, 2)
        assertEquals(original.toList(), result.toList())
    }
}
