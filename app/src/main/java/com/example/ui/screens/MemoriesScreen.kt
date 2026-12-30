package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ThumbDown
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.MemoryCategory
import com.example.data.model.MemoryItem
import com.example.ui.components.CompanionTopBar
import com.example.ui.components.GlassCard
import com.example.ui.components.GlowIconBadge
import com.example.ui.components.NeonWaveBackdrop
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.CoralRed
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.GlassBorderStrong
import com.example.ui.theme.GlassFillStrong
import com.example.ui.theme.HindSiliguri
import com.example.ui.theme.MintCare
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RoseBlush
import com.example.ui.theme.SoftMagenta
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary
import com.example.voice.VoiceEngine
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun MemoriesScreen(
    memories: List<MemoryItem>,
    voiceEngine: VoiceEngine,
    onBack: () -> Unit,
    onSaveMemory: (existingId: String?, category: MemoryCategory, key: String, value: String) -> Unit,
    onDeleteMemory: (String) -> Unit,
    onClearAll: () -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var expandedId by remember { mutableStateOf<String?>(null) }
    var showOverflow by remember { mutableStateOf(false) }
    var editingMemory by remember { mutableStateOf<MemoryItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceEngine.startListening(
                onFinalResult = { spoken -> searchQuery = spoken },
                onError = {}
            )
        }
    }

    BackHandler { onBack() }

    val filtered = remember(memories, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) memories
        else memories.filter {
            it.value.lowercase().contains(q) ||
                it.memoryKey.lowercase().contains(q) ||
                it.parsedCategory.label.lowercase().contains(q)
        }
    }

    val (todayItems, earlierItems) = remember(filtered) {
        val todayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        filtered.partition { item ->
            val millis = item.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
            millis >= todayStart
        }
    }

    NeonWaveBackdrop(glowColor = ElectricViolet, glowSecondary = NeonCyan) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CompanionTopBar(
                title = stringResource(R.string.memories_title),
                subtitle = "${memories.size} lasting facts",
                onBackClick = onBack,
                actions = {
                    Box {
                        IconButton(
                            onClick = { showOverflow = true },
                            modifier = Modifier.testTag("memories_more_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = stringResource(R.string.cd_more),
                                tint = TextPrimary
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflow,
                            onDismissRequest = { showOverflow = false },
                            containerColor = DeepNavy,
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.memories_add_title), color = TextPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.Add, null, tint = NeonCyan) },
                                onClick = {
                                    showOverflow = false
                                    showAddDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.settings_clear_memory), color = CoralRed) },
                                leadingIcon = { Icon(Icons.Rounded.DeleteSweep, null, tint = CoralRed) },
                                onClick = {
                                    showOverflow = false
                                    showClearConfirm = true
                                }
                            )
                        }
                    }
                }
            )

            // Rounded search bar with magnifying glass and mic icon
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(25.dp))
                        .background(GlassFillStrong)
                        .border(BorderStroke(1.dp, GlassBorderStrong), RoundedCornerShape(25.dp))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(R.string.cd_search),
                        tint = TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.memories_search_placeholder),
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextSecondary
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                            cursorBrush = SolidColor(NeonCyan),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("memories_search_input")
                        )
                    }
                    IconButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                voiceEngine.startListening(
                                    onFinalResult = { spoken -> searchQuery = spoken },
                                    onError = {}
                                )
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        modifier = Modifier.testTag("memories_search_mic_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = stringResource(R.string.cd_mic),
                            tint = NeonCyan,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard(cornerRadius = 22.dp) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                tint = SoftMagenta,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = stringResource(R.string.memories_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.memories_empty_sub),
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 600.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (todayItems.isNotEmpty()) {
                        item(key = "section_today") {
                            Text(
                                text = stringResource(R.string.memories_section_today),
                                style = MaterialTheme.typography.labelLarge,
                                color = NeonCyan,
                                modifier = Modifier.padding(start = 6.dp, top = 4.dp, bottom = 2.dp)
                            )
                        }
                        itemsIndexed(todayItems, key = { idx, item -> item.id.ifBlank { "today_$idx" } }) { _, item ->
                            MemoryFactCard(
                                item = item,
                                expanded = expandedId == item.id,
                                onToggleExpand = {
                                    expandedId = if (expandedId == item.id) null else item.id
                                },
                                onEdit = { editingMemory = item },
                                onDelete = { onDeleteMemory(item.id) }
                            )
                        }
                    }

                    if (earlierItems.isNotEmpty()) {
                        item(key = "section_earlier") {
                            Text(
                                text = stringResource(R.string.memories_section_earlier),
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary,
                                modifier = Modifier.padding(start = 6.dp, top = 12.dp, bottom = 2.dp)
                            )
                        }
                        itemsIndexed(earlierItems, key = { idx, item -> item.id.ifBlank { "earlier_$idx" } }) { _, item ->
                            MemoryFactCard(
                                item = item,
                                expanded = expandedId == item.id,
                                onToggleExpand = {
                                    expandedId = if (expandedId == item.id) null else item.id
                                },
                                onEdit = { editingMemory = item },
                                onDelete = { onDeleteMemory(item.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingMemory != null) {
        MemoryEditDialog(
            initial = editingMemory,
            onDismiss = {
                showAddDialog = false
                editingMemory = null
            },
            onSave = { category, key, value ->
                onSaveMemory(editingMemory?.id, category, key, value)
                showAddDialog = false
                editingMemory = null
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = DeepNavy,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary,
            title = { Text(stringResource(R.string.memories_clear_all_title)) },
            text = { Text(stringResource(R.string.memories_clear_all_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearAll()
                    }
                ) {
                    Text(stringResource(R.string.action_clear), color = CoralRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(stringResource(R.string.action_cancel), color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun MemoryFactCard(
    item: MemoryItem,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val (icon, color) = categoryStyle(item.parsedCategory)
    val timeLabel = remember(item.updatedAt) {
        val d = item.updatedAt?.toDate() ?: return@remember "Just now"
        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(d)
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("memory_card_${item.id}"),
        cornerRadius = 20.dp,
        onClick = onToggleExpand
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlowIconBadge(
                    icon = icon,
                    contentDescription = null,
                    accentStart = color,
                    accentEnd = ElectricViolet,
                    size = 42.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.value,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = HindSiliguri),
                        color = TextPrimary
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.parsedCategory.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = color
                        )
                        Text(
                            text = "• $timeLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextTertiary
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 8.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_memory_${item.id}")
                    ) {
                        Icon(Icons.Rounded.Edit, null, tint = NeonCyan, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.cd_edit), color = NeonCyan)
                    }
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_memory_${item.id}")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, null, tint = CoralRed, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.cd_delete), color = CoralRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoryEditDialog(
    initial: MemoryItem?,
    onDismiss: () -> Unit,
    onSave: (MemoryCategory, String, String) -> Unit
) {
    var keyText by remember { mutableStateOf(initial?.memoryKey.orEmpty()) }
    var valueText by remember { mutableStateOf(initial?.value.orEmpty()) }
    var category by remember { mutableStateOf(initial?.parsedCategory ?: MemoryCategory.LIKE) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DeepNavy,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text(
                stringResource(if (initial == null) R.string.memories_add_title else R.string.memories_edit_title)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MemoryCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricViolet.copy(alpha = 0.38f),
                                selectedLabelColor = TextPrimary,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = keyText,
                    onValueChange = { keyText = it.take(80) },
                    label = { Text("Topic key (e.g. favorite_tea)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = GlassBorderStrong,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it.take(400) },
                    label = { Text("Lasting fact") },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = GlassBorderStrong,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (valueText.isNotBlank()) {
                        onSave(category, keyText.ifBlank { category.id }, valueText)
                    }
                },
                modifier = Modifier.testTag("save_memory_dialog_button")
            ) {
                Text(stringResource(R.string.action_save), color = NeonCyan)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), color = TextSecondary)
            }
        }
    )
}

private fun categoryStyle(category: MemoryCategory): Pair<ImageVector, Color> = when (category) {
    MemoryCategory.NAME -> Icons.Rounded.Person to NeonCyan
    MemoryCategory.LIKE -> Icons.Rounded.Favorite to RoseBlush
    MemoryCategory.DISLIKE -> Icons.Rounded.ThumbDown to CoralRed
    MemoryCategory.HOBBY -> Icons.Rounded.MusicNote to SoftMagenta
    MemoryCategory.WORK -> Icons.Rounded.Work to ElectricViolet
    MemoryCategory.STUDY -> Icons.Rounded.School to NeonCyan
    MemoryCategory.DATE -> Icons.Rounded.Cake to AmberWarm
    MemoryCategory.ROUTINE -> Icons.Rounded.Schedule to MintCare
    MemoryCategory.GOAL -> Icons.Rounded.Flag to AmberWarm
    MemoryCategory.OTHER -> Icons.Rounded.Psychology to SoftMagenta
}
