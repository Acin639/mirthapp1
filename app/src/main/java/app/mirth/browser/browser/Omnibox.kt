package app.mirth.browser.browser

import app.mirth.browser.R
import app.mirth.browser.util.plural
import app.mirth.browser.util.str
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.RemoveModerator
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.mirth.browser.ui.animation.effectSpring
import app.mirth.browser.ui.animation.rememberHaptics
import app.mirth.browser.ui.animation.spatialSpring
import app.mirth.browser.ui.components.SiteIcon
import app.mirth.browser.ui.components.MirthIconButton
import app.mirth.browser.ui.theme.Dimens
import app.mirth.browser.ui.theme.UrlTextStyle
import app.mirth.browser.util.UrlUtils

private val PillShape = RoundedCornerShape(26.dp)

/**
 * The single browsing bar: back, address, tab switcher, menu.
 * While scrolling down it shrinks to a slim domain-only pill.
 */
@Composable
fun BrowserBar(
    tab: BrowserTab?,
    tabCount: Int,
    compact: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onExpand: () -> Unit,
    onSiteInfo: () -> Unit,
    onStop: () -> Unit,
    onNewTab: () -> Unit,
    onTabs: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val height by animateDpAsState(
        if (compact) Dimens.omniboxHeightCompact else Dimens.omniboxHeight,
        spatialSpring(),
        label = "barHeight"
    )

    val progress by animateFloatAsState(
        if (tab?.isLoading == true) tab.progress / 100f else 0f,
        effectSpring(),
        label = "progress"
    )

    val loadingColor = MaterialTheme.colorScheme.primary
    val home = tab == null || tab.isHome

    val label = when {
        tab == null || tab.isHome ->
            str(R.string.search_or_type_url)

        tab.error != null ->
            UrlUtils.displayHost(tab.url).ifEmpty {
                str(R.string.page_unavailable)
            }

        tab.host.isNotEmpty() -> tab.host

        else -> tab.url.ifEmpty {
            str(R.string.search_or_type_url)
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(PillShape),
        shape = PillShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()

                    if (progress > 0f && progress < 1f) {
                        drawRect(
                            loadingColor,
                            Offset(
                                0f,
                                size.height - Dimens.progressHeight.toPx()
                            ),
                            Size(
                                size.width * progress,
                                Dimens.progressHeight.toPx()
                            )
                        )
                    }
                },
        ) {
            if (compact) {
                Text(
                    label,
                    Modifier
                        .align(Alignment.Center)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = str(R.string.show_toolbar),
                            onClick = onExpand
                        )
                        .fillMaxSize()
                        .wrapContentSize(),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Row(
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(vertical = 4.dp)
                            .shadow(
                                elevation = 2.dp,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable(
                                role = Role.Button,
                                onClick = onEdit
                            )
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (tab?.incognito == true) {
                                Icons.Rounded.VisibilityOff
                            } else {
                                Icons.Rounded.Search
                            },
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(
                                    MaterialTheme.colorScheme.primaryContainer
                                )
                                .padding(3.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )

                        Text(
                            text = label,
                            modifier = Modifier.weight(1f),
                            style = UrlTextStyle.copy(
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        if (tab != null && !home && tab.shieldShown) {
                            BlockedBadge(
                                tab.blockedCount,
                                tab.siteBlockingOff,
                                onSiteInfo
                            )
                        }

                        if (tab?.isLoading == true) {
                            MirthIconButton(
                                Icons.Rounded.Close,
                                str(R.string.stop_loading),
                                onStop
                            )
                        }
                    }

                    MirthIconButton(
                        Icons.Rounded.Add,
                        str(R.string.new_tab),
                        onNewTab
                    )

                    TabCountButton(
                        tabCount,
                        tab?.incognito == true,
                        onTabs
                    )

                    MirthIconButton(
                        Icons.Rounded.MoreVert,
                        str(R.string.menu),
                        onMenu
                    )
                }
            }
        }
    }
}

@Composable
private fun SecurityButton(
    tab: BrowserTab,
    incognito: Boolean,
    onClick: () -> Unit
) {
    val (icon, description) = when {
        incognito && tab.security == Security.NONE ->
            Icons.Rounded.VisibilityOff to str(R.string.shortcut_incognito)

        tab.security == Security.SECURE ->
            Icons.Rounded.Lock to str(R.string.secure_connection_open_site_information)

        tab.security == Security.INSECURE ->
            Icons.Rounded.Warning to str(R.string.not_secure_open_site_information)

        tab.security == Security.ERROR ->
            Icons.Rounded.GppBad to str(R.string.connection_problem_open_site_information)

        else ->
            Icons.Rounded.Search to str(R.string.site_information)
    }

    val tint = when (tab.security) {
        Security.SECURE -> MaterialTheme.colorScheme.primary
        Security.INSECURE, Security.ERROR -> MaterialTheme.colorScheme.error
        Security.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        Modifier
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = Dimens.touchTarget)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (tab.favicon != null && tab.security == Security.SECURE) {
            SiteIcon(
                tab.host,
                size = 22.dp,
                live = tab.favicon,
                modifier = Modifier.semantics {
                    contentDescription = description
                }
            )
        } else {
            Icon(
                icon,
                description,
                Modifier.size(20.dp),
                tint = tint
            )
        }

        if (tab.security == Security.INSECURE) {
            Text(
                str(R.string.not_secure),
                Modifier.padding(start = 6.dp),
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun BlockedBadge(
    count: Int,
    off: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                onClickLabel = str(R.string.blocked_requests),
                onClick = onClick
            )
            .heightIn(min = 32.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tint = if (off) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)
        }

        if (off) {
            Icon(
                Icons.Rounded.RemoveModerator,
                str(R.string.blocking_off_for_site),
                Modifier.size(16.dp),
                tint = tint
            )
        } else {
            Icon(
                Icons.Rounded.Shield,
                plural(R.plurals.requests_blocked, count),
                Modifier.size(16.dp),
                tint = tint
            )

            if (count > 0) {
                Text(
                    if (count > 99) "99+" else "$count",
                    Modifier.padding(start = 3.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = tint
                )
            }
        }
    }
}

@Composable
private fun TabCountButton(
    count: Int,
    incognito: Boolean,
    onClick: () -> Unit
) {
    val haptics = rememberHaptics()
    val slide = spatialSpring<IntOffset>()
    val fade = effectSpring<Float>()

    Box(
        Modifier
            .size(Dimens.touchTarget)
            .clip(CircleShape)
            .clickable(
                role = Role.Button,
                onClickLabel = str(R.string.open_tab_switcher)
            ) {
                haptics.tick()
                onClick()
            }
            .semantics {
                contentDescription = plural(R.plurals.tab_count, count)
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(26.dp)
                .border(
                    2.dp,
                    if (incognito) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    RoundedCornerShape(8.dp)
                ),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                count,
                transitionSpec = {
                    (slideInVertically(slide) { it } + fadeIn(fade)) togetherWith
                        (slideOutVertically(slide) { -it } + fadeOut(fade))
                },
                label = "tabCount",
            ) { n ->
                Text(
                    if (n > 99) ":D" else "$n",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun OmniboxEditor(
    initialText: String,
    suggestions: List<Suggestion>,
    incognito: Boolean,
    atTop: Boolean,
    engineName: String,
    onTextChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onPick: (Suggestion) -> Unit,
    onFill: (Suggestion) -> Unit,
    dictate: Boolean = false,
    onDictateStarted: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var value by remember {
        mutableStateOf(
            TextFieldValue(
                initialText,
                TextRange(0, initialText.length)
            )
        )
    }

    val voice = rememberVoiceState()
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focus.requestFocus()
    }

    val shown = if (voice.listening) {
        remember(voice.listening) { suggestions }
    } else {
        suggestions
    }

    val list = @Composable {
        if (shown.isNotEmpty()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                val ordered = if (atTop) shown else shown.reversed()

                ordered.forEach {
                    SuggestionRow(
                        it,
                        onPick = { onPick(it) },
                        onFill = {
                            onFill(it)
                            value = TextFieldValue(
                                it.text,
                                TextRange(it.text.length)
                            )
                        }
                    )
                }
            }
        }
    }

    val field = @Composable {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = Dimens.omniboxHeight)
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (incognito) {
                    Icons.Rounded.VisibilityOff
                } else {
                    Icons.Rounded.Search
                },
                null,
                Modifier.size(22.dp),
                tint = MaterialTheme.colorScheme.primary,
            )

            BasicTextField(
                value = value,
                onValueChange = {
                    value = it
                    onTextChange(it.text)
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .voiceTrace(voice)
                    .focusRequester(focus),
                singleLine = true,
                textStyle = UrlTextStyle.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Go,
                    autoCorrectEnabled = false
                ),
                keyboardActions = KeyboardActions(
                    onGo = { onSubmit(value.text) }
                ),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (value.text.isEmpty()) {
                            Text(
                                if (voice.listening) {
                                    str(R.string.listening)
                                } else {
                                    str(R.string.search_or_type_a_url)
                                },
                                style = UrlTextStyle,
                                color = if (voice.listening) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                            )
                        }

                        inner()
                    }
                },
            )

            VoiceInputButton(
                { spoken ->
                    value = TextFieldValue(
                        spoken,
                        TextRange(spoken.length)
                    )
                    onTextChange(spoken)
                },
                voice,
                autoStart = dictate,
                onAutoStarted = onDictateStarted
            )

            if (value.text.isNotEmpty() || voice.listening) {
                MirthIconButton(
                    Icons.Rounded.Close,
                    str(R.string.clear_text),
                    {
                        value = TextFieldValue("")
                        onTextChange("")
                    }
                )
            }

            MirthIconButton(
                Icons.AutoMirrored.Rounded.ArrowForward,
                str(R.string.go),
                { onSubmit(value.text) },
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }

    Surface(
        modifier
            .fillMaxWidth()
            .animateContentSize(tween(150)),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 6.dp,
    ) {
        Column {
            if (!atTop) list()
            field()
            if (atTop) list()
        }
    }
}

@Composable
private fun SuggestionRow(
    s: Suggestion,
    onPick: () -> Unit,
    onFill: () -> Unit
) {
    val icon: ImageVector = when (s.kind) {
        SuggestionKind.CLIPBOARD -> Icons.Rounded.ContentPaste
        SuggestionKind.BOOKMARK -> Icons.Rounded.Bookmark
        SuggestionKind.HISTORY -> Icons.Rounded.History
        SuggestionKind.SEARCH -> Icons.Rounded.Search
    }

    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button, onClick = onPick)
            .padding(start = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            null,
            Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Column(
            Modifier
                .weight(1f)
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                s.title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (s.subtitle.isNotEmpty()) {
                Text(
                    s.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        MirthIconButton(
            Icons.Rounded.NorthWest,
            str(R.string.use_in_address_bar, s.title),
            onFill,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun FindBar(
    state: FindState,
    onQuery: (String) -> Unit,
    onNext: (Boolean) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focus.requestFocus()
    }

    Surface(
        modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        shadowElevation = 4.dp
    ) {
        Row(
            Modifier.padding(start = 20.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = state.query,
                onValueChange = onQuery,
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 14.dp)
                    .focusRequester(focus),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(
                    imeAction = ImeAction.Search
                ),
                keyboardActions = KeyboardActions(
                    onSearch = { onNext(true) }
                ),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (state.query.isEmpty()) {
                            Text(
                                str(R.string.find_in_page),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(
                                    alpha = 0.6f
                                )
                            )
                        }

                        inner()
                    }
                },
            )

            if (state.query.isNotEmpty()) {
                Text(
                    if (state.total == 0) {
                        str(R.string.no_results)
                    } else {
                        str(
                            R.string.find_match_of_total,
                            state.active,
                            state.total
                        )
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
            }

            MirthIconButton(
                Icons.Rounded.KeyboardArrowUp,
                str(R.string.previous_result),
                { onNext(false) },
                enabled = state.total > 0
            )

            MirthIconButton(
                Icons.Rounded.KeyboardArrowDown,
                str(R.string.next_result),
                { onNext(true) },
                enabled = state.total > 0
            )

            MirthIconButton(
                Icons.Rounded.Close,
                str(R.string.close_find),
                onClose
            )
        }
    }
}