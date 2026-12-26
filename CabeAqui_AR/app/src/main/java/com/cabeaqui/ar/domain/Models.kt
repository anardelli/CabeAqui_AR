package com.cabeaqui.ar.domain

import java.util.UUID

data class Project(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val rooms: List<Room> = emptyList()
)

data class Room(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val widthCm: Int = 0,
    val depthCm: Int = 0,
    val furniture: List<Furniture> = emptyList(),
    val walls: List<Wall> = emptyList()
)

data class Furniture(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val widthCm: Int,
    val depthCm: Int,
    val modelAssetPath: String? = null
)

data class Wall(
    val id: String = UUID.randomUUID().toString(),
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val lengthCm: Int
)

fun furnitureFitsRoom(room: Room, furniture: Furniture): Boolean {
    if (room.widthCm <= 0 || room.depthCm <= 0 ||
        furniture.widthCm <= 0 || furniture.depthCm <= 0
    ) return false

    val normalPosition = furniture.widthCm <= room.widthCm &&
        furniture.depthCm <= room.depthCm
    val rotatedPosition = furniture.depthCm <= room.widthCm &&
        furniture.widthCm <= room.depthCm
    return normalPosition || rotatedPosition
}
