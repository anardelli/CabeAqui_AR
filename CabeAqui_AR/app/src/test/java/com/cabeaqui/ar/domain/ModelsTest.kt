package com.cabeaqui.ar.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ModelsTest {
    @Test
    fun `wall stores centimeter measurement`() {
        val wall = Wall(
            startX = 0f,
            startY = 0f,
            endX = 100f,
            endY = 0f,
            lengthCm = 240
        )

        assertEquals(240, wall.lengthCm)
    }

    @Test
    fun `project keeps rooms`() {
        val room = Room(name = "Sala")
        val project = Project(name = "Casa", rooms = listOf(room))

        assertEquals(1, project.rooms.size)
        assertEquals("Sala", project.rooms.single().name)
    }
}
