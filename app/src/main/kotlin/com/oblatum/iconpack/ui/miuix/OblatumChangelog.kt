package com.oblatum.iconpack.ui.miuix

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.oblatum.iconpack.R
import dev.jahir.blueprint.R as BlueprintR
import dev.jahir.blueprint.data.models.ChangelogContentBlock
import dev.jahir.blueprint.data.models.ChangelogImageEntry
import dev.jahir.blueprint.data.models.ChangelogImageLoader
import dev.jahir.blueprint.data.models.ChangelogRelease
import dev.jahir.blueprint.data.models.ICON_CATEGORY_RECENT
import dev.jahir.blueprint.data.models.Icon
import dev.jahir.frames.R as FramesR
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun MiuixChangelogSheet(
    show: Boolean,
    versions: List<ChangelogRelease>,
    catalogByResId: Map<Int, Icon> = emptyMap(),
    shapeIndex: Int = 0,
    animationsEnabled: Boolean = true,
    onIconClick: (Icon, String?) -> Unit = { _, _ -> },
    onViewVersionIcons: (ChangelogRelease) -> Unit = {},
    onOpenDonate: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val isPaper = LocalAppStyle.current == AppStyle.OBLATUM_PAPER
    val motionEnabled = animationsEnabled && LocalOblatumMotionConfig.current.enabled
    val gentleEasing = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
    val revealAnim = remember { Animatable(if (show || !motionEnabled || isPaper) 1f else 0f) }
    var lastShow by remember { mutableStateOf(show) }
    LaunchedEffect(show, motionEnabled, isPaper) {
        val openedNow = show && !lastShow
        lastShow = show
        if (isPaper || !motionEnabled) {
            revealAnim.snapTo(1f)
        } else if (!show) {
            delay(360L)
            revealAnim.snapTo(0f)
        } else if (openedNow) {
            revealAnim.snapTo(0f)
            delay(90L)
            revealAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 480, easing = gentleEasing),
            )
        } else {
            revealAnim.snapTo(1f)
        }
    }
    val slideOffsetPx = with(LocalDensity.current) { 22.dp.toPx() }

    HyperOsFullBottomSheet(
        show = show,
        title = stringResource(FramesR.string.changelog),
        onDismissRequest = onDismiss,
        endAction = {
            MiuixHeaderIconButton(onClick = onDismiss) {
                Symbol(
                    symbol = MiuixIcons.Symbol.Close1,
                    contentDescription = stringResource(FramesR.string.close),
                    modifier = Modifier.size(20.dp),
                    tint = colors.onSurface,
                )
            }
        },
        insideMargin = DpSize(20.dp, 0.dp),
        vellumAlpha = 0.90f,
    ) { sheetPadding ->
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val bottomPad = maxOf(sheetPadding.calculateBottomPadding(), navBottom) + 16.dp
        ChangelogSheetBody(
            active = show,
            versions = versions,
            catalogByResId = catalogByResId,
            shapeIndex = shapeIndex,
            contentPadding = PaddingValues(
                top = sheetPadding.calculateTopPadding() + 8.dp,
                bottom = bottomPad,
            ),
            modifier = if (isPaper) {
                Modifier.fillMaxWidth()
            } else {
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val p = revealAnim.value
                        alpha = p
                        translationY = (1f - p) * slideOffsetPx
                    }
            },
            onIconClick = onIconClick,
            onViewVersionIcons = onViewVersionIcons,
            onOpenDonate = onOpenDonate,
        )
    }
}

/**
 * Scrollable changelog content displayed inside [MiuixChangelogSheet].
 */
@Composable
internal fun ChangelogSheetBody(
    active: Boolean,
    versions: List<ChangelogRelease>,
    catalogByResId: Map<Int, Icon> = emptyMap(),
    shapeIndex: Int = 0,
    contentPadding: PaddingValues = PaddingValues(top = 8.dp, bottom = 16.dp),
    modifier: Modifier = Modifier,
    onIconClick: (Icon, String?) -> Unit = { _, _ -> },
    onViewVersionIcons: (ChangelogRelease) -> Unit = {},
    onOpenDonate: (() -> Unit)? = null,
) {
    val colors = MiuixTheme.colorScheme
    val isPaper = LocalAppStyle.current == AppStyle.OBLATUM_PAPER
    var lightboxMedia by remember { mutableStateOf<Pair<ChangelogImageEntry, Bitmap>?>(null) }
    var expandedEarlierKeys by rememberSaveable { mutableStateOf(emptyList<String>()) }

    LaunchedEffect(active) {
        if (!active) lightboxMedia = null
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(0.dp),
    ) {
        if (versions.isEmpty()) {
            MiuixEmptyState(stringResource(R.string.oblatum_changelog_empty))
        } else {
            versions.forEachIndexed { index, version ->
                val isLatest = index == 0
                val addedText = if (version.addedCount > 0) {
                    stringResource(BlueprintR.string.changelog_added_count, version.addedCount)
                } else {
                    null
                }
                val updatedText = if (version.updatedCount > 0) {
                    stringResource(BlueprintR.string.changelog_updated_count, version.updatedCount)
                } else {
                    null
                }
                val metaLine = remember(version.date, addedText, updatedText) {
                    listOfNotNull(
                        version.date.takeIf { it.isNotBlank() },
                        addedText,
                        updatedText,
                    ).joinToString(" · ")
                }

                if (isLatest) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Masthead: version title + micro "Current" badge + quiet meta subline
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = version.title,
                                style = MiuixTheme.textStyles.title2.copy(
                                    fontSize = 22.sp,
                                    lineHeight = 28.sp,
                                ),
                                fontWeight = FontWeight.Bold,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(colors.primary.copy(alpha = 0.11f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = stringResource(BlueprintR.string.changelog_current_badge),
                                    style = MiuixTheme.textStyles.footnote2.copy(
                                        fontSize = 11.sp,
                                        lineHeight = 14.sp,
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primary,
                                    maxLines = 1,
                                )
                            }
                        }
                        if (metaLine.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = metaLine,
                                style = MiuixTheme.textStyles.footnote1,
                                color = colors.onSurfaceVariantSummary,
                            )
                        }

                        ChangelogReleaseDetailBody(
                            version = version,
                            isLatest = true,
                            catalogByResId = catalogByResId,
                            shapeIndex = shapeIndex,
                            onIconClick = onIconClick,
                            onViewVersionIcons = onViewVersionIcons,
                            onImageClick = { entry, bmp -> lightboxMedia = entry to bmp },
                        )

                        if (onOpenDonate != null) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(onClick = onOpenDonate)
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(BlueprintR.string.changelog_donate_footer_prompt),
                                    style = MiuixTheme.textStyles.footnote1.copy(fontSize = 13.sp),
                                    color = colors.onSurfaceVariantSummary,
                                )
                                Spacer(modifier = Modifier.size(4.dp))
                                Text(
                                    text = stringResource(BlueprintR.string.changelog_donate_footer_action),
                                    style = MiuixTheme.textStyles.footnote1.copy(fontSize = 13.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primary,
                                )
                                Spacer(modifier = Modifier.size(2.dp))
                                Symbol(
                                    symbol = MiuixIcons.Symbol.ChevronForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = colors.primary,
                                )
                            }
                        }
                    }
                } else {
                    if (index == 1) {
                        Spacer(modifier = Modifier.height(22.dp))
                        HorizontalDivider(color = colors.dividerLine)
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = stringResource(BlueprintR.string.changelog_earlier_versions),
                            style = MiuixTheme.textStyles.footnote1.copy(fontSize = 13.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurfaceVariantSummary,
                            modifier = Modifier.padding(horizontal = 2.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    } else {
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    val releaseKey = "${version.title}_${version.date}_$index"
                    val expanded = expandedEarlierKeys.contains(releaseKey)
                    val toggleExpand = {
                        expandedEarlierKeys = if (expanded) {
                            expandedEarlierKeys - releaseKey
                        } else {
                            expandedEarlierKeys + releaseKey
                        }
                    }
                    val chevronRotation by animateFloatAsState(
                        targetValue = if (expanded) 90f else 0f,
                        animationSpec = tween(durationMillis = 200),
                        label = "changelogEarlierChevron",
                    )

                    val cardContent: @Composable () -> Unit = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = toggleExpand),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = version.title,
                                        style = MiuixTheme.textStyles.headline2.copy(fontSize = 16.5.sp),
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (metaLine.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = metaLine,
                                            style = MiuixTheme.textStyles.footnote2.copy(fontSize = 12.sp),
                                            color = colors.onSurfaceVariantSummary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Symbol(
                                    symbol = MiuixIcons.Symbol.ChevronForward,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .rotate(chevronRotation),
                                    tint = colors.onSurfaceVariantSummary,
                                )
                            }

                            if (!expanded && version.displaySummary.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = version.displaySummary,
                                    style = MiuixTheme.textStyles.footnote1.copy(
                                        fontSize = 13.5.sp,
                                        lineHeight = 19.sp,
                                    ),
                                    color = colors.onSurfaceSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = toggleExpand),
                                )
                            }

                            AnimatedVisibility(
                                visible = expanded,
                                enter = expandVertically(tween(240)) + fadeIn(tween(180)),
                                exit = shrinkVertically(tween(200)) + fadeOut(tween(140)),
                            ) {
                                ChangelogReleaseDetailBody(
                                    version = version,
                                    isLatest = false,
                                    catalogByResId = catalogByResId,
                                    shapeIndex = shapeIndex,
                                    onIconClick = onIconClick,
                                    onViewVersionIcons = onViewVersionIcons,
                                    onImageClick = { entry, bmp -> lightboxMedia = entry to bmp },
                                )
                            }
                        }
                    }

                    if (isPaper) {
                        OblatumSurfaceCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            insideMargin = PaddingValues(0.dp),
                        ) {
                            cardContent()
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(colors.surfaceContainer),
                        ) {
                            cardContent()
                        }
                    }
                }
            }
        }
    }

    val activeLightbox = lightboxMedia
    if (active && activeLightbox != null && !activeLightbox.second.isRecycled) {
        ChangelogIllustrationLightbox(
            entry = activeLightbox.first,
            bitmap = activeLightbox.second,
            onDismiss = { lightboxMedia = null },
        )
    }
}

@Composable
private fun ChangelogReleaseDetailBody(
    version: ChangelogRelease,
    isLatest: Boolean,
    catalogByResId: Map<Int, Icon>,
    shapeIndex: Int,
    onIconClick: (Icon, String?) -> Unit,
    onViewVersionIcons: (ChangelogRelease) -> Unit,
    onImageClick: (ChangelogImageEntry, Bitmap) -> Unit,
) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val isPaper = LocalAppStyle.current == AppStyle.OBLATUM_PAPER

    val resolvedIcons = remember(version, catalogByResId) {
        version.resolveIcons(context, catalogByResId)
    }
    val previewIcons = remember(resolvedIcons) {
        resolvedIcons.take(14)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        if (version.lead.isNotBlank()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = version.lead,
                style = MiuixTheme.textStyles.body2.copy(
                    fontSize = 14.5.sp,
                    lineHeight = 22.sp,
                ),
                color = colors.onSurface,
            )
        }

        if (version.blocks.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            var expandedMutedSections by rememberSaveable(version.title, version.date) {
                mutableStateOf(emptyList<Int>())
            }
            Column(modifier = Modifier.fillMaxWidth()) {
                var blockIdx = 0
                while (blockIdx < version.blocks.size) {
                    val prev = if (blockIdx > 0) version.blocks[blockIdx - 1] else null
                    val block = version.blocks[blockIdx]
                    if (block is ChangelogContentBlock.SectionHeader && block.muted) {
                        val mutedStartIdx = blockIdx
                        val mutedChildren = mutableListOf<ChangelogContentBlock>()
                        blockIdx += 1
                        while (
                            blockIdx < version.blocks.size &&
                            version.blocks[blockIdx] !is ChangelogContentBlock.SectionHeader
                        ) {
                            mutedChildren.add(version.blocks[blockIdx])
                            blockIdx += 1
                        }
                        if (mutedStartIdx > 0) {
                            Spacer(modifier = Modifier.height(18.dp))
                        }
                        val mutedExpanded = expandedMutedSections.contains(mutedStartIdx)
                        val toggleMuted = {
                            expandedMutedSections = if (mutedExpanded) {
                                expandedMutedSections - mutedStartIdx
                            } else {
                                expandedMutedSections + mutedStartIdx
                            }
                        }
                        val mutedChevronRotation by animateFloatAsState(
                            targetValue = if (mutedExpanded) 90f else 0f,
                            animationSpec = tween(durationMillis = 180),
                            label = "changelogMutedChevron_$mutedStartIdx",
                        )
                        val mutedItemCount = mutedChildren.count { it is ChangelogContentBlock.TextItem }
                        val mutedTitle = if (mutedItemCount > 0) {
                            stringResource(BlueprintR.string.changelog_muted_count, block.title, mutedItemCount)
                        } else {
                            block.title
                        }
                        val mutedContainerContent: @Composable () -> Unit = {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(onClick = toggleMuted),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = mutedTitle,
                                        style = MiuixTheme.textStyles.footnote1.copy(fontSize = 13.sp),
                                        fontWeight = FontWeight.Medium,
                                        color = colors.onSurfaceVariantSummary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Symbol(
                                        symbol = MiuixIcons.Symbol.ChevronForward,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(14.dp)
                                            .rotate(mutedChevronRotation),
                                        tint = colors.onSurfaceVariantSummary,
                                    )
                                }
                                AnimatedVisibility(
                                    visible = mutedExpanded,
                                    enter = expandVertically(tween(200)) + fadeIn(tween(160)),
                                    exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(7.dp),
                                    ) {
                                        mutedChildren.forEach { child ->
                                            when (child) {
                                                is ChangelogContentBlock.TextItem -> {
                                                    ChangelogBulletItem(block = child, muted = true)
                                                }
                                                is ChangelogContentBlock.Illustration -> {
                                                    ChangelogIllustrationBlock(
                                                        entry = child.image,
                                                        onClick = { bmp -> onImageClick(child.image, bmp) },
                                                    )
                                                }
                                                is ChangelogContentBlock.SectionHeader -> Unit
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (isPaper) {
                            OblatumSurfaceCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 14.dp,
                                raised = false,
                                insideMargin = PaddingValues(0.dp),
                            ) {
                                mutedContainerContent()
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.surfaceContainer),
                            ) {
                                mutedContainerContent()
                            }
                        }
                        continue
                    }

                    val next = if (blockIdx + 1 < version.blocks.size) version.blocks[blockIdx + 1] else null
                    when (block) {
                        is ChangelogContentBlock.SectionHeader -> {
                            if (blockIdx > 0) {
                                val gap = if (prev is ChangelogContentBlock.Illustration) 24.dp else 20.dp
                                Spacer(modifier = Modifier.height(gap))
                            }
                            Text(
                                text = block.title,
                                style = MiuixTheme.textStyles.headline2.copy(fontSize = 15.5.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                            )
                        }

                        is ChangelogContentBlock.TextItem -> {
                            if (blockIdx > 0) {
                                val gap = when {
                                    prev is ChangelogContentBlock.SectionHeader -> 10.dp
                                    prev is ChangelogContentBlock.Illustration -> 14.dp
                                    else -> 11.dp
                                }
                                Spacer(modifier = Modifier.height(gap))
                            }
                            val isEditorialIntro = block.leadTitle.isBlank() &&
                                next is ChangelogContentBlock.Illustration &&
                                prev !is ChangelogContentBlock.TextItem
                            if (isEditorialIntro) {
                                Text(
                                    text = block.text,
                                    style = MiuixTheme.textStyles.body2.copy(
                                        fontSize = 14.sp,
                                        lineHeight = 21.5.sp,
                                    ),
                                    color = colors.onSurfaceSecondary,
                                )
                            } else {
                                ChangelogBulletItem(
                                    block = block,
                                    muted = false,
                                )
                            }
                        }

                        is ChangelogContentBlock.Illustration -> {
                            if (blockIdx > 0) {
                                val gap = when (prev) {
                                    is ChangelogContentBlock.SectionHeader,
                                    is ChangelogContentBlock.TextItem -> 10.dp
                                    else -> 14.dp
                                }
                                Spacer(modifier = Modifier.height(gap))
                            }
                            ChangelogIllustrationBlock(
                                entry = block.image,
                                onClick = { bmp -> onImageClick(block.image, bmp) },
                            )
                        }
                    }
                    blockIdx += 1
                }
            }
        }

        if (previewIcons.isNotEmpty()) {
            Spacer(modifier = Modifier.height(20.dp))
            val galleryContent: @Composable () -> Unit = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onViewVersionIcons(version) }
                            .padding(bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(BlueprintR.string.changelog_release_icons_title),
                            style = MiuixTheme.textStyles.body2.copy(fontSize = 14.5.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = stringResource(
                                    BlueprintR.string.changelog_view_all_short,
                                    resolvedIcons.size,
                                ),
                                style = MiuixTheme.textStyles.footnote1.copy(fontSize = 13.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primary,
                                maxLines = 1,
                            )
                            Symbol(
                                symbol = MiuixIcons.Symbol.ChevronForward,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = colors.primary,
                            )
                        }
                    }
                    LazyRow(
                        contentPadding = PaddingValues(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(
                            items = previewIcons,
                            key = { "${version.title}_${it.resId}_${it.name}" },
                        ) { icon ->
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onIconClick(icon, ICON_CATEGORY_RECENT) },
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
                }
            }

            if (isPaper) {
                OblatumSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp,
                    raised = isLatest,
                    insideMargin = PaddingValues(0.dp),
                ) {
                    galleryContent()
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (isLatest) colors.surfaceContainer else colors.surfaceContainerHigh),
                ) {
                    galleryContent()
                }
            }
        }
    }
}

@Composable
private fun ChangelogIllustrationBlock(
    entry: ChangelogImageEntry,
    onClick: (Bitmap) -> Unit,
) {
    val context = LocalContext.current
    val dark = LocalOblatumDark.current
    val isPaper = LocalAppStyle.current == AppStyle.OBLATUM_PAPER
    val colors = MiuixTheme.colorScheme
    val maxWidthPx = remember(context) {
        context.resources.displayMetrics.widthPixels.coerceIn(720, 1440)
    }

    var bitmap by remember(entry, dark, maxWidthPx) {
        mutableStateOf(ChangelogImageLoader.getCached(entry, dark, maxWidthPx))
    }
    LaunchedEffect(entry, dark, maxWidthPx) {
        val cached = ChangelogImageLoader.getCached(entry, dark, maxWidthPx)
        if (cached != null && !cached.isRecycled) {
            bitmap = cached
        } else {
            bitmap = withContext(Dispatchers.IO) {
                ChangelogImageLoader.loadBlocking(context, entry, dark, maxWidthPx)
            }
        }
    }

    val loaded = bitmap?.takeIf { !it.isRecycled }
    val hintAspect = entry.aspectRatio
    if (loaded == null && hintAspect == null) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        OblatumSurfaceCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = if (isPaper) 18.dp else 16.dp,
            insideMargin = PaddingValues(0.dp),
            raised = isPaper,
            mediaSurface = true,
        ) {
            if (loaded != null) {
                val naturalAspect = loaded.width.toFloat() / loaded.height.coerceAtLeast(1)
                val displayAspect = (hintAspect ?: naturalAspect).coerceIn(0.65f, 3.2f)
                val maxImgHeight = if (displayAspect >= 1.0f) 460.dp else 360.dp
                val imageBitmap = remember(loaded) { loaded.asImageBitmap() }
                Image(
                    bitmap = imageBitmap,
                    contentDescription = entry.caption.ifBlank { entry.src },
                    contentScale = if (naturalAspect < 0.65f) ContentScale.Crop else ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(displayAspect)
                        .heightIn(max = maxImgHeight)
                        .clickable { onClick(loaded) },
                )
            } else if (hintAspect != null) {
                val safeAspect = hintAspect.coerceIn(0.65f, 3.2f)
                val maxImgHeight = if (safeAspect >= 1.0f) 460.dp else 360.dp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(safeAspect)
                        .heightIn(max = maxImgHeight)
                        .background(colors.surfaceContainerHigh),
                )
            }
        }

        if (entry.caption.isNotBlank() && loaded != null) {
            Text(
                text = entry.caption,
                style = MiuixTheme.textStyles.footnote1.copy(
                    fontSize = 13.sp,
                    lineHeight = 18.5.sp,
                ),
                color = colors.onSurfaceSecondary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

@Composable
private fun ChangelogIllustrationLightbox(
    entry: ChangelogImageEntry,
    bitmap: Bitmap,
    onDismiss: () -> Unit,
) {
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    var scale by remember(bitmap) { mutableFloatStateOf(1f) }
    var offset by remember(bitmap) { mutableStateOf(Offset.Zero) }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xE6080B10))
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { if (scale <= 1.02f) onDismiss() },
                        onDoubleTap = {
                            if (scale > 1.2f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.4f
                            }
                        },
                    )
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 3.5f)
                        scale = nextScale
                        offset = if (nextScale <= 1.02f) {
                            Offset.Zero
                        } else {
                            Offset(
                                x = (offset.x + pan.x).coerceIn(-600f * nextScale, 600f * nextScale),
                                y = (offset.y + pan.y).coerceIn(-600f * nextScale, 600f * nextScale),
                            )
                        }
                    }
                },
        ) {
            Image(
                bitmap = imageBitmap,
                contentDescription = entry.caption.ifBlank { entry.src },
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = statusTop + 56.dp,
                        bottom = navBottom + if (entry.caption.isNotBlank()) 64.dp else 28.dp,
                    )
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
            )

            if (LocalAppStyle.current == AppStyle.OBLATUM_PAPER) {
                OblatumDieCutCircleButton(
                    onClick = onDismiss,
                    size = 40.dp,
                    overDarkMedia = true,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = statusTop + 14.dp, end = 16.dp),
                ) {
                    Symbol(
                        symbol = MiuixIcons.Symbol.Close1,
                        contentDescription = stringResource(FramesR.string.close),
                        modifier = Modifier.size(18.dp),
                        tint = Color.White,
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = statusTop + 14.dp, end = 16.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Symbol(
                        symbol = MiuixIcons.Symbol.Close1,
                        contentDescription = stringResource(FramesR.string.close),
                        modifier = Modifier.size(18.dp),
                        tint = Color.White,
                    )
                }
            }

            if (entry.caption.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .oblatumBlackSandblastScrim(
                            fallbackBrush = Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0x99080B10)),
                            ),
                            baseMaxAlpha = 0.28f,
                            sandMaxAlpha = 0.48f,
                            fadeEnd = 0.90f,
                        )
                        .padding(
                            start = 24.dp,
                            end = 24.dp,
                            top = 26.dp,
                            bottom = navBottom + 20.dp,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = entry.caption,
                        style = MiuixTheme.textStyles.footnote1,
                        color = Color.White.copy(alpha = 0.90f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ChangelogBulletItem(
    block: ChangelogContentBlock.TextItem,
    muted: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    val bodyStyle = MiuixTheme.textStyles.body2.copy(
        fontSize = if (muted) 13.sp else 14.5.sp,
        lineHeight = if (muted) 19.5.sp else 22.sp,
    )
    val styledText = remember(block, muted, colors.onSurface, colors.onSurfaceSecondary, colors.onSurfaceVariantSummary) {
        if (muted) {
            buildAnnotatedString {
                withStyle(SpanStyle(color = colors.onSurfaceVariantSummary.copy(alpha = 0.88f))) {
                    append(block.text)
                }
            }
        } else if (block.leadTitle.isNotBlank()) {
            val separator = if (block.leadTitle.any { it.code > 127 }) "：" else ": "
            buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        color = colors.onSurface,
                        fontWeight = FontWeight.Medium,
                    ),
                ) {
                    append(block.leadTitle)
                    append(separator)
                }
                withStyle(SpanStyle(color = colors.onSurfaceSecondary)) {
                    append(block.text)
                }
            }
        } else {
            val text = block.text
            val zh = text.indexOf('：')
            val en = text.indexOf(": ")
            val sepIndex = when {
                zh in 1..20 -> zh
                en in 1..26 -> en
                else -> -1
            }
            val leadEnd = if (sepIndex > 0) sepIndex + if (text[sepIndex] == '：') 1 else 2 else -1
            if (leadEnd > 0 && leadEnd < text.length) {
                buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            color = colors.onSurface,
                            fontWeight = FontWeight.Medium,
                        ),
                    ) {
                        append(text.substring(0, leadEnd))
                    }
                    withStyle(SpanStyle(color = colors.onSurfaceSecondary)) {
                        append(text.substring(leadEnd))
                    }
                }
            } else {
                buildAnnotatedString {
                    withStyle(SpanStyle(color = colors.onSurfaceSecondary)) {
                        append(text)
                    }
                }
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = if (muted) 8.dp else 9.dp)
                .size(if (muted) 3.dp else 4.dp)
                .clip(CircleShape)
                .background(
                    colors.onSurfaceVariantSummary.copy(alpha = if (muted) 0.36f else 0.48f),
                ),
        )
        Text(
            text = styledText,
            style = bodyStyle,
            modifier = Modifier.weight(1f),
        )
    }
}
