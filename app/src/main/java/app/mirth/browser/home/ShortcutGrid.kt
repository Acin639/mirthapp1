package app.mirth.browser.home

import app.mirth.browser.R
import app.mirth.browser.util.str
import app.mirth.browser.browser.BrowserViewModel
import app.mirth.browser.data.models.Settings
import app.mirth.browser.data.models.Shortcut
import app.mirth.browser.data.models.ShortcutStyle
import app.mirth.browser.ui.components.ShortcutColors
import app.mirth.browser.ui.components.SiteIcon
import app.mirth.browser.ui.shapes.MirthPolygons
import app.mirth.browser.ui.shapes.MorphShape
import app.mirth.browser.ui.shapes.rememberMorph
import app.mirth.browser.ui.animation.spatialSpring
import app.mirth.browser.util.UrlUtils

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.UUID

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
    var menuFor by remember { mutableStateOf<String?>(null) }

    val safeColumns = columns.coerceAtLeast(1)
    val cells = shortcuts + listOfNotNull(null)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        cells.chunked(safeColumns).forEach { rowItems ->

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                rowItems.forEach { shortcut ->

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        if (shortcut == null) {
                            AddTile(
                                tileSize = tileSize,
                                onClick = onAdd,
                                onHide = onHide,
                                vm = vm,
                                settings = settings
                            )
                        } else {
                            Box {
                                ShortcutTile(
                                    shortcut = shortcut,
                                    index = shortcuts.indexOf(shortcut),
                                    style = style,
                                    tileSize = tileSize,
                                    onClick = { onOpen(shortcut) }
                                )

                                DropdownMenu(
                                    expanded = menuFor == shortcut.id,
                                    onDismissRequest = { menuFor = null }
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
                                            onEdit(shortcut)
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
                                            onRemove(shortcut)
                                        }
                                    )

                                    DropdownMenuItem(
                                        text = {
                                            Text(str(R.string.hide_shortcuts))
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.VisibilityOff, null)
                                        },
                                        onClick = {
                                            menuFor = null
                                            onHide()
                                        }
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(1.dp)
                                        .align(Alignment.TopEnd)
                                        .clickable {
                                            menuFor = shortcut.id
                                        }
                                )
                            }
                        }
                    }
                }

                repeat(safeColumns - rowItems.size) {
                    Spacer(Modifier.weight(1f))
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
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme

    val polygon = MirthPolygons.forShortcut(
        style,
        if (style == ShortcutStyle.MIXED) shortcut.shape else index
    )

    val morph = rememberMorph(
        polygon,
        MirthPolygons.all.last()
    )

    val progress by animateFloatAsState(
        targetValue = 0f,
        animationSpec = spatialSpring(),
        label = "shortcutMorph"
    )

    val shape = remember(morph, progress) {
        MorphShape(morph, progress)
    }

    val container = ShortcutColors.container(
        shortcut.color,
        scheme
    )

    val content = ShortcutColors.content(
        shortcut.color,
        scheme
    )

    val host = UrlUtils.displayHost(shortcut.url)

    Column(
        modifier = Modifier
            .widthIn(max = tileSize + 20.dp)
            .clickable(
                role = Role.Button,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(tileSize)
                .clip(shape)
                .background(container),
            contentAlignment = Alignment.Center
        ) {
            SiteIcon(
                host,
                size = tileSize * 0.62f,
                fetch = true,
                background = Color.Transparent
            )
        }

        Text(
            text = shortcut.title,
            style = MaterialTheme.typography.labelMedium,
            color = content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class
)
@Composable
private fun AddTile(
    tileSize: Dp,
    onClick: () -> Unit,
    onHide: () -> Unit,
    vm: BrowserViewModel,
    settings: Settings
) {
    var bottomSheet by remember { mutableStateOf(false) }
    var selectedApp by remember { mutableStateOf<String?>(null) }

    val apps = remember {
        listOf(
            Triple("Google", "https://www.google.com", "google"),
            Triple("DuckDuckGo", "https://duckduckgo.com", "duckduckgo"),
            Triple("Bing", "https://www.bing.com", "bing"),
            Triple("Startpage", "https://www.startpage.com", "startpage"),
            Triple("Brave Search", "https://search.brave.com", "brave"),
            Triple("Ecosia", "https://www.ecosia.org", "ecosia"),
            Triple("GitHub", "https://github.com", "github"),
            Triple("YouTube", "https://www.youtube.com", "youtube"),
            Triple("Gmail", "https://mail.google.com", "gmail"),
            Triple("Maps", "https://www.google.com/maps", "maps")
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(tileSize)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable {
                    bottomSheet = true
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = str(R.string.add_shortcut),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Text(
            text = str(R.string.add),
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
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = str(R.string.add_apps),
                    style = MaterialTheme.typography.titleLarge
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    apps.forEach { app ->
                        val name = app.first
                        val key = app.third

                        Box(
                            modifier = Modifier
                                .size(90.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (selectedApp == key)
                                        MaterialTheme.colorScheme.primaryContainer
                                    else
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .clickable {
                                    selectedApp = key
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                        enabled = selectedApp != null,
                        onClick = {
                            val selected = apps.firstOrNull {
                                it.third == selectedApp
                            } ?: return@Button

                            val newShortcut = Shortcut(
                                id = UUID.randomUUID().toString(),
                                title = selected.first,
                                url = selected.second,
                                icon = "auto",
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
                        }
                    ) {
                        Text(str(R.string.add))
                    }
                }
            }
        }
    }
}