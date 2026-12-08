package com.example.ui.widgets

import org.junit.Assert.assertEquals
import org.junit.Test

class ClockWidgetGeometryTest {
    @Test
    fun `circular indicators share a centered square path at every aspect ratio`() {
        val sizes = listOf(
            300f to 180f,
            180f to 300f,
            240f to 240f
        )

        sizes.forEach { (width, height) ->
            val strokeWidth = 3.5f
            val geometry = circularClockGeometry(
                width = width,
                height = height,
                inset = strokeWidth / 2f
            )

            assertEquals(geometry.center.x, geometry.topLeft.x + geometry.radius, 0.001f)
            assertEquals(geometry.center.y, geometry.topLeft.y + geometry.radius, 0.001f)
            assertEquals(
                minOf(width, height) - strokeWidth,
                geometry.diameter,
                0.001f
            )
        }
    }
}
