package com.oblatum.iconpack.ui.miuix

import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.booleanResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.oblatum.iconpack.R
import com.oblatum.iconpack.variants.label
import dev.jahir.blueprint.R as BlueprintR
import dev.jahir.blueprint.data.models.AdaptationCoverage
import dev.jahir.blueprint.data.models.ChangelogRelease
import dev.jahir.blueprint.data.models.ICON_CATEGORY_RECENT
import dev.jahir.blueprint.data.models.Icon
import dev.jahir.blueprint.data.models.IconSystem
import dev.jahir.blueprint.data.models.IconsCategory
import dev.jahir.blueprint.data.models.Launcher
import dev.jahir.blueprint.extensions.detachedCopy
import dev.jahir.blueprint.extensions.drawableRes
import dev.jahir.frames.R as FramesR
import java.text.NumberFormat
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun MiuixHomeContent(
    previewIcons: List<Icon>,
    categories: List<IconsCategory>,
    latestChangelog: ChangelogRelease?,
    wallpaper: Drawable?,
    iconCount: Int,
    adaptationCoverage: AdaptationCoverage = AdaptationCoverage(),
    activeSystem: IconSystem?,
    showSystemStylesEntry: Boolean,
    defaultLauncher: Launcher?,
    installedApplyTarget: Launcher? = null,
    shapeIndex: Int,
    animationsEnabled: Boolean,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    bottomExtraPadding: Dp,
    scrollState: ScrollState = rememberScrollState(),
    onShufflePreview: () -> Unit,
    onIconClick: (Icon) -> Unit,
    onOpenCategory: (IconsCategory) -> Unit,
    onOpenChangelog: () -> Unit,
    onOpenSystemStyles: () -> Unit,
    onOpenApply: () -> Unit,
    onOpenRequest: () -> Unit = {},
    onQuickApply: () -> Unit,
    onApplyLauncher: (Launcher) -> Unit = {},
) {
    val context = LocalContext.current
    val palette = MiuixTheme.colorScheme
    val showCoverage = booleanResource(BlueprintR.bool.show_device_coverage)
    val catalogByResId = remember(categories) {
        buildMap {
            categories.forEach { cat ->
                cat.getIcons().forEach { icon -> putIfAbsent(icon.resId, icon) }
            }
        }
    }
    val recentCategory = remember(categories, latestChangelog, catalogByResId) {
        val changelogIcons = latestChangelog?.takeIf { it.hasIcons }
            ?.resolveIcons(context, catalogByResId)
            .orEmpty()
        when {
            changelogIcons.isNotEmpty() -> IconsCategory(ICON_CATEGORY_RECENT, ArrayList(changelogIcons))
            else -> categories.firstOrNull {
                it.title.equals(ICON_CATEGORY_RECENT, ignoreCase = true) && it.getIcons().isNotEmpty()
            }
        }
    }
    val recentIcons = remember(recentCategory) {
        recentCategory?.getIcons()?.take(14).orEmpty()
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .fillMaxHeight()
                .overScrollVertical()
                .scrollEndHaptic()
                .verticalScroll(scrollState)
                .padding(horizontal = HyperOsTokens.PageHorizontalPadding)
                .padding(
                    top = contentPadding.calculateTopPadding() + 6.dp,
                    bottom = contentPadding.calculateBottomPadding() + bottomExtraPadding + 8.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(HyperOsTokens.CardSpacing),
        ) {
            // 1. Immersive 4×2 Desktop Gallery Hero
            OblatumSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = HyperOsTokens.HeroCornerRadius,
                raised = true,
                mediaSurface = true,
            ) {
                HomeDesktopHero(
                    icons = previewIcons,
                    iconCount = iconCount,
                    wallpaper = wallpaper,
                    shapeIndex = shapeIndex,
                    animationsEnabled = animationsEnabled,
                    onShuffle = onShufflePreview,
                    onIconClick = onIconClick,
                )
            }

            // 2. Apple-HIG Single Clean Coverage Bar Card (zero duplicate ring+bar)
            if (showCoverage && adaptationCoverage.hasData) {
                HomeCoverageCard(
                    coverage = adaptationCoverage,
                    onClick = onOpenRequest,
                )
            }

            // 3. Unified Core Action Card (Quick Apply + System Icon Style)
            OblatumSurfaceCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = HyperOsTokens.CardCornerRadius,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HomeApplyRow(
                        defaultLauncher = defaultLauncher,
                        installedApplyTarget = installedApplyTarget,
                        onOpenApply = onOpenApply,
                        onQuickApply = onQuickApply,
                        onApplyLauncher = onApplyLauncher,
                    )
                    if (showSystemStylesEntry) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            color = palette.dividerLine,
                        )
                        HomeSystemStyleRow(
                            activeSystem = activeSystem,
                            onClick = onOpenSystemStyles,
                        )
                    }
                }
            }

            // 4. Pure Captionless Recent Gallery + 1-Line Changelog Teaser
            if (recentCategory != null && recentIcons.isNotEmpty()) {
                OblatumSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = HyperOsTokens.CardCornerRadius,
                    stacked = true,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenCategory(recentCategory) }
                                .padding(start = 18.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.home_section_recent),
                                    style = MiuixTheme.textStyles.headline1,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (latestChangelog != null) {
                                    Text(
                                        text = latestChangelog.title,
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = palette.onSurfaceVariantSummary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(bottom = 1.dp),
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.hyperos_all_short),
                                    style = MiuixTheme.textStyles.footnote1,
                                    color = palette.onSurfaceVariantSummary,
                                )
                                Symbol(
                                    symbol = MiuixIcons.Symbol.ChevronForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = palette.onSurfaceVariantSummary,
                                )
                            }
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.padding(top = 2.dp, bottom = 16.dp),
                        ) {
                            items(
                                items = recentIcons,
                                key = { "${it.resId}_${it.name}" },
                            ) { icon ->
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onIconClick(icon) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    PackIconImage(
                                        icon = icon,
                                        shapeIndex = shapeIndex,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }

                        if (latestChangelog != null) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 18.dp),
                                color = palette.dividerLine,
                            )
                            HomeChangelogTeaserRow(
                                latestChangelog = latestChangelog,
                                onClick = onOpenChangelog,
                            )
                        }
                    }
                }
            } else if (latestChangelog != null) {
                OblatumSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = HyperOsTokens.CardCornerRadius,
                ) {
                    HomeChangelogTeaserRow(
                        latestChangelog = latestChangelog,
                        onClick = onOpenChangelog,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeCoverageCard(
    coverage: AdaptationCoverage,
    onClick: () -> Unit,
) {
    val palette = MiuixTheme.colorScheme
    val isPaper = LocalAppStyle.current == AppStyle.OBLATUM_PAPER
    val dark = LocalOblatumDark.current
    OblatumSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = HyperOsTokens.CardCornerRadius,
        raised = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${coverage.percent}%",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.onSurface,
                        maxLines = 1,
                    )
                    Text(
                        text = stringResource(BlueprintR.string.adaptation_coverage_title),
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.onSurfaceVariantSummary,
                        modifier = Modifier.padding(bottom = 3.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(bottom = 3.dp),
                ) {
                    Text(
                        text = if (coverage.unadapted > 0) {
                            stringResource(BlueprintR.string.adaptation_coverage_missing, coverage.unadapted)
                        } else {
                            stringResource(BlueprintR.string.adaptation_coverage_all_done)
                        },
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primary,
                        maxLines = 1,
                    )
                    if (coverage.unadapted > 0) {
                        Symbol(
                            symbol = MiuixIcons.Symbol.ChevronForward,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = palette.primary,
                        )
                    }
                }
            }

            val barTrackColor = when {
                isPaper && dark -> OblatumPaperPalette.DarkSurfaceSunken
                isPaper -> OblatumPaperPalette.LightSurfaceSunken
                else -> palette.onSurface.copy(alpha = 0.08f)
            }
            val barFillColor = when {
                isPaper && dark -> OblatumPaperPalette.DarkAccentFill
                isPaper -> OblatumPaperPalette.LightAccentFill
                else -> palette.primary
            }
            val barRiceAlpha = remember(barFillColor, dark, isPaper) {
                if (!isPaper) 0f else OblatumColorMath.suggestRicePaperAlpha(barFillColor, darkTheme = dark)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isPaper) 9.dp else 8.dp)
                    .clip(CircleShape)
                    .background(barTrackColor)
                    .then(
                        if (isPaper) {
                            Modifier.drawWithCache {
                                val trackShadow = Brush.verticalGradient(
                                    0f to Color.Black.copy(alpha = if (dark) 0.36f else 0.11f),
                                    0.45f to Color.Transparent,
                                )
                                onDrawBehind {
                                    drawRect(brush = trackShadow)
                                }
                            }
                        } else {
                            Modifier
                        },
                    ),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(coverage.ratio.coerceIn(0.02f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(barFillColor)
                        .then(
                            if (isPaper && barRiceAlpha > 0.01f) {
                                Modifier
                                    .padding(1.5.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = barRiceAlpha))
                            } else {
                                Modifier
                            },
                        ),
                )
            }

            Text(
                text = stringResource(
                    BlueprintR.string.adaptation_coverage_summary,
                    coverage.adapted,
                    coverage.total,
                ),
                style = MiuixTheme.textStyles.footnote2,
                color = palette.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HomeApplyRow(
    defaultLauncher: Launcher?,
    installedApplyTarget: Launcher?,
    onOpenApply: () -> Unit,
    onQuickApply: () -> Unit,
    onApplyLauncher: (Launcher) -> Unit,
) {
    val palette = MiuixTheme.colorScheme
    val quickAction: (() -> Unit)? = when {
        defaultLauncher != null -> onQuickApply
        installedApplyTarget != null -> ({ onApplyLauncher(installedApplyTarget) })
        else -> null
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenApply)
            .padding(horizontal = 18.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(R.string.home_apply_title),
                style = MiuixTheme.textStyles.headline1,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = when {
                    defaultLauncher != null -> stringResource(R.string.home_apply_summary_default, defaultLauncher.appName)
                    installedApplyTarget != null -> stringResource(R.string.home_apply_summary_installed, installedApplyTarget.appName)
                    else -> stringResource(R.string.home_apply_summary_browse)
                },
                style = MiuixTheme.textStyles.footnote1,
                color = palette.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (quickAction != null) {
            OblatumPrimaryButton(
                text = stringResource(R.string.home_apply_action),
                onClick = quickAction,
                minHeight = 34.dp,
                horizontalPadding = 18.dp,
                verticalPadding = 7.dp,
                textStyle = MiuixTheme.textStyles.footnote1,
                fontWeight = FontWeight.SemiBold,
            )
        } else {
            Symbol(
                symbol = MiuixIcons.Symbol.ChevronForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = palette.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun HomeSystemStyleRow(
    activeSystem: IconSystem?,
    onClick: () -> Unit,
) {
    val palette = MiuixTheme.colorScheme
    val previewNames = remember(activeSystem) {
        activeSystem?.preview?.take(3).orEmpty()
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 18.dp, end = 16.dp, top = 14.dp, bottom = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(R.string.icon_styles),
                style = MiuixTheme.textStyles.headline1,
                fontWeight = FontWeight.SemiBold,
                color = palette.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = activeSystem?.label ?: stringResource(R.string.icon_read_error),
                style = MiuixTheme.textStyles.footnote1,
                color = palette.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            previewNames.forEach { resName ->
                AndroidView(
                    factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
                    modifier = Modifier.size(25.dp),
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
                    .size(15.dp),
                tint = palette.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun HomeChangelogTeaserRow(
    latestChangelog: ChangelogRelease,
    onClick: () -> Unit,
) {
    val palette = MiuixTheme.colorScheme
    val summary = remember(latestChangelog) { latestChangelog.displaySummary }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 18.dp, end = 16.dp, top = 13.dp, bottom = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(FramesR.string.changelog),
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.SemiBold,
            color = palette.onSurface,
            maxLines = 1,
        )
        Text(
            text = summary,
            style = MiuixTheme.textStyles.footnote1,
            color = palette.onSurfaceVariantSummary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Symbol(
            symbol = MiuixIcons.Symbol.ChevronForward,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = palette.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun HomeDesktopHero(
    icons: List<Icon>,
    iconCount: Int,
    wallpaper: Drawable?,
    shapeIndex: Int,
    animationsEnabled: Boolean,
    onShuffle: () -> Unit,
    onIconClick: (Icon) -> Unit,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val dark = isSystemInDarkTheme()
    val localWallpaper = remember(wallpaper, configuration) {
        wallpaper?.detachedCopy(context.resources)
    }
    val description = stringResource(R.string.home_shuffle_preview)
    val columns = 4
    val preview = remember(icons) { icons.take(columns * 2) }
    val formattedCount = remember(iconCount) {
        if (iconCount > 0) NumberFormat.getIntegerInstance().format(iconCount) else "—"
    }
    val fallbackBrush = remember(dark) {
        if (dark) {
            Brush.linearGradient(
                colors = listOf(Color(0xFF131D2A), Color(0xFF1D2E43), Color(0xFF182432)),
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color(0xFF2D4663), Color(0xFF496782), Color(0xFF6B7B8C)),
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 264.dp)
            .clipToBounds()
            .background(fallbackBrush),
    ) {
        if (localWallpaper != null) {
            AndroidView(
                factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.CENTER_CROP } },
                modifier = Modifier.matchParentSize(),
                update = { view ->
                    if (view.tag !== localWallpaper) {
                        view.tag = localWallpaper
                        view.setImageDrawable(localWallpaper)
                    }
                },
            )
        }

        val isPaperHero = LocalAppStyle.current == AppStyle.OBLATUM_PAPER
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isPaperHero) 112.dp else 98.dp)
                .align(Alignment.BottomCenter)
                .oblatumBlackSandblastScrim(
                    fallbackBrush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0x940A0E16)),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 264.dp)
                .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Crossfade(
                targetState = preview,
                animationSpec = tween(if (animationsEnabled) 240 else 0),
                label = "DesktopPreviewIcons",
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
            ) { group ->
                val firstRow = group.take(columns)
                val secondRow = group.drop(columns).take(columns)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(15.dp),
                ) {
                    listOf(firstRow, secondRow).filter { it.isNotEmpty() }.forEach { rowIcons ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            rowIcons.forEach { icon ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onIconClick(icon) },
                                ) {
                                    PackIconImage(
                                        icon = icon,
                                        shapeIndex = shapeIndex,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f),
                                    )
                                }
                            }
                            repeat(columns - rowIcons.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Text(
                    text = stringResource(BlueprintR.string.icon_library_count_unit, formattedCount),
                    style = MiuixTheme.textStyles.headline1,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                if (isPaperHero) {
                    OblatumSurfacePill(
                        text = stringResource(R.string.home_shuffle_short),
                        onClick = onShuffle,
                        horizontalPadding = 14.dp,
                        verticalPadding = 7.dp,
                        textStyle = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.semantics { contentDescription = description },
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f))
                            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.26f)), CircleShape)
                            .semantics { contentDescription = description }
                            .clickable(onClick = onShuffle)
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.home_shuffle_short),
                            style = MiuixTheme.textStyles.footnote1,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
