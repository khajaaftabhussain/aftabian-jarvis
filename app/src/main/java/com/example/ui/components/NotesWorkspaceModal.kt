package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.model.NoteItem
import com.example.data.model.NoteKind
import com.example.ui.theme.PrismThemeTokens
import com.example.ui.theme.ToolTeal
import com.example.ui.theme.ToolTealSoft
import com.example.ui.theme.luxuryGlassPanel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

@Composable
fun NotesWorkspaceModal(
    notes: List<NoteItem>,
    onDismiss: () -> Unit,
    onCreateNote: (NoteKind, String, String) -> Unit,
    onUpdateNote: (String, NoteKind, String, String) -> Unit,
    onToggleCompleted: (NoteItem) -> Unit,
    onTogglePinned: (NoteItem) -> Unit,
    onDeleteNote: (String) -> Unit,
    onClearCompleted: () -> Unit
) {
    val colors = PrismThemeTokens.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val photosDir = remember(context) {
        File(context.filesDir, "saved_notes_photos").apply { mkdirs() }
    }
    var savedPhotos by remember {
        mutableStateOf(
            photosDir.listFiles()
                ?.filter { it.isFile }
                ?.sortedByDescending { it.lastModified() }
                .orEmpty()
        )
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val created = withContext(Dispatchers.IO) {
                    runCatching {
                        val dest = File(photosDir, "note_${UUID.randomUUID()}.jpg")
                        context.contentResolver.openInputStream(uri)?.use { src ->
                            dest.outputStream().use { dst -> src.copyTo(dst) }
                        }
                        dest
                    }.getOrNull()
                }
                if (created != null && created.exists() && created.length() > 0L) {
                    savedPhotos = photosDir.listFiles()
                        ?.filter { it.isFile }
                        ?.sortedByDescending { it.lastModified() }
                        .orEmpty()
                }
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .luxuryGlassPanel(
                    shape = RoundedCornerShape(26.dp),
                    borderColor = ToolTeal.copy(alpha = 0.5f),
                    backgroundColor = colors.surface.copy(alpha = 0.96f)
                )
                .padding(top = 14.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(ToolTealSoft)
                        .border(1.dp, ToolTeal.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = null,
                        tint = ToolTeal,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = "Notes & Photos",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = "Synced with your Calendar & voice commands",
                        style = MaterialTheme.typography.labelSmall.copy(color = colors.textMuted)
                    )
                }
                IconButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.testTag("notes_add_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddPhotoAlternate,
                        contentDescription = "Attach saved photo",
                        tint = ToolTeal
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Close notes workspace",
                        tint = colors.textMuted
                    )
                }
            }

            // Saved Photos strip
            if (savedPhotos.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(savedPhotos, key = { it.absolutePath }) { file ->
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, ToolTeal.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        ) {
                            AsyncImage(
                                model = file,
                                contentDescription = "Saved note photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(2.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xBB0D061F))
                                    .clickable {
                                        file.delete()
                                        savedPhotos = savedPhotos.filterNot { it.absolutePath == file.absolutePath }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Remove photo",
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }
                }
            }

            NotesTabPanel(
                notes = notes,
                onCreateNote = onCreateNote,
                onUpdateNote = onUpdateNote,
                onToggleCompleted = onToggleCompleted,
                onTogglePinned = onTogglePinned,
                onDeleteNote = onDeleteNote,
                onClearCompleted = onClearCompleted,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
