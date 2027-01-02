package com.oblatum.iconpack.ui.miuix

import android.graphics.drawable.Drawable
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.booleanResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.roundToIntRect
import com.oblatum.iconpack.R
import com.oblatum.iconpack.ui.community.OblatumDonateConfig
import com.oblatum.iconpack.ui.community.loadOblatumCommunitySection
import com.oblatum.iconpack.ui.community.loadOblatumDonateConfig
import dev.jahir.blueprint.R as BlueprintR
import dev.jahir.blueprint.data.models.AdaptationCoverage
import dev.jahir.blueprint.data.models.ChangelogRelease
import dev.jahir.blueprint.data.models.ExtraChannelItem
import dev.jahir.blueprint.data.models.HomeCommunityItem
import dev.jahir.blueprint.data.models.HomeCommunitySection
import dev.jahir.blueprint.data.models.ICON_CATEGORY_RECENT
import dev.jahir.blueprint.data.models.Icon
import dev.jahir.blueprint.data.models.IconSystem
import dev.jahir.blueprint.data.models.IconsCategory
import dev.jahir.blueprint.data.models.Launcher
import dev.jahir.blueprint.data.models.RequestApp
import dev.jahir.blueprint.data.models.loadChangelogReleases
import dev.jahir.frames.R as FramesR
import dev.jahir.frames.data.models.Wallpaper
import dev.jahir.frames.extensions.context.openLink
import dev.jahir.frames.ui.activities.base.BaseLicenseCheckerActivity.Companion.PLAY_STORE_LINK_PREFIX
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.DropdownImpl
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.ListPopupColumn
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.PopupPositionProvider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayListPopup
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal enum class HyperOsTab(
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
) {
    HOME(BlueprintR.string.home, BlueprintR.drawable.ic_home),
    ICONS(BlueprintR.string.icons, BlueprintR.drawable.ic_icons),
    WALLPAPERS(FramesR.string.wallpapers, FramesR.drawable.ic_wallpapers),
    APPLY(FramesR.string.apply, FramesR.drawable.ic_apply),
    REQUEST(BlueprintR.string.request, BlueprintR.drawable.ic_request),
}

internal data class MiuixMainShellState(
    val selectedTab: HyperOsTab = HyperOsTab.HOME,
    val previewIcons: List<Icon> = emptyList(),
    val wallpaper: Drawable? = null,
    val iconCount: Int = 0,
    val templateCount: Int = 0,
    val adaptationCoverage: AdaptationCoverage = AdaptationCoverage(),
    val categories: List<IconsCategory> = emptyList(),
    val iconsLoaded: Boolean = false,
    val activeSystem: IconSystem? = null,
    val showSystemStylesEntry: Boolean = false,
    val iconShapeIndex: Int = 0,
    val wallpapers: List<Wallpaper> = emptyList(),
    val wallpapersLoaded: Boolean = false,
    val launchers: List<Pair<Launcher, Boolean>> = emptyList(),
    val defaultLauncher: Launcher? = null,
    val appsToRequest: List<RequestApp> = emptyList(),
    val appsToRequestLoaded: Boolean = false,
    val selectedApps: List<RequestApp> = emptyList(),
    val animationsEnabled: Boolean = true,
    val fullResPreviews: Boolean = false,
    val showChangelog: Boolean = false,
    val statusDialog: HyperOsDialogModel? = null,
)

@Composable
internal fun MiuixMainShell(
    state: MiuixMainShellState,
    onSelectTab: (HyperOsTab) -> Unit,
    onShufflePreview: () -> Unit,
    onOpenSystemStyles: () -> Unit,
    onSelectIconShape: (Int) -> Unit,
    onApplyLauncher: (Launcher) -> Unit,
    onQuickApply: () -> Unit,
    onToggleRequestApp: (RequestApp, Boolean) -> Unit,
    onToggleSelectAll: () -> Unit,
    onScanShortcuts: (() -> Unit)? = null,
    onSendRequest: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenChangelog: () -> Unit,
    onDismissChangelog: () -> Unit,
    onDismissStatusDialog: () -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val changelogVersions = remember(context, configuration) { context.loadChangelogReleases(R.xml.changelog) }
    val latestChangelog = changelogVersions.firstOrNull()
    val homeCommunitySection = remember(context, configuration) { context.loadOblatumCommunitySection() }
    val homeDonateConfig = remember(context, configuration) { context.loadOblatumDonateConfig() }
    val catalogByResId = remember(state.categories) {
        buildMap {
            state.categories.forEach { cat ->
                cat.getIcons().forEach { icon -> putIfAbsent(icon.resId, icon) }
            }
        }
    }
    var previewedIcon by remember { mutableStateOf<Pair<Icon, String?>?>(null) }
    var previewSession by remember { mutableIntStateOf(0) }
    var showShapePicker by remember { mutableStateOf(false) }
    var showDonateSheet by rememberSaveable { mutableStateOf(false) }
    var pendingNoticeChannel by remember { mutableStateOf<ExtraChannelItem?>(null) }
    var launcherDialog by remember { mutableStateOf<Launcher?>(null) }
    var selectedIconsCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedIconsSystemSub by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedChangelogVersion by rememberSaveable { mutableStateOf<String?>(null) }
    var iconsCategorySyncToken by rememberSaveable { mutableIntStateOf(0) }
    var appliedIconsCategorySyncToken by rememberSaveable { mutableIntStateOf(-1) }
    var iconsQuery by rememberSaveable { mutableStateOf("") }
    var wallpapersQuery by rememberSaveable { mutableStateOf("") }
    var requestQuery by rememberSaveable { mutableStateOf("") }
    val homeScrollState = rememberScrollState()
    val iconsGridState = rememberLazyGridState()
    val iconsChipListState = rememberLazyListState()
    val wallpapersGridState = rememberLazyGridState()
    val applyListState = rememberLazyListState()
    val requestListState = rememberLazyListState()

    val openIconPreview: (Icon, String?, Rect?) -> Unit = { icon, cat, _ ->
        previewSession++
        previewedIcon = icon to cat
    }

    val handleExtraChannel: (ExtraChannelItem) -> Unit = { item ->
        if (item.hasNotice) {
            pendingNoticeChannel = item
        } else if (item.url.isNotBlank()) {
            context.openLink(item.url)
        }
    }

    val dialogsHost: @Composable () -> Unit = {
        MiuixIconDetailDialog(
            icon = previewedIcon?.first,
            categoryTitle = previewedIcon?.second,
            sessionId = previewSession,
            wallpaper = state.wallpaper,
            shapeIndex = state.iconShapeIndex,
            animationsEnabled = state.animationsEnabled,
            flightState = null,
            onDismiss = { previewedIcon = null },
        )

        MiuixChangelogSheet(
            show = state.showChangelog,
            versions = changelogVersions,
            catalogByResId = catalogByResId,
            shapeIndex = state.iconShapeIndex,
            animationsEnabled = state.animationsEnabled,
            onIconClick = { icon, cat ->
                onDismissChangelog()
                openIconPreview(icon, cat, null)
            },
            onViewVersionIcons = { release ->
                onDismissChangelog()
                selectedChangelogVersion = release.title
                selectedIconsCategory = ICON_CATEGORY_RECENT
                iconsCategorySyncToken++
                iconsQuery = ""
                onSelectTab(HyperOsTab.ICONS)
            },
            onOpenDonate = if (homeDonateConfig.isAvailable) {
                {
                    onDismissChangelog()
                    showDonateSheet = true
                }
            } else {
                null
            },
            onDismiss = onDismissChangelog,
        )

        MiuixIconShapeDialog(
            show = showShapePicker,
            selectedIndex = state.iconShapeIndex,
            onSelect = { index ->
                showShapePicker = false
                onSelectIconShape(index)
            },
            onDismiss = { showShapePicker = false },
        )

        MiuixDonateSheet(
            show = showDonateSheet,
            config = homeDonateConfig,
            onDismiss = { showDonateSheet = false },
        )

        val missingLauncher = launcherDialog
        val unsupportedLauncher = missingLauncher?.takeIf { !it.isActuallySupported }
        val installableLauncher = missingLauncher?.takeIf { it.isActuallySupported }

        HyperOsStatusDialog(
            model = unsupportedLauncher?.let {
                HyperOsDialogModel(
                    title = stringResource(BlueprintR.string.no_compatible_launcher_title),
                    message = stringResource(
                        BlueprintR.string.launcher_icon_packs_not_supported,
                        it.appName,
                    ),
                    positiveText = stringResource(android.R.string.ok),
                )
            },
            onDismiss = { launcherDialog = null },
        )

        OblatumDialog(
            show = installableLauncher != null,
            title = installableLauncher?.appName.orEmpty(),
            message = installableLauncher?.let {
                stringResource(BlueprintR.string.lni_content, it.appName)
            }.orEmpty(),
            secondary = stringResource(android.R.string.cancel),
            onSecondary = { launcherDialog = null },
            primary = stringResource(android.R.string.ok),
            onPrimary = {
                val targetUrl = installableLauncher?.downloadUrl(PLAY_STORE_LINK_PREFIX)
                launcherDialog = null
                if (!targetUrl.isNullOrBlank()) {
                    context.openLink(targetUrl)
                }
            },
            onDismiss = { launcherDialog = null },
        )

        val noticeItem = pendingNoticeChannel
        OblatumDialog(
            show = noticeItem != null,
            title = noticeItem?.title.orEmpty(),
            message = noticeItem?.notice.orEmpty(),
            secondary = stringResource(FramesR.string.close),
            onSecondary = { pendingNoticeChannel = null },
            primary = noticeItem?.noticeActionLabel?.ifBlank { stringResource(android.R.string.ok) }.orEmpty(),
            onPrimary = {
                val url = noticeItem?.url
                pendingNoticeChannel = null
                if (!url.isNullOrBlank()) context.openLink(url)
            },
            onDismiss = { pendingNoticeChannel = null },
        )

        HyperOsStatusDialog(
            model = state.statusDialog,
            onDismiss = onDismissStatusDialog,
        )
    }

    MiuixTopLevelScaffold(
        state = state,
        changelogReleases = changelogVersions,
        latestChangelog = latestChangelog,
        homeCommunitySection = homeCommunitySection,
        homeDonateConfig = homeDonateConfig,
        selectedChangelogVersion = selectedChangelogVersion,
        onSelectChangelogVersion = { selectedChangelogVersion = it },
        homeScrollState = homeScrollState,
        iconsGridState = iconsGridState,
        iconsChipListState = iconsChipListState,
        wallpapersGridState = wallpapersGridState,
        applyListState = applyListState,
        requestListState = requestListState,
        selectedIconsCategory = selectedIconsCategory,
        selectedIconsSystemSub = selectedIconsSystemSub,
        iconsCategorySyncToken = iconsCategorySyncToken,
        appliedIconsCategorySyncToken = appliedIconsCategorySyncToken,
        onSelectIconsCategory = { title ->
            val clearingSearch = iconsQuery.isNotBlank()
            if (clearingSearch) {
                        iconsQuery = ""
                    }
                    if (clearingSearch || !selectedIconsCategory.equals(title, ignoreCase = true)) {
                        selectedIconsCategory = title
                        iconsCategorySyncToken++
                    }
                },
                onSelectIconsSystemSub = { subTitle ->
                    if (!selectedIconsSystemSub.equals(subTitle, ignoreCase = true)) {
                        selectedIconsSystemSub = subTitle
                        iconsCategorySyncToken++
                    }
                },
                onIconsCategorySyncApplied = { appliedIconsCategorySyncToken = it },
                iconsQuery = iconsQuery,
                onIconsQueryChange = { iconsQuery = it },
                wallpapersQuery = wallpapersQuery,
                onWallpapersQueryChange = { wallpapersQuery = it },
                requestQuery = requestQuery,
                onRequestQueryChange = { requestQuery = it },
                onSelectTab = onSelectTab,
                onJumpToIconsCategory = { categoryTitle ->
                    if (categoryTitle.equals(ICON_CATEGORY_RECENT, ignoreCase = true)) {
                        selectedChangelogVersion = latestChangelog?.title
                    }
                    selectedIconsCategory = categoryTitle
                    iconsCategorySyncToken++
                    iconsQuery = ""
                    onSelectTab(HyperOsTab.ICONS)
                },
                onShufflePreview = onShufflePreview,
                onOpenSystemStyles = onOpenSystemStyles,
                onOpenShapePicker = { showShapePicker = true },
                onIconClick = openIconPreview,
                hiddenSourceIconResId = 0,
                onLauncherClick = { launcher, installed ->
                    if (installed && launcher.isActuallySupported) onApplyLauncher(launcher)
                    else launcherDialog = launcher
                },
                onQuickApply = onQuickApply,
                onToggleRequestApp = onToggleRequestApp,
                onToggleSelectAll = onToggleSelectAll,
                onScanShortcuts = onScanShortcuts,
                onSendRequest = onSendRequest,
                onOpenTemplates = onOpenTemplates,
                onOpenChangelog = onOpenChangelog,
                onOpenHelp = onOpenHelp,
                onOpenAbout = onOpenAbout,
        onOpenSettings = onOpenSettings,
        onExtraChannelClick = handleExtraChannel,
        onCommunityItemClick = { item ->
            if (item.url.isNotBlank()) context.openLink(item.url)
        },
        onOpenDonate = {
            if (homeDonateConfig.isAvailable) showDonateSheet = true
        },
        dialogs = dialogsHost,
    )
}

@Composable
private fun MiuixTopLevelScaffold(
    state: MiuixMainShellState,
    changelogReleases: List<ChangelogRelease>,
    latestChangelog: ChangelogRelease?,
    homeCommunitySection: HomeCommunitySection,
    homeDonateConfig: OblatumDonateConfig,
    selectedChangelogVersion: String?,
    onSelectChangelogVersion: (String) -> Unit,
    homeScrollState: ScrollState,
    iconsGridState: LazyGridState,
    iconsChipListState: LazyListState,
    wallpapersGridState: LazyGridState,
    applyListState: LazyListState,
    requestListState: LazyListState,
    selectedIconsCategory: String?,
    selectedIconsSystemSub: String?,
    iconsCategorySyncToken: Int,
    appliedIconsCategorySyncToken: Int,
    onSelectIconsCategory: (String) -> Unit,
    onSelectIconsSystemSub: (String) -> Unit,
    onIconsCategorySyncApplied: (Int) -> Unit,
    iconsQuery: String,
    onIconsQueryChange: (String) -> Unit,
    wallpapersQuery: String,
    onWallpapersQueryChange: (String) -> Unit,
    requestQuery: String,
    onRequestQueryChange: (String) -> Unit,
    onSelectTab: (HyperOsTab) -> Unit,
    onJumpToIconsCategory: (String) -> Unit,
    onShufflePreview: () -> Unit,
    onOpenSystemStyles: () -> Unit,
    onOpenShapePicker: () -> Unit,
    onIconClick: (Icon, String?, Rect?) -> Unit,
    hiddenSourceIconResId: Int = 0,
    onLauncherClick: (Launcher, Boolean) -> Unit,
    onQuickApply: () -> Unit,
    onToggleRequestApp: (RequestApp, Boolean) -> Unit,
    onToggleSelectAll: () -> Unit,
    onScanShortcuts: (() -> Unit)? = null,
    onSendRequest: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenChangelog: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenSettings: () -> Unit,
    onExtraChannelClick: (ExtraChannelItem) -> Unit,
    onCommunityItemClick: (HomeCommunityItem) -> Unit,
    onOpenDonate: () -> Unit,
    dialogs: @Composable () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val scrollBehavior = MiuixScrollBehavior()
    val coroutineScope = rememberCoroutineScope()
    val iconsCatalogState = rememberMiuixIconsCatalogState(
        categories = state.categories,
        changelogReleases = changelogReleases,
        selectedCategoryTitle = selectedIconsCategory,
        selectedChangelogVersion = selectedChangelogVersion,
        selectedSystemSubTitle = selectedIconsSystemSub,
    )
    val isTabScrolled by remember(state.selectedTab) {
        derivedStateOf {
            when (state.selectedTab) {
                HyperOsTab.HOME -> homeScrollState.value > 0
                HyperOsTab.ICONS -> iconsGridState.firstVisibleItemIndex > 0 ||
                    iconsGridState.firstVisibleItemScrollOffset > 0
                HyperOsTab.WALLPAPERS -> wallpapersGridState.firstVisibleItemIndex > 0 ||
                    wallpapersGridState.firstVisibleItemScrollOffset > 0
                HyperOsTab.APPLY -> applyListState.firstVisibleItemIndex > 0 ||
                    applyListState.firstVisibleItemScrollOffset > 0
                HyperOsTab.REQUEST -> requestListState.firstVisibleItemIndex > 0 ||
                    requestListState.firstVisibleItemScrollOffset > 0
            }
        }
    }
    LaunchedEffect(state.selectedTab, iconsCategorySyncToken) {
        val pendingIconsCategorySwitch = state.selectedTab == HyperOsTab.ICONS &&
            appliedIconsCategorySyncToken != iconsCategorySyncToken
        if (!pendingIconsCategorySwitch && isTabScrolled) {
            scrollBehavior.state.heightOffset = scrollBehavior.state.heightOffsetLimit
        } else {
            scrollBehavior.state.heightOffset = 0f
            scrollBehavior.state.contentOffset = 0f
        }
    }
    val compact = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height.toDp() < 480.dp || fontScale > 1.4f
    }
    val canPickShape = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        booleanResource(BlueprintR.bool.includes_adaptive_icons)
    var showOverflowMenu by remember { mutableStateOf(false) }

    val topBarTitle = when (state.selectedTab) {
        HyperOsTab.HOME -> stringResource(R.string.app_name)
        else -> stringResource(state.selectedTab.labelRes)
    }

    val overflowEntries = remember(
        state.templateCount,
        latestChangelog,
        onOpenTemplates,
        onOpenChangelog,
        onOpenSettings,
        onOpenHelp,
        onOpenAbout,
    ) {
        buildList {
            if (state.templateCount > 0) add(BlueprintR.string.templates to onOpenTemplates)
            if (latestChangelog != null) add(FramesR.string.changelog to onOpenChangelog)
            add(FramesR.string.settings to onOpenSettings)
            add(BlueprintR.string.help to onOpenHelp)
            add(FramesR.string.about to onOpenAbout)
        }
    }

    val showSendRequestFab = state.selectedTab == HyperOsTab.REQUEST && state.selectedApps.isNotEmpty()
    val showIconsScrollTopFab by remember(state.selectedTab) {
        derivedStateOf {
            state.selectedTab == HyperOsTab.ICONS && iconsGridState.firstVisibleItemIndex >= 17
        }
    }
    val fabBottomReserve = if (showSendRequestFab) 64.dp else 0.dp

    val scrollCurrentTabToTop: () -> Unit = {
        coroutineScope.launch {
            when (state.selectedTab) {
                HyperOsTab.HOME -> {
                    if (homeScrollState.value > 0) homeScrollState.animateScrollTo(0)
                }
                HyperOsTab.ICONS -> {
                    if (iconsGridState.firstVisibleItemIndex > 24) {
                        iconsGridState.scrollToItem(16)
                    }
                    iconsGridState.animateScrollToItem(0)
                }
                HyperOsTab.WALLPAPERS -> {
                    if (wallpapersGridState.firstVisibleItemIndex > 24) {
                        wallpapersGridState.scrollToItem(16)
                    }
                    wallpapersGridState.animateScrollToItem(0)
                }
                HyperOsTab.APPLY -> {
                    if (applyListState.firstVisibleItemIndex > 20) {
                        applyListState.scrollToItem(12)
                    }
                    applyListState.animateScrollToItem(0)
                }
                HyperOsTab.REQUEST -> {
                    if (requestListState.firstVisibleItemIndex > 20) {
                        requestListState.scrollToItem(12)
                    }
                    requestListState.animateScrollToItem(0)
                }
            }
            scrollBehavior.state.heightOffset = 0f
            scrollBehavior.state.contentOffset = 0f
        }
    }

    val topBarActions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
        if (state.selectedTab == HyperOsTab.ICONS && canPickShape) {
            MiuixHeaderIconButton(onClick = onOpenShapePicker) {
                MiuixIcon(
                    painter = painterResource(BlueprintR.drawable.ic_shape),
                    contentDescription = stringResource(BlueprintR.string.icon_shape),
                    modifier = Modifier.size(20.dp),
                    tint = colors.onSurface,
                )
            }
        }
        val isPaperMenu = LocalAppStyle.current == AppStyle.OBLATUM_PAPER
        var moreAnchorBounds by remember { mutableStateOf(IntRect.Zero) }
        Box(
            modifier = Modifier.onGloballyPositioned { coords ->
                moreAnchorBounds = coords.boundsInWindow().roundToIntRect()
            },
        ) {
            MiuixMoreButton(onClick = { showOverflowMenu = true })
            if (isPaperMenu) {
                OblatumVellumAnchoredPopup(
                    show = showOverflowMenu,
                    anchorBounds = moreAnchorBounds,
                    onDismissRequest = { showOverflowMenu = false },
                    minWidth = 156.dp,
                    maxWidth = 220.dp,
                ) {
                    overflowEntries.forEach { (titleRes, action) ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(OblatumSquircleShape(14.dp))
                                .clickable(enabled = showOverflowMenu) {
                                    if (!showOverflowMenu) return@clickable
                                    showOverflowMenu = false
                                    action()
                                }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                text = stringResource(titleRes),
                                style = MiuixTheme.textStyles.body1,
                                fontWeight = FontWeight.Normal,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            } else {
                OverlayListPopup(
                    show = showOverflowMenu,
                    alignment = PopupPositionProvider.Align.TopEnd,
                    onDismissRequest = { showOverflowMenu = false },
                ) {
                    ListPopupColumn {
                        overflowEntries.forEachIndexed { index, (titleRes, action) ->
                            DropdownImpl(
                                text = stringResource(titleRes),
                                optionSize = overflowEntries.size,
                                isSelected = false,
                                index = index,
                                onSelectedIndexChange = {
                                    showOverflowMenu = false
                                    action()
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    HyperOsChromeScaffold(
        title = topBarTitle,
        scrollBehavior = scrollBehavior,
        compact = compact,
        isContentScrolled = isTabScrolled,
        actions = topBarActions,
        topBarBottomContent = {
            if (state.selectedTab == HyperOsTab.ICONS) {
                MiuixIconsStickyTabBar(
                    catalogState = iconsCatalogState,
                    isSearching = iconsQuery.trim().isNotEmpty(),
                    chipListState = iconsChipListState,
                    onSelectCategoryTitle = { title ->
                        val isSameActive = iconsQuery.isBlank() &&
                            iconsCatalogState.activeCategory?.title.equals(title, ignoreCase = true)
                        if (isSameActive) {
                            scrollCurrentTabToTop()
                        } else {
                            onSelectIconsCategory(title)
                        }
                    },
                    onSelectSystemSubTitle = { subTitle ->
                        val isSameSub = iconsCatalogState.activeSystemSub?.title.equals(subTitle, ignoreCase = true)
                        if (isSameSub) {
                            scrollCurrentTabToTop()
                        } else {
                            onSelectIconsSystemSub(subTitle)
                        }
                    },
                )
            }
        },
        bottomTabs = HyperOsTab.entries,
        selectedTab = state.selectedTab,
        onSelectTab = { tab ->
            if (tab == state.selectedTab) {
                scrollCurrentTabToTop()
            } else {
                onSelectTab(tab)
            }
        },
        floatingActionButton = {
            if (showSendRequestFab) {
                val count = state.selectedApps.size
                val label = if (count == 1) {
                    stringResource(BlueprintR.string.request_icon)
                } else {
                    stringResource(BlueprintR.string.request_x_icons, count)
                }
                HyperOsPillFab(
                    iconRes = BlueprintR.drawable.ic_send_request,
                    label = label,
                    onClick = onSendRequest,
                )
            } else {
                HyperOsScrollTopButton(
                    visible = showIconsScrollTopFab,
                    onClick = scrollCurrentTabToTop,
                )
            }
        },
        dialogs = dialogs,
    ) { innerPadding ->
        when (state.selectedTab) {
            HyperOsTab.HOME -> {
                val singleInstalledTarget = remember(state.launchers, state.defaultLauncher) {
                    if (state.defaultLauncher != null) {
                        null
                    } else {
                        state.launchers
                            .filter { (launcher, installed) -> installed && launcher.isActuallySupported }
                            .map { it.first }
                            .singleOrNull()
                    }
                }
                MiuixHomeContent(
                    previewIcons = state.previewIcons,
                    categories = state.categories,
                    latestChangelog = latestChangelog,
                    wallpaper = state.wallpaper,
                    iconCount = state.iconCount,
                    adaptationCoverage = state.adaptationCoverage,
                    activeSystem = state.activeSystem,
                    showSystemStylesEntry = state.showSystemStylesEntry,
                    defaultLauncher = state.defaultLauncher,
                    installedApplyTarget = singleInstalledTarget,
                    communitySection = homeCommunitySection,
                    donateConfig = homeDonateConfig,
                    shapeIndex = state.iconShapeIndex,
                    animationsEnabled = state.animationsEnabled,
                    contentPadding = innerPadding,
                    bottomExtraPadding = 0.dp,
                    scrollState = homeScrollState,
                    hiddenSourceIconResId = hiddenSourceIconResId,
                    onShufflePreview = onShufflePreview,
                    onIconClick = { icon, bounds -> onIconClick(icon, null, bounds) },
                    onOpenCategory = { category -> onJumpToIconsCategory(category.title) },
                    onOpenChangelog = onOpenChangelog,
                    onOpenSystemStyles = onOpenSystemStyles,
                    onOpenApply = { onSelectTab(HyperOsTab.APPLY) },
                    onOpenRequest = { onSelectTab(HyperOsTab.REQUEST) },
                    onQuickApply = onQuickApply,
                    onApplyLauncher = { launcher -> onLauncherClick(launcher, true) },
                    onCommunityItemClick = onCommunityItemClick,
                    onOpenDonate = onOpenDonate,
                )
            }

            HyperOsTab.ICONS -> {
                MiuixIconsTabContent(
                    categories = state.categories,
                    catalogState = iconsCatalogState,
                    iconsLoaded = state.iconsLoaded,
                    iconCount = state.iconCount,
                    activeSystem = state.activeSystem,
                    showSystemStylesEntry = state.showSystemStylesEntry,
                    selectedChangelogVersion = selectedChangelogVersion,
                    onSelectChangelogVersion = onSelectChangelogVersion,
                    categorySyncToken = iconsCategorySyncToken,
                    appliedCategorySyncToken = appliedIconsCategorySyncToken,
                    onCategorySyncApplied = onIconsCategorySyncApplied,
                    shapeIndex = state.iconShapeIndex,
                    searchQuery = iconsQuery,
                    onSearchQueryChange = onIconsQueryChange,
                    contentPadding = innerPadding,
                    bottomExtraPadding = 0.dp,
                    gridState = iconsGridState,
                    chipListState = iconsChipListState,
                    hiddenSourceIconResId = hiddenSourceIconResId,
                    onOpenSystemStyles = onOpenSystemStyles,
                    onOpenChangelog = onOpenChangelog,
                    onIconClick = onIconClick,
                )
            }

            HyperOsTab.WALLPAPERS -> {
                MiuixWallpapersTabContent(
                    wallpapers = state.wallpapers,
                    wallpapersLoaded = state.wallpapersLoaded,
                    searchQuery = wallpapersQuery,
                    onSearchQueryChange = onWallpapersQueryChange,
                    fullResPreviews = state.fullResPreviews,
                    animationsEnabled = state.animationsEnabled,
                    contentPadding = innerPadding,
                    bottomExtraPadding = 0.dp,
                    gridState = wallpapersGridState,
                )
            }

            HyperOsTab.APPLY -> {
                MiuixApplyTabContent(
                    launchers = state.launchers,
                    defaultLauncher = state.defaultLauncher,
                    adaptationCoverage = state.adaptationCoverage,
                    contentPadding = innerPadding,
                    bottomExtraPadding = 0.dp,
                    listState = applyListState,
                    onLauncherClick = onLauncherClick,
                )
            }

            HyperOsTab.REQUEST -> {
                MiuixRequestTabContent(
                    apps = state.appsToRequest,
                    appsLoaded = state.appsToRequestLoaded,
                    selectedApps = state.selectedApps,
                    adaptationCoverage = state.adaptationCoverage,
                    searchQuery = requestQuery,
                    onSearchQueryChange = onRequestQueryChange,
                    contentPadding = innerPadding,
                    bottomExtraPadding = fabBottomReserve,
                    listState = requestListState,
                    onToggleApp = onToggleRequestApp,
                    onToggleSelectAll = onToggleSelectAll,
                    onScanShortcuts = onScanShortcuts,
                    onExtraChannelClick = onExtraChannelClick,
                )
            }
        }
    }
}

@Composable
private fun HyperOsPillFab(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
) {
    if (LocalAppStyle.current == AppStyle.OBLATUM_PAPER) {
        OblatumPrimaryButton(
            text = label,
            onClick = onClick,
            iconRes = iconRes,
            minHeight = 52.dp,
            horizontalPadding = 22.dp,
            verticalPadding = 12.dp,
        )
        return
    }
    val colors = MiuixTheme.colorScheme
    FloatingActionButton(
        onClick = onClick,
        shape = CircleShape,
        containerColor = colors.primary,
        minWidth = 56.dp,
        minHeight = 52.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MiuixIcon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = colors.onPrimary,
            )
            Text(
                text = label,
                style = MiuixTheme.textStyles.button,
                fontWeight = FontWeight.Medium,
                color = colors.onPrimary,
            )
        }
    }
}
