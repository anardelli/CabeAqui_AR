package com.cabeaqui.ar

import android.Manifest
import android.content.pm.PackageManager
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.ar.core.Frame
import com.google.ar.core.Plane
import io.github.sceneview.ar.ARScene
import io.github.sceneview.ar.arcore.createAnchorOrNull
import io.github.sceneview.ar.arcore.isValid
import io.github.sceneview.ar.node.AnchorNode
import io.github.sceneview.node.ModelNode
import io.github.sceneview.ar.rememberARCameraNode
import io.github.sceneview.rememberCollisionSystem
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberNodes
import io.github.sceneview.rememberOnGestureListener
import io.github.sceneview.rememberView
import com.cabeaqui.ar.domain.Furniture
import java.util.concurrent.atomic.AtomicReference

@Composable
fun FurnitureArScreen(
    furniture: Furniture,
    onBack: () -> Unit,
    onFinish: (placedCount: Int) -> Unit
) {
    val context = LocalContext.current
    var cameraPermissionGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDenied by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        cameraPermissionGranted = granted
        permissionDenied = !granted
    }

    if (!cameraPermissionGranted) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    if (permissionDenied) {
                        "A permissão da câmera é necessária para posicionar o móvel em AR."
                    } else {
                        "Para visualizar o móvel no ambiente, permita o acesso à câmera."
                    }
                )
                Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text("Permitir câmera")
                }
                OutlinedButton(onClick = onBack) { Text("Voltar") }
            }
        }
        return
    }

    val modelPath = furniture.modelAssetPath
    if (modelPath == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Este móvel não possui um modelo 3D para AR.")
                OutlinedButton(onClick = onBack) { Text("Voltar") }
            }
        }
        return
    }

    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val cameraNode = rememberARCameraNode(engine)
    val childNodes = rememberNodes()
    val view = rememberView(engine)
    val collisionSystem = rememberCollisionSystem(view)
    val latestFrame = remember { AtomicReference<Frame?>(null) }
    var placedCount by remember(furniture.id) { mutableIntStateOf(0) }
    var trackingMessage by remember {
        mutableStateOf("Aponte a câmera para o chão e mova o celular.")
    }
    var sessionError by remember { mutableStateOf<String?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        ARScene(
            modifier = Modifier.fillMaxSize(),
            childNodes = childNodes,
            engine = engine,
            view = view,
            modelLoader = modelLoader,
            collisionSystem = collisionSystem,
            cameraNode = cameraNode,
            planeRenderer = true,
            onSessionUpdated = { _, frame -> latestFrame.set(frame) },
            onTrackingFailureChanged = { reason ->
                trackingMessage = reason?.name
                    ?: "Câmera ativa. Toque no chão quando a superfície aparecer."
            },
            onSessionFailed = { exception ->
                sessionError = exception.localizedMessage
                    ?: "Não foi possível iniciar o AR. Verifique se o aparelho é compatível."
            },
            onGestureListener = rememberOnGestureListener(
                onSingleTapConfirmed = { motionEvent: MotionEvent, node ->
                    if (node == null) {
                        val hit = latestFrame.get()
                            ?.hitTest(motionEvent.x, motionEvent.y)
                            ?.firstOrNull {
                                it.isValid(
                                    planeTypes = setOf(Plane.Type.HORIZONTAL_UPWARD_FACING),
                                    point = false,
                                    depthPoint = false,
                                    instantPlacementPoint = false
                                )
                            }
                        hit?.createAnchorOrNull()?.let { anchor ->
                            val modelNode = ModelNode(
                                modelInstance = modelLoader.createModelInstance(modelPath),
                                centerOrigin = io.github.sceneview.math.Position(0f, -1f, 0f)
                            ).apply {
                                isEditable = true
                                editableScaleRange = 0.75f..1.25f
                            }
                            val anchorNode = AnchorNode(engine = engine, anchor = anchor)
                            anchorNode.addChildNode(modelNode)
                            childNodes += anchorNode
                            placedCount += 1
                            trackingMessage =
                                "Móvel posicionado. Arraste para mover; use dois dedos para girar ou ajustar."
                        }
                    }
                }
            )
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .background(Color(0xB3000000))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                furniture.name,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                sessionError ?: trackingMessage,
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "Medidas: ${furniture.widthCm} × ${furniture.depthCm} cm • posicionados: $placedCount",
                color = Color.White,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .background(Color(0xB3000000))
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                Text("Cancelar")
            }
            Button(
                onClick = { onFinish(placedCount) },
                enabled = placedCount > 0,
                modifier = Modifier.weight(1f)
            ) {
                Text("Concluir")
            }
        }
    }
}
