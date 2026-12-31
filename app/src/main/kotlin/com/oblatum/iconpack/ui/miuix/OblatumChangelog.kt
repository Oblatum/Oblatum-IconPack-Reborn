package com.oblatum.iconpack.ui.miuix

import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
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
            // Oblatum Paper: eliminate legacy 90ms+480ms laggy reveal completely!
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
    ) { sheetPadding ->
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val bottomPad = maxOf(sheetPadding.calculateBottomPadding(), navBottom) + 14.dp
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
    contentPadding: PaddingValues = PaddingValues(top = 8.dp, bottom = 14.dp),
    modifier: Modifier = Modifier,
    onIconClick: (Icon, String?) -> Unit = { _, _ -> },
    onViewVersionIcons: (ChangelogRelease) -> Unit = {},
) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val isPaper = LocalAppStyle.current == AppStyle.OBLATUM_PAPER
    val actionShape = remember { RoundedCornerShape(12.dp) }
    var lightboxMedia by remember { mutableStateOf<Pair<ChangelogImageEntry, Bitmap>?>(null) }

    LaunchedEffect(active) {
        if (!active) lightboxMedia = null
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
            if (versions.isEmpty()) {
                MiuixEmptyState(stringResource(R.string.oblatum_changelog_empty))
            } else {
                versions.forEachIndexed { index, version ->
                    if (index > 0) {
                        HorizontalDivider(color = colors.dividerLine)
                    }
                    val resolvedIcons = remember(version, catalogByResId) {
                        version.resolveIcons(context, catalogByResId)
                    }
                    val previewIcons = remember(resolvedIcons) {
                        resolvedIcons.take(14)
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = version.title,
                                    style = MiuixTheme.textStyles.headline1,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                )
                                if (version.date.isNotBlank()) {
                                    Text(
                                        text = version.date,
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = colors.onSurfaceVariantSummary,
                                        modifier = Modifier.padding(bottom = 1.dp),
                                    )
                                }
                            }
                            if (version.hasIcons) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (version.addedCount > 0) {
                                        ChangelogCountPill(
                                            text = stringResource(BlueprintR.string.changelog_added_count, version.addedCount),
                                            highlighted = true,
                                        )
                                    }
                                    if (version.updatedCount > 0) {
                                        ChangelogCountPill(
                                            text = stringResource(BlueprintR.string.changelog_updated_count, version.updatedCount),
                                            highlighted = false,
                                        )
                                    }
                                }
                            }
                        }

                        if (version.summary.isNotBlank()) {
                            Text(
                                text = version.summary,
                                style = MiuixTheme.textStyles.footnote1,
                                color = colors.onSurfaceVariantSummary,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (version.blocks.isNotEmpty()) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                version.blocks.forEachIndexed { blockIdx, block ->
                                    if (blockIdx > 0) {
                                        val prev = version.blocks[blockIdx - 1]
                                        val gap = when {
                                            prev is ChangelogContentBlock.TextItem &&
                                                block is ChangelogContentBlock.Illustration -> 8.dp
                                            prev is ChangelogContentBlock.Illustration &&
                                                block is ChangelogContentBlock.TextItem -> 18.dp
                                            prev is ChangelogContentBlock.Illustration &&
                                                block is ChangelogContentBlock.Illustration -> 12.dp
                                            else -> 10.dp
                                        }
                                        Spacer(modifier = Modifier.height(gap))
                                    }
                                    when (block) {
                                        is ChangelogContentBlock.TextItem -> {
                                            ChangelogStructuredTextItem(
                                                text = block.text,
                                                isPaper = isPaper,
                                            )
                                        }

                                        is ChangelogContentBlock.Illustration -> {
                                            ChangelogIllustrationBlock(
                                                entry = block.image,
                                                onClick = { bmp -> lightboxMedia = block.image to bmp },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (previewIcons.isNotEmpty()) {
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

                            if (isPaper) {
                                OblatumSurfaceCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    cornerRadius = 14.dp,
                                    raised = true,
                                    insideMargin = PaddingValues(0.dp),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onViewVersionIcons(version) }
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = stringResource(BlueprintR.string.changelog_view_icons, resolvedIcons.size),
                                            style = MiuixTheme.textStyles.footnote1,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Symbol(
                                            symbol = MiuixIcons.Symbol.ChevronForward,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                            tint = colors.primary,
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(actionShape)
                                        .background(colors.surfaceContainer)
                                        .clickable { onViewVersionIcons(version) }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(BlueprintR.string.changelog_view_icons, resolvedIcons.size),
                                        style = MiuixTheme.textStyles.footnote1,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Symbol(
                                        symbol = MiuixIcons.Symbol.ChevronForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = colors.primary,
                                    )
                                }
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
                val imageBitmap = remember(loaded) { loaded.asImageBitmap() }
                Image(
                    bitmap = imageBitmap,
                    contentDescription = entry.caption.ifBlank { entry.src },
                    contentScale = if (naturalAspect < 0.65f) ContentScale.Crop else ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(displayAspect)
                        .heightIn(max = 320.dp)
                        .clickable { onClick(loaded) },
                )
            } else if (hintAspect != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(hintAspect.coerceIn(0.65f, 3.2f))
                        .background(colors.surfaceContainerHigh),
                )
            }
        }

        if (entry.caption.isNotBlank() && loaded != null) {
            Text(
                text = entry.caption,
                style = MiuixTheme.textStyles.footnote2,
                color = colors.onSurfaceVariantSummary,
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
private fun ChangelogStructuredTextItem(
    text: String,
    isPaper: Boolean,
) {
    val colors = MiuixTheme.colorScheme
    val sepIndex = remember(text) {
        val zh = text.indexOf('：')
        val en = text.indexOf(": ")
        when {
            zh in 1..14 -> zh
            en in 1..20 -> en
            else -> -1
        }
    }
    if (sepIndex > 0) {
        val lead = text.substring(0, sepIndex).trim()
        val detail = text.substring(sepIndex + if (text[sepIndex] == '：') 1 else 2).trim()
        if (detail.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 5.dp)
                        .size(width = 3.dp, height = 14.dp)
                        .clip(CircleShape)
                        .background(
                            if (isPaper) colors.primary.copy(alpha = 0.78f)
                            else colors.primary.copy(alpha = 0.65f),
                        ),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = lead,
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = detail,
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceSecondary,
                    )
                }
            }
            return
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 8.dp)
                .size(5.dp)
                .clip(CircleShape)
                .background(colors.onSurfaceVariantSummary.copy(alpha = 0.65f)),
        )
        Text(
            text = text,
            style = MiuixTheme.textStyles.body2,
            color = colors.onSurfaceSecondary,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
internal fun ChangelogCountPill(
    text: String,
    highlighted: Boolean,
) {
    if (LocalAppStyle.current == AppStyle.OBLATUM_PAPER) {
        OblatumPaperBadge(
            text = text,
            highlighted = highlighted,
        )
        return
    }
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(
                if (highlighted) colors.primary.copy(alpha = 0.14f)
                else colors.surfaceContainerHigh,
            )
            .padding(horizontal = 9.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote2,
            fontWeight = FontWeight.SemiBold,
            color = if (highlighted) colors.primary else colors.onSurfaceSecondary,
            maxLines = 1,
        )
    }
}
