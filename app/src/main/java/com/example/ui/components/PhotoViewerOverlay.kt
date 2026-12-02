package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.NormalizedPoint
import com.example.data.PenStroke
import com.example.data.PhotoEntity
import com.example.ui.ViewerState
import com.example.ui.theme.Accent
import com.example.ui.theme.AccentSoft
import com.example.ui.theme.AccentStrong
import com.example.ui.theme.BgCard
import com.example.ui.theme.BgDeep
import com.example.ui.theme.BgSurface
import com.example.ui.theme.BorderFocus
import com.example.ui.theme.BorderSoft
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.DangerText
import com.example.ui.theme.PenSwatches
import com.example.ui.theme.TextDim
import com.example.ui.theme.TextMain
import com.example.ui.theme.TextMuted
import com.example.ui.theme.ViewerBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun PhotoViewerOverlay(
    viewerState: ViewerState,
    photos: List<PhotoEntity>,
    onClose: () -> Unit,
    onStepPhoto: (Int) -> Unit,
    onTogglePenMode: (Boolean) -> Unit,
    onSelectPenColor: (Color) -> Unit,
    onChangePenSize: (Float) -> Unit,
    onSaveDrawing: (photo: PhotoEntity, strokes: List<PenStroke>, fitWidthPx: Float, onDone: () -> Unit) -> Unit,
    onCopyNote: (String) -> Unit,
    onEditNote: (PhotoEntity) -> Unit,
    onMovePhoto: (PhotoEntity) -> Unit,
    onDeletePhoto: (PhotoEntity) -> Unit,
    onRequestConfirm: (title: String, message: String, confirmLabel: String, onConfirm: () -> Unit) -> Unit,
    onShowToast: (String) -> Unit,
) {
    val photo = photos.getOrNull(viewerState.currentIndex) ?: return

    var imageBitmap by remember(photo.imagePath) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(photo.imagePath) {
        imageBitmap = withContext(Dispatchers.IO) {
            BitmapFactory.decodeFile(photo.imagePath)?.asImageBitmap()
        }
    }

    var zoomScale by remember(photo.id) { mutableFloatStateOf(1f) }
    var panX by remember(photo.id) { mutableFloatStateOf(0f) }
    var panY by remember(photo.id) { mutableFloatStateOf(0f) }

    val committedStrokes = remember(photo.id) { mutableStateListOf<PenStroke>() }
    var activeStroke by remember(photo.id) { mutableStateOf<PenStroke?>(null) }
    var stageSize by remember { mutableStateOf(IntSize.Zero) }

    val hasUnsavedDrawing = committedStrokes.isNotEmpty() || activeStroke != null

    fun resetZoom() {
        zoomScale = 1f
        panX = 0f
        panY = 0f
    }

    fun guardUnsavedAndRun(action: () -> Unit) {
        if (viewerState.isPenMode && hasUnsavedDrawing) {
            onRequestConfirm(
                "رسم غير محفوظ",
                "لديك رسم غير محفوظ على هذه الصورة. هل تريد المتابعة وتجاهل الرسم؟",
                "متابعة",
            ) {
                committedStrokes.clear()
                activeStroke = null
                action()
            }
        } else {
            action()
        }
    }

    BackHandler {
        if (viewerState.isPenMode) {
            guardUnsavedAndRun { onTogglePenMode(false) }
        } else {
            onClose()
        }
    }

    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 48.dp.toPx() }
    val tapSlopPx = with(density) { 12.dp.toPx() }

    // Compute fitted image rectangle inside stage
    val bmp = imageBitmap
    val fitWidthPx: Float
    val fitHeightPx: Float
    if (bmp != null && stageSize.width > 0 && stageSize.height > 0) {
        val ratio = min(
            stageSize.width.toFloat() / bmp.width.toFloat(),
            stageSize.height.toFloat() / bmp.height.toFloat(),
        )
        fitWidthPx = bmp.width * ratio
        fitHeightPx = bmp.height * ratio
    } else {
        fitWidthPx = stageSize.width.toFloat().coerceAtLeast(1f)
        fitHeightPx = stageSize.height.toFloat().coerceAtLeast(1f)
    }

    fun stageToNormalized(pos: Offset): NormalizedPoint {
        val cx = stageSize.width / 2f
        val cy = stageSize.height / 2f
        val ux = (pos.x - cx - panX) / zoomScale + cx
        val uy = (pos.y - cy - panY) / zoomScale + cy
        val imgLeft = (stageSize.width - fitWidthPx) / 2f
        val imgTop = (stageSize.height - fitHeightPx) / 2f
        val nx = ((ux - imgLeft) / fitWidthPx).coerceIn(0f, 1f)
        val ny = ((uy - imgTop) / fitHeightPx).coerceIn(0f, 1f)
        return NormalizedPoint(nx, ny)
    }

    var lastTapTime by remember { mutableLongStateOf(0L) }
    var lastTapPos by remember { mutableStateOf(Offset.Zero) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ViewerBackdrop),
    ) {
        // Top viewer bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ViewerTopChip(
                    label = stringResource(R.string.close_action),
                    icon = Icons.Rounded.Close,
                    onClick = { guardUnsavedAndRun(onClose) },
                    modifier = Modifier.testTag("viewer_close_button"),
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(BgCard)
                        .border(1.dp, BorderSubtle, RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "#${viewerState.currentIndex + 1} من ${photos.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextDim,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ViewerTopChip(
                    label = stringResource(R.string.pen_action),
                    icon = Icons.Rounded.Brush,
                    active = viewerState.isPenMode,
                    onClick = {
                        if (viewerState.isPenMode) {
                            guardUnsavedAndRun { onTogglePenMode(false) }
                        } else {
                            onTogglePenMode(true)
                        }
                    },
                    modifier = Modifier.testTag("viewer_pen_button"),
                )
                if (zoomScale > 1.01f) {
                    ViewerTopChip(
                        label = stringResource(R.string.reset_zoom),
                        icon = Icons.Rounded.ZoomOutMap,
                        onClick = { resetZoom() },
                    )
                }
                ViewerTopChip(
                    label = stringResource(R.string.move_action),
                    icon = Icons.Rounded.DriveFileMove,
                    onClick = { guardUnsavedAndRun { onMovePhoto(photo) } },
                )
                ViewerTopChip(
                    label = stringResource(R.string.delete_action),
                    icon = Icons.Rounded.Delete,
                    tint = DangerText,
                    onClick = { guardUnsavedAndRun { onDeletePhoto(photo) } },
                )
            }
        }

        // Interactive Stage
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .onSizeChanged { stageSize = it }
                .pointerInput(photo.id, viewerState.isPenMode, viewerState.penColor, viewerState.penSize, fitWidthPx, fitHeightPx) {
                    awaitEachGesture {
                        val firstDown = awaitFirstDown(requireUnconsumed = false)
                        val startPos = firstDown.position
                        var moved = false
                        var isPinching = false

                        if (viewerState.isPenMode) {
                            val pt = stageToNormalized(startPos)
                            activeStroke = PenStroke(
                                points = listOf(pt),
                                color = viewerState.penColor,
                                strokeWidthDp = viewerState.penSize,
                            )
                        }

                        while (true) {
                            val event = awaitPointerEvent()
                            val activeChanges = event.changes.filter { it.pressed }

                            if (activeChanges.isEmpty()) {
                                // Gesture finished
                                if (viewerState.isPenMode) {
                                    activeStroke?.let { finished ->
                                        if (finished.points.isNotEmpty()) {
                                            committedStrokes.add(finished)
                                        }
                                    }
                                    activeStroke = null
                                } else if (!isPinching) {
                                    val endPos = event.changes.firstOrNull()?.position ?: startPos
                                    val dx = endPos.x - startPos.x
                                    if (!moved) {
                                        val now = System.currentTimeMillis()
                                        if (now - lastTapTime < 300 && hypot(endPos.x - lastTapPos.x, endPos.y - lastTapPos.y) < tapSlopPx * 2.5f) {
                                            if (zoomScale > 1.1f) {
                                                resetZoom()
                                            } else {
                                                val targetScale = 3f
                                                val ratio = targetScale / zoomScale
                                                val cx = stageSize.width / 2f
                                                val cy = stageSize.height / 2f
                                                panX = (endPos.x - cx) * (1f - ratio) + panX * ratio
                                                panY = (endPos.y - cy) * (1f - ratio) + panY * ratio
                                                zoomScale = targetScale
                                            }
                                            lastTapTime = 0L
                                        } else {
                                            lastTapTime = now
                                            lastTapPos = endPos
                                        }
                                    } else if (zoomScale <= 1.01f && abs(dx) > swipeThresholdPx) {
                                        onStepPhoto(if (dx > 0) -1 else 1)
                                    }
                                }
                                break
                            }

                            if (activeChanges.size >= 2) {
                                isPinching = true
                                // Cancel any accidental pen stroke started on first finger touch
                                if (activeStroke != null && (activeStroke?.points?.size ?: 0) <= 3) {
                                    activeStroke = null
                                }
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val centroid = event.calculateCentroid(useCurrent = true)
                                if (zoomChange != 1f || panChange != Offset.Zero) {
                                    val newScale = (zoomScale * zoomChange).coerceIn(1f, 8f)
                                    val ratio = newScale / zoomScale
                                    val cx = stageSize.width / 2f
                                    val cy = stageSize.height / 2f
                                    panX = (centroid.x - cx) * (1f - ratio) + panX * ratio + panChange.x
                                    panY = (centroid.y - cy) * (1f - ratio) + panY * ratio + panChange.y
                                    zoomScale = newScale
                                    if (zoomScale <= 1.01f) {
                                        zoomScale = 1f
                                        panX = 0f
                                        panY = 0f
                                    }
                                }
                                event.changes.forEach { it.consume() }
                            } else if (!isPinching) {
                                val change = activeChanges.first()
                                if (change.positionChanged()) {
                                    if (viewerState.isPenMode) {
                                        val pt = stageToNormalized(change.position)
                                        val cur = activeStroke
                                        activeStroke = if (cur == null) {
                                            PenStroke(
                                                points = listOf(pt),
                                                color = viewerState.penColor,
                                                strokeWidthDp = viewerState.penSize,
                                            )
                                        } else {
                                            cur.copy(points = cur.points + pt)
                                        }
                                        change.consume()
                                    } else {
                                        val pan = event.calculatePan()
                                        if (hypot(change.position.x - startPos.x, change.position.y - startPos.y) > tapSlopPx) {
                                            moved = true
                                        }
                                        if (zoomScale > 1.01f) {
                                            panX += pan.x
                                            panY += pan.y
                                            change.consume()
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoomScale
                        scaleY = zoomScale
                        translationX = panX
                        translationY = panY
                    },
            ) {
                val img = imageBitmap ?: return@Canvas
                val imgLeft = (size.width - fitWidthPx) / 2f
                val imgTop = (size.height - fitHeightPx) / 2f

                drawImage(
                    image = img,
                    dstOffset = IntOffset(imgLeft.roundToInt(), imgTop.roundToInt()),
                    dstSize = IntSize(fitWidthPx.roundToInt().coerceAtLeast(1), fitHeightPx.roundToInt().coerceAtLeast(1)),
                )

                val allStrokes = if (activeStroke != null) committedStrokes + activeStroke!! else committedStrokes
                for (stroke in allStrokes) {
                    if (stroke.points.isEmpty()) continue
                    // Keep stroke visual width consistent in fitted image space
                    val fittedStrokePx = stroke.strokeWidthDp.dp.toPx()
                    if (stroke.points.size == 1) {
                        val p = stroke.points.first()
                        drawCircle(
                            color = stroke.color,
                            radius = fittedStrokePx / 2f,
                            center = Offset(
                                x = imgLeft + p.x * fitWidthPx,
                                y = imgTop + p.y * fitHeightPx,
                            ),
                        )
                    } else {
                        val path = Path()
                        val first = stroke.points.first()
                        var prevX = imgLeft + first.x * fitWidthPx
                        var prevY = imgTop + first.y * fitHeightPx
                        path.moveTo(prevX, prevY)
                        for (i in 1 until stroke.points.size) {
                            val cur = stroke.points[i]
                            val cx = imgLeft + cur.x * fitWidthPx
                            val cy = imgTop + cur.y * fitHeightPx
                            val midX = (prevX + cx) / 2f
                            val midY = (prevY + cy) / 2f
                            path.quadraticTo(prevX, prevY, midX, midY)
                            prevX = cx
                            prevY = cy
                        }
                        path.lineTo(prevX, prevY)
                        drawPath(
                            path = path,
                            color = stroke.color,
                            style = Stroke(
                                width = fittedStrokePx,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }
                }
            }

            // Prev / Next arrow buttons
            if (viewerState.currentIndex > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 10.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(BgCard.copy(alpha = 0.78f))
                        .border(1.dp, BorderSubtle, CircleShape)
                        .clickable { guardUnsavedAndRun { onStepPhoto(-1) } },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "السابق",
                        tint = TextMain,
                    )
                }
            }

            if (viewerState.currentIndex < photos.lastIndex) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(BgCard.copy(alpha = 0.78f))
                        .border(1.dp, BorderSubtle, CircleShape)
                        .clickable { guardUnsavedAndRun { onStepPhoto(1) } },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "التالي",
                        tint = TextMain,
                    )
                }
            }
        }

        // Bottom panel: Note panel OR Pen toolbar
        if (!viewerState.isPenMode) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BgSurface)
                    .border(1.dp, BorderSubtle)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp, max = 120.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(BgDeep)
                        .border(1.dp, BorderSubtle, RoundedCornerShape(10.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                ) {
                    val hasNote = photo.note.isNotBlank()
                    Text(
                        text = if (hasNote) photo.note else "لا يوجد نص مكتوب لهذه الصورة بعد.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (hasNote) TextMain else TextMuted,
                        fontStyle = if (hasNote) FontStyle.Normal else FontStyle.Italic,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (photo.note.isNotBlank()) {
                        VaultButton(
                            label = stringResource(R.string.copy_photo_note),
                            onClick = { onCopyNote(photo.note) },
                            isCopy = true,
                            leadingIcon = Icons.Rounded.ContentCopy,
                        )
                    }
                    VaultButton(
                        label = stringResource(R.string.edit_photo_note),
                        onClick = { onEditNote(photo) },
                        isPrimary = true,
                        leadingIcon = Icons.Rounded.EditNote,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BgSurface)
                    .border(1.dp, BorderSubtle)
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                // 10 Color swatches
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PenSwatches.forEach { swatch ->
                        val isSelected = swatch == viewerState.penColor
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .scale(if (isSelected) 1.15f else 1f)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) Color.White else Color.Black.copy(alpha = 0.35f),
                                    shape = CircleShape,
                                )
                                .clickable { onSelectPenColor(swatch) },
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                // Pen size slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.pen_size_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextDim,
                    )
                    Spacer(Modifier.width(10.dp))
                    Slider(
                        value = viewerState.penSize,
                        onValueChange = onChangePenSize,
                        valueRange = 2f..30f,
                        colors = SliderDefaults.colors(
                            thumbColor = Accent,
                            activeTrackColor = AccentStrong,
                            inactiveTrackColor = BgDeep,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${viewerState.penSize.roundToInt()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextDim,
                    )
                }

                Spacer(Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VaultButton(
                        label = stringResource(R.string.clear_drawing),
                        onClick = {
                            committedStrokes.clear()
                            activeStroke = null
                            onShowToast("تم مسح الرسم")
                        },
                        modifier = Modifier.weight(1f),
                    )
                    VaultButton(
                        label = stringResource(R.string.cancel_action),
                        onClick = {
                            committedStrokes.clear()
                            activeStroke = null
                            onTogglePenMode(false)
                            onShowToast("تم إلغاء الرسم")
                        },
                        modifier = Modifier.weight(1f),
                    )
                    VaultButton(
                        label = stringResource(R.string.save_action),
                        onClick = {
                            val strokesSnapshot = committedStrokes.toList()
                            val strokeDpInPx = with(density) { 1.dp.toPx() }
                            val scaledStrokes = strokesSnapshot.map { s ->
                                s.copy(strokeWidthDp = s.strokeWidthDp * strokeDpInPx)
                            }
                            onSaveDrawing(photo, scaledStrokes, fitWidthPx) {
                                committedStrokes.clear()
                                activeStroke = null
                            }
                        },
                        isPrimary = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_drawing_button"),
                    )
                }
            }
        }
    }
}

@Composable
private fun ViewerTopChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    tint: Color = if (active) AccentStrong else TextMain,
) {
    Row(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (active) AccentSoft else BgCard)
            .border(1.dp, if (active) BorderFocus else BorderSubtle, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(15.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            fontWeight = FontWeight.Medium,
        )
    }
}
