package com.cabeaqui.ar

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.cabeaqui.ar.data.ProjectRepository
import com.cabeaqui.ar.domain.Project
import com.cabeaqui.ar.domain.Room
import com.cabeaqui.ar.domain.Wall
import com.cabeaqui.ar.export.PdfExporter

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { CabeAquiApp() } }
    }
}

@Composable
fun CabeAquiApp() {
    val activity = LocalContext.current as Activity
    val repository = remember { ProjectRepository(activity) }
    var projects by remember { mutableStateOf(repository.load()) }
    var selectedProjectId by remember { mutableStateOf<String?>(null) }
    val selectedProject = projects.firstOrNull { it.id == selectedProjectId }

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
            onCreate = { name ->
                val project = Project(name = name)
                saveProject(project)
                selectedProjectId = project.id
            }
        )
    } else {
        ProjectEditor(
            project = selectedProject,
            onUpdate = ::saveProject,
            onBack = { selectedProjectId = null },
            onExport = { PdfExporter(activity).export(it) }
        )
    }
}

@Composable
private fun ProjectListScreen(
    projects: List<Project>,
    onSelect: (Project) -> Unit,
    onCreate: (String) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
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
            title = "Novo projeto",
            label = "Nome do projeto",
            onDismiss = { showDialog = false },
            onCreate = { onCreate(it); showDialog = false }
        )
    }
}

@Composable
private fun ProjectEditor(
    project: Project,
    onUpdate: (Project) -> Unit,
    onBack: () -> Unit,
    onExport: (Project) -> Unit
) {
    var showRoomDialog by remember { mutableStateOf(false) }
    var selectedRoomId by remember(project.id) { mutableStateOf(project.rooms.firstOrNull()?.id) }
    val activity = LocalContext.current
    val rooms = project.rooms
    val arLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val centimeters = result.data?.getIntExtra(ArMeasureActivity.EXTRA_LENGTH_CM, 0) ?: 0
        val room = rooms.firstOrNull { it.id == selectedRoomId }
        if (result.resultCode == Activity.RESULT_OK && centimeters > 0 && room != null) {
            val slot = room.walls.size % 10
            val column = slot / 5
            val row = slot % 5
            val startX = 0.08f + column * 0.46f
            val y = 0.15f + row * 0.16f
            val wall = Wall(
                startX = startX,
                startY = y,
                endX = startX + 0.34f,
                endY = y,
                lengthCm = centimeters
            )
            onUpdate(
                project.copy(
                    rooms = project.rooms.map {
                        if (it.id == room.id) it.copy(walls = it.walls + wall) else it
                    }
                )
            )
        }
    }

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
                    OutlinedButton(
                        onClick = {
                            arLauncher.launch(Intent(activity, ArMeasureActivity::class.java))
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Medir com AR") }
                    Text(
                        "A medida AR pode ser corrigida manualmente.",
                        modifier = Modifier.weight(1f).align(Alignment.CenterVertically),
                        style = MaterialTheme.typography.bodySmall
                    )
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
        NameDialog(
            title = "Novo cômodo",
            label = "Ex.: Sala",
            onDismiss = { showRoomDialog = false },
            onCreate = { name ->
                val room = Room(name = name)
                onUpdate(project.copy(rooms = project.rooms + room))
                selectedRoomId = room.id
                showRoomDialog = false
            }
        )
    }
}

@Composable
private fun NameDialog(
    title: String,
    label: String,
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(label) })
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

    val lengthWall = room.walls.firstOrNull { it.id == lengthDialogWallId }
    if (lengthWall != null) {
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
