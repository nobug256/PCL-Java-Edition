package org.pcl_je.ui.graphics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SvgPainterTest {

    @Test
    fun replacesRootSizeAndKeepsViewBox() {
        val svg = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" width="24" height="24"><path d="M0 0h24v24H0z"/></svg>"""

        val result = resizeSvgRoot(svg, 13f, 18.5f)

        assertTrue(result.contains("""viewBox="0 0 24 24""""), "viewBox must stay untouched")
        assertTrue(result.contains("""width="13""""))
        assertTrue(result.contains("""height="18.5""""))
        assertTrue(!result.contains("""width="24""""))
        assertTrue(!result.contains("""height="24""""))
    }

    @Test
    fun addsMissingRootDimensionsBeforeCloseTag() {
        val svg = """<svg viewBox="0 0 24 24"><path d="M0 0h24v24H0z"/></svg>"""

        val result = resizeSvgRoot(svg, 18f, 18f)

        assertEquals("""<svg viewBox="0 0 24 24" width="18" height="18"><path d="M0 0h24v24H0z"/></svg>""", result)
    }

    @Test
    fun addsMissingDimensionsToSelfClosingRoot() {
        val svg = """<svg viewBox="0 0 1 1"/>"""

        val result = resizeSvgRoot(svg, 10f, 10f)

        assertEquals("""<svg viewBox="0 0 1 1" width="10" height="10"/>""", result)
    }

    @Test
    fun doesNotTouchChildElementDimensions() {
        val svg = """<svg viewBox="0 0 10 10"><rect width="5" height="5"/></svg>"""

        val result = resizeSvgRoot(svg, 20f, 20f)

        assertTrue(result.contains("""<rect width="5" height="5"/>"""))
        assertTrue(result.contains("""width="20" height="20">"""))
    }

    @Test
    fun returnsInputWhenRootTagIsMissing() {
        assertEquals("not an svg", resizeSvgRoot("not an svg", 10f, 10f))
    }
}
