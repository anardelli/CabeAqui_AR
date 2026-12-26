package com.cabeaqui.ar.data

import android.content.Context
import com.cabeaqui.ar.domain.Project
import org.json.JSONArray
import org.json.JSONObject
import com.cabeaqui.ar.domain.Furniture
import com.cabeaqui.ar.domain.Room
import com.cabeaqui.ar.domain.Wall

class ProjectRepository(context: Context) {
    private val preferences = context.getSharedPreferences("cabeaqui_projects", Context.MODE_PRIVATE)

    fun load(): List<Project> {
        val raw = preferences.getString("projects", null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    add(projectFromJson(array.getJSONObject(index)))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(projects: List<Project>) {
        val array = JSONArray()
        projects.forEach { array.put(it.toJson()) }
        preferences.edit().putString("projects", array.toString()).apply()
    }

    private fun Project.toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("rooms", JSONArray().also { roomsArray ->
            rooms.forEach { room -> roomsArray.put(room.toJson()) }
        })

    private fun Room.toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("widthCm", widthCm)
        .put("depthCm", depthCm)
        .put("furniture", JSONArray().also { furnitureArray ->
            furniture.forEach { item -> furnitureArray.put(item.toJson()) }
        })
        .put("walls", JSONArray().also { wallsArray ->
            walls.forEach { wall -> wallsArray.put(wall.toJson()) }
        })

    private fun Furniture.toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("widthCm", widthCm)
        .put("depthCm", depthCm)
        .put("modelAssetPath", modelAssetPath)

    private fun Wall.toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("startX", startX)
        .put("startY", startY)
        .put("endX", endX)
        .put("endY", endY)
        .put("lengthCm", lengthCm)

    private fun projectFromJson(json: JSONObject): Project = Project(
        id = json.optString("id"),
        name = json.optString("name"),
        rooms = buildList {
            val array = json.optJSONArray("rooms") ?: JSONArray()
            for (index in 0 until array.length()) {
                add(roomFromJson(array.getJSONObject(index)))
            }
        }
    )

    private fun roomFromJson(json: JSONObject): Room = Room(
        id = json.optString("id"),
        name = json.optString("name"),
        widthCm = json.optInt("widthCm"),
        depthCm = json.optInt("depthCm"),
        furniture = buildList {
            val array = json.optJSONArray("furniture") ?: JSONArray()
            for (index in 0 until array.length()) {
                add(furnitureFromJson(array.getJSONObject(index)))
            }
        },
        walls = buildList {
            val array = json.optJSONArray("walls") ?: JSONArray()
            for (index in 0 until array.length()) {
                add(wallFromJson(array.getJSONObject(index)))
            }
        }
    )

    private fun furnitureFromJson(json: JSONObject): Furniture = Furniture(
        id = json.optString("id"),
        name = json.optString("name"),
        widthCm = json.optInt("widthCm"),
        depthCm = json.optInt("depthCm"),
        modelAssetPath = json.optString("modelAssetPath").takeIf(String::isNotBlank)
    )

    private fun wallFromJson(json: JSONObject): Wall = Wall(
        id = json.optString("id"),
        startX = json.optDouble("startX").toFloat(),
        startY = json.optDouble("startY").toFloat(),
        endX = json.optDouble("endX").toFloat(),
        endY = json.optDouble("endY").toFloat(),
        lengthCm = json.optInt("lengthCm")
    )
}
