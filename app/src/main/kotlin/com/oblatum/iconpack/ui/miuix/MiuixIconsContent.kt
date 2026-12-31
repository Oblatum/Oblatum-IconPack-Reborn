package com.oblatum.iconpack.ui.miuix

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed as lazyRowItemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.booleanResource
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.findViewTreeLifecycleOwner
import com.oblatum.iconpack.R
import com.oblatum.iconpack.variants.label
import dev.jahir.blueprint.R as BlueprintR
import dev.jahir.blueprint.data.models.ChangelogIconChange
import dev.jahir.blueprint.data.models.ChangelogRelease
import dev.jahir.blueprint.data.models.GroupedIconCategories
import dev.jahir.blueprint.data.models.ICON_CATEGORY_RECENT
import dev.jahir.blueprint.data.models.Icon
import dev.jahir.blueprint.data.models.IconLibraryBreakdown
import dev.jahir.blueprint.data.models.IconSystem
import dev.jahir.blueprint.data.models.IconsCategory
import dev.jahir.blueprint.data.models.computeIconLibraryBreakdown
import dev.jahir.blueprint.data.models.groupIconCategories
import dev.jahir.blueprint.data.models.iconBreakdownSegmentColor
import dev.jahir.blueprint.data.models.isAllCategoryTitle
import dev.jahir.blueprint.data.models.isRecentCategoryTitle
import dev.jahir.blueprint.data.models.isSystemGroupTitle
import dev.jahir.blueprint.data.models.localizedIconCategoryTitle
import dev.jahir.blueprint.extensions.IconPreviewBackdropMode
import dev.jahir.blueprint.extensions.IconPreviewBackdropPrefs
import dev.jahir.blueprint.extensions.OnlineAppIconFetcher
import dev.jahir.blueprint.extensions.PaperShadowBuilder
import dev.jahir.blueprint.extensions.PaperStageTransform
import dev.jahir.blueprint.extensions.PaperTiltSensorController
import dev.jahir.blueprint.extensions.asAdaptive
import dev.jahir.blueprint.extensions.buildIconSearchIndex
import dev.jahir.blueprint.extensions.buildInstalledDrawableLabels
import dev.jahir.blueprint.extensions.detachedCopy
import dev.jahir.blueprint.extensions.drawableRes
import dev.jahir.blueprint.extensions.getIconDisplayName
import dev.jahir.blueprint.extensions.getIconDrawableName
import dev.jahir.blueprint.extensions.getMappedIconName
import dev.jahir.blueprint.extensions.matchesIconQuery
import dev.jahir.blueprint.extensions.openAppInStore
import dev.jahir.blueprint.extensions.openInstalledApp
import dev.jahir.blueprint.extensions.resolveIconPackages
import dev.jahir.frames.R as FramesR
import dev.jahir.frames.extensions.context.drawable
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

internal data class MiuixIconsCatalogState(
    val catalogByResId: Map<Int, Icon>,
    val latestChangelog: ChangelogRelease?,
    val releasesWithIcons: List<ChangelogRelease>,
    val grouped: GroupedIconCategories,
    val orderedCategories: List<IconsCategory>,
    val systemSubCategories: List<IconsCategory>,
    val allUniqueIcons: List<Icon>,
    val activeCategory: IconsCategory?,
    val activeCategoryIndex: Int,
    val activeSystemSub: IconsCategory?,
    val isAllCategory: Boolean,
    val isRecentCategory: Boolean,
    val isSystemCategory: Boolean,
)

@Composable
internal fun rememberMiuixIconsCatalogState(
    categories: List<IconsCategory>,
    changelogReleases: List<ChangelogRelease>,
    selectedCategoryTitle: String?,
    selectedChangelogVersion: String?,
    selectedSystemSubTitle: String?,
): MiuixIconsCatalogState {
    val context = LocalContext.current
    val catalogByResId = remember(categories) {
        buildMap {
            categories.forEach { cat ->
                cat.getIcons().forEach { icon -> putIfAbsent(icon.resId, icon) }
            }
        }
    }
    val latestChangelog = changelogReleases.firstOrNull()
    val releasesWithIcons = remember(changelogReleases) {
        changelogReleases.filter { it.hasIcons }
    }
    val latestReleaseIcons = remember(latestChangelog, catalogByResId) {
        latestChangelog?.takeIf { it.hasIcons }
            ?.resolveIcons(context, catalogByResId)
            .orEmpty()
    }
    val explicitReleaseIcons = remember(
        selectedCategoryTitle,
        selectedChangelogVersion,
        releasesWithIcons,
        catalogByResId,
    ) {
        if (selectedCategoryTitle.equals(ICON_CATEGORY_RECENT, ignoreCase = true) &&
            !selectedChangelogVersion.isNullOrBlank()
        ) {
            releasesWithIcons
                .firstOrNull { it.title.equals(selectedChangelogVersion, ignoreCase = true) }
                ?.resolveIcons(context, catalogByResId)
                .orEmpty()
        } else {
            emptyList()
        }
    }
    val recentTabIcons = if (latestReleaseIcons.isNotEmpty()) latestReleaseIcons else explicitReleaseIcons

    val grouped = remember(categories, recentTabIcons) {
        groupIconCategories(
            rawCategories = categories,
            recentOverrideIcons = recentTabIcons.takeIf { it.isNotEmpty() },
        )
    }
    val orderedCategories = grouped.primary
    val systemSubCategories = grouped.systemSubCategories
    val allUniqueIcons = grouped.allUniqueIcons

    val activeCategory = remember(orderedCategories, selectedCategoryTitle) {
        orderedCategories.firstOrNull { it.title.equals(selectedCategoryTitle, ignoreCase = true) }
            ?: orderedCategories.firstOrNull()
    }
    val activeCategoryIndex = remember(orderedCategories, activeCategory) {
        orderedCategories.indexOf(activeCategory).coerceAtLeast(0)
    }
    val activeSystemSub = remember(systemSubCategories, selectedSystemSubTitle) {
        systemSubCategories.firstOrNull { it.title.equals(selectedSystemSubTitle, ignoreCase = true) }
            ?: systemSubCategories.firstOrNull()
    }
    val isAllCategory = activeCategory != null &&
        (isAllCategoryTitle(activeCategory.title) || activeCategoryIndex == 0)
    val isRecentCategory = activeCategory != null && isRecentCategoryTitle(activeCategory.title)
    val isSystemCategory = activeCategory != null && isSystemGroupTitle(activeCategory.title)

    return remember(
        catalogByResId,
        latestChangelog,
        releasesWithIcons,
        grouped,
        activeCategory,
        activeCategoryIndex,
        activeSystemSub,
        isAllCategory,
        isRecentCategory,
        isSystemCategory,
    ) {
        MiuixIconsCatalogState(
            catalogByResId = catalogByResId,
            latestChangelog = latestChangelog,
            releasesWithIcons = releasesWithIcons,
            grouped = grouped,
            orderedCategories = orderedCategories,
            systemSubCategories = systemSubCategories,
            allUniqueIcons = allUniqueIcons,
            activeCategory = activeCategory,
            activeCategoryIndex = activeCategoryIndex,
            activeSystemSub = activeSystemSub,
            isAllCategory = isAllCategory,
            isRecentCategory = isRecentCategory,
            isSystemCategory = isSystemCategory,
        )
    }
}

@Composable
internal fun MiuixIconsStickyTabBar(
    catalogState: MiuixIconsCatalogState,
    isSearching: Boolean,
    chipListState: LazyListState,
    onSelectCategoryTitle: (String) -> Unit,
    onSelectSystemSubTitle: (String) -> Unit,
) {
    val orderedCategories = catalogState.orderedCategories
    if (orderedCategories.size <= 1) return

    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val unselectedBg = if (supportsHyperOsGlass) {
        colors.surfaceContainer.copy(alpha = 0.86f)
    } else {
        colors.surfaceContainer
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val isPaperStyle = LocalAppStyle.current == AppStyle.OBLATUM_PAPER
            LazyRow(
                state = chipListState,
                contentPadding = PaddingValues(
                    horizontal = HyperOsTokens.PageHorizontalPadding,
                    vertical = if (isPaperStyle) 2.dp else 0.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                lazyRowItemsIndexed(
                    items = orderedCategories,
                    key = { index, cat -> "${index}_${cat.title}" },
                ) { _, cat ->
                    val selected = !isSearching && catalogState.activeCategory?.title == cat.title
                    if (isPaperStyle) {
                        OblatumLaminatedTabChip(
                            text = context.localizedIconCategoryTitle(cat.title),
                            selected = selected,
                            onClick = { onSelectCategoryTitle(cat.title) },
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) colors.onSurface else unselectedBg)
                                .clickable { onSelectCategoryTitle(cat.title) }
                                .padding(horizontal = 15.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = context.localizedIconCategoryTitle(cat.title),
                                style = MiuixTheme.textStyles.footnote1,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) colors.surface else colors.onSurfaceSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = !isSearching && catalogState.isSystemCategory && catalogState.systemSubCategories.size > 1,
                enter = fadeIn(tween(180)) + expandVertically(tween(180)),
                exit = fadeOut(tween(120)) + shrinkVertically(tween(140)),
            ) {
                LazyRow(
                    contentPadding = PaddingValues(
                        horizontal = HyperOsTokens.PageHorizontalPadding,
                        vertical = if (isPaperStyle) 1.5.dp else 0.dp,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    lazyRowItemsIndexed(
                        items = catalogState.systemSubCategories,
                        key = { idx, sub -> "sub_${idx}_${sub.title}" },
                    ) { _, sub ->
                        val subSelected = catalogState.activeSystemSub?.title == sub.title
                        if (isPaperStyle) {
                            OblatumLaminatedSubChip(
                                text = "${context.localizedIconCategoryTitle(sub.title)} ${sub.count}",
                                selected = subSelected,
                                onClick = { onSelectSystemSubTitle(sub.title) },
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (subSelected) colors.primary.copy(alpha = 0.15f)
                                        else unselectedBg,
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (subSelected) colors.primary.copy(alpha = 0.45f)
                                        else colors.dividerLine.copy(alpha = 0.65f),
                                        shape = CircleShape,
                                    )
                                    .clickable { onSelectSystemSubTitle(sub.title) }
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${context.localizedIconCategoryTitle(sub.title)} ${sub.count}",
                                    style = MiuixTheme.textStyles.footnote2,
                                    fontWeight = if (subSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (subSelected) colors.primary else colors.onSurfaceSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MiuixIconsTabContent(
    categories: List<IconsCategory>,
    catalogState: MiuixIconsCatalogState,
    iconsLoaded: Boolean,
    iconCount: Int,
    activeSystem: IconSystem?,
    showSystemStylesEntry: Boolean,
    selectedChangelogVersion: String? = null,
    onSelectChangelogVersion: (String) -> Unit = {},
    categorySyncToken: Int = 0,
    appliedCategorySyncToken: Int = -1,
    onCategorySyncApplied: (Int) -> Unit = {},
    shapeIndex: Int,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    bottomExtraPadding: Dp,
    gridState: LazyGridState = rememberLazyGridState(),
    chipListState: LazyListState = rememberLazyListState(),
    hiddenSourceIconResId: Int = 0,
    onOpenSystemStyles: () -> Unit,
    onOpenChangelog: () -> Unit,
    onIconClick: (Icon, String?, Rect?) -> Unit,
) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val isPaperStyle = LocalAppStyle.current == AppStyle.OBLATUM_PAPER
    val motionEnabled = LocalOblatumMotionConfig.current.enabled
    val density = LocalDensity.current
    val columns = integerResource(BlueprintR.integer.icons_columns_count).coerceAtLeast(4)
    val showNames = booleanResource(BlueprintR.bool.icon_name_in_grid_list)
    val showBreakdown = booleanResource(BlueprintR.bool.show_icon_library_breakdown)

    val catalogByResId = catalogState.catalogByResId
    val latestChangelog = catalogState.latestChangelog
    val releasesWithIcons = catalogState.releasesWithIcons
    val orderedCategories = catalogState.orderedCategories
    val allUniqueIcons = catalogState.allUniqueIcons
    val activeCategory = catalogState.activeCategory
    val activeCategoryIndex = catalogState.activeCategoryIndex
    val activeSystemSub = catalogState.activeSystemSub
    val isAllCategory = catalogState.isAllCategory
    val isRecentCategory = catalogState.isRecentCategory
    val isSystemCategory = catalogState.isSystemCategory

    val activeRelease = remember(releasesWithIcons, selectedChangelogVersion, latestChangelog) {
        releasesWithIcons.firstOrNull { it.title.equals(selectedChangelogVersion, ignoreCase = true) }
            ?: releasesWithIcons.firstOrNull()
            ?: latestChangelog
    }
    var recentChangeFilter by rememberSaveable(activeRelease?.title) { mutableStateOf<String?>(null) }
    val activeChangeEnum = remember(recentChangeFilter) {
        when (recentChangeFilter) {
            "added" -> ChangelogIconChange.ADDED
            "updated" -> ChangelogIconChange.UPDATED
            else -> null
        }
    }
    val activeReleaseIcons = remember(activeRelease, activeChangeEnum, catalogByResId) {
        activeRelease?.takeIf { it.hasIcons }
            ?.resolveIcons(context, catalogByResId, activeChangeEnum)
            .orEmpty()
    }

    val breakdown = remember(categories) {
        context.computeIconLibraryBreakdown(categories)
    }

    val iconCategoryLookup = remember(categories) {
        val map = HashMap<Int, String>()
        val prioritized = categories.filter {
            !isAllCategoryTitle(it.title) && !isRecentCategoryTitle(it.title)
        } + categories.filter { isRecentCategoryTitle(it.title) }
        prioritized.forEach { cat ->
            cat.getIcons().forEach { icon -> map.putIfAbsent(icon.resId, cat.title) }
        }
        map
    }

    val installedLabels by produceState<Map<String, String>>(initialValue = emptyMap(), context) {
        value = withContext(Dispatchers.IO) { context.buildInstalledDrawableLabels() }
    }
    val searchIndex = remember(allUniqueIcons, installedLabels) {
        context.buildIconSearchIndex(allUniqueIcons, installedLabels)
    }

    LaunchedEffect(activeCategory?.title, categorySyncToken, orderedCategories.size) {
        if (orderedCategories.isNotEmpty() &&
            activeCategory != null &&
            appliedCategorySyncToken != categorySyncToken
        ) {
            onCategorySyncApplied(categorySyncToken)
            if (gridState.firstVisibleItemIndex > 0 || gridState.firstVisibleItemScrollOffset > 0) {
                gridState.scrollToItem(0)
            }
            if (activeCategoryIndex in orderedCategories.indices) {
                launch { chipListState.animateScrollToItem(activeCategoryIndex) }
            }
        }
    }

    val trimmed = searchQuery.trim()
    val visibleIcons = remember(
        activeCategory,
        isSystemCategory,
        activeSystemSub,
        isRecentCategory,
        activeReleaseIcons,
        allUniqueIcons,
        trimmed,
        searchIndex,
    ) {
        when {
            trimmed.isNotEmpty() -> allUniqueIcons.filter { context.matchesIconQuery(it, trimmed, searchIndex) }
            isSystemCategory -> activeSystemSub?.getIcons() ?: activeCategory?.getIcons().orEmpty()
            isRecentCategory && activeReleaseIcons.isNotEmpty() -> activeReleaseIcons
            else -> activeCategory?.getIcons().orEmpty()
        }
    }

    // Directional cotton-card slide when switching category chips in Oblatum Paper (never while typing search!)
    val subIndex = remember(catalogState.systemSubCategories, activeSystemSub) {
        catalogState.systemSubCategories.indexOf(activeSystemSub).coerceAtLeast(0)
    }
    val catCompositeKey = "${activeCategory?.title.orEmpty()}_${if (isSystemCategory) activeSystemSub?.title.orEmpty() else ""}"
    val catCompositeOrder = activeCategoryIndex * 100 + if (isSystemCategory) subIndex else 0
    val catSwapAnim = remember { Animatable(1f) }
    var lastCatKey by remember { mutableStateOf(catCompositeKey) }
    var lastCatOrder by remember { mutableIntStateOf(catCompositeOrder) }
    var catSwapDir by remember { mutableFloatStateOf(1f) }

    LaunchedEffect(catCompositeKey, isPaperStyle, motionEnabled) {
        if (catCompositeKey != lastCatKey) {
            val prevOrder = lastCatOrder
            lastCatKey = catCompositeKey
            lastCatOrder = catCompositeOrder
            if (isPaperStyle && motionEnabled && trimmed.isEmpty()) {
                catSwapDir = if (catCompositeOrder >= prevOrder) 1f else -1f
                catSwapAnim.snapTo(0f)
                catSwapAnim.animateTo(1f, OblatumMotionSpecs.ExtractDeck, initialVelocity = 0.8f)
            } else {
                catSwapAnim.snapTo(1f)
            }
        }
    }
    val catSlideMaxPx = with(density) { 14.dp.toPx() }

    val totalForHint = remember(iconCount, allUniqueIcons.size) {
        val count = if (iconCount > 0) iconCount else allUniqueIcons.size
        if (count > 0) NumberFormat.getIntegerInstance().format(count) else null
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(columns),
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize()
                .overScrollVertical()
                .scrollEndHaptic(),
            contentPadding = PaddingValues(
                start = HyperOsTokens.PageHorizontalPadding,
                end = HyperOsTokens.PageHorizontalPadding,
                top = contentPadding.calculateTopPadding() + 4.dp,
                bottom = contentPadding.calculateBottomPadding() + bottomExtraPadding + 8.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Search -> Slim Breakdown -> Slim System Style / Changelog (top category tabs are pinned in TopAppBar)
            item(
                key = "icons_header_block",
                span = { GridItemSpan(maxLineSpan) },
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MiuixSearchField(
                        query = searchQuery,
                        onQueryChange = onSearchQueryChange,
                        placeholder = if (totalForHint != null) {
                            stringResource(R.string.icons_search_hint_count, totalForHint)
                        } else {
                            stringResource(BlueprintR.string.search_icons)
                        },
                    )

                    // Slim Apple-Storage-style Breakdown Strip (only on All when not searching)
                    if (trimmed.isEmpty() && isAllCategory && showBreakdown && breakdown.hasData) {
                        IconsBreakdownCard(breakdown = breakdown)
                    }

                    // Slim single-row System Icon Style banner (shown on All & System)
                    if (trimmed.isEmpty() && (isAllCategory || isSystemCategory) && showSystemStylesEntry) {
                        IconsSlimSystemStyleRow(
                            active = activeSystem,
                            onOpen = onOpenSystemStyles,
                        )
                    } else if (trimmed.isEmpty() && isRecentCategory && activeRelease != null) {
                        IconsReleaseControlCard(
                            releases = releasesWithIcons.ifEmpty { listOf(activeRelease) },
                            selectedRelease = activeRelease,
                            selectedFilter = recentChangeFilter,
                            onSelectRelease = { rel ->
                                onSelectChangelogVersion(rel.title)
                                recentChangeFilter = null
                            },
                            onSelectFilter = { recentChangeFilter = it },
                            onOpenFullChangelog = onOpenChangelog,
                        )
                    }

                    if (trimmed.isNotEmpty()) {
                        val formattedVisible = NumberFormat.getIntegerInstance().format(visibleIcons.size)
                        Text(
                            text = stringResource(R.string.icons_matched_count, formattedVisible),
                            style = MiuixTheme.textStyles.footnote1,
                            color = colors.onSurfaceVariantSummary,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                }
            }

            // 2. Full-bleed direct visual icon gallery
            if (visibleIcons.isEmpty()) {
                item(
                    key = "icons_empty",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    MiuixEmptyState(
                        message = if (!iconsLoaded && trimmed.isEmpty()) {
                            stringResource(R.string.hyperos_loading)
                        } else {
                            stringResource(R.string.hyperos_no_icons_found)
                        },
                    )
                }
            } else {
                itemsIndexed(
                    items = visibleIcons,
                    key = { index, icon -> "${activeCategory?.title.orEmpty()}_${index}_${icon.resId}_${icon.name}" },
                ) { _, icon ->
                    IconGridCell(
                        icon = icon,
                        shapeIndex = shapeIndex,
                        showName = showNames,
                        hiddenForFlight = false,
                        modifier = if (isPaperStyle && motionEnabled) {
                            Modifier.graphicsLayer {
                                val t = catSwapAnim.value.coerceIn(0f, 1f)
                                if (t < 0.999f) {
                                    translationX = (1f - t) * catSwapDir * catSlideMaxPx
                                    alpha = 0.78f + 0.22f * t
                                }
                            }
                        } else {
                            Modifier
                        },
                        onClick = { bounds ->
                            val activeCatTitle = when {
                                trimmed.isNotEmpty() -> null
                                isSystemCategory -> activeSystemSub?.title?.takeIf {
                                    !it.equals("System All", ignoreCase = true)
                                } ?: iconCategoryLookup[icon.resId]
                                else -> activeCategory?.title?.takeIf { !isAllCategoryTitle(it) }
                            }
                            onIconClick(icon, activeCatTitle ?: iconCategoryLookup[icon.resId], bounds)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun IconsBreakdownCard(
    breakdown: IconLibraryBreakdown,
) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val formattedTotal = remember(breakdown.total) {
        NumberFormat.getIntegerInstance().format(breakdown.total)
    }
    val accentArgb = colors.primary.toArgb()
    val otherArgb = colors.onSurface.copy(alpha = if (dark) 0.28f else 0.20f).toArgb()
    val segments = remember(breakdown.segments) {
        breakdown.segments.filter { it.count > 0 }
    }
    val coloredSegments = remember(segments, dark, accentArgb, otherArgb) {
        segments.mapIndexed { idx, seg ->
            seg to Color(
                iconBreakdownSegmentColor(
                    index = idx,
                    isOther = seg.isOther,
                    darkSurface = dark,
                    accentColor = accentArgb,
                    otherColor = otherArgb,
                ),
            )
        }
    }

    OblatumSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = HyperOsTokens.CardCornerRadius,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(BlueprintR.string.icon_library_count_unit, formattedTotal),
                    style = MiuixTheme.textStyles.headline1,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 1,
                )
                if (breakdown.categoryCount > 0) {
                    Text(
                        text = stringResource(BlueprintR.string.icon_library_category_count, breakdown.categoryCount),
                        style = MiuixTheme.textStyles.footnote2,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 1,
                    )
                }
            }

            if (coloredSegments.isNotEmpty()) {
                val barGap = if (coloredSegments.size > 6) 2.dp else 3.dp
                val minWeight = if (coloredSegments.size > 6) 0.018f else 0.03f
                val totalF = breakdown.total.coerceAtLeast(1).toFloat()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp),
                    horizontalArrangement = Arrangement.spacedBy(barGap),
                ) {
                    coloredSegments.forEach { (seg, segColor) ->
                        Box(
                            modifier = Modifier
                                .weight((seg.count / totalF).coerceAtLeast(minWeight))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(segColor),
                        )
                    }
                }

                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    coloredSegments.forEach { (seg, segColor) ->
                        val title = context.localizedIconCategoryTitle(seg.title)
                        BreakdownLegendDot(
                            color = segColor,
                            label = stringResource(BlueprintR.string.icon_library_seg_item, title, seg.count),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BreakdownLegendDot(
    color: Color,
    label: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
        )
    }
}

@Composable
private fun IconsSlimSystemStyleRow(
    active: IconSystem?,
    onOpen: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val previewNames = remember(active) { active?.preview?.take(3).orEmpty() }
    OblatumSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = HyperOsTokens.CardCornerRadius,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpen)
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.icon_styles),
                    style = MiuixTheme.textStyles.body2,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = active?.label ?: stringResource(R.string.icon_read_error),
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                previewNames.forEach { resName ->
                    AndroidView(
                        factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
                        modifier = Modifier.size(21.dp),
                        update = { view ->
                            if (view.tag != resName) {
                                view.tag = resName
                                val id = view.context.drawableRes(resName)
                                if (id != 0) view.setImageResource(id) else view.setImageDrawable(null)
                            }
                        },
                    )
                }
                Symbol(
                    symbol = MiuixIcons.Symbol.ChevronForward,
                    contentDescription = null,
                    modifier = Modifier
                        .padding(start = 2.dp)
                        .size(14.dp),
                    tint = colors.onSurfaceVariantSummary,
                )
            }
        }
    }
}

@Composable
private fun IconsReleaseControlCard(
    releases: List<ChangelogRelease>,
    selectedRelease: ChangelogRelease,
    selectedFilter: String?,
    onSelectRelease: (ChangelogRelease) -> Unit,
    onSelectFilter: (String?) -> Unit,
    onOpenFullChangelog: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    OblatumSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = HyperOsTokens.CardCornerRadius,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (releases.size > 1) {
                val isPaperRel = LocalAppStyle.current == AppStyle.OBLATUM_PAPER
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = if (isPaperRel) 1.5.dp else 0.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    lazyRowItemsIndexed(
                        items = releases,
                        key = { idx, rel -> "rel_${idx}_${rel.title}" },
                    ) { _, rel ->
                        val active = rel.title.equals(selectedRelease.title, ignoreCase = true)
                        if (isPaperRel) {
                            OblatumLaminatedSubChip(
                                text = rel.title,
                                selected = active,
                                onClick = { onSelectRelease(rel) },
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (active) colors.onSurface else colors.surfaceContainerHigh,
                                    )
                                    .clickable { onSelectRelease(rel) }
                                    .padding(horizontal = 11.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = rel.title,
                                    style = MiuixTheme.textStyles.footnote2,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (active) colors.surface else colors.onSurfaceSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenFullChangelog),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = selectedRelease.title,
                            style = MiuixTheme.textStyles.body2,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                            maxLines = 1,
                        )
                        if (selectedRelease.date.isNotBlank()) {
                            Text(
                                text = selectedRelease.date,
                                style = MiuixTheme.textStyles.footnote2,
                                color = colors.onSurfaceVariantSummary,
                                maxLines = 1,
                            )
                        }
                    }
                    if (selectedRelease.displaySummary.isNotBlank()) {
                        Text(
                            text = selectedRelease.displaySummary,
                            style = MiuixTheme.textStyles.footnote1,
                            color = colors.onSurfaceVariantSummary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = stringResource(BlueprintR.string.changelog_view_full),
                        style = MiuixTheme.textStyles.footnote2,
                        color = colors.primary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                    )
                    Symbol(
                        symbol = MiuixIcons.Symbol.ChevronForward,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp),
                        tint = colors.primary,
                    )
                }
            }

            if (selectedRelease.addedCount > 0 && selectedRelease.updatedCount > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    val total = selectedRelease.addedCount + selectedRelease.updatedCount
                    ReleaseChangeFilterPill(
                        text = stringResource(BlueprintR.string.changelog_all_count, total),
                        selected = selectedFilter == null,
                        onClick = { onSelectFilter(null) },
                    )
                    ReleaseChangeFilterPill(
                        text = stringResource(BlueprintR.string.changelog_added_count, selectedRelease.addedCount),
                        selected = selectedFilter == "added",
                        onClick = { onSelectFilter("added") },
                    )
                    ReleaseChangeFilterPill(
                        text = stringResource(BlueprintR.string.changelog_updated_count, selectedRelease.updatedCount),
                        selected = selectedFilter == "updated",
                        onClick = { onSelectFilter("updated") },
                    )
                }
            }
        }
    }
}

@Composable
private fun ReleaseChangeFilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    if (LocalAppStyle.current == AppStyle.OBLATUM_PAPER) {
        OblatumLaminatedSubChip(
            text = text,
            selected = selected,
            onClick = onClick,
        )
        return
    }
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(
                if (selected) colors.primary.copy(alpha = 0.14f)
                else colors.surfaceContainer,
            )
            .border(
                width = 1.dp,
                color = if (selected) colors.primary.copy(alpha = 0.45f)
                else colors.dividerLine.copy(alpha = 0.65f),
                shape = CircleShape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote2,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.primary else colors.onSurfaceSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun IconGridCell(
    icon: Icon,
    shapeIndex: Int,
    showName: Boolean,
    hiddenForFlight: Boolean = false,
    onClick: (Rect?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var iconBounds by remember(icon.resId) { mutableStateOf<Rect?>(null) }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick(iconBounds) }
            .padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PackIconImage(
            icon = icon,
            shapeIndex = shapeIndex,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .onGloballyPositioned { iconBounds = it.boundsInWindow() }
                .graphicsLayer { alpha = if (hiddenForFlight) 0f else 1f },
        )
        if (showName) {
            val cellContext = LocalContext.current
            val label = remember(icon) {
                val entry = cellContext.getIconDrawableName(icon)
                entry?.let { cellContext.getMappedIconName(it) } ?: icon.name
            }
            Text(
                text = label,
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

private data class ResolvedIconDetails(
    val resId: Int,
    val displayName: String,
    val themedDrawable: Drawable?,
    val themedBitmap: Bitmap?,
    val themedShadow: Bitmap?,
    val originalDrawable: Drawable?,
    val originalBitmap: Bitmap?,
    val originalShadow: Bitmap?,
    val installedPackage: String?,
    val installedComponent: String?,
    val primaryPackage: String?,
)

private data class PreviewLoadQuad(
    val title: String,
    val drawable: Drawable?,
    val bitmap: Bitmap?,
    val shadow: Bitmap?,
)

private fun Drawable.toPreviewBitmap(maxPx: Int = 384): Bitmap? = runCatching {
    val iw = intrinsicWidth
    val ih = intrinsicHeight
    val (w, h) = if (iw > 0 && ih > 0) {
        val scale = maxPx.toFloat() / maxOf(iw, ih).toFloat()
        (iw * scale).toInt().coerceIn(64, maxPx) to (ih * scale).toInt().coerceIn(64, maxPx)
    } else {
        maxPx to maxPx
    }
    toBitmap(width = w, height = h, config = Bitmap.Config.ARGB_8888)
}.getOrNull()

/**
 * Proposal 1A + Thin 3D Wallpaper Pedestal + P1 Logo Zoom/Pan Gesture Sheet:
 * - Clean top header (title + quiet status subtitle + far-right close X, zero tabs near drag handle)
 * - Thin 24dp rounded wallpaper card acting as a lightweight 3D pedestal (±10° at 1x -> ±5° zoomed)
 * - Floating thin die-cut icon with contour soft cast shadow & gentle matte sheen (zero thick brick walls)
 * - P1 gesture arbitration: 1x single-finger swipe dismisses sheet cleanly; 2-finger pinch zooms 1x..3.2x;
 *   >1x enables 360° single-finger pan; double-tap toggles 2.0x / reset; zero single-tap triggers
 * - Compact centered "<AppName> | Original" segmented pill + hairline + native MIUIX 16dp TextButtons
 */
@Composable
internal fun MiuixIconDetailDialog(
    icon: Icon?,
    categoryTitle: String? = null,
    sessionId: Int = 0,
    wallpaper: Drawable? = null,
    shapeIndex: Int,
    animationsEnabled: Boolean = true,
    flightState: OblatumSharedIconFlightState? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val view = LocalView.current
    val density = LocalDensity.current
    val colors = MiuixTheme.colorScheme
    val isPaperStyle = LocalAppStyle.current == AppStyle.OBLATUM_PAPER
    val motionEnabled = animationsEnabled && LocalOblatumMotionConfig.current.enabled
    val dark = if (isPaperStyle) LocalOblatumDark.current else isSystemInDarkTheme()
    val appName = stringResource(R.string.app_name)
    val installedStatusLabel = stringResource(BlueprintR.string.icon_status_installed)
    val scope = rememberCoroutineScope()
    val stageWallpaper = remember(wallpaper, configuration) {
        wallpaper?.detachedCopy(context.resources)
    }
    val stageWallpaperBitmap = if (isPaperStyle) {
        rememberDrawableAsImageBitmap(stageWallpaper, maxDimensionPx = 960)
    } else {
        null
    }
    val packGeneration = PackIconCache.generation

    var lastShownIcon by remember { mutableStateOf<Icon?>(null) }
    var lastCategoryTitle by remember { mutableStateOf<String?>(null) }
    val isVisible = icon != null
    val latestVisible by rememberUpdatedState(isVisible)
    val latestAnimationsEnabled by rememberUpdatedState(motionEnabled)
    SideEffect {
        if (icon != null) {
            lastShownIcon = icon
            lastCategoryTitle = categoryTitle
        }
    }
    val activeIcon = icon ?: lastShownIcon
    val activeCategory = if (icon != null) categoryTitle else lastCategoryTitle

    var showOriginal by remember(activeIcon?.resId, sessionId) { mutableStateOf(false) }
    val stageEntranceScale = remember(activeIcon?.resId, sessionId) { Animatable(if (isPaperStyle && motionEnabled) 0.94f else 1f) }

    LaunchedEffect(activeIcon?.resId, sessionId, motionEnabled) {
        if (isPaperStyle && motionEnabled) {
            stageEntranceScale.snapTo(0.94f)
            stageEntranceScale.animateTo(1f, OblatumMotionSpecs.TapCrisp)
        } else {
            stageEntranceScale.snapTo(1f)
        }
    }

    val handleDismiss: () -> Unit = {
        onDismiss()
    }
    var backdropMode by remember(activeIcon?.resId, sessionId, wallpaper != null, dark) {
        mutableStateOf(
            IconPreviewBackdropPrefs.load(
                context = context,
                hasWallpaper = wallpaper != null,
                isDarkSurface = dark,
            ),
        )
    }

    // Gyroscope 3D normalized tilt [-1..1] — read ONLY inside graphicsLayer/drawBehind to avoid
    // 60–120 Hz full-sheet recompositions!
    val tiltXState = remember { mutableFloatStateOf(0f) }
    val tiltYState = remember { mutableFloatStateOf(0f) }

    val lifecycleOwner: LifecycleOwner? = remember(view, context) {
        view.findViewTreeLifecycleOwner() ?: (context as? LifecycleOwner)
    }
    DisposableEffect(isVisible, animationsEnabled, lifecycleOwner, context) {
        if (!isVisible || !animationsEnabled) {
            tiltXState.floatValue = 0f
            tiltYState.floatValue = 0f
            return@DisposableEffect onDispose { }
        }
        val controller = PaperTiltSensorController(context) { nx, ny ->
            tiltXState.floatValue = nx
            tiltYState.floatValue = ny
        }
        val owner = lifecycleOwner
        if (owner == null || owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            controller.start(enabled = true)
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> controller.start(enabled = true)
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> controller.stop()
                else -> Unit
            }
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose {
            owner?.lifecycle?.removeObserver(observer)
            controller.stop()
            tiltXState.floatValue = 0f
            tiltYState.floatValue = 0f
        }
    }

    // Logo zoom & pan state: Animatables for smooth spring settles + synchronous drag float states
    // so 120 Hz pinch/pan incurs ZERO coroutine allocations and ZERO snapTo races.
    val zoomAnim = remember(activeIcon?.resId, sessionId) { Animatable(1f) }
    val offsetXAnim = remember(activeIcon?.resId, sessionId) { Animatable(0f) }
    val offsetYAnim = remember(activeIcon?.resId, sessionId) { Animatable(0f) }
    val dragActiveState = remember(activeIcon?.resId, sessionId) { mutableStateOf(false) }
    val dragZoomState = remember(activeIcon?.resId, sessionId) { mutableFloatStateOf(1f) }
    val dragOffsetXState = remember(activeIcon?.resId, sessionId) { mutableFloatStateOf(0f) }
    val dragOffsetYState = remember(activeIcon?.resId, sessionId) { mutableFloatStateOf(0f) }
    val lastMultiTouchMs = remember { mutableLongStateOf(0L) }
    var transformAnimJob by remember(activeIcon?.resId, sessionId) { mutableStateOf<Job?>(null) }
    var stageSizePx by remember { mutableStateOf(IntSize.Zero) }

    fun liveZoom(): Float = if (dragActiveState.value) dragZoomState.floatValue else zoomAnim.value
    fun liveOffsetX(): Float = if (dragActiveState.value) dragOffsetXState.floatValue else offsetXAnim.value
    fun liveOffsetY(): Float = if (dragActiveState.value) dragOffsetYState.floatValue else offsetYAnim.value

    LaunchedEffect(isVisible) {
        if (!isVisible) {
            transformAnimJob?.cancel()
            dragActiveState.value = false
            dragZoomState.floatValue = 1f
            dragOffsetXState.floatValue = 0f
            dragOffsetYState.floatValue = 0f
            zoomAnim.snapTo(1f)
            offsetXAnim.snapTo(0f)
            offsetYAnim.snapTo(0f)
        }
    }

    fun resetTransform(animated: Boolean = true) {
        transformAnimJob?.cancel()
        val startZ = liveZoom()
        val startX = liveOffsetX()
        val startY = liveOffsetY()
        val shouldAnimate = animated && latestAnimationsEnabled
        transformAnimJob = scope.launch {
            if (shouldAnimate) {
                zoomAnim.snapTo(startZ)
                offsetXAnim.snapTo(startX)
                offsetYAnim.snapTo(startY)
                dragActiveState.value = false
                val spec = spring<Float>(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                )
                launch { zoomAnim.animateTo(1f, spec) }
                launch { offsetXAnim.animateTo(0f, spec) }
                launch { offsetYAnim.animateTo(0f, spec) }
            } else {
                zoomAnim.snapTo(1f)
                offsetXAnim.snapTo(0f)
                offsetYAnim.snapTo(0f)
                dragActiveState.value = false
            }
        }
    }

    fun toggleDoubleTapZoom() {
        val nowMs = android.os.SystemClock.uptimeMillis()
        if (nowMs - lastMultiTouchMs.longValue < 320L) return
        val startZ = liveZoom()
        val startX = liveOffsetX()
        val startY = liveOffsetY()
        val zoomed = PaperStageTransform.isZoomedOrOffset(startZ, startX, startY)
        if (zoomed) {
            resetTransform(animated = true)
        } else {
            transformAnimJob?.cancel()
            val shouldAnimate = latestAnimationsEnabled
            transformAnimJob = scope.launch {
                if (shouldAnimate) {
                    zoomAnim.snapTo(startZ)
                    offsetXAnim.snapTo(startX)
                    offsetYAnim.snapTo(startY)
                    dragActiveState.value = false
                    val spec = spring<Float>(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    )
                    launch { zoomAnim.animateTo(PaperStageTransform.DOUBLE_TAP_ZOOM, spec) }
                    launch { offsetXAnim.animateTo(0f, spec) }
                    launch { offsetYAnim.animateTo(0f, spec) }
                } else {
                    zoomAnim.snapTo(PaperStageTransform.DOUBLE_TAP_ZOOM)
                    offsetXAnim.snapTo(0f)
                    offsetYAnim.snapTo(0f)
                    dragActiveState.value = false
                }
            }
        }
    }

    val details by produceState<ResolvedIconDetails?>(
        initialValue = null,
        key1 = activeIcon?.resId,
        key2 = shapeIndex,
        key3 = "${packGeneration}_$sessionId",
    ) {
        val current = activeIcon
        if (current == null) {
            value = null
            return@produceState
        }
        // Clear previous icon details immediately when switching to a different icon so stale
        // titles/buttons never bleed through during async resolution.
        if (value != null && value?.resId != current.resId) {
            value = null
        }
        val (initialTitle, themed, themedBitmap, themedShadow) = withContext(Dispatchers.Default) {
            val title = runCatching { context.getIconDisplayName(current) }.getOrDefault(current.name)
            val drawable = runCatching {
                context.drawable(current.resId)?.asAdaptive(context)?.first
            }.getOrNull()
            val bmp = drawable?.toPreviewBitmap(384)
            val shadow = runCatching {
                PaperShadowBuilder.buildSoftShadow(drawable, canvasSizePx = 160, blurRadiusPx = 9)
            }.getOrNull()
            PreviewLoadQuad(title, drawable, bmp, shadow)
        }
        value = ResolvedIconDetails(
            resId = current.resId,
            displayName = initialTitle,
            themedDrawable = themed,
            themedBitmap = themedBitmap,
            themedShadow = themedShadow,
            originalDrawable = null,
            originalBitmap = null,
            originalShadow = null,
            installedPackage = null,
            installedComponent = null,
            primaryPackage = null,
        )

        val resolution = withContext(Dispatchers.IO) {
            runCatching { context.resolveIconPackages(current) }.getOrNull()
        }
        val installedPkg = resolution?.installedPackage
        val installedComp = resolution?.installedComponent
        val primaryPkg = resolution?.primaryPackage ?: resolution?.storePackage
        value = ResolvedIconDetails(
            resId = current.resId,
            displayName = initialTitle,
            themedDrawable = themed,
            themedBitmap = themedBitmap,
            themedShadow = themedShadow,
            originalDrawable = null,
            originalBitmap = null,
            originalShadow = null,
            installedPackage = installedPkg,
            installedComponent = installedComp,
            primaryPackage = primaryPkg,
        )

        if (resolution != null) {
            val (orig, origBmp, origShadow) = withContext(Dispatchers.IO) {
                val resolvedOrig = runCatching {
                    OnlineAppIconFetcher.resolveOriginalIcon(context, resolution)?.drawable
                }.getOrNull()
                val bmp = resolvedOrig?.toPreviewBitmap(384)
                val shadow = runCatching {
                    PaperShadowBuilder.buildSoftShadow(resolvedOrig, canvasSizePx = 144, blurRadiusPx = 6)
                }.getOrNull()
                Triple(resolvedOrig, bmp, shadow)
            }
            if (orig != null) {
                value = ResolvedIconDetails(
                    resId = current.resId,
                    displayName = initialTitle,
                    themedDrawable = themed,
                    themedBitmap = themedBitmap,
                    themedShadow = themedShadow,
                    originalDrawable = orig,
                    originalBitmap = origBmp,
                    originalShadow = origShadow,
                    installedPackage = installedPkg,
                    installedComponent = installedComp,
                    primaryPackage = primaryPkg,
                )
            }
        }
    }

    HyperOsFullBottomSheet(
        show = isVisible,
        title = null,
        onDismissRequest = handleDismiss,
        insideMargin = DpSize(20.dp, 0.dp),
    ) { sheetPadding ->
        val info = details?.takeIf { it.resId == activeIcon?.resId }
        val hasOriginal = info?.originalDrawable != null
        val showingOriginal = hasOriginal && showOriginal
        val isInstalled = !info?.installedPackage.isNullOrBlank()
        val primaryPkg = info?.primaryPackage?.takeIf { it.isNotBlank() }

        val subtitle = remember(activeCategory, isInstalled, installedStatusLabel, configuration) {
            val catLabel = activeCategory
                ?.takeIf { it.isNotBlank() && !it.equals("All", ignoreCase = true) }
                ?.let { context.localizedIconCategoryTitle(it) }
            val statusLabel = if (isInstalled) installedStatusLabel else null
            listOfNotNull(catLabel, statusLabel).joinToString(" · ")
        }

        // Discrete derived states so composition only triggers when inspecting flips or 0.1x label changes
        val isInspecting by remember(activeIcon?.resId, sessionId) {
            derivedStateOf {
                PaperStageTransform.isZoomedOrOffset(liveZoom(), liveOffsetX(), liveOffsetY())
            }
        }
        val zoomBadgeText by remember(activeIcon?.resId, sessionId) {
            derivedStateOf {
                String.format(Locale.US, "%.1f×", liveZoom().coerceAtLeast(1f))
            }
        }

        val iconBaseSizeDp = 108.dp
        val iconBasePx = with(density) { iconBaseSizeDp.toPx() }
        val shadowBaseSizeDp = iconBaseSizeDp / PaperShadowBuilder.CONTENT_RATIO
        val floatParallaxBasePx = with(density) { (if (showingOriginal) 4.5.dp else 15.dp).toPx() }
        val shadowShiftBasePx = with(density) { (if (showingOriginal) 6.dp else 18.dp).toPx() }
        val baseShadowYOffsetPx = with(density) { (if (showingOriginal) 4.dp else 8.dp).toPx() }
        val cardShadowShiftBasePx = with(density) { 2.5.dp.toPx() }
        val cardBaseShadowYOffsetPx = with(density) { 4.dp.toPx() }
        val wallParallaxBasePx = with(density) { 2.5.dp.toPx() }
        val isPaperSheet = LocalAppStyle.current == AppStyle.OBLATUM_PAPER
        val stageFrameShape = remember(isPaperSheet) {
            if (isPaperSheet) OblatumSquircleShape(22.dp) else RoundedCornerShape(22.dp)
        }
        val stageShape = remember(isPaperSheet) {
            if (isPaperSheet) OblatumSquircleShape(16.dp) else RoundedCornerShape(22.dp)
        }
        val stageGrainBrush = remember(isPaperSheet, density.density) {
            if (isPaperSheet) ShaderBrush(OblatumPaperTextures.stockGrainShader(density.density)) else null
        }
        val stageBorder = remember(backdropMode, colors.onSurface) {
            BorderStroke(
                width = 0.75.dp,
                color = when (backdropMode) {
                    IconPreviewBackdropMode.LIGHT -> colors.onSurface.copy(alpha = 0.08f)
                    IconPreviewBackdropMode.DARK -> Color.White.copy(alpha = 0.14f)
                    IconPreviewBackdropMode.WALLPAPER -> Color.White.copy(alpha = 0.28f)
                },
            )
        }
        val stageFallbackBrush = remember(dark) {
            if (dark) {
                Brush.linearGradient(listOf(Color(0xFF0F1724), Color(0xFF19283D), Color(0xFF141E2C)))
            } else {
                Brush.linearGradient(listOf(Color(0xFF2F4968), Color(0xFF4E6D8A), Color(0xFF768390)))
            }
        }
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val sheetBottomPad = maxOf(sheetPadding.calculateBottomPadding(), navBottom) + 14.dp

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    top = sheetPadding.calculateTopPadding(),
                    bottom = sheetBottomPad,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 1. Clean Top Header: Title + Quiet Subtitle + Far-right Close X (zero tabs near handle)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 2.dp, end = 2.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = info?.displayName ?: activeIcon?.name.orEmpty(),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MiuixTheme.textStyles.footnote1,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (isPaperSheet) {
                    OblatumDieCutCircleButton(
                        onClick = handleDismiss,
                        size = 34.dp,
                    ) {
                        Symbol(
                            symbol = MiuixIcons.Symbol.Close1,
                            contentDescription = stringResource(FramesR.string.close),
                            modifier = Modifier.size(16.dp),
                            tint = colors.onSurface,
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(colors.onSurface.copy(alpha = if (dark) 0.11f else 0.065f))
                            .clickable(onClick = handleDismiss),
                        contentAlignment = Alignment.Center,
                    ) {
                        Symbol(
                            symbol = MiuixIcons.Symbol.Close1,
                            contentDescription = stringResource(FramesR.string.close),
                            modifier = Modifier.size(16.dp),
                            tint = colors.onSurface,
                        )
                    }
                }
            }

            // 2. Thin 3D Wallpaper Card Pedestal + Floating Thin Icon (Proposal A Passe-partout cotton frame in Oblatum Paper)
            val setDetailOriginalSide: (Boolean) -> Unit = { toOriginal ->
                flightState?.cancelTargetHide()
                showOriginal = toOriginal
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isPaperSheet) 222.dp else 212.dp),
                contentAlignment = Alignment.Center,
            ) {
                // Soft sheet drop shadow shifting gently opposite to calm pedestal tilt
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isPaperSheet) 212.dp else 204.dp)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .graphicsLayer {
                            val tx = tiltXState.floatValue
                            val ty = tiltYState.floatValue
                            val z = liveZoom()
                            val factor = PaperStageTransform.tiltConvergenceFactor(z)
                            val maxDeg = PaperStageTransform.pedestalTiltDegrees(z)
                            val shift = cardShadowShiftBasePx * factor
                            translationX = -tx * shift
                            translationY = cardBaseShadowYOffsetPx - ty * shift
                            rotationY = tx * maxDeg * 0.85f
                            rotationX = -ty * maxDeg * 0.85f
                            cameraDistance = 14f * density.density
                            scaleX = 0.985f
                            scaleY = 0.985f
                        }
                        .clip(stageFrameShape)
                        .background(Color(0xFF0E1A2B).copy(alpha = if (dark) 0.34f else 0.14f)),
                )

                // Outer 3D Pedestal (in Oblatum Paper: 6dp cotton passe-partout frame wrapping concentric inner stage)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isPaperSheet) 212.dp else 204.dp)
                        .graphicsLayer {
                            val tx = tiltXState.floatValue
                            val ty = tiltYState.floatValue
                            val maxDeg = PaperStageTransform.pedestalTiltDegrees(liveZoom())
                            rotationY = tx * maxDeg
                            rotationX = -ty * maxDeg
                            cameraDistance = 14f * density.density
                        }
                        .then(
                            if (isPaperSheet) {
                                val frameFill = if (dark) Color(0xFF282E3B) else OblatumPaperPalette.LightSurfaceRaised
                                Modifier
                                    .clip(stageFrameShape)
                                    .background(frameFill)
                                    .oblatumCutPaperFrameEdge(
                                        cornerRadius = 22.dp,
                                        dark = dark,
                                    )
                                    .padding(6.dp)
                            } else {
                                Modifier
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { stageSizePx = it }
                        .clip(stageShape)
                        .then(
                            when (backdropMode) {
                                IconPreviewBackdropMode.LIGHT -> Modifier.background(
                                    if (isPaperSheet) Color(0xFFF5F5F5) else Color(0xFFF3F5F9),
                                )
                                IconPreviewBackdropMode.DARK -> Modifier.background(
                                    if (isPaperSheet) OblatumPaperPalette.DarkSurface else Color(0xFF14171D),
                                )
                                IconPreviewBackdropMode.WALLPAPER -> Modifier.background(stageFallbackBrush)
                            },
                        )
                        .then(
                            if (isPaperSheet && backdropMode != IconPreviewBackdropMode.WALLPAPER && stageGrainBrush != null) {
                                Modifier.drawBehind {
                                    drawRect(
                                        brush = stageGrainBrush,
                                        alpha = if (backdropMode == IconPreviewBackdropMode.DARK) 0.22f else 0.28f,
                                    )
                                }
                            } else {
                                Modifier
                            },
                        )
                        .then(
                            if (isPaperSheet) Modifier else Modifier.border(stageBorder, stageShape),
                        )
                        .pointerInput(activeIcon?.resId, sessionId) {
                            detectTapGestures(
                                onDoubleTap = { toggleDoubleTapZoom() },
                            )
                        }
                        .pointerInput(activeIcon?.resId, sessionId) {
                            awaitEachGesture {
                                val firstDown = awaitFirstDown(requireUnconsumed = false)
                                // Do not hijack gestures initiated on child overlay pills (Zoom Reset / Backdrop Cycle).
                                if (firstDown.isConsumed) return@awaitEachGesture

                                var pastTouchSlop = false
                                var zoomAccum = 1f
                                var panAccum = Offset.Zero
                                val touchSlop = viewConfiguration.touchSlop
                                var engaged = false
                                var gestZoom = liveZoom()
                                var gestX = liveOffsetX()
                                var gestY = liveOffsetY()

                                try {
                                    do {
                                        val event = awaitPointerEvent()
                                        val consumedByChild = event.changes.any { it.isConsumed }
                                        if (!consumedByChild) {
                                            val pressedCount = event.changes.count { it.pressed }
                                            val isMultiTouch = pressedCount >= 2
                                            if (isMultiTouch) {
                                                lastMultiTouchMs.longValue = android.os.SystemClock.uptimeMillis()
                                            }
                                            val isZoomedState = PaperStageTransform.isZoomedOrOffset(
                                                gestZoom,
                                                gestX,
                                                gestY,
                                            )

                                            // P1 arbitration:
                                            // 1x + single finger -> never consume so sheet nestedScroll dismisses smoothly.
                                            // 2+ fingers OR zoomed/panned -> engage pinch-zoom & 360° pan.
                                            if (isMultiTouch || isZoomedState) {
                                                val zoomChange = event.calculateZoom()
                                                val panChange = event.calculatePan()

                                                if (!pastTouchSlop) {
                                                    zoomAccum *= zoomChange
                                                    panAccum += panChange
                                                    val centroidSize = event.calculateCentroidSize(useCurrent = false)
                                                    val zoomMotion = abs(1f - zoomAccum) * centroidSize
                                                    val panMotion = panAccum.getDistance()
                                                    if (isMultiTouch && (zoomMotion > touchSlop * 0.45f || panMotion > touchSlop * 0.45f)) {
                                                        pastTouchSlop = true
                                                    } else if (!isMultiTouch && panMotion > touchSlop) {
                                                        pastTouchSlop = true
                                                    }
                                                }

                                                if (pastTouchSlop || isMultiTouch) {
                                                    if (!engaged) {
                                                        transformAnimJob?.cancel()
                                                        gestZoom = liveZoom()
                                                        gestX = liveOffsetX()
                                                        gestY = liveOffsetY()
                                                        dragZoomState.floatValue = gestZoom
                                                        dragOffsetXState.floatValue = gestX
                                                        dragOffsetYState.floatValue = gestY
                                                        dragActiveState.value = true
                                                        engaged = true
                                                    }
                                                    if (zoomChange != 1f || panChange != Offset.Zero) {
                                                        val prevZoom = gestZoom
                                                        val nextZoom = PaperStageTransform.clampLiveZoom(prevZoom * zoomChange)
                                                        val ratio = if (prevZoom > 0f) nextZoom / prevZoom else 1f
                                                        val centroid = event.calculateCentroid(useCurrent = true)
                                                        val curStage = stageSizePx
                                                        val center = Offset(
                                                            curStage.width * 0.5f,
                                                            curStage.height * 0.5f,
                                                        )
                                                        val relCentroid = if (isMultiTouch && centroid != Offset.Unspecified) {
                                                            centroid - center
                                                        } else {
                                                            Offset.Zero
                                                        }
                                                        val rawX = (gestX - relCentroid.x) * ratio + relCentroid.x + panChange.x
                                                        val rawY = (gestY - relCentroid.y) * ratio + relCentroid.y + panChange.y
                                                        val maxX = PaperStageTransform.maxPanForAxis(
                                                            curStage.width.toFloat(),
                                                            iconBasePx,
                                                            nextZoom,
                                                        ) * 1.25f
                                                        val maxY = PaperStageTransform.maxPanForAxis(
                                                            curStage.height.toFloat(),
                                                            iconBasePx,
                                                            nextZoom,
                                                        ) * 1.25f
                                                        gestZoom = nextZoom
                                                        gestX = if (nextZoom <= 1.01f && !isMultiTouch) 0f else rawX.coerceIn(-maxX, maxX)
                                                        gestY = if (nextZoom <= 1.01f && !isMultiTouch) 0f else rawY.coerceIn(-maxY, maxY)
                                                        // Zero-allocation synchronous state write during active drag
                                                        dragZoomState.floatValue = gestZoom
                                                        dragOffsetXState.floatValue = gestX
                                                        dragOffsetYState.floatValue = gestY
                                                    }
                                                    event.changes.forEach { change ->
                                                        if (change.positionChanged()) change.consume()
                                                    }
                                                }
                                            }
                                        }
                                    } while (event.changes.any { it.pressed })
                                } finally {
                                    if (engaged) {
                                        val finalZoom = gestZoom
                                        val finalX = gestX
                                        val finalY = gestY
                                        val settledZoom = PaperStageTransform.clampSettledZoom(finalZoom)
                                        val targetZoom = if (settledZoom < 1.04f) 1f else settledZoom
                                        val curStage = stageSizePx
                                        val (targetX, targetY) = if (targetZoom <= 1.005f) {
                                            0f to 0f
                                        } else {
                                            PaperStageTransform.clampPan(
                                                finalX,
                                                finalY,
                                                curStage.width.toFloat(),
                                                curStage.height.toFloat(),
                                                iconBasePx,
                                                targetZoom,
                                            )
                                        }
                                        transformAnimJob?.cancel()
                                        if (latestVisible) {
                                            val shouldAnimate = latestAnimationsEnabled
                                            transformAnimJob = scope.launch {
                                                if (shouldAnimate) {
                                                    zoomAnim.snapTo(finalZoom)
                                                    offsetXAnim.snapTo(finalX)
                                                    offsetYAnim.snapTo(finalY)
                                                    dragActiveState.value = false
                                                    val spec = spring<Float>(
                                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                                        stiffness = Spring.StiffnessMediumLow,
                                                    )
                                                    launch { zoomAnim.animateTo(targetZoom, spec) }
                                                    launch { offsetXAnim.animateTo(targetX, spec) }
                                                    launch { offsetYAnim.animateTo(targetY, spec) }
                                                } else {
                                                    zoomAnim.snapTo(targetZoom)
                                                    offsetXAnim.snapTo(targetX)
                                                    offsetYAnim.snapTo(targetY)
                                                    dragActiveState.value = false
                                                }
                                            }
                                        } else {
                                            dragActiveState.value = false
                                        }
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    val themedImage = remember(info?.themedBitmap) { info?.themedBitmap?.asImageBitmap() }
                    val originalImage = remember(info?.originalBitmap) { info?.originalBitmap?.asImageBitmap() }
                    val themedShadowImg = remember(info?.themedShadow) { info?.themedShadow?.asImageBitmap() }
                    val originalShadowImg = remember(info?.originalShadow) { info?.originalShadow?.asImageBitmap() }

                    val sheenAlpha = when (backdropMode) {
                        IconPreviewBackdropMode.LIGHT -> 0.10f
                        IconPreviewBackdropMode.DARK -> 0.04f
                        IconPreviewBackdropMode.WALLPAPER -> 0.06f
                    }
                    val sheenColors = remember(sheenAlpha) {
                        listOf(
                            Color.White.copy(alpha = sheenAlpha),
                            Color.White.copy(alpha = sheenAlpha * 0.2f),
                            Color.Transparent,
                        )
                    }

                    @Composable
                    fun StageSurfaceBackground() {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    when (backdropMode) {
                                        IconPreviewBackdropMode.LIGHT -> Modifier.background(
                                            if (isPaperSheet) Color(0xFFF5F5F5) else Color(0xFFF3F5F9),
                                        )
                                        IconPreviewBackdropMode.DARK -> Modifier.background(
                                            if (isPaperSheet) OblatumPaperPalette.DarkSurface else Color(0xFF14171D),
                                        )
                                        IconPreviewBackdropMode.WALLPAPER -> Modifier.background(stageFallbackBrush)
                                    },
                                )
                                .then(
                                    if (isPaperSheet && backdropMode != IconPreviewBackdropMode.WALLPAPER && stageGrainBrush != null) {
                                        Modifier.drawBehind {
                                            drawRect(
                                                brush = stageGrainBrush,
                                                alpha = if (backdropMode == IconPreviewBackdropMode.DARK) 0.22f else 0.28f,
                                            )
                                        }
                                    } else {
                                        Modifier
                                    },
                                ),
                        ) {
                            if (backdropMode == IconPreviewBackdropMode.WALLPAPER && stageWallpaper != null) {
                                if (isPaperSheet && stageWallpaperBitmap != null) {
                                    Image(
                                        bitmap = stageWallpaperBitmap,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                val factor = PaperStageTransform.tiltConvergenceFactor(liveZoom())
                                                val wallShift = wallParallaxBasePx * factor
                                                scaleX = 1.04f
                                                scaleY = 1.04f
                                                translationX = -tiltXState.floatValue * wallShift
                                                translationY = -tiltYState.floatValue * wallShift
                                            },
                                    )
                                } else {
                                    AndroidView(
                                        factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.CENTER_CROP } },
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                val factor = PaperStageTransform.tiltConvergenceFactor(liveZoom())
                                                val wallShift = wallParallaxBasePx * factor
                                                scaleX = 1.04f
                                                scaleY = 1.04f
                                                translationX = -tiltXState.floatValue * wallShift
                                                translationY = -tiltYState.floatValue * wallShift
                                            },
                                        update = { view ->
                                            if (view.tag !== stageWallpaper) {
                                                view.tag = stageWallpaper
                                                view.setImageDrawable(stageWallpaper)
                                            }
                                        },
                                    )
                                }
                            }

                            if (isPaperSheet && backdropMode == IconPreviewBackdropMode.WALLPAPER) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(72.dp)
                                        .align(Alignment.BottomCenter)
                                        .oblatumBlackSandblastScrim(
                                            fallbackBrush = Brush.verticalGradient(
                                                listOf(Color.Transparent, Color(0x700A0E16)),
                                            ),
                                            baseMaxAlpha = 0.20f,
                                            sandMaxAlpha = 0.36f,
                                            fadeEnd = 0.90f,
                                        ),
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .drawBehind {
                                        if (size.width > 0f && size.height > 0f) {
                                            val tx = tiltXState.floatValue
                                            val ty = tiltYState.floatValue
                                            val center = Offset(
                                                x = size.width * (0.48f - tx * 0.18f),
                                                y = size.height * (0.34f - ty * 0.16f),
                                            )
                                            val radius = maxOf(size.width, size.height) * 0.78f
                                            drawRect(
                                                brush = Brush.radialGradient(
                                                    colors = sheenColors,
                                                    center = center,
                                                    radius = radius,
                                                ),
                                            )
                                        }
                                    },
                            )
                        }
                    }

                    StageSurfaceBackground()

                    // Floating Thin Icon + Dynamic Contour Cast Shadow on Calm Pedestal
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                val z = liveZoom() * stageEntranceScale.value
                                scaleX = z
                                scaleY = z
                                translationX = liveOffsetX()
                                translationY = liveOffsetY()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        val shadowImage = if (showingOriginal) originalShadowImg else themedShadowImg
                        if (shadowImage != null) {
                            val shadowAlpha = when (backdropMode) {
                                IconPreviewBackdropMode.LIGHT -> if (showingOriginal) 0.16f else 0.25f
                                IconPreviewBackdropMode.DARK -> if (showingOriginal) 0.28f else 0.40f
                                IconPreviewBackdropMode.WALLPAPER -> if (showingOriginal) 0.22f else 0.34f
                            }
                            Image(
                                bitmap = shadowImage,
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(shadowBaseSizeDp)
                                    .graphicsLayer {
                                        val tx = tiltXState.floatValue
                                        val ty = tiltYState.floatValue
                                        val factor = PaperStageTransform.tiltConvergenceFactor(liveZoom())
                                        val mag = hypot(tx.toDouble(), ty.toDouble()).toFloat().coerceIn(0f, 1f)
                                        val shift = shadowShiftBasePx * factor
                                        val spread = 1f + (if (showingOriginal) 0.02f else 0.045f) * mag * factor
                                        translationX = -tx * shift
                                        translationY = baseShadowYOffsetPx - ty * shift
                                        scaleX = spread
                                        scaleY = spread
                                        alpha = shadowAlpha
                                    },
                            )
                        }

                        Crossfade(
                            targetState = showingOriginal,
                            animationSpec = tween(if (motionEnabled) 180 else 0),
                            label = "FullSheetIconSwap",
                            modifier = Modifier.graphicsLayer {
                                val tx = tiltXState.floatValue
                                val ty = tiltYState.floatValue
                                val z = liveZoom()
                                val factor = PaperStageTransform.tiltConvergenceFactor(z)
                                val iconMaxDeg = PaperStageTransform.iconTiltDegrees(z, showingOriginal)
                                val shift = floatParallaxBasePx * factor
                                translationX = tx * shift
                                translationY = ty * shift
                                rotationY = tx * iconMaxDeg
                                rotationX = -ty * iconMaxDeg
                                cameraDistance = 9.5f * density.density
                            },
                        ) { isOriginal ->
                                val targetImage = if (isOriginal) originalImage else themedImage
                                val targetDrawable = if (isOriginal) info?.originalDrawable else info?.themedDrawable
                                if (targetImage != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(iconBaseSizeDp)
                                            .graphicsLayer {
                                                compositingStrategy = CompositingStrategy.Offscreen
                                            }
                                            .drawWithContent {
                                                drawContent()
                                                val tx = tiltXState.floatValue
                                                val ty = tiltYState.floatValue
                                                val factor = PaperStageTransform.tiltConvergenceFactor(liveZoom())
                                                val mag = hypot(tx.toDouble(), ty.toDouble()).toFloat().coerceIn(0f, 1f)
                                                val peakAlpha =
                                                    (if (isOriginal) 0.09f else 0.24f) * (0.12f + 0.88f * mag) * factor
                                                if (peakAlpha > 0.005f && size.width > 0f && size.height > 0f) {
                                                    val cx = size.width * (0.5f - tx * 0.58f)
                                                    val cy = size.height * (0.42f - ty * 0.58f)
                                                    drawRect(
                                                        brush = Brush.radialGradient(
                                                            colors = listOf(
                                                                Color.White.copy(alpha = peakAlpha),
                                                                Color.White.copy(alpha = peakAlpha * 0.28f),
                                                                Color.Transparent,
                                                            ),
                                                            center = Offset(cx, cy),
                                                            radius = maxOf(size.width, size.height) * 0.92f,
                                                        ),
                                                        blendMode = BlendMode.SrcAtop,
                                                    )
                                                    val shadeAlpha = (if (isOriginal) 0.04f else 0.11f) * mag * factor
                                                    if (shadeAlpha > 0.004f) {
                                                        val sx = size.width * (0.5f + tx * 0.62f)
                                                        val sy = size.height * (0.5f + ty * 0.62f)
                                                        drawRect(
                                                            brush = Brush.radialGradient(
                                                                colors = listOf(
                                                                    Color.Black.copy(alpha = shadeAlpha),
                                                                    Color.Transparent,
                                                                ),
                                                                center = Offset(sx, sy),
                                                                radius = maxOf(size.width, size.height) * 0.78f,
                                                            ),
                                                            blendMode = BlendMode.SrcAtop,
                                                        )
                                                    }
                                                }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Image(
                                            bitmap = targetImage,
                                            contentDescription = null,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                } else {
                                    AndroidView(
                                        factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
                                        modifier = Modifier.size(iconBaseSizeDp),
                                        update = { view ->
                                            if (view.tag !== targetDrawable) {
                                                view.tag = targetDrawable
                                                view.setImageDrawable(targetDrawable)
                                            }
                                        },
                                    )
                                }
                            }
                    }

                    val paperChipShape = remember { OblatumSquircleShape(10.dp) }
                    val paperChipBg = if (dark) Color(0xDC222630) else Color(0xE8FAF8F3)
                    val paperChipFg = if (dark) Color(0xFFDCE3EE) else OblatumPaperPalette.LightInk

                    // Minimal Zoom Multiplier Badge (ONLY visible when zoomed, zero explanatory prose; tap resets)
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isInspecting,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(150)),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 10.dp, bottom = 10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .then(
                                    if (isPaperSheet) {
                                        Modifier
                                            .shadow(
                                                elevation = 2.dp,
                                                shape = paperChipShape,
                                                clip = false,
                                                ambientColor = Color(0x280E121A),
                                                spotColor = Color(0x280E121A),
                                            )
                                            .clip(paperChipShape)
                                            .background(paperChipBg)
                                    } else {
                                        Modifier
                                            .clip(CircleShape)
                                            .background(Color(0x7A0F141E))
                                            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.20f)), CircleShape)
                                    },
                                )
                                .clickable { resetTransform(animated = true) }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = zoomBadgeText,
                                style = MiuixTheme.textStyles.footnote2,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isPaperSheet) paperChipFg else Color.White,
                                maxLines = 1,
                            )
                        }
                    }

                    // Single Corner Backdrop Cycle Chip (persisted uniformly across all 3 styles)
                    val backdropLabel = when (backdropMode) {
                        IconPreviewBackdropMode.WALLPAPER -> stringResource(BlueprintR.string.icon_stage_wallpaper)
                        IconPreviewBackdropMode.LIGHT -> stringResource(BlueprintR.string.icon_stage_light)
                        IconPreviewBackdropMode.DARK -> stringResource(BlueprintR.string.icon_stage_dark)
                    }
                    val swatchColor = when (backdropMode) {
                        IconPreviewBackdropMode.WALLPAPER -> Color(0xFF568BB8)
                        IconPreviewBackdropMode.LIGHT -> if (isPaperSheet) Color(0xFFF5F5F5) else Color(0xFFF3F5F9)
                        IconPreviewBackdropMode.DARK -> if (isPaperSheet) OblatumPaperPalette.DarkSurface else Color(0xFF161920)
                    }
                    Row(
                        modifier = Modifier
                            .align(if (isPaperSheet) Alignment.TopEnd else Alignment.BottomEnd)
                            .padding(
                                end = 10.dp,
                                top = if (isPaperSheet) 10.dp else 0.dp,
                                bottom = if (isPaperSheet) 0.dp else 10.dp,
                            )
                            .alpha(if (isInspecting) 0.65f else 1f)
                            .then(
                                if (isPaperSheet) {
                                    Modifier
                                        .shadow(
                                            elevation = 2.dp,
                                            shape = paperChipShape,
                                            clip = false,
                                            ambientColor = Color(0x280E121A),
                                            spotColor = Color(0x280E121A),
                                        )
                                        .clip(paperChipShape)
                                        .background(paperChipBg)
                                } else {
                                    Modifier
                                        .clip(CircleShape)
                                        .background(Color(0x660F141E))
                                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)), CircleShape)
                                },
                            )
                            .clickable {
                                val next = IconPreviewBackdropPrefs.cycleNext(
                                    current = backdropMode,
                                    hasWallpaper = wallpaper != null,
                                )
                                backdropMode = next
                                IconPreviewBackdropPrefs.save(context, next)
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    BorderStroke(
                                        width = 1.2.dp,
                                        color = if (isPaperSheet && !dark) Color(0x38181E27) else Color.White.copy(alpha = 0.72f),
                                    ),
                                    CircleShape,
                                ),
                        )
                        Text(
                            text = backdropLabel,
                            style = MiuixTheme.textStyles.footnote2,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isPaperSheet) paperChipFg else Color.White,
                            maxLines = 1,
                        )
                    }
                }
                }
            }

            // 3. Compact Centered Switcher
            if (hasOriginal) {
                if (isPaperSheet) {
                    OblatumDetailXuanSegmentTray(
                        themedDrawable = info.themedDrawable,
                        originalDrawable = info.originalDrawable,
                        themedLabel = appName,
                        originalLabel = stringResource(BlueprintR.string.icon_preview_original_label),
                        showingOriginal = showingOriginal,
                        dark = dark,
                        motionEnabled = motionEnabled,
                        onSelectOriginal = { toOrig -> setDetailOriginalSide(toOrig) },
                    )
                } else {
                    val trayShape = CircleShape
                    val trayBg = colors.onSurface.copy(alpha = if (dark) 0.10f else 0.055f)
                    Row(
                        modifier = Modifier
                            .padding(top = 14.dp)
                            .widthIn(min = 218.dp, max = 304.dp)
                            .heightIn(min = 38.dp)
                            .clip(trayShape)
                            .background(trayBg)
                            .padding(3.5.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TopPreviewSegment(
                            drawable = info.themedDrawable,
                            label = appName,
                            selected = !showingOriginal,
                            onClick = { showOriginal = false },
                            modifier = Modifier.weight(1f),
                        )
                        TopPreviewSegment(
                            drawable = info.originalDrawable,
                            label = stringResource(BlueprintR.string.icon_preview_original_label),
                            selected = showingOriginal,
                            onClick = { showOriginal = true },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 4. Actions: True Capsule OblatumPrimaryButton + OblatumSurfacePill in Oblatum Paper; native MIUIX otherwise
            if (primaryPkg != null) {
                if (isPaperSheet) {
                    Spacer(Modifier.height(16.dp))
                    if (isInstalled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OblatumSurfacePill(
                                text = stringResource(BlueprintR.string.icon_action_view_store),
                                onClick = {
                                    context.openAppInStore(primaryPkg)
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f),
                                minHeight = 46.dp,
                                textStyle = MiuixTheme.textStyles.button,
                                fontWeight = FontWeight.SemiBold,
                            )
                            OblatumPrimaryButton(
                                text = stringResource(BlueprintR.string.icon_action_open_app),
                                onClick = {
                                    val pkg = info.installedPackage
                                    if (!pkg.isNullOrBlank()) {
                                        context.openInstalledApp(pkg, info.installedComponent)
                                    }
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f),
                                minHeight = 46.dp,
                            )
                        }
                    } else {
                        OblatumPrimaryButton(
                            text = stringResource(BlueprintR.string.icon_action_go_to_store),
                            onClick = {
                                context.openAppInStore(primaryPkg)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            minHeight = 46.dp,
                        )
                    }
                } else {
                    HorizontalDivider(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 15.dp, bottom = 13.dp),
                        color = colors.dividerLine,
                    )

                    if (isInstalled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TextButton(
                                text = stringResource(BlueprintR.string.icon_action_view_store),
                                onClick = {
                                    context.openAppInStore(primaryPkg)
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = stringResource(BlueprintR.string.icon_action_open_app),
                                onClick = {
                                    val pkg = info.installedPackage
                                    if (!pkg.isNullOrBlank()) {
                                        context.openInstalledApp(pkg, info.installedComponent)
                                    }
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                            )
                        }
                    } else {
                        TextButton(
                            text = stringResource(BlueprintR.string.icon_action_go_to_store),
                            onClick = {
                                context.openAppInStore(primaryPkg)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OblatumDetailXuanSegmentTray(
    themedDrawable: Drawable?,
    originalDrawable: Drawable?,
    themedLabel: String,
    originalLabel: String,
    showingOriginal: Boolean,
    dark: Boolean,
    motionEnabled: Boolean,
    onSelectOriginal: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val colors = MiuixTheme.colorScheme
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val themedThumb = remember(themedDrawable, configuration) { themedDrawable?.detachedCopy(context.resources) }
    val origThumb = remember(originalDrawable, configuration) { originalDrawable?.detachedCopy(context.resources) }
    val trayShape = remember { OblatumSquircleShape(15.dp) }
    val chipRadius = 11.dp
    val chipShape = remember { OblatumSquircleShape(chipRadius) }
    val trayBg = if (dark) Color(0xFF171B23) else Color(0xFFE7EAF0)
    val baseFill = if (dark) OblatumPaperPalette.DarkPrimaryFill else colors.primary
    val shadowTint = if (dark) OblatumPaperPalette.DarkVellumShadow else Color(0x32086C90)
    val liftedFill = if (dark) Color(0x8A21242C) else Color(0x7AFBF9F4)
    val liftedEdge = if (dark) Color(0x38CEDAF0) else Color(0xE0FFFFFF)
    val liftedCore = if (dark) Color(0xC706090E) else Color(0x9EA8A092)
    val pulpBrush = remember(density.density) {
        ShaderBrush(OblatumPaperTextures.pulpMaskShader(PulpDensity.FINE, density.density))
    }

    val posAnim = remember { Animatable(if (showingOriginal) 1f else 0f) }
    val liftAnim = remember { Animatable(0f) }
    var isScrubbing by remember { mutableStateOf(false) }
    val dragPosState = remember { mutableFloatStateOf(if (showingOriginal) 1f else 0f) }

    val latestShowingOriginal by rememberUpdatedState(showingOriginal)
    val latestMotionEnabled by rememberUpdatedState(motionEnabled)
    val latestOnSelect by rememberUpdatedState(onSelectOriginal)

    LaunchedEffect(showingOriginal, motionEnabled) {
        if (!isScrubbing) {
            val target = if (showingOriginal) 1f else 0f
            dragPosState.floatValue = target
            if (motionEnabled) {
                posAnim.animateTo(target, OblatumMotionSpecs.TapCrisp)
            } else {
                posAnim.snapTo(target)
            }
        }
    }

    Box(
        modifier = Modifier
            .padding(top = 14.dp)
            .widthIn(min = 218.dp, max = 304.dp)
            .height(40.dp)
            .clip(trayShape)
            .background(trayBg)
            .drawWithCache {
                val innerShadow = Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = if (dark) 0.34f else 0.065f),
                    0.28f to Color.Transparent,
                )
                onDrawBehind { drawRect(brush = innerShadow) }
            }
            .padding(3.5.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val slotW = maxWidth / 2
            val slotWPx = with(density) { slotW.toPx() }.coerceAtLeast(1f)
            val slopPx = with(density) { 6.dp.toPx() }
            val liftYPx = with(density) { 2.5.dp.toPx() }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(slotWPx) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val startX = down.position.x
                            val hitOrig = startX >= slotWPx
                            var scrubbing = false
                            var lastX = startX
                            var lastT = down.uptimeMillis
                            var velX = 0f

                            var holdJob: Job? = if (latestMotionEnabled) {
                                scope.launch {
                                    delay(130L)
                                    dragPosState.floatValue = posAnim.value
                                    scrubbing = true
                                    isScrubbing = true
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    liftAnim.animateTo(1f, OblatumMotionSpecs.XuanLift)
                                }
                            } else {
                                null
                            }

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        holdJob?.cancel()
                                        if (scrubbing) {
                                            val curPos = dragPosState.floatValue
                                            val toOrig = curPos >= 0.5f
                                            scope.launch {
                                                posAnim.snapTo(curPos)
                                                isScrubbing = false
                                                launch { liftAnim.animateTo(0f, OblatumMotionSpecs.XuanLift) }
                                                posAnim.animateTo(
                                                    if (toOrig) 1f else 0f,
                                                    OblatumMotionSpecs.TapCrisp,
                                                )
                                            }
                                            latestOnSelect(toOrig)
                                        } else {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            latestOnSelect(hitOrig)
                                        }
                                        break
                                    }
                                    val dx = change.position.x - startX
                                    if (!scrubbing && latestMotionEnabled && abs(dx) > slopPx) {
                                        holdJob?.cancel()
                                        dragPosState.floatValue = posAnim.value
                                        scrubbing = true
                                        isScrubbing = true
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        scope.launch { liftAnim.animateTo(1f, OblatumMotionSpecs.XuanLift) }
                                    }
                                    if (scrubbing) {
                                        change.consume()
                                        val now = change.uptimeMillis
                                        val dt = ((now - lastT) / 1000f).coerceAtLeast(0.004f)
                                        velX = 0.65f * velX + 0.35f * ((change.position.x - lastX) / dt)
                                        lastX = change.position.x
                                        lastT = now
                                        val raw = ((change.position.x / slotWPx) - 0.5f).coerceIn(0f, 1f)
                                        dragPosState.floatValue = raw
                                    }
                                }
                            } finally {
                                holdJob?.cancel()
                                if (scrubbing && isScrubbing) {
                                    val curPos = dragPosState.floatValue
                                    scope.launch {
                                        posAnim.snapTo(curPos)
                                        isScrubbing = false
                                        launch { liftAnim.animateTo(0f, OblatumMotionSpecs.XuanLift) }
                                        posAnim.animateTo(
                                            if (latestShowingOriginal) 1f else 0f,
                                            OblatumMotionSpecs.TapCrisp,
                                        )
                                    }
                                }
                            }
                        }
                    },
            ) {
                // Rest solid laminated cotton pill (behind labels)
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            val livePos = if (isScrubbing) dragPosState.floatValue else posAnim.value
                            translationX = livePos * slotWPx
                            val l = if (motionEnabled) liftAnim.value else 0f
                            alpha = (1f - l * 1.45f).coerceIn(0f, 1f)
                        }
                        .width(slotW)
                        .fillMaxHeight()
                        .shadow(
                            elevation = 2.5.dp,
                            shape = chipShape,
                            clip = false,
                            ambientColor = shadowTint,
                            spotColor = shadowTint,
                        )
                        .clip(chipShape)
                        .oblatumLaminatedChipBackground(
                            cornerRadius = chipRadius,
                            selected = true,
                            baseFill = baseFill,
                            dark = dark,
                        ),
                )

                // Middle layer: segment labels & tiny icon previews
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf(
                        Triple(themedThumb, themedLabel, !showingOriginal),
                        Triple(origThumb, originalLabel, showingOriginal),
                    ).forEach { (thumb, lbl, selected) ->
                        val textColor = when {
                            selected && dark -> OblatumPaperPalette.DarkOnAccent
                            selected -> Color.White
                            else -> colors.onSurfaceSecondary
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(horizontal = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (thumb != null) {
                                AndroidView(
                                    factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(RoundedCornerShape(4.5.dp)),
                                    update = { view ->
                                        if (view.tag !== thumb) {
                                            view.tag = thumb
                                            view.setImageDrawable(thumb)
                                        }
                                    },
                                )
                            }
                            Text(
                                text = lbl,
                                style = MiuixTheme.textStyles.footnote2,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = textColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Top layer (scrub/hold ONLY): zero-backdrop translucent Xuan fiber capsule!
                if (motionEnabled) {
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                val l = liftAnim.value.coerceIn(0f, 1f)
                                val livePos = if (isScrubbing) dragPosState.floatValue else posAnim.value
                                translationX = livePos * slotWPx
                                translationY = -l * liftYPx
                                scaleX = 1f + l * 0.07f
                                scaleY = 1f + l * 0.14f
                                alpha = (l * 1.25f).coerceIn(0f, 1f)
                            }
                            .width(slotW)
                            .fillMaxHeight()
                            .clip(chipShape)
                            .drawWithCache {
                                val strokePx = 1.2.dp.toPx()
                                val rPx = chipRadius.toPx()
                                val edgePath = buildOblatumPath(size.width, size.height, rPx, false, insetPx = strokePx * 0.5f)
                                onDrawBehind {
                                    drawRect(color = liftedFill)
                                    drawRect(brush = pulpBrush, alpha = if (dark) 0.14f else 0.20f)
                                    drawCutPaperEdge(
                                        path = edgePath,
                                        cornerRadiusPx = rPx,
                                        topColor = liftedEdge,
                                        sideColor = liftedEdge.copy(alpha = if (dark) 0.12f else 0.45f),
                                        bottomColor = liftedCore,
                                        strokeWidthPx = strokePx,
                                    )
                                }
                            },
                    )
                }
            }
        }
    }
}

@Composable
private fun TopPreviewSegment(
    drawable: Drawable?,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val colors = MiuixTheme.colorScheme
    val isPaper = LocalAppStyle.current == AppStyle.OBLATUM_PAPER
    val dark = if (isPaper) LocalOblatumDark.current else isSystemInDarkTheme()
    val segmentDrawable = remember(drawable, configuration) {
        drawable?.detachedCopy(context.resources)
    }

    if (isPaper) {
        val chipRadius = 11.dp
        val chipShape = remember { OblatumSquircleShape(chipRadius) }
        val baseFill = if (dark) OblatumPaperPalette.DarkPrimaryFill else colors.primary
        val textColor = when {
            selected && dark -> OblatumPaperPalette.DarkOnAccent
            selected -> Color.White
            else -> colors.onSurfaceSecondary
        }
        val shadowTint = if (dark) OblatumPaperPalette.DarkVellumShadow else Color(0x32086C90)

        Row(
            modifier = modifier
                .heightIn(min = 32.dp)
                .then(
                    if (selected) {
                        Modifier.shadow(
                            elevation = 2.5.dp,
                            shape = chipShape,
                            clip = false,
                            ambientColor = shadowTint,
                            spotColor = shadowTint,
                        )
                    } else {
                        Modifier
                    },
                )
                .clip(chipShape)
                .oblatumLaminatedChipBackground(
                    cornerRadius = chipRadius,
                    selected = selected,
                    baseFill = baseFill,
                    dark = dark,
                )
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (segmentDrawable != null) {
                AndroidView(
                    factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
                    modifier = Modifier
                        .size(18.dp)
                        .clip(RoundedCornerShape(4.5.dp)),
                    update = { view ->
                        if (view.tag !== segmentDrawable) {
                            view.tag = segmentDrawable
                            view.setImageDrawable(segmentDrawable)
                        }
                    },
                )
            }
            Text(
                text = label,
                style = MiuixTheme.textStyles.footnote2,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }

    val activeBg = if (dark) colors.onSurface.copy(alpha = 0.18f) else colors.surface
    Row(
        modifier = modifier
            .heightIn(min = 30.dp)
            .clip(CircleShape)
            .background(if (selected) activeBg else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (segmentDrawable != null) {
            AndroidView(
                factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
                modifier = Modifier
                    .size(18.dp)
                    .clip(RoundedCornerShape(4.5.dp)),
                update = { view ->
                    if (view.tag !== segmentDrawable) {
                        view.tag = segmentDrawable
                        view.setImageDrawable(segmentDrawable)
                    }
                },
            )
        }
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote2,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.onSurface else colors.onSurfaceVariantSummary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun MiuixIconShapeDialog(
    show: Boolean,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val options = stringArrayResource(BlueprintR.array.icon_shapes_options)
    val isPaper = LocalAppStyle.current == AppStyle.OBLATUM_PAPER
    val colors = MiuixTheme.colorScheme
    OblatumOverlayDialog(
        show = show,
        title = stringResource(BlueprintR.string.icon_shape),
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(if (isPaper) 0.dp else 8.dp)) {
            options.forEachIndexed { index, label ->
                if (isPaper) {
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 6.dp),
                            color = colors.dividerLine,
                        )
                    }
                    OblatumDialogRadioRow(
                        title = label,
                        selected = index == selectedIndex,
                        onClick = { onSelect(index) },
                    )
                } else {
                    RadioButtonPreference(
                        title = label,
                        selected = index == selectedIndex,
                        onClick = { onSelect(index) },
                    )
                }
            }
            Spacer(Modifier.height(if (isPaper) 14.dp else 4.dp))
            if (isPaper) {
                OblatumSurfacePill(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    minHeight = 46.dp,
                    textStyle = MiuixTheme.textStyles.button,
                    fontWeight = FontWeight.SemiBold,
                )
            } else {
                TextButton(
                    text = stringResource(android.R.string.cancel),
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}
