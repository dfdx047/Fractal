/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at https://mozilla.org/MPL/2.0/.
 *
 * Copyright (c) 2026 DFD */

package dev.dfd.fractal.games.library

import dev.dfd.fractal.common.sound.MenuSounds
import dev.dfd.fractal.common.sound.MenuSfx
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.dfd.fractal.common.settings.CarouselStyle
import dev.dfd.fractal.common.ui.fractal.FractalButton
import dev.dfd.fractal.common.ui.fractal.FractalIconButton
import dev.dfd.fractal.common.ui.fractal.SierpinskiMark
import dev.dfd.fractal.common.ui.fractal.StatusChip
import dev.dfd.fractal.common.ui.fractal.focusRing
import dev.dfd.fractal.common.ui.fractal.gamepadConfirm
import dev.dfd.fractal.common.ui.icons.FractalIcons
import dev.dfd.fractal.common.ui.localization.tr
import dev.dfd.fractal.common.ui.theme.BackgroundKind
import dev.dfd.fractal.common.ui.theme.FractalTheme
import dev.dfd.fractal.common.ui.theme.SurfaceKind
import dev.dfd.fractal.common.ui.theme.themedPanel
import dev.dfd.fractal.games.GameIcons
import dev.dfd.fractal.nativeinterface.NativeGameTitles.Game
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import kotlin.math.abs

/** What a library view can do with a game. */
class LibraryActions(
    val play: (Game) -> Unit,
    val configure: (Game) -> Unit,
    val openMenu: (Game) -> Unit,
    val focus: (Game) -> Unit,
)

/** The game's title art, or the Fractal mark when the title has no icon. */
@Composable
fun GameArt(game: Game, modifier: Modifier = Modifier, blurred: Boolean = false, blurRadius: Dp = 18.dp) {
    val icon = game.icon
    Box(modifier.background(FractalTheme.colors.surfaceHigh), contentAlignment = Alignment.Center) {
        if (icon != null) {
            Image(
                icon,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().then(if (blurred && blurRadius > 0.dp) Modifier.blur(blurRadius) else Modifier),
            )
        } else if (!blurred) {
            SierpinskiMark(Modifier.fillMaxSize(0.45f), color = FractalTheme.colors.textSecondary.copy(alpha = 0.5f))
        }
    }
}

/** Clickable + long-press + gamepad A, reporting focus. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.gameItem(
    game: Game,
    actions: LibraryActions,
    interaction: MutableInteractionSource,
    focusRequester: FocusRequester?,
): Modifier = this
    .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
    .onFocusChanged { if (it.isFocused) actions.focus(game) }
    .gamepadConfirm { MenuSounds.play(MenuSfx.CONFIRM); actions.play(game) }
    .combinedClickable(
        interactionSource = interaction,
        indication = null,
        role = Role.Button,
        onLongClick = { MenuSounds.play(MenuSfx.CONFIRM); actions.openMenu(game) },
        onClick = { MenuSounds.play(MenuSfx.CONFIRM); actions.play(game) },
    )

// region grid

@Composable
fun LibraryGrid(
    games: List<Game>,
    selected: Game?,
    actions: LibraryActions,
    entryFocus: FocusRequester,
    contentPadding: PaddingValues,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(games, key = { it.path }) { game ->
            GridCard(
                game = game,
                actions = actions,
                focusRequester = if (game == (selected ?: games.first())) entryFocus else null,
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun GridCard(game: Game, actions: LibraryActions, focusRequester: FocusRequester?, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val scale by animateFloatAsState(if (focused) 1.05f else 1f, label = "card scale")
    val shape = FractalTheme.shapes.cover
    val colors = FractalTheme.colors
    Box(
        modifier
            .scale(scale)
            .focusRing(focused, shape, sfx = MenuSfx.COVER)
            .aspectRatio(3f / 4f)
            .clip(shape)
            .gameItem(game, actions, interaction, focusRequester),
    ) {
        // the title icon is square: fill the 3:4 cover with a blurred copy and put the sharp one on top
        GameArt(game, Modifier.fillMaxSize(), blurred = true)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.1f), 1f to Color.Black.copy(alpha = 0.78f))
            )
        )
        Column(Modifier.fillMaxSize().padding(12.dp)) {
            GameArt(
                game,
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(FractalTheme.shapes.card),
            )
            Spacer(Modifier.weight(1f))
            val summary = playSummary(game)
            // the square art leaves room for two lines below it: a long title gets one when the play summary is shown
            Text(
                game.name ?: "",
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                maxLines = if (summary.isEmpty()) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (summary.isEmpty()) {
                Text(
                    regionName(game.region),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.7f),
                    maxLines = 1,
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        GameIcons.Clock,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.size(12.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        summary,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (game.isFavorite) {
            Icon(
                FractalIcons.StarFilled,
                contentDescription = tr("Favorite"),
                tint = colors.accent,
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(18.dp),
            )
        }
    }
}

// endregion

// region carousel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LibraryCarousel(
    games: List<Game>,
    selected: Game?,
    actions: LibraryActions,
    entryFocus: FocusRequester,
    contentPadding: PaddingValues,
    style: CarouselStyle = CarouselStyle.FROSTED_STACK,
    glassBlurIntensity: Int = 60,
    glassTransparency: Int = 70,
    darkBackdrop: Boolean = true,
) {
    val game = selected ?: games.firstOrNull() ?: return
    val status by rememberGameStatus(game)
    val initialIndex = remember(games) { games.indexOf(game).coerceAtLeast(0) }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIndex)
    val snapFling = rememberSnapFlingBehavior(lazyListState = listState, snapPosition = SnapPosition.Center)
    val scope = rememberCoroutineScope()
    val useLightText = darkBackdrop || FractalTheme.tokens.isDark
    val titleTextColor = if (useLightText) Color.White else FractalTheme.colors.text
    val metaTextColor = if (useLightText) Color.White.copy(alpha = 0.78f) else FractalTheme.colors.textSecondary

    // Touch scrolling: keep the centered game selected as the user swipes through the carousel
    LaunchedEffect(listState, games) {
        snapshotFlow {
            if (!listState.isScrollInProgress) return@snapshotFlow null
            val info = listState.layoutInfo
            val visible = info.visibleItemsInfo
            if (visible.isEmpty()) return@snapshotFlow null
            val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2
            visible.minByOrNull { item ->
                abs((item.offset + item.size / 2) - viewportCenter)
            }?.index
        }
            .mapNotNull { it }
            .distinctUntilChanged()
            .filter { it in games.indices }
            .collect { index ->
                actions.focus(games[index])
            }
    }

    // Gamepad navigation (or selection restored from another screen): scroll to keep it centered
    LaunchedEffect(game) {
        if (listState.isScrollInProgress) return@LaunchedEffect
        val index = games.indexOf(game)
        if (index >= 0) {
            listState.animateScrollToItem(index)
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val portrait = maxHeight > maxWidth || maxWidth < 600.dp
        val availHeight = (maxHeight - contentPadding.calculateTopPadding() - contentPadding.calculateBottomPadding()).coerceAtLeast(240.dp)
        // Compact height covers 1:1 handhelds (e.g. RG Cube 540x540 dp) and split-screen so cover + metadata + buttons all fit
        val compactPortrait = portrait && availHeight < 560.dp
        // Landscape uses a sleek bottom bar (info on left, actions on right), freeing much more height for big covers
        val selectedSide = when {
            portrait -> {
                val byWidth = (maxWidth * 0.62f).coerceIn(160.dp, 268.dp)
                val byHeight = (availHeight - if (compactPortrait) 220.dp else 248.dp).coerceIn(140.dp, 268.dp)
                minOf(byWidth, byHeight)
            }
            else -> (availHeight - 108.dp).coerceIn(158.dp, 240.dp)
        }
        // Center the first and last covers in the viewport so swiping can select every game
        val carouselHorizontalPad = ((maxWidth - selectedSide) / 2).coerceAtLeast(16.dp)
        // Stacked styles overlap covers with negative spacing; flat styles keep space between covers
        val itemSpacing = when (style) {
            CarouselStyle.FROSTED_STACK, CarouselStyle.COVERFLOW_3D ->
                -(selectedSide * if (portrait) 0.18f else 0.22f)
            CarouselStyle.HEAVY_FROST ->
                -(selectedSide * if (portrait) 0.14f else 0.18f)
            CarouselStyle.FROSTED_FLAT, CarouselStyle.CLASSIC_FLAT, CarouselStyle.MINIMAL_SPOTLIGHT ->
                if (portrait) 12.dp else 16.dp
        }

        Column(
            Modifier
                .fillMaxSize()
                .then(if (portrait) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(
                    top = contentPadding.calculateTopPadding(),
                    bottom = contentPadding.calculateBottomPadding(),
                )
                .then(if (portrait) Modifier.heightIn(min = availHeight) else Modifier),
            horizontalAlignment = if (portrait) Alignment.CenterHorizontally else Alignment.Start,
            verticalArrangement = if (portrait) Arrangement.Center else Arrangement.Top,
        ) {
            if (!portrait) {
                Spacer(Modifier.weight(0.45f))
            }
            LazyRow(
                state = listState,
                flingBehavior = snapFling,
                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                verticalAlignment = Alignment.CenterVertically,
                contentPadding = PaddingValues(
                    horizontal = carouselHorizontalPad,
                    vertical = when {
                        compactPortrait -> 10.dp
                        portrait -> 18.dp
                        else -> 14.dp
                    },
                ),
                modifier = Modifier.fillMaxWidth().height(
                    selectedSide + when {
                        compactPortrait -> 24.dp
                        portrait -> 40.dp
                        else -> 32.dp
                    }
                ),
            ) {
                itemsIndexed(games, key = { _, g -> g.path }) { index, g ->
                    val isCurrent = g == game
                    CarouselTile(
                        game = g,
                        index = index,
                        listState = listState,
                        side = selectedSide,
                        isSelected = isCurrent,
                        style = style,
                        glassBlurIntensity = glassBlurIntensity,
                        glassTransparency = glassTransparency,
                        actions = actions,
                        focusRequester = if (isCurrent) entryFocus else null,
                        onSelect = {
                            actions.focus(g)
                            scope.launch { listState.animateScrollToItem(index) }
                        },
                    )
                }
            }

            if (portrait) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(if (compactPortrait) 8.dp else 14.dp))
                    Text(
                        game.name ?: "",
                        style = if (compactPortrait) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = titleTextColor,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(if (compactPortrait) 6.dp else 10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        StatusChip(regionName(game.region), icon = FractalIcons.Globe)
                        if (game.version > 0) StatusChip("v${game.version}", highlight = true)
                        if (game.dlc > 0) StatusChip("DLC", highlight = true)
                        if (game.minutesPlayed > 0)
                            StatusChip(tr("{0} played", formatPlaytime(game.minutesPlayed)), icon = GameIcons.Clock)
                        game.lastPlayedDate?.let { StatusChip(tr("Last played: {0}", formatLastPlayed(it))) }
                        status?.let { s ->
                            StatusChip(s.driver, icon = FractalIcons.Chip)
                            if (s.activeGraphicPacks > 0)
                                StatusChip(tr("{0} graphic packs", s.activeGraphicPacks), icon = FractalIcons.Layers, highlight = true)
                            if (s.hasCustomProfile)
                                StatusChip(tr("Own configuration"), icon = FractalIcons.Tune, highlight = true)
                        }
                        if (game.isFavorite) StatusChip(tr("Favorite"), icon = FractalIcons.Star)
                    }
                    Spacer(Modifier.height(if (compactPortrait) 10.dp else 18.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        FractalButton(tr("Play"), onClick = { actions.play(game) }, icon = FractalIcons.Play, primary = true)
                        FractalButton(tr("Configure game"), onClick = { actions.configure(game) }, icon = FractalIcons.Tune)
                        Box(Modifier.clip(FractalTheme.shapes.button).background(FractalTheme.colors.surfaceHigh)) {
                            FractalIconButton(FractalIcons.More, tr("More"), onClick = { actions.openMenu(game) })
                        }
                    }
                }
            } else {
                // Compact console-style footer bar in landscape: title + metadata on left, action buttons on right
                Spacer(Modifier.weight(0.55f))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            game.name ?: "",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = titleTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val metaLine = buildList {
                            add(regionName(game.region))
                            if (game.version > 0) add("v${game.version}")
                            if (game.dlc > 0) add("DLC")
                            if (game.minutesPlayed > 0) add(formatPlaytime(game.minutesPlayed, compact = true))
                            game.lastPlayedDate?.let { add(formatLastPlayed(it)) }
                            status?.let { s ->
                                add(s.driver)
                                if (s.activeGraphicPacks > 0) add(tr("{0} graphic packs", s.activeGraphicPacks))
                                if (s.hasCustomProfile) add(tr("Own configuration"))
                            }
                            if (game.isFavorite) add(tr("Favorite"))
                        }.joinToString("  ·  ")
                        Text(
                            metaLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = metaTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FractalButton(tr("Play"), onClick = { actions.play(game) }, icon = FractalIcons.Play, primary = true)
                        Box(Modifier.clip(FractalTheme.shapes.button).background(FractalTheme.colors.surfaceHigh)) {
                            FractalIconButton(FractalIcons.Tune, tr("Configure game"), onClick = { actions.configure(game) })
                        }
                        Box(Modifier.clip(FractalTheme.shapes.button).background(FractalTheme.colors.surfaceHigh)) {
                            FractalIconButton(FractalIcons.More, tr("More"), onClick = { actions.openMenu(game) })
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CarouselTile(
    game: Game,
    index: Int,
    listState: LazyListState,
    side: Dp,
    isSelected: Boolean,
    style: CarouselStyle,
    glassBlurIntensity: Int,
    glassTransparency: Int,
    actions: LibraryActions,
    focusRequester: FocusRequester?,
    onSelect: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = FractalTheme.colors
    val shape = FractalTheme.shapes.cover
    val isStacked = style == CarouselStyle.FROSTED_STACK ||
        style == CarouselStyle.HEAVY_FROST ||
        style == CarouselStyle.COVERFLOW_3D

    // Continuous signed distance from viewport center (0 = centered, ±1 = 1st neighbor, etc.)
    val signedDist by remember(index, isSelected, isStacked) {
        derivedStateOf {
            val info = listState.layoutInfo
            val item = info.visibleItemsInfo.firstOrNull { it.index == index }
            if (item == null) {
                if (isSelected) 0f else 3.2f
            } else {
                val viewportCenter = (info.viewportStartOffset + info.viewportEndOffset) / 2f
                val itemCenter = item.offset + item.size / 2f
                val step = (item.size * if (isStacked) 0.78f else 1.06f).coerceAtLeast(1f)
                ((itemCenter - viewportCenter) / step).coerceIn(-3.5f, 3.5f)
            }
        }
    }
    val dist = abs(signedDist)
    val surfaceKind = FractalTheme.surface.kind
    val isGlassTheme = surfaceKind == SurfaceKind.GLASS || surfaceKind == SurfaceKind.DARK_GLASS

    val focusProgress = (1f - (dist / 1.15f).coerceIn(0f, 1f))
    val blurProgress = ((dist - 0.22f) / 1.78f).coerceIn(0f, 1f)
    // Scale relative to defaults (60 blur, 70 transparency) so FROSTED_STACK preserves the exact baseline look
    val blurScale = (glassBlurIntensity.coerceIn(0, 100) / 60f).coerceIn(0f, 1.7f)
    val veilScale = ((100 - glassTransparency.coerceIn(0, 100)) / 30f).coerceIn(0.35f, 1.85f)

    val tileBlurDp = when (style) {
        CarouselStyle.FROSTED_STACK -> (blurProgress * (if (isGlassTheme) 22f else 14f) * blurScale).dp
        CarouselStyle.HEAVY_FROST -> (blurProgress * 28f * blurScale).dp
        CarouselStyle.FROSTED_FLAT -> (blurProgress * (if (isGlassTheme) 20f else 14f) * blurScale).dp
        CarouselStyle.COVERFLOW_3D, CarouselStyle.CLASSIC_FLAT, CarouselStyle.MINIMAL_SPOTLIGHT -> 0.dp
    }

    val tileScale = when (style) {
        CarouselStyle.FROSTED_STACK -> (1f - dist * 0.14f).coerceIn(0.56f, 1f)
        CarouselStyle.HEAVY_FROST -> (1f - dist * 0.12f).coerceIn(0.62f, 1f)
        CarouselStyle.FROSTED_FLAT -> (1f - dist * 0.10f).coerceIn(0.80f, 1f)
        CarouselStyle.COVERFLOW_3D -> (1f - dist * 0.14f).coerceIn(0.58f, 1f)
        CarouselStyle.CLASSIC_FLAT -> (1f - dist * 0.24f).coerceIn(0.72f, 1f)
        CarouselStyle.MINIMAL_SPOTLIGHT -> (1f - dist * 0.08f).coerceIn(0.88f, 1f)
    }

    val tileAlpha = when (style) {
        CarouselStyle.FROSTED_STACK, CarouselStyle.HEAVY_FROST, CarouselStyle.COVERFLOW_3D -> when {
            dist <= 1f -> 1f - dist * 0.12f
            dist <= 2f -> 0.88f - (dist - 1f) * 0.36f
            else -> (0.52f - (dist - 2f) * 0.42f).coerceAtLeast(0.06f)
        }
        CarouselStyle.FROSTED_FLAT -> (1f - dist * 0.14f).coerceIn(0.45f, 1f)
        CarouselStyle.CLASSIC_FLAT -> 1f
        CarouselStyle.MINIMAL_SPOTLIGHT -> (1f - dist * 0.08f).coerceIn(0.72f, 1f)
    }

    val tileRotationY = when (style) {
        CarouselStyle.FROSTED_STACK -> (-signedDist * 14f).coerceIn(-28f, 28f)
        CarouselStyle.HEAVY_FROST -> (-signedDist * 10f).coerceIn(-22f, 22f)
        CarouselStyle.COVERFLOW_3D -> (-signedDist * 18f).coerceIn(-34f, 34f)
        CarouselStyle.FROSTED_FLAT, CarouselStyle.CLASSIC_FLAT, CarouselStyle.MINIMAL_SPOTLIGHT -> 0f
    }

    val tileZIndex = when {
        isStacked -> 10f - dist
        isSelected -> 2f
        else -> 1f
    }

    val glowStrength = when (style) {
        CarouselStyle.CLASSIC_FLAT -> 0f
        CarouselStyle.MINIMAL_SPOTLIGHT -> ((focusProgress - 0.35f) / 0.65f).coerceIn(0f, 1f) * 0.72f
        else -> ((focusProgress - 0.35f) / 0.65f).coerceIn(0f, 1f)
    }
    val unfocus = blurProgress
    val accentColor = colors.accent

    Box(
        Modifier
            .zIndex(tileZIndex)
            .size(side)
            .graphicsLayer {
                scaleX = tileScale
                scaleY = tileScale
                alpha = tileAlpha
                rotationY = tileRotationY
                cameraDistance = 12f * density
            }
            .drawBehind {
                if (glowStrength > 0.02f) {
                    val glowRadius = size.maxDimension * 0.86f
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to accentColor.copy(alpha = 0.58f * glowStrength),
                            0.45f to accentColor.copy(alpha = 0.24f * glowStrength),
                            1.0f to Color.Transparent,
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = glowRadius,
                        ),
                        radius = glowRadius,
                        center = Offset(size.width / 2f, size.height / 2f),
                    )
                }
            }
            .focusRing(focused, shape, sfx = MenuSfx.COVER)
            .then(
                when {
                    style == CarouselStyle.CLASSIC_FLAT && isSelected -> Modifier.border(
                        width = 2.dp,
                        color = accentColor,
                        shape = shape,
                    )
                    style == CarouselStyle.CLASSIC_FLAT -> Modifier
                    style == CarouselStyle.MINIMAL_SPOTLIGHT && isSelected -> Modifier.border(
                        width = 2.dp,
                        color = accentColor,
                        shape = shape,
                    )
                    style == CarouselStyle.MINIMAL_SPOTLIGHT -> Modifier.border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.14f),
                        shape = shape,
                    )
                    glowStrength > 0.05f -> Modifier.border(
                        width = 2.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.75f * glowStrength),
                                accentColor.copy(alpha = 0.90f * glowStrength),
                                accentColor.copy(alpha = 0.65f * glowStrength),
                            )
                        ),
                        shape = shape,
                    )
                    style == CarouselStyle.HEAVY_FROST -> Modifier.border(
                        width = 1.5.dp,
                        color = Color.White.copy(alpha = (0.28f + unfocus * 0.22f).coerceAtMost(0.50f)),
                        shape = shape,
                    )
                    else -> Modifier.border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = (0.16f + unfocus * 0.14f).coerceAtMost(0.32f)),
                        shape = shape,
                    )
                }
            )
            .clip(shape)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { if (it.isFocused) actions.focus(game) }
            .gamepadConfirm { MenuSounds.play(MenuSfx.CONFIRM); actions.play(game) }
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onLongClick = { MenuSounds.play(MenuSfx.CONFIRM); actions.openMenu(game) },
                onClick = {
                    if (isSelected) {
                        MenuSounds.play(MenuSfx.CONFIRM)
                        actions.play(game)
                    } else {
                        MenuSounds.play(MenuSfx.COVER)
                        onSelect()
                    }
                },
            ),
    ) {
        GameArt(game, Modifier.fillMaxSize(), blurred = tileBlurDp > 0.5.dp, blurRadius = tileBlurDp)
        when (style) {
            CarouselStyle.FROSTED_STACK, CarouselStyle.FROSTED_FLAT -> if (unfocus > 0.05f) {
                val veilAlpha = (if (isGlassTheme) 0.22f else 0.14f) * unfocus * veilScale
                val darkAlpha = (if (isGlassTheme) 0.22f else 0.34f) * unfocus * veilScale
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = (veilAlpha * 1.15f).coerceAtMost(0.65f)),
                            0.45f to Color.White.copy(alpha = (veilAlpha * 0.45f).coerceAtMost(0.45f)),
                            1.0f to Color.Black.copy(alpha = darkAlpha.coerceAtMost(0.70f)),
                        )
                    )
                )
            }
            CarouselStyle.HEAVY_FROST -> if (unfocus > 0.04f) {
                val frostTop = (0.36f * unfocus * veilScale).coerceAtMost(0.72f)
                val frostMid = (0.20f * unfocus * veilScale).coerceAtMost(0.48f)
                val frostBot = (0.24f * unfocus * veilScale).coerceAtMost(0.55f)
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = frostTop),
                            0.5f to Color.White.copy(alpha = frostMid),
                            1.0f to Color.Black.copy(alpha = frostBot),
                        )
                    )
                )
            }
            CarouselStyle.COVERFLOW_3D -> if (dist > 0.15f) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = (0.20f * dist).coerceAtMost(0.45f))))
            }
            CarouselStyle.CLASSIC_FLAT -> if (!isSelected) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = (0.35f * dist.coerceIn(0f, 1f)))))
            }
            CarouselStyle.MINIMAL_SPOTLIGHT -> if (!isSelected) {
                Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = (0.16f * dist.coerceIn(0f, 1f)))))
            }
        }
    }
}

// endregion

// region list

@Composable
fun LibraryList(
    games: List<Game>,
    selected: Game?,
    actions: LibraryActions,
    entryFocus: FocusRequester,
    contentPadding: PaddingValues,
) {
    BoxWithConstraints(Modifier.fillMaxSize().padding(contentPadding)) {
        // portrait phones: the list alone, the game's details are in its menu (Select / long press)
        val narrow = maxWidth < 600.dp
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            LazyColumn(
                modifier = Modifier.weight(if (narrow) 1f else 0.58f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(games, key = { it.path }) { game ->
                    ListRow(
                        game = game,
                        isSelected = game == selected,
                        actions = actions,
                        focusRequester = if (game == (selected ?: games.first())) entryFocus else null,
                        compact = narrow,
                        modifier = Modifier.animateItem(),
                    )
                }
            }
            val game = selected ?: games.firstOrNull()
            if (game != null && !narrow) {
                DetailsPanel(game, actions, Modifier.weight(0.42f).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun ListRow(
    game: Game,
    isSelected: Boolean,
    actions: LibraryActions,
    focusRequester: FocusRequester?,
    compact: Boolean,
    modifier: Modifier,
) {
    val colors = FractalTheme.colors
    val shape: Shape = FractalTheme.shapes.card
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val status by rememberGameStatus(if (isSelected && !compact) game else null)
    Row(
        modifier
            .fillMaxWidth()
            .focusRing(focused, shape, gap = 2.dp, sfx = MenuSfx.COVER)
            .clip(shape)
            .then(
                if (isSelected) Modifier.background(colors.selected)
                else Modifier.themedPanel(shape)
            )
            .gameItem(game, actions, interaction, focusRequester)
            .height(64.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // accent bar on the selected row
        Box(
            Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(if (isSelected) colors.accent else Color.Transparent)
        )
        Spacer(Modifier.width(10.dp))
        GameArt(game, Modifier.size(48.dp).clip(FractalTheme.shapes.chip))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                game.name ?: "",
                style = MaterialTheme.typography.titleMedium,
                color = colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                buildString {
                    append(regionName(game.region))
                    append("  ·  v").append(game.version)
                    if (game.dlc > 0) append("  ·  DLC")
                    if (game.isFavorite) append("  ·  ").append(tr("Favorite"))
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (game.minutesPlayed > 0 || game.lastPlayedDate != null) {
            Column(Modifier.padding(start = 12.dp, end = if (compact) 14.dp else 12.dp), horizontalAlignment = Alignment.End) {
                if (game.minutesPlayed > 0)
                    Text(
                        formatPlaytime(game.minutesPlayed, compact = true),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.text,
                        maxLines = 1,
                    )
                game.lastPlayedDate?.let {
                    Text(
                        formatLastPlayed(it),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
        status?.let {
            StatusChip(it.driver, icon = FractalIcons.Chip, modifier = Modifier.padding(end = 14.dp).widthIn(max = 160.dp))
        }
    }
}

@Composable
private fun DetailsPanel(game: Game, actions: LibraryActions, modifier: Modifier) {
    val colors = FractalTheme.colors
    val status by rememberGameStatus(game)
    Column(modifier.themedPanel().padding(16.dp)) {
      // details scroll; the actions stay pinned at the bottom
      Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        GameArt(game, Modifier.size(96.dp).clip(FractalTheme.shapes.cover))
        Spacer(Modifier.height(10.dp))
        Text(
            game.name ?: "",
            style = MaterialTheme.typography.titleLarge,
            color = colors.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(14.dp))
        DetailLine(tr("Region"), regionName(game.region))
        DetailLine(tr("Version"), "v${game.version}" + if (game.dlc > 0) " + DLC v${game.dlc}" else "")
        DetailLine(tr("Driver"), status?.driver ?: "…")
        DetailLine(
            tr("Graphic packs"),
            status?.let { if (it.activeGraphicPacks > 0) tr("{0} active", it.activeGraphicPacks) else tr("None") } ?: "…",
        )
        DetailLine(
            tr("Configuration"),
            status?.let { if (it.hasCustomProfile) tr("Own configuration") else tr("Global") } ?: "…",
        )
        DetailLine(tr("Play time"), formatPlaytime(game.minutesPlayed))
        DetailLine(tr("Last played"), formatLastPlayed(game.lastPlayedDate))
      }
      Spacer(Modifier.height(12.dp))
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
          FractalButton(
              tr("Play"),
              onClick = { actions.play(game) },
              icon = FractalIcons.Play,
              primary = true,
              modifier = Modifier.weight(1f),
          )
          FractalIconButton(FractalIcons.Tune, tr("Configure game"), onClick = { actions.configure(game) })
          FractalIconButton(FractalIcons.More, tr("More"), onClick = { actions.openMenu(game) })
      }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = FractalTheme.colors.textSecondary, modifier = Modifier.weight(0.42f))
        Text(value, style = MaterialTheme.typography.bodySmall, color = FractalTheme.colors.text, modifier = Modifier.weight(0.58f))
    }
}

// endregion
