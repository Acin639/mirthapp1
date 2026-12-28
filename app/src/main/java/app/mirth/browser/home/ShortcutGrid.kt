package app.mirth.browser.home

import app.mirth.browser.R
import app.mirth.browser.util.str
import app.mirth.browser.browser.BrowserViewModel
import app.mirth.browser.data.models.Settings
import app.mirth.browser.data.models.Shortcut
import app.mirth.browser.data.models.ShortcutStyle
import app.mirth.browser.ui.animation.rememberHaptics
import app.mirth.browser.ui.animation.spatialSpring
import app.mirth.browser.ui.components.ShortcutColors
import app.mirth.browser.ui.components.SiteIcon
import app.mirth.browser.ui.shapes.MorphShape
import app.mirth.browser.ui.shapes.MirthPolygons
import app.mirth.browser.ui.shapes.rememberMorph
import app.mirth.browser.util.UrlUtils
import app.mirth.browser.ui.theme.Dimens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.verticalScroll
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import java.util.UUID

private const val SWAP_COOLDOWN_MS = 140L

private data class ShortcutApp(
    val key: String,
    val name: String,
    val url: String,
    val iconKey: String
)

private val shortcutApps = listOf(
    ShortcutApp("google", "Google", "https://www.google.com", "google"),
    ShortcutApp("duckduckgo", "DuckDuckGo", "https://duckduckgo.com", "search"),
    ShortcutApp("bing", "Bing", "https://www.bing.com", "search"),
    ShortcutApp("startpage", "Startpage", "https://www.startpage.com", "search"),
    ShortcutApp("brave", "Brave Search", "https://search.brave.com", "search"),
    ShortcutApp("ecosia", "Ecosia", "https://www.ecosia.org", "search"),
    ShortcutApp("searxng", "SearXNG", "https://searx.be", "search"),
    ShortcutApp("github", "GitHub", "https://github.com", "github"),
    ShortcutApp("stackoverflow", "Stack Overflow", "https://stackoverflow.com", "code"),
    ShortcutApp("youtube", "YouTube", "https://www.youtube.com", "youtube"),
    ShortcutApp("gmail", "Gmail", "https://mail.google.com", "gmail"),
    ShortcutApp("maps", "Maps", "https://www.google.com/maps", "maps")
)

@Composable
fun ShortcutGrid(
    shortcuts: List<Shortcut>,
    style: ShortcutStyle,
    columns: Int,
    tileSize: Dp,
    onOpen: (Shortcut) -> Unit,
    onEdit: (Shortcut) -> Unit,
    onRemove: (Shortcut) -> Unit,
    onReorder: (List<Shortcut>) -> Unit,
    onAdd: () -> Unit,
    onHide: () -> Unit,
    vm: BrowserViewModel,
    settings: Settings,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()

    val bounds = remember {
        mutableStateMapOf<String, Rect>()
    }

    var draggingId by remember {
        mutableStateOf<String?>(null)
    }

    var pointerRoot by remember {
        mutableStateOf(Offset.Zero)
    }

    var grab by remember {
        mutableStateOf(Offset.Zero)
    }

    var menuFor by remember {
        mutableStateOf<String?>(null)
    }

    var order by remember {
        mutableStateOf(shortcuts)
    }

    var lastSwap by remember {
        mutableLongStateOf(0L)
    }

    LaunchedEffect(shortcuts) {
        if (draggingId == null) {
            order = shortcuts
        }
    }

    val cells: List<Shortcut?> = order + listOf(null)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        cells.chunked(columns.coerceAtLeast(1)).forEach { row ->

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {

                row.forEach { item ->

                    Box(
                        modifier = if (order.isEmpty()) {
                            Modifier.fillMaxWidth()
                        } else {
                            Modifier.weight(1f)
                        },
                        contentAlignment = Alignment.TopCenter
                    ) {

                        if (item == null) {

                            AddTile(
                                tileSize = tileSize,
                                onClick = onAdd,
                                onHide = onHide,
                                vm = vm,
                                settings = settings
                            )

                        } else {

                            val index = order.indexOfFirst {
                                it.id == item.id
                            }

                            val isDragging = draggingId == item.id

                            Box(
                                Modifier
                                    .onGloballyPositioned { coordinates ->
                                        bounds[item.id] = Rect(
                                            coordinates.positionInRoot(),
                                            androidx.compose.ui.geometry.Size(
                                                coordinates.size.width.toFloat(),
                                                coordinates.size.height.toFloat()
                                            )
                                        )
                                    }
                                    .pointerInput(item.id) {

                                        var total = Offset.Zero

                                        detectDragGesturesAfterLongPress(

                                            onDragStart = { local ->
                                                haptics.longPress()

                                                draggingId = item.id
                                                grab = local
                                                total = Offset.Zero

                                                pointerRoot =
                                                    (bounds[item.id]?.topLeft ?: Offset.Zero) + local
                                            },

                                            onDrag = { change, amount ->

                                                change.consume()

                                                total += amount

                                                pointerRoot =
                                                    (bounds[item.id]?.topLeft ?: Offset.Zero) +
                                                        change.position

                                                val now = System.currentTimeMillis()

                                                if (now - lastSwap < SWAP_COOLDOWN_MS) {
                                                    return@detectDragGesturesAfterLongPress
                                                }

                                                val from = order.indexOfFirst {
                                                    it.id == item.id
                                                }

                                                val target = bounds.entries.firstOrNull {
                                                        (id, rect) ->
                                                    id != item.id &&
                                                        rect.contains(pointerRoot)
                                                }?.key

                                                val to = order.indexOfFirst {
                                                    it.id == target
                                                }

                                                if (from >= 0 && to >= 0) {

                                                    haptics.tick()

                                                    order = order.toMutableList().also {
                                                        it.add(to, it.removeAt(from))
                                                    }

                                                    lastSwap = now
                                                }
                                            },

                                            onDragEnd = {
                                                if (total.getDistance() < viewConfiguration.touchSlop) {
                                                    menuFor = item.id
                                                }

                                                draggingId = null

                                                if (order.map { it.id } != shortcuts.map { it.id }) {
                                                    onReorder(order)
                                                }
                                            },

                                            onDragCancel = {
                                                if (total.getDistance() < viewConfiguration.touchSlop) {
                                                    menuFor = item.id
                                                }

                                                draggingId = null

                                                if (order.map { it.id } != shortcuts.map { it.id }) {
                                                    onReorder(order)
                                                }
                                            }
                                        )
                                    }
                            ) {

                                ShortcutTile(
                                    shortcut = item,
                                    index = index,
                                    style = style,
                                    tileSize = tileSize,
                                    lifted = isDragging,
                                    translation = {
                                        if (isDragging) {
                                            pointerRoot - grab -
                                                (bounds[item.id]?.topLeft ?: pointerRoot - grab)
                                        } else {
                                            Offset.Zero
                                        }
                                    },
                                    onClick = {
                                        if (draggingId != item.id) {
                                            onOpen(item)
                                        }
                                    }
                                )

                                DropdownMenu(
                                    expanded = menuFor == item.id,
                                    onDismissRequest = {
                                        menuFor = null
                                    }
                                ) {

                                    DropdownMenuItem(
                                        text = {
                                            Text(str(R.string.edit))
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Edit, null)
                                        },
                                        onClick = {
                                            menuFor = null
                                            onEdit(item)
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Text(str(R.string.remove_2))
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.Delete, null)
                                        },
                                        onClick = {
                                            menuFor = null
                                            onRemove(item)
                                        }
                                    )

                                    HideItem {
                                        menuFor = null
                                        onHide()
                                    }
                                }
                            }
                        }
                    }
                }

                repeat(columns.coerceAtLeast(1) - row.size) {
                    Box(Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ShortcutTile(
    shortcut: Shortcut,
    index: Int,
    style: ShortcutStyle,
    tileSize: Dp,
    lifted: Boolean,
    translation: () -> Offset,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme

    val polygon = MirthPolygons.forShortcut(
        style,
        shortcut.shape.takeIf {
            style == ShortcutStyle.MIXED
        } ?: index
    )

    val morph = rememberMorph(
        polygon,
        MirthPolygons.all.last()
    )

    val source = remember {
        MutableInteractionSource()
    }

    val pressed by source.collectIsPressedAsState()

    val morphProgress by animateFloatAsState(
        if (pressed || lifted) 1f else 0f,
        spatialSpring(),
        label = "morph"
    )

    val scale by animateFloatAsState(
        if (lifted) 1.14f else if (pressed) 0.94f else 1f,
        spatialSpring(),
        label = "scale"
    )

    val container = ShortcutColors.container(
        shortcut.color,
        scheme
    )

    val content = ShortcutColors.content(
        shortcut.color,
        scheme
    )

    val shape = remember(morph, morphProgress) {
        MorphShape(morph, morphProgress)
    }

    val host = UrlUtils.displayHost(shortcut.url)

    Column(
        Modifier
            .widthIn(max = tileSize + 20.dp)
            .graphicsLayer {
                val t = translation()

                translationX = t.x
                translationY = t.y

                scaleX = scale
                scaleY = scale

                shadowElevation = if (lifted) 24f else 0f
            }
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClickLabel = str(R.string.open_2, shortcut.title),
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Box(
            Modifier
                .size(tileSize)
                .clip(shape)
                .background(container),
            contentAlignment = Alignment.Center
        ) {

            val icon = shortcut.icon

            when (icon) {

                "google" -> Icon(
                    Icons.Rounded.Language,
                    null,
                    Modifier.size(tileSize * 0.44f),
                    tint = content
                )

                "search" -> Icon(
                    Icons.Rounded.Search,
                    null,
                    Modifier.size(tileSize * 0.44f),
                    tint = content
                )

                "auto" -> SiteIcon(
                    host = host,
                    size = tileSize * 0.62f,
                    fetch = true,
                    background = Color.Transparent
                )

                else -> SiteIcon(
                    host = host,
                    size = tileSize * 0.62f,
                    fetch = true,
                    background = Color.Transparent
                )
            }
        }

        Text(
            shortcut.title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@Composable
private fun HideItem(
    onClick: () -> Unit
) {
    DropdownMenuItem(
        text = {
            Text(str(R.string.hide_shortcuts))
        },
        leadingIcon = {
            Icon(Icons.Rounded.VisibilityOff, null)
        },
        onClick = onClick
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AddTile(
    tileSize: Dp,
    onClick: () -> Unit,
    onHide: () -> Unit,
    vm: BrowserViewModel,
    settings: Settings
) {
    var bottomSheet by remember {
        mutableStateOf(false)
    }

    var selectedApp by remember {
        mutableStateOf<String?>(null)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        Box(
            Modifier
                .size(tileSize)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .combinedClickable(
                    role = Role.Button,
                    onClickLabel = str(R.string.add_shortcut),
                    onClick = onClick,
                    onLongClickLabel = str(R.string.shortcut_options),
                    onLongClick = {
                        bottomSheet = true
                    }
                ),
            contentAlignment = Alignment.Center
        ) {

            Icon(
                Icons.Rounded.Add,
                contentDescription = str(R.string.add_shortcut),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Text(
            str(R.string.add),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
    }

    if (bottomSheet) {

        ModalBottomSheet(
            onDismissRequest = {
                bottomSheet = false
                selectedApp = null
            },
            sheetState = rememberModalBottomSheetState(
                skipPartiallyExpanded = true
            )
        ) {

            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = Dimens.gutterLarge,
                        vertical = 8.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                Text(
                    str(R.string.add_apps),
                    style = MaterialTheme.typography.titleLarge
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    shortcutApps.forEach { app ->

                        val selected = selectedApp == app.key

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {

                            Box(
                                Modifier
                                    .size(Dimens.shortcutSize)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        }
                                    )
                                    .border(
                                        width = if (selected) 2.dp else 0.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        selectedApp = app.key
                                    }
                                    .semantics {
                                        contentDescription = app.name
                                    },
                                contentAlignment = Alignment.Center
                            ) {

                                when (app.iconKey) {

                                    "google" -> Icon(
                                        Icons.Rounded.Language,
                                        null,
                                        Modifier.size(24.dp)
                                    )

                                    else -> Icon(
                                        Icons.Rounded.Search,
                                        null,
                                        Modifier.size(24.dp)
                                    )
                                }
                            }

                            Text(
                                app.name,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    TextButton(
                        onClick = {
                            bottomSheet = false
                            selectedApp = null
                        }
                    ) {
                        Text(str(R.string.cancel))
                    }

                    Button(
                        onClick = {

                            val app = shortcutApps.firstOrNull {
                                it.key == selectedApp
                            } ?: return@Button

                            val newShortcut = Shortcut(
                                id = UUID.randomUUID().toString(),
                                title = app.name,
                                url = app.url,
                                icon = app.iconKey,
                                color = 0,
                                shape = 0
                            )

                            vm.launchSettings { current ->
                                current.copy(
                                    shortcuts = current.shortcuts + newShortcut
                                )
                            }

                            bottomSheet = false
                            selectedApp = null
                        },
                        enabled = selectedApp != null
                    ) {
                        Text(str(R.string.add))
                    }
                }
            }
        }
    }
}