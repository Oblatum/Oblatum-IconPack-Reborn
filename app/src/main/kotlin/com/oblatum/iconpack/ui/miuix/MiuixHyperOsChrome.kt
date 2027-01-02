package com.oblatum.iconpack.ui.miuix

import android.os.Build
import androidx.annotation.Keep
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.jahir.blueprint.R as BlueprintR
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.FloatingNavigationBar
import top.yukonga.miuix.kmp.basic.FloatingNavigationBarItem
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassBottomSheet
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassNavigationBar
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val supportsHyperOsGlass: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

/**
 * Holds the active [Backdrop] on API 33+ without referencing `miuix-blur` types in the
 * CompositionLocal signature so ART on API 24–32 never resolves `miuix-blur` classes.
 */
internal val LocalHyperOsBackdrop = staticCompositionLocalOf<Any?> { null }

/**
 * Full-screen modal sheet matching the active Miuix-backed chrome:
 * - [AppStyle.OBLATUM_PAPER]: floating translucent Xuan rice-paper sheet via [OblatumVellumBottomSheet].
 * - [AppStyle.HYPEROS] on API 33+: live frosted [GlassBottomSheet] sampling the scaffold's [Backdrop].
 * - [AppStyle.HYPEROS] on API 24–32: native MIUIX [OverlayBottomSheet] without loading `miuix-blur`.
 */
@Composable
internal fun HyperOsFullBottomSheet(
    show: Boolean,
    title: String? = null,
    onDismissRequest: () -> Unit,
    startAction: (@Composable () -> Unit)? = null,
    endAction: (@Composable () -> Unit)? = null,
    sheetMaxWidth: Dp = 640.dp,
    insideMargin: DpSize = DpSize(20.dp, 0.dp),
    vellumAlpha: Float = 0.76f,
    content: @Composable (PaddingValues) -> Unit,
) {
    if (LocalAppStyle.current == AppStyle.OBLATUM_PAPER) {
        OblatumVellumBottomSheet(
            show = show,
            title = title,
            onDismissRequest = onDismissRequest,
            backdrop = LocalHyperOsBackdrop.current,
            startAction = startAction,
            endAction = endAction,
            sheetMaxWidth = sheetMaxWidth,
            insideMargin = insideMargin,
            vellumAlpha = vellumAlpha,
            content = content,
        )
        return
    }

    if (supportsHyperOsGlass) {
        HyperOsGlassChrome.FullGlassBottomSheet(
            show = show,
            title = title,
            onDismissRequest = onDismissRequest,
            startAction = startAction,
            endAction = endAction,
            sheetMaxWidth = sheetMaxWidth,
            insideMargin = insideMargin,
            content = content,
        )
    } else {
        OverlayBottomSheet(
            show = show,
            title = title,
            startAction = startAction,
            endAction = endAction,
            sheetMaxWidth = sheetMaxWidth,
            outsideMargin = DpSize(0.dp, 0.dp),
            insideMargin = insideMargin,
            onDismissRequest = onDismissRequest,
        ) {
            content(PaddingValues(0.dp))
        }
    }
}

/**
 * Shared Miuix scaffold supporting both parallel Compose styles:
 * - [AppStyle.OBLATUM_PAPER]: progressive AGSL 360° organic-pulp Xuan top bar + floating translucent
 *   rice-paper dock with raised cotton cardstock pill (graceful matte Xuan fallback on API 24–32).
 * - [AppStyle.HYPEROS]: native MIUIX 0.9.5-rc03 liquid glass [GlassTopAppBar] + [GlassNavigationBar]
 *   on API 33+, or compat [TopAppBar] + [FloatingNavigationBar] on API 24–32.
 */
@Composable
internal fun HyperOsChromeScaffold(
    title: String,
    scrollBehavior: ScrollBehavior,
    compact: Boolean,
    isContentScrolled: Boolean = false,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    topBarBottomContent: @Composable () -> Unit = {},
    bottomTabs: List<HyperOsTab>? = null,
    selectedTab: HyperOsTab? = null,
    onSelectTab: ((HyperOsTab) -> Unit)? = null,
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    dialogs: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    if (LocalAppStyle.current == AppStyle.OBLATUM_PAPER) {
        if (supportsHyperOsGlass) {
            OblatumPaperApi33Chrome.PaperScaffold(
                title = title,
                scrollBehavior = scrollBehavior,
                compact = compact,
                isContentScrolled = isContentScrolled,
                navigationIcon = navigationIcon,
                actions = actions,
                topBarBottomContent = topBarBottomContent,
                bottomTabs = bottomTabs,
                selectedTab = selectedTab,
                onSelectTab = onSelectTab,
                bottomBar = bottomBar,
                floatingActionButton = floatingActionButton,
                dialogs = dialogs,
                content = content,
            )
        } else {
            OblatumPaperCompatScaffold(
                title = title,
                scrollBehavior = scrollBehavior,
                compact = compact,
                isContentScrolled = isContentScrolled,
                navigationIcon = navigationIcon,
                actions = actions,
                topBarBottomContent = topBarBottomContent,
                bottomTabs = bottomTabs,
                selectedTab = selectedTab,
                onSelectTab = onSelectTab,
                bottomBar = bottomBar,
                floatingActionButton = floatingActionButton,
                dialogs = dialogs,
                content = content,
            )
        }
        return
    }

    if (supportsHyperOsGlass) {
        HyperOsGlassChrome.GlassScaffold(
            title = title,
            scrollBehavior = scrollBehavior,
            compact = compact,
            isContentScrolled = isContentScrolled,
            navigationIcon = navigationIcon,
            actions = actions,
            topBarBottomContent = topBarBottomContent,
            bottomTabs = bottomTabs,
            selectedTab = selectedTab,
            onSelectTab = onSelectTab,
            bottomBar = bottomBar,
            floatingActionButton = floatingActionButton,
            dialogs = dialogs,
            content = content,
        )
    } else {
        HyperOsCompatScaffold(
            title = title,
            scrollBehavior = scrollBehavior,
            compact = compact,
            navigationIcon = navigationIcon,
            actions = actions,
            topBarBottomContent = topBarBottomContent,
            bottomTabs = bottomTabs,
            selectedTab = selectedTab,
            onSelectTab = onSelectTab,
            bottomBar = bottomBar,
            floatingActionButton = floatingActionButton,
            dialogs = dialogs,
            content = content,
        )
    }
}

/**
 * Computes a tight bottom clearance for floating navigation bars so the capsule sits cleanly just
 * above the system gesture indicator or 3-button bar instead of stacking extra outer padding.
 */
@Composable
private fun compactFloatingNavBottomPadding(): Dp {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val captionBottom = WindowInsets.captionBar.asPaddingValues().calculateBottomPadding()
    val systemBottom = maxOf(navBottom, captionBottom)
    return when {
        systemBottom <= 0.dp -> 10.dp
        systemBottom < 28.dp -> maxOf(systemBottom, 12.dp)
        else -> systemBottom + 4.dp
    }
}

/**
 * Restrained floating circular back-to-top button:
 * - [AppStyle.OBLATUM_PAPER]: floating translucent Xuan rice-paper disc button.
 * - [AppStyle.HYPEROS] on API 33+: live frosted [GlassIconButton].
 * - [AppStyle.HYPEROS] on API 24–32: tonal circular [FloatingActionButton].
 */
@Composable
internal fun HyperOsScrollTopButton(
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val style = LocalAppStyle.current
    val contentDesc = stringResource(BlueprintR.string.scroll_to_top)
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + scaleIn(tween(180), initialScale = 0.85f),
        exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.85f),
        modifier = modifier,
    ) {
        when {
            style == AppStyle.OBLATUM_PAPER -> {
                OblatumVellumCircleButton(
                    onClick = onClick,
                    backdrop = LocalHyperOsBackdrop.current,
                    size = 46.dp,
                    floatingShadow = true,
                ) {
                    MiuixIcon(
                        painter = painterResource(BlueprintR.drawable.ic_arrow_up),
                        contentDescription = contentDesc,
                        modifier = Modifier.size(20.dp),
                        tint = colors.onSurface,
                    )
                }
            }

            supportsHyperOsGlass -> {
                HyperOsGlassChrome.FloatingGlassCircleButton(onClick = onClick) {
                    MiuixIcon(
                        painter = painterResource(BlueprintR.drawable.ic_arrow_up),
                        contentDescription = contentDesc,
                        modifier = Modifier.size(20.dp),
                        tint = colors.onSurface,
                    )
                }
            }

            else -> {
                FloatingActionButton(
                    onClick = onClick,
                    shape = CircleShape,
                    containerColor = colors.surfaceContainerHigh,
                    minWidth = 46.dp,
                    minHeight = 46.dp,
                ) {
                    MiuixIcon(
                        painter = painterResource(BlueprintR.drawable.ic_arrow_up),
                        contentDescription = contentDesc,
                        modifier = Modifier.size(20.dp),
                        tint = colors.onSurface,
                    )
                }
            }
        }
    }
}

/** Isolated API 33+ Oblatum Paper scaffold sharing `miuix-blur`'s live [Backdrop] recorder. */
@Keep
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal object OblatumPaperApi33Chrome {
    @Composable
    fun PaperScaffold(
        title: String,
        scrollBehavior: ScrollBehavior,
        compact: Boolean,
        isContentScrolled: Boolean,
        navigationIcon: @Composable () -> Unit,
        actions: @Composable RowScope.() -> Unit,
        topBarBottomContent: @Composable () -> Unit,
        bottomTabs: List<HyperOsTab>?,
        selectedTab: HyperOsTab?,
        onSelectTab: ((HyperOsTab) -> Unit)?,
        bottomBar: @Composable () -> Unit,
        floatingActionButton: @Composable () -> Unit,
        dialogs: @Composable () -> Unit,
        content: @Composable (PaddingValues) -> Unit,
    ) {
        val colors = MiuixTheme.colorScheme
        val backdrop = rememberLayerBackdrop(backgroundColor = colors.surface)
        val darkBar = LocalOblatumDark.current
        val oledBar = LocalOblatumOled.current
        val bottomCanvas = when {
            darkBar && oledBar -> OblatumPaperPalette.DarkCanvasOled
            darkBar -> OblatumPaperPalette.DarkCanvas
            else -> OblatumPaperPalette.LightCanvas
        }

        CompositionLocalProvider(LocalHyperOsBackdrop provides backdrop) {
            Scaffold(
                modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
                topBar = {
                    OblatumVellumTopAppBar(
                        title = title,
                        scrollBehavior = scrollBehavior,
                        compact = compact,
                        isContentScrolled = isContentScrolled,
                        backdrop = backdrop,
                        navigationIcon = navigationIcon,
                        actions = actions,
                        bottomContent = topBarBottomContent,
                    )
                },
                bottomBar = {
                    if (bottomTabs != null && selectedTab != null && onSelectTab != null) {
                        val bottomGap = compactFloatingNavBottomPadding()
                        val horizontalInsets = WindowInsets.displayCutout
                            .union(WindowInsets.navigationBars)
                            .only(WindowInsetsSides.Horizontal)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .oblatumVellumSurface(
                                    backdrop = backdrop,
                                    shape = RectangleShape,
                                    cornerRadius = 0.dp,
                                    isCircleOrPill = false,
                                    topOnly = false,
                                    alphaOverride = if (darkBar && oledBar) 0.96f else 0.90f,
                                    progressive = true,
                                    bottomUp = true,
                                    mistColorOverride = bottomCanvas,
                                    presence = 1f,
                                    drawContour = false,
                                )
                                .windowInsetsPadding(horizontalInsets)
                                .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = bottomGap),
                            contentAlignment = Alignment.Center,
                        ) {
                            OblatumVellumDock(
                                tabs = bottomTabs,
                                selectedTab = selectedTab,
                                onSelectTab = onSelectTab,
                                backdrop = backdrop,
                            )
                        }
                    } else {
                        bottomBar()
                    }
                },
                floatingActionButton = floatingActionButton,
            ) { innerPadding ->
                dialogs()
                val layoutDirection = LocalLayoutDirection.current
                val verticalPadding = PaddingValues(
                    top = innerPadding.calculateTopPadding(),
                    bottom = innerPadding.calculateBottomPadding(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(backdrop)
                        .oblatumPaperCanvas(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = innerPadding.calculateStartPadding(layoutDirection),
                                end = innerPadding.calculateEndPadding(layoutDirection),
                            ),
                    ) {
                        content(verticalPadding)
                    }
                }
            }
        }
    }
}

@Composable
private fun OblatumPaperCompatScaffold(
    title: String,
    scrollBehavior: ScrollBehavior,
    compact: Boolean,
    isContentScrolled: Boolean,
    navigationIcon: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    topBarBottomContent: @Composable () -> Unit,
    bottomTabs: List<HyperOsTab>?,
    selectedTab: HyperOsTab?,
    onSelectTab: ((HyperOsTab) -> Unit)?,
    bottomBar: @Composable () -> Unit,
    floatingActionButton: @Composable () -> Unit,
    dialogs: @Composable () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            OblatumVellumTopAppBar(
                title = title,
                scrollBehavior = scrollBehavior,
                compact = compact,
                isContentScrolled = isContentScrolled,
                backdrop = null,
                navigationIcon = navigationIcon,
                actions = actions,
                bottomContent = topBarBottomContent,
            )
        },
        bottomBar = {
            if (bottomTabs != null && selectedTab != null && onSelectTab != null) {
                val darkBar = LocalOblatumDark.current
                val oledBar = LocalOblatumOled.current
                val bottomCanvas = when {
                    darkBar && oledBar -> OblatumPaperPalette.DarkCanvasOled
                    darkBar -> OblatumPaperPalette.DarkCanvas
                    else -> OblatumPaperPalette.LightCanvas
                }
                val bottomGap = compactFloatingNavBottomPadding()
                val horizontalInsets = WindowInsets.displayCutout
                    .union(WindowInsets.navigationBars)
                    .only(WindowInsetsSides.Horizontal)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .oblatumVellumSurface(
                            backdrop = null,
                            shape = RectangleShape,
                            cornerRadius = 0.dp,
                            isCircleOrPill = false,
                            topOnly = false,
                            alphaOverride = if (darkBar && oledBar) 0.96f else 0.90f,
                            progressive = true,
                            bottomUp = true,
                            mistColorOverride = bottomCanvas,
                            presence = 1f,
                            drawContour = false,
                        )
                        .windowInsetsPadding(horizontalInsets)
                        .padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = bottomGap),
                    contentAlignment = Alignment.Center,
                ) {
                    OblatumVellumDock(
                        tabs = bottomTabs,
                        selectedTab = selectedTab,
                        onSelectTab = onSelectTab,
                        backdrop = null,
                    )
                }
            } else {
                bottomBar()
            }
        },
        floatingActionButton = floatingActionButton,
    ) { innerPadding ->
        dialogs()
        val layoutDirection = LocalLayoutDirection.current
        val verticalPadding = PaddingValues(
            top = innerPadding.calculateTopPadding(),
            bottom = innerPadding.calculateBottomPadding(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .oblatumPaperCanvas()
                .padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                ),
        ) {
            content(verticalPadding)
        }
    }
}

/** Isolated class so ART on API 24–32 never resolves `miuix-blur`/`miuix-glass` symbols. */
@Keep
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal object HyperOsGlassChrome {
    @Composable
    fun HeaderIconButton(
        onClick: () -> Unit,
        modifier: Modifier = Modifier,
        content: @Composable () -> Unit,
    ) {
        GlassIconButton(onClick = onClick, modifier = modifier, content = content)
    }

    @Composable
    fun FloatingGlassCircleButton(
        onClick: () -> Unit,
        modifier: Modifier = Modifier,
        content: @Composable () -> Unit,
    ) {
        val backdrop = LocalHyperOsBackdrop.current as? Backdrop
        GlassIconButton(
            onClick = onClick,
            modifier = modifier.size(46.dp),
            backdrop = backdrop,
            content = content,
        )
    }

    @Composable
    fun GlassScaffold(
        title: String,
        scrollBehavior: ScrollBehavior,
        compact: Boolean,
        isContentScrolled: Boolean,
        navigationIcon: @Composable () -> Unit,
        actions: @Composable RowScope.() -> Unit,
        topBarBottomContent: @Composable () -> Unit,
        bottomTabs: List<HyperOsTab>?,
        selectedTab: HyperOsTab?,
        onSelectTab: ((HyperOsTab) -> Unit)?,
        bottomBar: @Composable () -> Unit,
        floatingActionButton: @Composable () -> Unit,
        dialogs: @Composable () -> Unit,
        content: @Composable (PaddingValues) -> Unit,
    ) {
        val colors = MiuixTheme.colorScheme
        val backdrop = rememberLayerBackdrop(backgroundColor = colors.surface)
        val navItems = bottomTabs?.map { tab ->
            GlassNavigationItem(
                icon = ImageVector.vectorResource(tab.iconRes),
                label = stringResource(tab.labelRes),
            )
        }

        CompositionLocalProvider(LocalHyperOsBackdrop provides backdrop) {
            Scaffold(
                modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
                topBar = {
                    GlassTopAppBar(
                        title = title,
                        isContentScrolled = isContentScrolled,
                        backdrop = backdrop,
                        scrollBehavior = scrollBehavior,
                        expandable = !compact,
                        progressiveBlur = true,
                        navigationIcon = navigationIcon,
                        actions = actions,
                        bottomContent = topBarBottomContent,
                    )
                },
                bottomBar = {
                    if (bottomTabs != null && navItems != null && selectedTab != null && onSelectTab != null) {
                        val tabs = bottomTabs
                        val bottomGap = compactFloatingNavBottomPadding()
                        val horizontalInsets = WindowInsets.displayCutout
                            .union(WindowInsets.navigationBars)
                            .only(WindowInsetsSides.Horizontal)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(horizontalInsets)
                                .padding(start = 14.dp, end = 14.dp, bottom = bottomGap),
                            contentAlignment = Alignment.Center,
                        ) {
                            GlassNavigationBar(
                                items = navItems,
                                selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0),
                                onSelect = { index ->
                                    tabs.getOrNull(index)?.let(onSelectTab)
                                },
                                backdrop = backdrop,
                                defaultWindowInsetsPadding = false,
                                modifier = Modifier.widthIn(max = 520.dp),
                            )
                        }
                    } else {
                        bottomBar()
                    }
                },
                floatingActionButton = floatingActionButton,
            ) { innerPadding ->
                dialogs()
                val layoutDirection = LocalLayoutDirection.current
                val verticalPadding = PaddingValues(
                    top = innerPadding.calculateTopPadding(),
                    bottom = innerPadding.calculateBottomPadding(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .layerBackdrop(backdrop),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = innerPadding.calculateStartPadding(layoutDirection),
                                end = innerPadding.calculateEndPadding(layoutDirection),
                            ),
                    ) {
                        content(verticalPadding)
                    }
                }
            }
        }
    }

    @Composable
    fun FullGlassBottomSheet(
        show: Boolean,
        title: String?,
        onDismissRequest: () -> Unit,
        startAction: (@Composable () -> Unit)?,
        endAction: (@Composable () -> Unit)?,
        sheetMaxWidth: Dp,
        insideMargin: DpSize,
        content: @Composable (PaddingValues) -> Unit,
    ) {
        val backdrop = LocalHyperOsBackdrop.current as? Backdrop
        GlassBottomSheet(
            onDismissRequest = onDismissRequest,
            show = show,
            backdrop = backdrop,
            title = title,
            startAction = startAction,
            endAction = endAction,
            sheetMaxWidth = sheetMaxWidth,
            outsideMargin = DpSize(0.dp, 0.dp),
            insideMargin = insideMargin,
            content = content,
        )
    }
}

@Composable
private fun HyperOsCompatScaffold(
    title: String,
    scrollBehavior: ScrollBehavior,
    compact: Boolean,
    navigationIcon: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    topBarBottomContent: @Composable () -> Unit,
    bottomTabs: List<HyperOsTab>?,
    selectedTab: HyperOsTab?,
    onSelectTab: ((HyperOsTab) -> Unit)?,
    bottomBar: @Composable () -> Unit,
    floatingActionButton: @Composable () -> Unit,
    dialogs: @Composable () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = title,
                expandable = !compact,
                navigationIcon = navigationIcon,
                actions = actions,
                scrollBehavior = scrollBehavior,
                bottomContent = topBarBottomContent,
            )
        },
        bottomBar = {
            if (bottomTabs != null && selectedTab != null && onSelectTab != null) {
                val bottomGap = compactFloatingNavBottomPadding()
                val horizontalInsets = WindowInsets.displayCutout
                    .union(WindowInsets.navigationBars)
                    .only(WindowInsetsSides.Horizontal)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(horizontalInsets)
                        .padding(bottom = bottomGap),
                ) {
                    FloatingNavigationBar(
                        horizontalOutSidePadding = 14.dp,
                        showDivider = false,
                        defaultWindowInsetsPadding = false,
                    ) {
                        bottomTabs.forEach { tab ->
                            FloatingNavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { onSelectTab(tab) },
                                icon = ImageVector.vectorResource(tab.iconRes),
                                label = stringResource(tab.labelRes),
                            )
                        }
                    }
                }
            } else {
                bottomBar()
            }
        },
        floatingActionButton = floatingActionButton,
    ) { innerPadding ->
        dialogs()
        val layoutDirection = LocalLayoutDirection.current
        val verticalPadding = PaddingValues(
            top = innerPadding.calculateTopPadding(),
            bottom = innerPadding.calculateBottomPadding(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    end = innerPadding.calculateEndPadding(layoutDirection),
                ),
        ) {
            content(verticalPadding)
        }
    }
}
