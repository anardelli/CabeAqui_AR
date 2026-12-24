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
    val walls: List<Wall> = emptyList()
)

data class Wall(
    val id: String = UUID.randomUUID().toString(),
    val startX: Float,
    val startY: Float,
    val endX: Float,
    val endY: Float,
    val lengthCm: Int
)
