package com.example.presentation.components

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.data.storage.PhotoStorageHelper
import kotlinx.coroutines.launch
import java.io.File

private val PickerInnerBg = Color(0xFF090808)
private val PickerCardBg = Color(0xFF121110)
private val PickerBorder = Color(0xFF23201E)
private val PickerTextPrimary = Color(0xFFECE0DA)
private val PickerTextMuted = Color(0xFFA89F95)
private val PickerAmber = Color(0xFFFFB77C)
private val PickerLocalGreen = Color(0xFF34D399)

@Composable
fun PhotoPickerSection(
    photoUri: String?,
    onPhotoSelected: (String?) -> Unit,
    title: String = "FOTO E IDENTIDAD",
    activeBadgeLabel: String = "Foto actual",
    prefixTag: String = "photo",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }
    var tempCameraFile by remember { mutableStateOf<File?>(null) }
    var isProcessingPhoto by remember { mutableStateOf(false) }

    // Camera launcher
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val capturedFile = tempCameraFile
        val capturedUri = tempCameraUri
        tempCameraFile = null
        tempCameraUri = null

        if (success && (capturedFile != null || capturedUri != null)) {
            isProcessingPhoto = true
            coroutineScope.launch {
                try {
                    val persistedUri = PhotoStorageHelper.persistCameraPhoto(
                        context = context,
                        tempFile = capturedFile,
                        tempUri = capturedUri
                    )
                    if (persistedUri != null) {
                        onPhotoSelected(persistedUri)
                    } else {
                        Toast.makeText(
                            context,
                            "No se pudo guardar la foto capturada",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } finally {
                    isProcessingPhoto = false
                }
            }
        } else {
            PhotoStorageHelper.deleteTempFileSafely(capturedFile)
        }
    }

    // Photo picker launcher (gallery)
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isProcessingPhoto = true
            coroutineScope.launch {
                try {
                    val persistedUri = PhotoStorageHelper.persistPickedPhoto(
                        context = context,
                        sourceUri = uri
                    )
                    if (persistedUri != null) {
                        onPhotoSelected(persistedUri)
                    } else {
                        Toast.makeText(
                            context,
                            "No se pudo importar la imagen seleccionada",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } finally {
                    isProcessingPhoto = false
                }
            }
        }
    }

    fun launchCamera() {
        try {
            PhotoStorageHelper.deleteTempFileSafely(tempCameraFile)
            val photoFile = PhotoStorageHelper.createCameraTempFile(context)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
            tempCameraFile = photoFile
            tempCameraUri = uri
            cameraLauncher.launch(uri)
        } catch (e: Exception) {
            PhotoStorageHelper.deleteTempFileSafely(tempCameraFile)
            tempCameraFile = null
            tempCameraUri = null
            Toast.makeText(
                context,
                "Error al abrir la cámara: ${e.localizedMessage ?: "Cámara no disponible"}",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun launchGallery() {
        galleryLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        // Section Header + Local privacy badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
                color = PickerTextMuted
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = PickerLocalGreen,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Local",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = PickerLocalGreen,
                    fontSize = 11.sp
                )
            }
        }

        val validPhotoUri = remember(photoUri) {
            photoUri?.trim()?.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(PickerInnerBg)
                .border(1.dp, PickerBorder, RoundedCornerShape(14.dp))
        ) {
            if (validPhotoUri != null) {
                var photoLoadFailed by remember(validPhotoUri) { mutableStateOf(false) }

                if (!photoLoadFailed) {
                    AsyncImage(
                        model = resolveCoilModel(validPhotoUri),
                        contentDescription = "Foto seleccionada",
                        contentScale = ContentScale.Crop,
                        onError = { photoLoadFailed = true },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 32.dp, start = 12.dp, end = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BrokenImage,
                            contentDescription = "Imagen no disponible",
                            tint = PickerTextMuted,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "No se pudo cargar la imagen",
                            style = MaterialTheme.typography.labelSmall,
                            color = PickerTextMuted
                        )
                    }
                }

                // Subtle bottom readability gradient/scrim via translucent pill containers
                // Top-Right Remove button (48dp touch area)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(
                            enabled = !isProcessingPhoto,
                            role = Role.Button
                        ) { onPhotoSelected(null) }
                        .semantics { contentDescription = "Quitar foto" }
                        .testTag("${prefixTag}_remove_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.72f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Bottom-Left current/preview badge
                Surface(
                    color = Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 10.dp, bottom = 10.dp)
                ) {
                    Text(
                        text = activeBadgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = PickerTextPrimary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }

                // Bottom-Right Camera & Gallery pill buttons
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 10.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AmoledPhotoActionPill(
                        label = if (isProcessingPhoto) "..." else "Cámara",
                        icon = Icons.Default.PhotoCamera,
                        containerColor = Color.Black.copy(alpha = 0.78f),
                        borderColor = Color.White.copy(alpha = 0.18f),
                        enabled = !isProcessingPhoto,
                        onClick = { launchCamera() },
                        testTag = "${prefixTag}_camera_button"
                    )
                    AmoledPhotoActionPill(
                        label = "Galería",
                        icon = Icons.Default.AddPhotoAlternate,
                        containerColor = Color.Black.copy(alpha = 0.78f),
                        borderColor = Color.White.copy(alpha = 0.18f),
                        enabled = !isProcessingPhoto,
                        onClick = { launchGallery() },
                        testTag = "${prefixTag}_gallery_button"
                    )
                }
            } else {
                // Empty state: centered icon + label above bottom-right pills
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 46.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AddAPhoto,
                        contentDescription = null,
                        tint = PickerAmber,
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Sin foto asignada",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = PickerTextPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Usa Cámara o Galería para añadir una",
                        style = MaterialTheme.typography.labelSmall,
                        color = PickerTextMuted,
                        fontSize = 11.sp
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 10.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AmoledPhotoActionPill(
                        label = if (isProcessingPhoto) "Guardando..." else "Cámara",
                        icon = Icons.Default.PhotoCamera,
                        containerColor = PickerCardBg,
                        borderColor = PickerBorder,
                        enabled = !isProcessingPhoto,
                        onClick = { launchCamera() },
                        testTag = "${prefixTag}_camera_button"
                    )
                    AmoledPhotoActionPill(
                        label = "Galería",
                        icon = Icons.Default.AddPhotoAlternate,
                        containerColor = PickerCardBg,
                        borderColor = PickerBorder,
                        enabled = !isProcessingPhoto,
                        onClick = { launchGallery() },
                        testTag = "${prefixTag}_gallery_button"
                    )
                }
            }

            if (isProcessingPhoto) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = PickerAmber,
                        modifier = Modifier.size(28.dp),
                        strokeWidth = 2.5.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun AmoledPhotoActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    borderColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 36.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PickerAmber,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = PickerTextPrimary,
                fontSize = 12.sp
            )
        }
    }
}
