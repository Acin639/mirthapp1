package app.mirth.browser.home

import app.mirth.browser.R
import app.mirth.browser.util.str
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.mirth.browser.browser.BrowserViewModel
import app.mirth.browser.data.models.Settings
import app.mirth.browser.data.models.Shortcut
import app.mirth.browser.data.models.ShortcutStyle
import app.mirth.browser.ui.animation.rememberHaptics
import app.mirth.browser.ui.animation.spatialSpring
import app.mirth.browser.ui.components.ShortcutColors
import app.mirth.browser.ui.components.ShortcutIcons
import app.mirth.browser.ui.components.SiteIcon
import app.mirth.browser.ui.shapes.MorphShape
import app.mirth.browser.ui.shapes.MirthPolygons
import app.mirth.browser.ui.shapes.rememberMorph
import app.mirth.browser.util.UrlUtils
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi

/**
 * Shortcut grid with long-press-to-drag reordering. Releasing a long-press without moving opens the
 * edit/remove/hide menu instead; long-pressing the add tile offers hide too. Positions are tracked in root coordinates so the dragged tile keeps
 * following the finger even while neighbouring tiles swap places under it.
 */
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
    val bounds = remember { mutableStateMapOf<String, Rect>() }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var pointerRoot by remember { mutableStateOf(Offset.Zero) }
    var grab by remember { mutableStateOf(Offset.Zero) }
    var menuFor by remember { mutableStateOf<String?>(null) }
    // Reordering happens on a local copy so it is instant; the new order is persisted once when the drag ends.
    var order by remember { mutableStateOf(shortcuts) }
    var lastSwap by remember { mutableLongStateOf(0L) }
    LaunchedEffect(shortcuts) { if (draggingId == null) order = shortcuts }

    val cells: List<Shortcut?> = order + null // trailing null is the "add" tile
    Column(modifier, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        cells.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { item ->
                    // With no shortcuts the lone add tile takes the full row so it sits in the centre.
                    Box(if (order.isEmpty()) Modifier.fillMaxWidth() else Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                        if (item == null) {
                            AddTile(tileSize, onAdd, onHide, vm, settings)
                        } else {
                            val index = order.indexOfFirst { it.id == item.id }
                            val isDragging = draggingId == item.id
                            Box(
                                Modifier
                                    .onGloballyPositioned { c -> bounds[item.id] = Rect(c.positionInRoot(), Size(c.size.width.toFloat(), c.size.height.toFloat())) }
                                    .pointerInput(item.id) {
                                        var total = Offset.Zero
                                        detectDragGesturesAfterLongPress(
                                            onDragStart = { local ->
                                                haptics.longPress()
                                                draggingId = item.id
                                                grab = local
                                                total = Offset.Zero
                                                pointerRoot = (bounds[item.id]?.topLeft ?: Offset.Zero) + local
                                            },
                                            onDrag = { change, amount ->
                                                change.consume()
                                                total += amount
                                                pointerRoot = (bounds[item.id]?.topLeft ?: Offset.Zero) + change.position
                                                val now = System.currentTimeMillis()
                                                // A short cooldown lets layout catch up with a swap before the next one is considered.
                                                if (now - lastSwap < SWAP_COOLDOWN_MS) return@detectDragGesturesAfterLongPress
                                                val from = order.indexOfFirst { it.id == item.id }
                                                val target = bounds.entries.firstOrNull { (id, r) -> id != item.id && r.contains(pointerRoot) }?.key
                                                val to = order.indexOfFirst { it.id == target }
                                                if (to >= 0 && from >= 0) {
                                                    haptics.tick()
                                                    order = order.toMutableList().also { it.add(to, it.removeAt(from)) }
                                                    lastSwap = now
                                                }
                                            },
                                            onDragEnd = {
                                                // Touch slop, not a few pixels: a finger always wobbles a little during a long press.
                                                if (total.getDistance() < viewConfiguration.touchSlop) menuFor = item.id
                                                draggingId = null
                                                if (order.map { it.id } != shortcuts.map { it.id }) onReorder(order)
                                            },
                                            onDragCancel = {
                                                // The tile's click consumes the release, so a still long press ends here, not in onDragEnd.
                                                if (total.getDistance() < viewConfiguration.touchSlop) menuFor = item.id
                                                draggingId = null
                                                if (order.map { it.id } != shortcuts.map { it.id }) onReorder(order)
                                            },
                                        )
                                    },
                            ) {
                                ShortcutTile(
                                    shortcut = item,
                                    index = index,
                                    style = style,
                                    tileSize = tileSize,
                                    lifted = isDragging,
                                    translation = {
                                        if (isDragging) pointerRoot - grab - (bounds[item.id]?.topLeft ?: pointerRoot - grab) else Offset.Zero
                                    },
                                    // A long press also ends in a click on release; it opens the menu, not the site.
                                    onClick = { if (draggingId != item.id) onOpen(item) },
                                )
                                DropdownMenu(expanded = menuFor == item.id, onDismissRequest = { menuFor = null }) {
                                    DropdownMenuItem(
                                        text = { Text(str(R.string.edit)) },
                                        leadingIcon = { Icon(Icons.Rounded.Edit, null) },
                                        onClick = { menuFor = null; onEdit(item) },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(str(R.string.remove_2)) },
                                        leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                                        onClick = { menuFor = null; onRemove(item) },
                                    )
                                    HideItem { menuFor = null; onHide() }
                                }
                            }
                        }
                    }
                }
                // Keep the last row's tiles aligned with the rows above.
                repeat(columns - row.size) { Box(Modifier.weight(1f)) }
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
    val polygon = MirthPolygons.forShortcut(style, shortcut.shape.takeIf { style == ShortcutStyle.MIXED } ?: index)
    val morph = rememberMorph(polygon, MirthPolygons.all.last())
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    // Pressing softens the silhouette towards a circle; the tile also dips slightly.
    val morphProgress by animateFloatAsState(if (pressed || lifted) 1f else 0f, spatialSpring(), label = "morph")
    val scale by animateFloatAsState(if (lifted) 1.14f else if (pressed) 0.94f else 1f, spatialSpring(), label = "scale")
    val container = ShortcutColors.container(shortcut.color, scheme)
    val content = ShortcutColors.content(shortcut.color, scheme)
    val shape = remember(morph, morphProgress) { MorphShape(morph, morphProgress) }
    val host = UrlUtils.displayHost(shortcut.url)

    Column(
        Modifier.widthIn(max = tileSize + 20.dp)
            .graphicsLayer {
                val t = translation()
                translationX = t.x
                translationY = t.y
                scaleX = scale
                scaleY = scale
                shadowElevation = if (lifted) 24f else 0f
            }
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClickLabel = str(R.string.open_2, shortcut.title), onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(tileSize).clip(shape).background(container),
            contentAlignment = Alignment.Center,
        ) {
            val glyph = ShortcutIcons.all[shortcut.icon]
            if (glyph != null) Icon(glyph, null, Modifier.size(tileSize * 0.44f), tint = content)
            else SiteIcon(host, size = tileSize * 0.62f, fetch = true, background = androidx.compose.ui.graphics.Color.Transparent)
        }
        Text(
            shortcut.title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun HideItem(onClick: () -> Unit) = DropdownMenuItem(
    text = { Text(str(R.string.hide_shortcuts)) },
    leadingIcon = { Icon(Icons.Rounded.VisibilityOff, null) },
    onClick = onClick,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AddTile(tileSize: Dp, onClick: () -> Unit, onHide: () -> Unit, vm: BrowserViewModel, settings: Settings) {
    var bottomSheet by remember { mutableStateOf<Boolean>(false) }
    var selectedApp by remember { mutableStateOf<String?>(null) }
    // Predefined apps to show in the bottom sheet
    val apps by remember {
        mutableListOf(
            "google" to ("Google", "https://www.google.com", Icons.Rounded.Language),
            "duckduckgo" to ("DuckDuckGo", "https://duckduckgo.com", Icons.Rounded.Search),
            "bing" to ("Bing", "https://www.bing.com", Icons.Rounded.Search),
            "startpage" to ("Startpage", "https://www.startpage.com", Icons.Rounded.Search),
            "brave" to ("Brave Search", "https://search.brave.com", Icons.Rounded.Search),
            "ecosia" to ("Ecosia", "https://www.ecosia.org", Icons.Rounded.Tree),
            "searxng" to ("SearXNG", "https://searx.be", Icons.Rounded.Web),
            "github" to ("GitHub", "https://github.com", Icons.Rounded.Code),
            "stackoverflow" to ("Stack Overflow", "https://stackoverflow.com", Icons.Rounded.Question),
            "youtube" to ("YouTube", "https://www.youtube.com", Icons.Rounded.PlayArrow),
            "gmail" to ("Gmail", "https://mail.google.com", Icons.Rounded.Mail),
            "map" to ("Maps", "https://www.google.com/maps", Icons.Rounded.Map),
        )
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(tileSize).clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .combinedClickable(
                    role = Role.Button, onClickLabel = str(R.string.add_shortcut), onClick = onClick,
                    onLongClickLabel = str(R.string.shortcut_options), onLongClick = { bottomSheet = true },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Add, contentDescription = str(R.string.add_shortcut), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            // Bottom sheet is now shown on long press instead of dropdown menu
        }
        Text(str(R.string.add), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
    }
    // Add apps bottom sheet modal
    ModalBottomSheet(onDismissRequest = { bottomSheet = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = Dimens.gutterLarge, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(str(R.string.add_apps), style = MaterialTheme.typography.titleLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                apps.forEach { (key, (name, url, icon)) ->
                    Box(
                        Modifier.size(Dimens.shortcutSize).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .border(if (selectedApp == key) 2.dp else 0.dp, MaterialTheme.colorScheme.primary)
                            .clickable { selectedApp = key }
                            .semantics { contentDescription = name },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(icon, null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { bottomSheet = false }) { Text(str(R.string.cancel)) }
                Button(
                    onClick = {
                        // Add the selected app as a new shortcut
                        val (name, url, icon) = apps[selectedApp] ?: return
                        vm.launchSettings { s ->
                            val newShortcut = Shortcut(
                                id = UUID.randomUUID().toString(),
                                title = name,
                                url = url,
                                icon = icon,
                                color = 0,
                                shape = 0,
                            )
                            s.copy(shortcuts = s.shortcuts + newShortcut)
                        }
                        bottomSheet = false
                        selectedApp = null
                    },
                    enabled = selectedApp != null,
                ) { Text(str(R.string.add)) }
            }
        }
    }
}

private const val SWAP_COOLDOWN_MS = 140L
