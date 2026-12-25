package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.repository.ImageOcclusionRepository
import com.example.domain.model.OcclusionBox
import com.example.domain.model.OcclusionDeck
import com.example.ui.components.BidiText
import com.example.ui.theme.LocalStudyColors
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private sealed interface OcclusionMode {
    data object Gallery : OcclusionMode
    data class Editor(val deckId: String?, val title: String, val imagePath: String, val boxes: List<OcclusionBox>) : OcclusionMode
    data class Study(val deck: OcclusionDeck) : OcclusionMode
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImageOcclusionScreen(
    onBack: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember(context) { ImageOcclusionRepository(context.applicationContext) }

    var decks by remember { mutableStateOf<List<OcclusionDeck>>(emptyList()) }
    var mode by remember { mutableStateOf<OcclusionMode>(OcclusionMode.Gallery) }
    var deleteCandidate by remember { mutableStateOf<OcclusionDeck?>(null) }

    LaunchedEffect(Unit) {
        decks = repo.loadDecks()
    }

    BackHandler {
        when (mode) {
            OcclusionMode.Gallery -> onBack()
            else -> mode = OcclusionMode.Gallery
        }
    }

    // Zero-permission Android Photo Picker (Play Policy compliant!)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = repo.copyPickedImageToLocal(uri)
                res.onSuccess { path ->
                    mode = OcclusionMode.Editor(
                        deckId = null,
                        title = "مخطط جديد",
                        imagePath = path,
                        boxes = emptyList()
                    )
                }.onFailure { err ->
                    onMessage(err.localizedMessage ?: "تعذر تحميل الصورة المختارة.")
                }
            }
        }
    }

    when (val current = mode) {
        OcclusionMode.Gallery -> {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = { Text("تغطية الصور (Image Occlusion)") },
                        navigationIcon = {
                            IconButton(onClick = onBack, modifier = Modifier.testTag("occlusion_back_button")) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                            }
                        }
                    )
                }
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "اخفِ أجزاء من المخططات والخرائط لاختبار نفسك",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = "اختر صورة من جهازك عبر منتقي الصور الآمن دون الحاجة لأي صلاحيات تخزين، ثم ارسم مربعات الإخفاء فوق التسميات.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("occlusion_pick_image_button")
                                    ) {
                                        Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("إضافة صورة مخطط")
                                    }
                                }
                            }
                        }

                        if (decks.isEmpty()) {
                            item {
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(28.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Image,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(44.dp)
                                        )
                                        Text(
                                            text = "لا توجد مخططات محفوظة بعد",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "مثالي لتعلم التشريح، الجغرافيا، المعادلات الهندسية، والمخططات العلمية.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        } else {
                            items(decks, key = { it.id }) { deck ->
                                Surface(
                                    onClick = { mode = OcclusionMode.Study(deck) },
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        AsyncImage(
                                            model = File(deck.imagePath),
                                            contentDescription = deck.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(68.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                        )
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                            BidiText(
                                                text = deck.title,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${deck.boxes.size} منطقة إخفاء",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = {
                                            mode = OcclusionMode.Editor(
                                                deckId = deck.id,
                                                title = deck.title,
                                                imagePath = deck.imagePath,
                                                boxes = deck.boxes
                                            )
                                        }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "تعديل المربعات")
                                        }
                                        IconButton(onClick = { deleteCandidate = deck }) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "حذف المخطط",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(20.dp)) }
                    }
                }
            }
        }

        is OcclusionMode.Editor -> {
            OcclusionEditorContent(
                initialTitle = current.title,
                imagePath = current.imagePath,
                initialBoxes = current.boxes,
                onCancel = {
                    if (current.deckId == null) {
                        runCatching { File(current.imagePath).delete() }
                    }
                    mode = OcclusionMode.Gallery
                },
                onSave = { title, boxes ->
                    scope.launch {
                        val deck = OcclusionDeck(
                            id = current.deckId ?: UUID.randomUUID().toString(),
                            title = title.trim().ifEmpty { "مخطط تعليمي" },
                            imagePath = current.imagePath,
                            boxes = boxes,
                            createdAt = System.currentTimeMillis()
                        )
                        decks = repo.saveDeck(deck)
                        onMessage("تم حفظ مخطط التغطية (${boxes.size} مربع) محلياً.")
                        mode = OcclusionMode.Study(deck)
                    }
                }
            )
        }

        is OcclusionMode.Study -> {
            OcclusionStudyContent(
                deck = current.deck,
                onBack = { mode = OcclusionMode.Gallery },
                onEdit = {
                    mode = OcclusionMode.Editor(
                        deckId = current.deck.id,
                        title = current.deck.title,
                        imagePath = current.deck.imagePath,
                        boxes = current.deck.boxes
                    )
                }
            )
        }
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("حذف المخطط؟") },
            text = { Text("سيتم حذف «${target.title}» ومربعات التغطية المرتبطة به من التطبيق.") },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("إلغاء") }
            },
            confirmButton = {
                Button(onClick = {
                    val id = target.id
                    deleteCandidate = null
                    scope.launch {
                        decks = repo.deleteDeck(id)
                        onMessage("تم حذف المخطط.")
                    }
                }) { Text("حذف") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OcclusionEditorContent(
    initialTitle: String,
    imagePath: String,
    initialBoxes: List<OcclusionBox>,
    onCancel: () -> Unit,
    onSave: (String, List<OcclusionBox>) -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    var title by remember { mutableStateOf(initialTitle) }
    var boxes by remember { mutableStateOf(initialBoxes) }
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragCurrent by remember { mutableStateOf<Offset?>(null) }
    var pendingBox by remember { mutableStateOf<OcclusionBox?>(null) }
    var pendingLabel by remember { mutableStateOf("") }

    val aspect = remember(imagePath) { readImageAspectRatio(imagePath) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("رسم مربعات التغطية") },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "إلغاء")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { if (boxes.isNotEmpty()) boxes = boxes.dropLast(1) },
                        enabled = boxes.isNotEmpty()
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "تراجع عن آخر مربع")
                    }
                    IconButton(
                        onClick = { onSave(title, boxes) },
                        enabled = boxes.isNotEmpty(),
                        modifier = Modifier.testTag("occlusion_save_button")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = "حفظ المخطط")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("عنوان المخطط") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
            )
            Text(
                text = "اسحب بإصبعك فوق الصورة لرسم مربع إخفاء جديد (${boxes.size} مربعات)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .aspectRatio(aspect, matchHeightConstraintsFirst = false)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        dragStart = start
                                        dragCurrent = start
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        dragCurrent = Offset(
                                            change.position.x.coerceIn(0f, size.width.toFloat()),
                                            change.position.y.coerceIn(0f, size.height.toFloat())
                                        )
                                    },
                                    onDragEnd = {
                                        val s = dragStart
                                        val e = dragCurrent
                                        if (s != null && e != null && size.width > 0 && size.height > 0) {
                                            val wNorm = abs(e.x - s.x) / size.width.toFloat()
                                            val hNorm = abs(e.y - s.y) / size.height.toFloat()
                                            if (wNorm >= 0.04f && hNorm >= 0.03f) {
                                                pendingBox = OcclusionBox(
                                                    id = UUID.randomUUID().toString(),
                                                    left = (min(s.x, e.x) / size.width.toFloat()).coerceIn(0f, 1f),
                                                    top = (min(s.y, e.y) / size.height.toFloat()).coerceIn(0f, 1f),
                                                    right = (max(s.x, e.x) / size.width.toFloat()).coerceIn(0f, 1f),
                                                    bottom = (max(s.y, e.y) / size.height.toFloat()).coerceIn(0f, 1f)
                                                )
                                                pendingLabel = ""
                                            }
                                        }
                                        dragStart = null
                                        dragCurrent = null
                                    },
                                    onDragCancel = {
                                        dragStart = null
                                        dragCurrent = null
                                    }
                                )
                            }
                    ) {
                        AsyncImage(
                            model = File(imagePath),
                            contentDescription = title,
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            boxes.forEach { box ->
                                val x = box.left * size.width
                                val y = box.top * size.height
                                val w = box.width * size.width
                                val h = box.height * size.height
                                drawRect(
                                    color = primaryColor.copy(alpha = 0.55f),
                                    topLeft = Offset(x, y),
                                    size = Size(w, h)
                                )
                                drawRect(
                                    color = primaryColor,
                                    topLeft = Offset(x, y),
                                    size = Size(w, h),
                                    style = Stroke(width = 3f)
                                )
                            }
                            val s = dragStart
                            val e = dragCurrent
                            if (s != null && e != null) {
                                val x = min(s.x, e.x)
                                val y = min(s.y, e.y)
                                val w = abs(e.x - s.x)
                                val h = abs(e.y - s.y)
                                drawRect(
                                    color = primaryColor.copy(alpha = 0.35f),
                                    topLeft = Offset(x, y),
                                    size = Size(w, h)
                                )
                                drawRect(
                                    color = primaryColor,
                                    topLeft = Offset(x, y),
                                    size = Size(w, h),
                                    style = Stroke(width = 4f)
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { boxes = emptyList() },
                    enabled = boxes.isNotEmpty(),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("مسح الكل")
                }
                Button(
                    onClick = { onSave(title, boxes) },
                    enabled = boxes.isNotEmpty(),
                    modifier = Modifier.weight(1.4f).height(48.dp)
                ) {
                    Text("حفظ وبدء الدراسة")
                }
            }
        }
    }

    pendingBox?.let { newBox ->
        AlertDialog(
            onDismissRequest = { pendingBox = null },
            title = { Text("تسمية المربع (اختياري)") },
            text = {
                OutlinedTextField(
                    value = pendingLabel,
                    onValueChange = { pendingLabel = it },
                    label = { Text("مثال: البطين الأيسر") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            dismissButton = {
                TextButton(onClick = {
                    boxes = boxes + newBox
                    pendingBox = null
                }) { Text("تخطي") }
            },
            confirmButton = {
                Button(onClick = {
                    boxes = boxes + newBox.copy(label = pendingLabel.trim())
                    pendingBox = null
                }) { Text("إضافة") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OcclusionStudyContent(
    deck: OcclusionDeck,
    onBack: () -> Unit,
    onEdit: () -> Unit
) {
    val studyColors = LocalStudyColors.current
    var revealedIds by remember(deck.id) { mutableStateOf<Set<String>>(emptySet()) }
    var targetBoxId by remember(deck.id) { mutableStateOf<String?>(null) }
    val aspect = remember(deck.imagePath) { readImageAspectRatio(deck.imagePath) }

    val activeLabel = remember(targetBoxId, revealedIds, deck.boxes) {
        val chosen = deck.boxes.firstOrNull { it.id == targetBoxId && it.id in revealedIds }
            ?: deck.boxes.lastOrNull { it.id in revealedIds && it.label.isNotBlank() }
        chosen?.label.orEmpty()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        BidiText(
                            text = deck.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                        Text(
                            text = "تم الكشف عن ${revealedIds.size} من ${deck.boxes.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "رجوع")
                    }
                },
                actions = {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = "تعديل")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "اضغط على أي مربع مخفي لكشف الإجابة تحته",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .aspectRatio(aspect, matchHeightConstraintsFirst = false)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        val containerW = constraints.maxWidth.toFloat()
                        val containerH = constraints.maxHeight.toFloat()
                        AsyncImage(
                            model = File(deck.imagePath),
                            contentDescription = deck.title,
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                        deck.boxes.forEachIndexed { idx, box ->
                            val isRevealed = box.id in revealedIds
                            val isTarget = box.id == targetBoxId
                            val leftPx = (box.left * containerW).roundToInt()
                            val topPx = (box.top * containerH).roundToInt()
                            val boxWDp = with(androidx.compose.ui.platform.LocalDensity.current) { (box.width * containerW).toDp() }
                            val boxHDp = with(androidx.compose.ui.platform.LocalDensity.current) { (box.height * containerH).toDp() }

                            Box(
                                modifier = Modifier
                                    .offset { IntOffset(leftPx, topPx) }
                                    .size(boxWDp.coerceAtLeast(24.dp), boxHDp.coerceAtLeast(24.dp))
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(
                                        when {
                                            isRevealed -> Color.Transparent
                                            isTarget -> studyColors.reviewContent
                                            else -> MaterialTheme.colorScheme.primary
                                        }
                                    )
                                    .clickable {
                                        revealedIds = if (isRevealed) revealedIds - box.id else revealedIds + box.id
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (!isRevealed) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.22f)
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (activeLabel.isNotBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = studyColors.knownContainer,
                    modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
                ) {
                    BidiText(
                        text = "التسمية: $activeLabel",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = studyColors.knownContent,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        targetBoxId = null
                        revealedIds = emptySet()
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Outlined.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("إخفاء", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        targetBoxId = null
                        revealedIds = deck.boxes.map { it.id }.toSet()
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("كشف الكل", maxLines = 1)
                }
                Button(
                    onClick = {
                        if (deck.boxes.isNotEmpty()) {
                            val randomBox = deck.boxes.random()
                            targetBoxId = randomBox.id
                            revealedIds = deck.boxes.map { it.id }.filterNot { it == randomBox.id }.toSet()
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.weight(1.2f).height(48.dp).testTag("occlusion_random_quiz_button")
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("اختبرني", maxLines = 1)
                }
            }
        }
    }
}

private fun readImageAspectRatio(path: String): Float {
    return runCatching {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, opts)
        if (opts.outWidth > 0 && opts.outHeight > 0) {
            (opts.outWidth.toFloat() / opts.outHeight.toFloat()).coerceIn(0.5f, 2.2f)
        } else 1.33f
    }.getOrDefault(1.33f)
}
