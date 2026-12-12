package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.InvertColors
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush as ComposeBrush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.CustomGraffitiDesign
import com.example.model.CustomGraffitiPalette
import com.example.model.CustomGraffitiStore
import com.example.model.CustomGraffitiTemplates
import com.example.model.KrappySave
import com.example.ui.theme.AshGrey
import com.example.ui.theme.AsphaltBlack
import com.example.ui.theme.BodegaGreen
import com.example.ui.theme.BorderPixel
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.DimSlate
import com.example.ui.theme.RainCyan
import com.example.ui.theme.StreetAmber

enum class StudioTool {
    BRUSH,
    BUCKET,
    ERASER,
}

@Composable
fun CustomGraffitiStudioDialog(
    save: KrappySave,
    initialDesign: CustomGraffitiDesign? = null,
    onDismiss: () -> Unit,
    onSprayCustomTag: (CustomGraffitiDesign) -> Unit,
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        CustomGraffitiStore.init(context)
    }

    val currentDesign = initialDesign ?: CustomGraffitiTemplates.STARTER_PRESETS[0]
    var tagId by remember { mutableStateOf(currentDesign.id) }
    var tagName by remember { mutableStateOf(currentDesign.name) }
    var hasDrips by remember { mutableStateOf(currentDesign.hasDrips) }
    var aerosolMist by remember { mutableStateOf(currentDesign.aerosolMist) }
    var selectedColorIndex by remember { mutableIntStateOf(1) } // Default Acid Magenta
    var selectedTool by remember { mutableStateOf(StudioTool.BRUSH) }

    // 12x12 Grid state
    val gridPixels = remember {
        mutableStateListOf<Int>().apply {
            addAll(currentDesign.pixels)
        }
    }

    // Undo stack (store snapshots of 144 ints)
    val undoStack = remember { mutableStateListOf<List<Int>>() }

    fun pushUndo() {
        if (undoStack.size >= 16) {
            undoStack.removeAt(0)
        }
        undoStack.add(gridPixels.toList())
    }

    fun applyPixel(x: Int, y: Int) {
        if (x !in 0 until 12 || y !in 0 until 12) return
        val idx = y * 12 + x
        val targetColor = if (selectedTool == StudioTool.ERASER) 0 else selectedColorIndex
        if (gridPixels[idx] != targetColor) {
            gridPixels[idx] = targetColor
        }
    }

    fun floodFill(startX: Int, startY: Int) {
        if (startX !in 0 until 12 || startY !in 0 until 12) return
        val startIdx = startY * 12 + startX
        val oldColor = gridPixels[startIdx]
        val newColor = if (selectedTool == StudioTool.ERASER) 0 else selectedColorIndex
        if (oldColor == newColor) return

        pushUndo()
        val queue = ArrayDeque<Pair<Int, Int>>()
        queue.add(startX to startY)
        val visited = BooleanArray(144)
        visited[startIdx] = true

        while (queue.isNotEmpty()) {
            val (cx, cy) = queue.removeFirst()
            val cIdx = cy * 12 + cx
            gridPixels[cIdx] = newColor

            val neighbors = listOf(
                cx + 1 to cy,
                cx - 1 to cy,
                cx to cy + 1,
                cx to cy - 1,
            )
            for ((nx, ny) in neighbors) {
                if (nx in 0 until 12 && ny in 0 until 12) {
                    val nIdx = ny * 12 + nx
                    if (!visited[nIdx] && gridPixels[nIdx] == oldColor) {
                        visited[nIdx] = true
                        queue.add(nx to ny)
                    }
                }
            }
        }
    }

    fun buildCurrentDesign(): CustomGraffitiDesign {
        val finalId = if (tagId.startsWith(CustomGraffitiDesign.ID_PREFIX)) tagId else "custom_tag_${System.currentTimeMillis()}"
        val temp = CustomGraffitiDesign(
            id = finalId,
            name = tagName.ifBlank { "CUSTOM TAG" },
            pixels = gridPixels.toList(),
            hasDrips = hasDrips,
            aerosolMist = aerosolMist,
            cost = 25L,
            streetCredBonus = 55L,
        )
        val (prim, sec) = temp.dominantColors()
        return temp.copy(
            primaryColorHex = prim,
            secondaryColorHex = sec,
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .heightIn(max = 760.dp)
                .padding(vertical = 8.dp)
                .border(2.dp, BorderPixel, RoundedCornerShape(14.dp)),
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFF10131B),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(StreetAmber)
                                .border(1.dp, ChalkWhite, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.FormatPaint,
                                contentDescription = "Graffiti Pixel Studio",
                                tint = AsphaltBlack,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "GRAFFITI PIXEL BLACKBOOK",
                                style = MaterialTheme.typography.titleMedium,
                                color = ChalkWhite,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = "Spray-paint custom 12x12 tags on urban brick walls",
                                style = MaterialTheme.typography.labelSmall,
                                color = StreetAmber,
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("close_custom_graffiti_studio"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close Studio",
                            tint = ChalkWhite,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Quick Preset Chips
                    item(key = "starter_presets") {
                        Column {
                            Text(
                                text = "STARTER BLACKBOOK TEMPLATES:",
                                style = MaterialTheme.typography.labelSmall,
                                color = AshGrey,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CustomGraffitiTemplates.STARTER_PRESETS.forEach { preset ->
                                    val isSelected = tagId == preset.id
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) StreetAmber else Color(0xFF1E2332))
                                            .border(1.dp, if (isSelected) ChalkWhite else BorderPixel, RoundedCornerShape(8.dp))
                                            .clickable {
                                                pushUndo()
                                                tagId = preset.id
                                                tagName = preset.name
                                                hasDrips = preset.hasDrips
                                                aerosolMist = preset.aerosolMist
                                                gridPixels.clear()
                                                gridPixels.addAll(preset.pixels)
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                            .testTag("preset_chip_${preset.id}"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = preset.name,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (isSelected) AsphaltBlack else ChalkWhite,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Interactive 12x12 Grid Canvas & Realtime Brick Wall Preview Side-by-Side
                    item(key = "drawing_area") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            // Main Drawing Grid (12x12)
                            Box(
                                modifier = Modifier
                                    .weight(1.3f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(2.dp, BorderPixel, RoundedCornerShape(8.dp))
                                    .background(Color(0xFF14161F))
                                    .pointerInput(selectedTool, selectedColorIndex) {
                                        detectTapGestures { offset ->
                                            val cellSize = size.width / 12f
                                            val cx = (offset.x / cellSize).toInt().coerceIn(0, 11)
                                            val cy = (offset.y / cellSize).toInt().coerceIn(0, 11)
                                            if (selectedTool == StudioTool.BUCKET) {
                                                floodFill(cx, cy)
                                            } else {
                                                pushUndo()
                                                applyPixel(cx, cy)
                                            }
                                        }
                                    }
                                    .pointerInput(selectedTool, selectedColorIndex) {
                                        detectDragGestures(
                                            onDragStart = { offset ->
                                                if (selectedTool != StudioTool.BUCKET) {
                                                    pushUndo()
                                                    val cellSize = size.width / 12f
                                                    val cx = (offset.x / cellSize).toInt().coerceIn(0, 11)
                                                    val cy = (offset.y / cellSize).toInt().coerceIn(0, 11)
                                                    applyPixel(cx, cy)
                                                }
                                            },
                                            onDrag = { change, _ ->
                                                if (selectedTool != StudioTool.BUCKET) {
                                                    val cellSize = size.width / 12f
                                                    val cx = (change.position.x / cellSize).toInt().coerceIn(0, 11)
                                                    val cy = (change.position.y / cellSize).toInt().coerceIn(0, 11)
                                                    applyPixel(cx, cy)
                                                }
                                            },
                                        )
                                    }
                                    .testTag("pixel_art_canvas"),
                            ) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    val cellSize = size.width / 12f

                                    // Checkerboard pattern for transparent areas
                                    for (y in 0 until 12) {
                                        for (x in 0 until 12) {
                                            val isDark = (x + y) % 2 == 0
                                            drawRect(
                                                color = if (isDark) Color(0xFF1C202B) else Color(0xFF171A24),
                                                topLeft = Offset(x * cellSize, y * cellSize),
                                                size = Size(cellSize, cellSize),
                                            )
                                        }
                                    }

                                    // Painted pixels
                                    for (y in 0 until 12) {
                                        for (x in 0 until 12) {
                                            val colorIdx = gridPixels[y * 12 + x]
                                            if (colorIdx > 0) {
                                                val col = CustomGraffitiPalette.getColor(colorIdx)
                                                drawRect(
                                                    color = col,
                                                    topLeft = Offset(x * cellSize, y * cellSize),
                                                    size = Size(cellSize, cellSize),
                                                )
                                                // Chunky pixel bevel
                                                drawRect(
                                                    color = Color.White.copy(alpha = 0.22f),
                                                    topLeft = Offset(x * cellSize, y * cellSize),
                                                    size = Size(cellSize, cellSize * 0.25f),
                                                )
                                                drawRect(
                                                    color = Color.Black.copy(alpha = 0.28f),
                                                    topLeft = Offset(x * cellSize, (y + 0.75f) * cellSize),
                                                    size = Size(cellSize, cellSize * 0.25f),
                                                )
                                            }
                                        }
                                    }

                                    // Grid lines
                                    for (i in 0..12) {
                                        drawLine(
                                            color = Color(0xFF2C3246).copy(alpha = 0.6f),
                                            start = Offset(i * cellSize, 0f),
                                            end = Offset(i * cellSize, size.height),
                                            strokeWidth = 1f,
                                        )
                                        drawLine(
                                            color = Color(0xFF2C3246).copy(alpha = 0.6f),
                                            start = Offset(0f, i * cellSize),
                                            end = Offset(size.width, i * cellSize),
                                            strokeWidth = 1f,
                                        )
                                    }
                                }
                            }

                            // Live Brick Wall Mini-Preview
                            Column(
                                modifier = Modifier.weight(0.7f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "BRICK WALL PREVIEW",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StreetAmber,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(1.dp, BorderPixel, RoundedCornerShape(8.dp))
                                        .background(Color(0xFF2E1B15)), // Gritty urban brick hue
                                ) {
                                    Canvas(modifier = Modifier.matchParentSize()) {
                                        // Draw urban brick texture lines
                                        val brickH = size.height / 8f
                                        val brickW = size.width / 4f
                                        for (row in 0..8) {
                                            val y = row * brickH
                                            drawLine(Color(0xFF1A0E0A), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
                                            val shift = if (row % 2 == 0) 0f else brickW * 0.5f
                                            for (col in -1..5) {
                                                val x = col * brickW + shift
                                                drawLine(Color(0xFF1A0E0A), Offset(x, y), Offset(x, y + brickH), strokeWidth = 1.2f)
                                            }
                                        }

                                        // Wall grime vignette
                                        drawRect(
                                            brush = ComposeBrush.radialGradient(
                                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)),
                                                center = Offset(size.width * 0.5f, size.height * 0.5f),
                                                radius = size.width * 0.7f,
                                            ),
                                        )

                                        val previewPixelSize = (size.width * 0.64f) / 12f
                                        val startX = (size.width - previewPixelSize * 12f) / 2f
                                        val startY = (size.height - previewPixelSize * 12f) / 2f

                                        // Aerosol glow behind preview if enabled
                                        if (aerosolMist) {
                                            val primColor = CustomGraffitiPalette.getColor(selectedColorIndex.takeIf { it > 0 } ?: 1)
                                            drawCircle(
                                                brush = ComposeBrush.radialGradient(
                                                    listOf(primColor.copy(alpha = 0.35f), primColor.copy(alpha = 0.08f), Color.Transparent),
                                                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                                                    radius = size.width * 0.42f,
                                                ),
                                                radius = size.width * 0.42f,
                                                center = Offset(size.width * 0.5f, size.height * 0.5f),
                                            )
                                        }

                                        // Draw scaled pixels
                                        for (y in 0 until 12) {
                                            for (x in 0 until 12) {
                                                val colorIdx = gridPixels[y * 12 + x]
                                                if (colorIdx > 0) {
                                                    val col = CustomGraffitiPalette.getColor(colorIdx)
                                                    // Drop shadow on brick
                                                    drawRect(
                                                        color = Color.Black.copy(alpha = 0.45f),
                                                        topLeft = Offset(startX + x * previewPixelSize + 1.2f, startY + y * previewPixelSize + 1.2f),
                                                        size = Size(previewPixelSize, previewPixelSize),
                                                    )
                                                    drawRect(
                                                        color = col,
                                                        topLeft = Offset(startX + x * previewPixelSize, startY + y * previewPixelSize),
                                                        size = Size(previewPixelSize, previewPixelSize),
                                                    )
                                                }
                                            }
                                        }

                                        // Paint Drips running down the brick
                                        if (hasDrips) {
                                            val dripColor = CustomGraffitiPalette.getColor(selectedColorIndex.takeIf { it > 0 } ?: 2)
                                            val dripPositions = listOf(0.32f, 0.52f, 0.74f)
                                            dripPositions.forEachIndexed { i, frac ->
                                                val dx = size.width * frac
                                                val dy = startY + 12 * previewPixelSize
                                                val dlen = (i + 1) * 7f + 6f
                                                drawLine(dripColor, Offset(dx, dy), Offset(dx, dy + dlen), strokeWidth = 2f)
                                                drawCircle(dripColor, 1.8f, Offset(dx, dy + dlen))
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = tagName.uppercase(),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ChalkWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "+55 CRED • +15 MOOD",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BodegaGreen,
                                )
                            }
                        }
                    }

                    // Tool Selector & Canvas Actions
                    item(key = "tool_selector") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                // Brush Tool
                                ToolButton(
                                    icon = Icons.Default.Brush,
                                    label = "BRUSH",
                                    isSelected = selectedTool == StudioTool.BRUSH,
                                    onClick = { selectedTool = StudioTool.BRUSH },
                                    testTag = "tool_brush",
                                )
                                // Bucket / Flood Fill Tool
                                ToolButton(
                                    icon = Icons.Default.FormatColorFill,
                                    label = "FILL",
                                    isSelected = selectedTool == StudioTool.BUCKET,
                                    onClick = { selectedTool = StudioTool.BUCKET },
                                    testTag = "tool_bucket",
                                )
                                // Eraser Tool
                                ToolButton(
                                    icon = Icons.Default.InvertColors,
                                    label = "ERASER",
                                    isSelected = selectedTool == StudioTool.ERASER,
                                    onClick = { selectedTool = StudioTool.ERASER },
                                    testTag = "tool_eraser",
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                // Undo
                                ToolButton(
                                    icon = Icons.AutoMirrored.Filled.Undo,
                                    label = "UNDO",
                                    isSelected = false,
                                    enabled = undoStack.isNotEmpty(),
                                    onClick = {
                                        if (undoStack.isNotEmpty()) {
                                            val previous = undoStack.removeLast()
                                            gridPixels.clear()
                                            gridPixels.addAll(previous)
                                        }
                                    },
                                    testTag = "action_undo",
                                )
                                // Clear Grid
                                ToolButton(
                                    icon = Icons.Default.Delete,
                                    label = "CLEAR",
                                    isSelected = false,
                                    onClick = {
                                        pushUndo()
                                        gridPixels.clear()
                                        gridPixels.addAll(List(144) { 0 })
                                    },
                                    testTag = "action_clear_grid",
                                )
                            }
                        }
                    }

                    // 16-Color Aerosol Spray Palette
                    item(key = "color_palette") {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "AEROSOL SPRAY PALETTE:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AshGrey,
                                    fontWeight = FontWeight.Bold,
                                )
                                val active = CustomGraffitiPalette.COLORS[selectedColorIndex]
                                Text(
                                    text = "${active.name} (${active.hex})",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selectedColorIndex > 0) active.color else ChalkWhite,
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Grid of 16 swatches (2 rows of 8)
                            val colors = CustomGraffitiPalette.COLORS.drop(1) // Skip 0 (eraser)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                val chunked = colors.chunked(8)
                                for (row in chunked) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        for (aerosol in row) {
                                            val isSelected = selectedColorIndex == aerosol.index
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(aerosol.color)
                                                    .border(
                                                        width = if (isSelected) 3.dp else 1.5.dp,
                                                        color = if (isSelected) ChalkWhite else Color.Black.copy(alpha = 0.5f),
                                                        shape = CircleShape,
                                                    )
                                                    .clickable {
                                                        selectedColorIndex = aerosol.index
                                                        if (selectedTool == StudioTool.ERASER) {
                                                            selectedTool = StudioTool.BRUSH
                                                        }
                                                    }
                                                    .testTag("color_swatch_${aerosol.index}"),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Selected",
                                                        tint = if (aerosol.index in listOf(4, 5, 7, 11, 12)) AsphaltBlack else ChalkWhite,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Toggles & Custom Tag Name
                    item(key = "tag_settings") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = tagName,
                                onValueChange = { if (it.length <= 20) tagName = it },
                                label = { Text("GRAFFITI TAG NAME") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_tag_name"),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = StreetAmber,
                                    unfocusedBorderColor = BorderPixel,
                                    focusedLabelColor = StreetAmber,
                                    unfocusedLabelColor = AshGrey,
                                    focusedTextColor = ChalkWhite,
                                    unfocusedTextColor = ChalkWhite,
                                    cursorColor = StreetAmber,
                                ),
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = hasDrips,
                                        onCheckedChange = { hasDrips = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = AsphaltBlack,
                                            checkedTrackColor = BodegaGreen,
                                        ),
                                        modifier = Modifier.testTag("switch_drips"),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "PAINT DRIPS ON BRICK",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChalkWhite,
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = aerosolMist,
                                        onCheckedChange = { aerosolMist = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = AsphaltBlack,
                                            checkedTrackColor = RainCyan,
                                        ),
                                        modifier = Modifier.testTag("switch_mist"),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "AEROSOL GLOW",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ChalkWhite,
                                    )
                                }
                            }
                        }
                    }

                    // Action Buttons: Save to Blackbook & Spray on Brick Wall
                    item(key = "action_buttons") {
                        val design = buildCurrentDesign()
                        val isAlreadySprayed = save.sprayedGraffitiIds.contains(design.id)
                        val canAfford = save.coins >= design.cost

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Primary Spray Button
                            Button(
                                onClick = {
                                    CustomGraffitiStore.saveDesign(context, design)
                                    onSprayCustomTag(design)
                                    onDismiss()
                                },
                                enabled = canAfford && !isAlreadySprayed,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StreetAmber,
                                    disabledContainerColor = AshGrey.copy(alpha = 0.4f),
                                    contentColor = AsphaltBlack,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("btn_spray_custom_tag"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FormatPaint,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isAlreadySprayed) "ALREADY ON URBAN BRICK WALL" else "SPRAY ON BRICK WALL ($${design.cost}) • +${design.streetCredBonus} CRED",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                // Save to Blackbook without immediately spraying
                                Button(
                                    onClick = {
                                        CustomGraffitiStore.saveDesign(context, design)
                                        tagId = design.id
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF1E2332),
                                        contentColor = ChalkWhite,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .border(1.dp, BorderPixel, RoundedCornerShape(8.dp))
                                        .testTag("btn_save_blackbook"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoFixHigh,
                                        contentDescription = null,
                                        tint = RainCyan,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "SAVE TO BLACKBOOK",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isSelected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    testTag: String,
) {
    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                when {
                    !enabled -> Color(0xFF151822)
                    isSelected -> StreetAmber
                    else -> Color(0xFF1C202C)
                },
            )
            .border(
                1.dp,
                if (isSelected) ChalkWhite else BorderPixel,
                RoundedCornerShape(8.dp),
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = when {
                    !enabled -> DimSlate
                    isSelected -> AsphaltBlack
                    else -> ChalkWhite
                },
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = when {
                    !enabled -> DimSlate
                    isSelected -> AsphaltBlack
                    else -> ChalkWhite
                },
            )
        }
    }
}
