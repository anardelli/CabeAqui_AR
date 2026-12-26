package com.cabeaqui.ar.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ModelsTest {
    @Test
    fun `starter catalog contains local 3d models with dimensions`() {
        assertEquals(3, starterFurnitureCatalog.size)
        assertEquals(true, starterFurnitureCatalog.all { item ->
            item.widthCm > 0 && item.depthCm > 0 && item.modelAssetPath != null
        })
    }

    @Test
    fun `furniture fits in normal position`() {
        val room = Room(name = "Sala", widthCm = 400, depthCm = 300)
        val furniture = Furniture(name = "Sofa", widthCm = 220, depthCm = 90)

        assertEquals(true, furnitureFitsRoom(room, furniture))
    }

    @Test
    fun `furniture fits after rotation`() {
        val room = Room(name = "Sala", widthCm = 200, depthCm = 250)
        val furniture = Furniture(name = "Estante", widthCm = 220, depthCm = 80)

        assertEquals(true, furnitureFitsRoom(room, furniture))
    }

    @Test
    fun `furniture does not fit`() {
        val room = Room(name = "Sala", widthCm = 200, depthCm = 250)
        val furniture = Furniture(name = "Cama", widthCm = 220, depthCm = 300)

        assertEquals(false, furnitureFitsRoom(room, furniture))
    }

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
