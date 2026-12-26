package com.cabeaqui.ar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.cabeaqui.ar.data.ProjectRepository
import com.cabeaqui.ar.domain.Furniture
import com.cabeaqui.ar.domain.Project
import com.cabeaqui.ar.domain.Room
import com.cabeaqui.ar.domain.Wall
import com.cabeaqui.ar.domain.furnitureFitsRoom
import com.cabeaqui.ar.domain.starterFurnitureCatalog
import com.cabeaqui.ar.export.PdfExporter
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { CabeAquiApp() } }
    }
}

@Composable
fun CabeAquiApp() {
    val activity = LocalActivity.current ?: return
    val repository = remember { ProjectRepository(activity) }
    var projects by remember { mutableStateOf(repository.load()) }
    var selectedProjectId by remember { mutableStateOf<String?>(null) }
    var arFurniture by remember { mutableStateOf<Furniture?>(null) }
    var arRoomId by remember { mutableStateOf<String?>(null) }
    val selectedProject = projects.firstOrNull { project -> project.id == selectedProjectId }
    val pendingFurniture = arFurniture
    val pendingRoomId = arRoomId

    fun saveProject(updated: Project) {
        projects = if (projects.any { it.id == updated.id }) {
            projects.map { if (it.id == updated.id) updated else it }
        } else {
            projects + updated
        }
        repository.save(projects)
    }

    if (selectedProject == null) {
        ProjectListScreen(
            projects = projects,
            onSelect = { selectedProjectId = it.id },
        ) { name ->
            val project = Project(name = name)
            saveProject(project)
            selectedProjectId = project.id
        }
    } else if ((pendingFurniture != null) && (pendingRoomId != null)) {
        FurnitureArScreen(
            furniture = pendingFurniture,
            onBack = {
                arFurniture = null
                arRoomId = null
            },
            onFinish = { placedCount ->
                if (placedCount > 0) {
                    val updatedProject = selectedProject.copy(
                        rooms = selectedProject.rooms.map { room ->
                            if (room.id == pendingRoomId) {
                                room.copy(
                                    furniture = room.furniture + List(placedCount) {
                                        pendingFurniture.copy(id = UUID.randomUUID().toString())
                                    }
                                )
                            } else {
                                room
                            }
                        }
                    )
                    saveProject(updatedProject)
                }
                arFurniture = null
                arRoomId = null
            }
        )
    } else {
        ProjectEditor(
            project = selectedProject,
            onUpdate = ::saveProject,
            onBack = { selectedProjectId = null },
            onStartAr = { roomId, furniture ->
                arRoomId = roomId
                arFurniture = furniture
            },
            onExport = { PdfExporter(activity).export(it) }
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ProjectListScreen(
    projects: List<Project>,
    onSelect: (Project) -> Unit,
    onCreate: (String) -> Unit
) {
    var showDialog by remember { mutableStateOf(value = false) }
    Scaffold(
        topBar = { TopAppBar(title = { Text("CabeAqui AR") }) }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(onClick = { showDialog = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Novo projeto")
            }
            if (projects.isEmpty()) {
                Text("Crie um projeto para começar a planejar seus ambientes.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(projects, key = Project::id) { project ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            TextButton(
                                onClick = { onSelect(project) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(project.name, style = MaterialTheme.typography.titleMedium)
                                    Text("${project.rooms.size} cômodos")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showDialog) {
        NameDialog(
            onDismiss = { showDialog = false },
            onCreate = { onCreate(it); showDialog = false }
        )
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
private fun ProjectEditor(
    project: Project,
    onUpdate: (Project) -> Unit,
    onBack: () -> Unit,
    onStartAr: (roomId: String, furniture: Furniture) -> Unit,
    onExport: (Project) -> Unit
) {
    var showRoomDialog by remember { mutableStateOf(false) }
    var showFurnitureDialog by remember { mutableStateOf(false) }
    var showCatalogDialog by remember { mutableStateOf(false) }
    var selectedRoomId by remember(project.id) { mutableStateOf(project.rooms.firstOrNull()?.id) }
    val rooms = project.rooms

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(project.name) },
                navigationIcon = { TextButton(onClick = onBack) { Text("Projetos") } }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { showRoomDialog = true },
                    modifier = Modifier.weight(1f)
                ) { Text("Novo cômodo") }
                Button(
                    onClick = { onExport(project) },
                    modifier = Modifier.weight(1f),
                    enabled = rooms.isNotEmpty()
                ) { Text("Exportar PDF") }
            }
            if (rooms.isEmpty()) {
                Card(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                    Text(
                        "Crie um cômodo e desenhe suas paredes tocando em dois pontos.",
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).heightIn(max = 112.dp)
                ) {
                    items(rooms, key = Room::id) { room ->
                        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                            TextButton(
                                onClick = { selectedRoomId = room.id },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    room.name +
                                        if (room.id == selectedRoomId) " • selecionado" else ""
                                )
                            }
                        }
                    }
                }
            }

            val selectedRoom = rooms.firstOrNull { it.id == selectedRoomId }
            if (selectedRoom != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showCatalogDialog = true },
                        modifier = Modifier.weight(1f)
                    ) { Text("Catálogo AR") }
                    OutlinedButton(
                        onClick = { showFurnitureDialog = true },
                        modifier = Modifier.weight(1f)
                    ) { Text("Medida manual") }
                }
                selectedRoom.furniture.forEach { furniture ->
                    Card(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                        val fits = furnitureFitsRoom(selectedRoom, furniture)
                        Text(
                            "${furniture.name}: ${furniture.widthCm} × ${furniture.depthCm} cm — " +
                                if (fits) "cabe" else "não cabe",
                            modifier = Modifier.padding(12.dp),
                            color = if (fits) Color(0xFF2E7D32) else Color(0xFFC62828)
                        )
                    }
                }
                FloorPlanEditor(
                    room = selectedRoom,
                    onUpdate = { updatedRoom ->
                        onUpdate(
                            project.copy(
                                rooms = project.rooms.map {
                                    if (it.id == updatedRoom.id) updatedRoom else it
                                }
                            )
                        )
                    },
                    modifier = Modifier.fillMaxSize().padding(top = 8.dp)
                )
            }
        }
    }

    if (showRoomDialog) {
        RoomDialog(
            onDismiss = { showRoomDialog = false },
            onCreate = { name, widthCm, depthCm ->
                val room = Room(name = name, widthCm = widthCm, depthCm = depthCm)
                onUpdate(project.copy(rooms = project.rooms + room))
                selectedRoomId = room.id
                showRoomDialog = false
            }
        )
    }
    if (showFurnitureDialog) {
        val selectedRoom = rooms.firstOrNull { it.id == selectedRoomId }
        if (selectedRoom != null) {
            FurnitureDialog(
                onDismiss = { showFurnitureDialog = false },
                onCreate = { name, widthCm, depthCm ->
                    val furniture = Furniture(
                        name = name,
                        widthCm = widthCm,
                        depthCm = depthCm
                    )
                    onUpdate(
                        project.copy(
                            rooms = project.rooms.map {
                                if (it.id == selectedRoom.id) {
                                    it.copy(furniture = it.furniture + furniture)
                                } else {
                                    it
                                }
                            }
                        )
                    )
                    showFurnitureDialog = false
                }
            )
        }
    }
    if (showCatalogDialog) {
        val selectedRoom = rooms.firstOrNull { it.id == selectedRoomId }
        if (selectedRoom != null) {
            FurnitureCatalogDialog(
                onDismiss = { showCatalogDialog = false },
                onSelect = { furniture ->
                    showCatalogDialog = false
                    onStartAr(selectedRoom.id, furniture)
                }
            )
        }
    }
}

@Composable
private fun FurnitureCatalogDialog(
    onDismiss: () -> Unit,
    onSelect: (Furniture) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Escolha um móvel para visualizar em AR") },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(starterFurnitureCatalog, key = Furniture::id) { furniture ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        TextButton(
                            onClick = { onSelect(furniture) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    furniture.name,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text("${furniture.widthCm} × ${furniture.depthCm} cm")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fechar") }
        }
    )
}

@Composable
private fun RoomDialog(
    onDismiss: () -> Unit,
    onCreate: (String, Int, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var width by remember { mutableStateOf("") }
    var depth by remember { mutableStateOf("") }
    val widthCm = width.toIntOrNull()
    val depthCm = depth.toIntOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo cômodo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Ex.: Sala") }
                )
                OutlinedTextField(
                    value = width,
                    onValueChange = { width = it.filter(Char::isDigit) },
                    label = { Text("Largura do cômodo (cm)") }
                )
                OutlinedTextField(
                    value = depth,
                    onValueChange = { depth = it.filter(Char::isDigit) },
                    label = { Text("Profundidade do cômodo (cm)") }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank() && widthCm != null && depthCm != null) {
                        onCreate(name.trim(), widthCm, depthCm)
                    }
                },
                enabled = name.isNotBlank() &&
                    widthCm != null && widthCm > 0 &&
                    depthCm != null && depthCm > 0
            ) { Text("Criar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun FurnitureDialog(
    onDismiss: () -> Unit,
    onCreate: (String, Int, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var width by remember { mutableStateOf("") }
    var depth by remember { mutableStateOf("") }
    val widthCm = width.toIntOrNull()
    val depthCm = depth.toIntOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adicionar móvel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Ex.: Sofá") }
                )
                OutlinedTextField(
                    value = width,
                    onValueChange = { width = it.filter(Char::isDigit) },
                    label = { Text("Largura (cm)") }
                )
                OutlinedTextField(
                    value = depth,
                    onValueChange = { depth = it.filter(Char::isDigit) },
                    label = { Text("Profundidade (cm)") }
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank() && widthCm != null && depthCm != null) {
                        onCreate(name.trim(), widthCm, depthCm)
                    }
                },
                enabled = name.isNotBlank() &&
                    widthCm != null && widthCm > 0 &&
                    depthCm != null && depthCm > 0
            ) { Text("Adicionar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun NameDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Novo projeto") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nome do projeto") }
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (name.isNotBlank()) onCreate(name.trim()) },
                enabled = name.isNotBlank()
            ) { Text("Criar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun FloorPlanEditor(room: Room, onUpdate: (Room) -> Unit, modifier: Modifier = Modifier) {
    var pendingPoint by remember(room.id) { mutableStateOf<Offset?>(null) }
    var selectedWallId by remember(room.id) { mutableStateOf<String?>(null) }
    var lengthDialogWallId by remember(room.id) { mutableStateOf<String?>(null) }
    var showWallPicker by remember(room.id) { mutableStateOf(false) }

    Column(modifier = modifier) {
        Text(
            "${room.name}: toque em dois pontos para criar uma parede",
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Canvas(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .heightIn(min = 180.dp)
                .pointerInput(room.id) {
                    detectTapGestures { point ->
                        val first = pendingPoint
                        if (first == null) {
                            pendingPoint = point
                        } else {
                            val distance = (point - first).getDistance()
                            if (distance > 4f) {
                                val wall = Wall(
                                    startX = first.x / size.width,
                                    startY = first.y / size.height,
                                    endX = point.x / size.width,
                                    endY = point.y / size.height,
                                    lengthCm = 100
                                )
                                onUpdate(room.copy(walls = room.walls + wall))
                                selectedWallId = wall.id
                            }
                            pendingPoint = null
                        }
                    }
                }
        ) {
            drawRect(Color(0xFFF5F5F5))
            room.walls.forEach { wall ->
                val start = Offset(wall.startX * size.width, wall.startY * size.height)
                val end = Offset(wall.endX * size.width, wall.endY * size.height)
                drawLine(
                    color = if (wall.id == selectedWallId) Color(0xFF1565C0) else Color.DarkGray,
                    start = start,
                    end = end,
                    strokeWidth = if (wall.id == selectedWallId) 8f else 5f
                )
            }
            pendingPoint?.let { drawCircle(Color(0xFF1565C0), radius = 7f, center = it) }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { pendingPoint = null },
                modifier = Modifier.weight(1f)
            ) { Text("Cancelar ponto") }
            OutlinedButton(
                onClick = { showWallPicker = true },
                enabled = room.walls.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) { Text("Editar medidas") }
        }
    }

    if (showWallPicker) {
        AlertDialog(
            onDismissRequest = { showWallPicker = false },
            title = { Text("Escolha uma parede") },
            text = {
                LazyColumn {
                    items(room.walls, key = Wall::id) { wall ->
                        val number = room.walls.indexOf(wall) + 1
                        TextButton(
                            onClick = {
                                selectedWallId = wall.id
                                lengthDialogWallId = wall.id
                                showWallPicker = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Parede $number • ${wall.lengthCm} cm")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWallPicker = false }) { Text("Fechar") }
            }
        )
    }

    room.walls.firstOrNull { wall -> wall.id == lengthDialogWallId }?.let { lengthWall ->
        WallLengthDialog(
            wall = lengthWall,
            onDismiss = { lengthDialogWallId = null },
            onSave = { centimeters ->
                onUpdate(
                    room.copy(
                        walls = room.walls.map {
                            if (it.id == lengthWall.id) it.copy(lengthCm = centimeters) else it
                        }
                    )
                )
                lengthDialogWallId = null
            }
        )
    }
}

@Composable
private fun WallLengthDialog(wall: Wall, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    var text by remember(wall.id) { mutableStateOf(wall.lengthCm.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Comprimento da parede") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.filter(Char::isDigit) },
                label = { Text("Centímetros") }
            )
        },
        confirmButton = {
            TextButton(
                onClick = { text.toIntOrNull()?.takeIf { it > 0 }?.let(onSave) },
                enabled = text.toIntOrNull()?.let { it > 0 } == true
            ) { Text("Salvar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
