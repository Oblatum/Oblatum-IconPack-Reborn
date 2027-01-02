package com.oblatum.iconpack.ui.miuix

import android.widget.ImageView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.oblatum.iconpack.R
import com.oblatum.iconpack.variants.automatic
import dev.jahir.blueprint.data.models.IconSystem
import dev.jahir.blueprint.extensions.drawableRes
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.icon.symbol.Ok
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

internal data class LauncherRefreshUi(
    val title: String,
    val message: String,
    val openAction: String,
    val entrySummary: String,
    val canOpenDirectly: Boolean,
    val showRelayCard: Boolean,
)

internal data class SystemIconsState(
    val systems: List<IconSystem>,
    val selected: String,
    val currentKey: String,
    val recommendedKey: String?,
    val active: String,
    val status: String,
    val action: String,
    val canApply: Boolean,
    val busy: Boolean,
    val autoRestore: Boolean,
    val launcherRefresh: LauncherRefreshUi? = null,
)

@Composable
internal fun SystemIconsScreen(
    state: SystemIconsState,
    onBack: () -> Unit,
    onChoose: (IconSystem) -> Unit,
    onRestore: (Boolean) -> Unit,
    onOpenLauncherRefresh: (fromRelayCard: Boolean) -> Unit,
    onDismissLauncherRefresh: () -> Unit,
    onDetails: () -> Unit,
    onApply: () -> Unit,
    dialogs: @Composable () -> Unit,
) {
    val scroll = MiuixScrollBehavior()
    val scrollState = rememberScrollState()
    val isScrolled by remember { derivedStateOf { scrollState.value > 0 } }
    val switchable = remember(state.systems) { state.systems.filterNot { it.automatic } }
    val compact = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height.toDp() < 480.dp || fontScale > 1.4f
    }
    val colors = MiuixTheme.colorScheme
    val showRelay = state.launcherRefresh?.showRelayCard == true
    LaunchedEffect(compact, showRelay) {
        if (compact && showRelay) scrollState.animateScrollTo(0)
    }
    val applyBar: @Composable () -> Unit = {
        val isPaperBar = LocalAppStyle.current == AppStyle.OBLATUM_PAPER
        val darkBar = LocalOblatumDark.current
        val oledBar = LocalOblatumOled.current
        val barFadeBg = when {
            !isPaperBar -> Modifier.background(colors.surface)
            else -> {
                val baseCanvas = when {
                    darkBar && oledBar -> OblatumPaperPalette.DarkCanvasOled
                    darkBar -> OblatumPaperPalette.DarkCanvas
                    else -> OblatumPaperPalette.LightCanvas
                }
                Modifier.oblatumVellumSurface(
                    backdrop = LocalHyperOsBackdrop.current,
                    shape = RectangleShape,
                    cornerRadius = 0.dp,
                    isCircleOrPill = false,
                    topOnly = false,
                    alphaOverride = if (darkBar && oledBar) 0.96f else 0.90f,
                    progressive = true,
                    bottomUp = true,
                    mistColorOverride = baseCanvas,
                    presence = 1f,
                    drawContour = false,
                )
            }
        }
        Box(
            Modifier.fillMaxWidth()
                .then(barFadeBg)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier.widthIn(max = 680.dp).fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = if (isPaperBar) 22.dp else 8.dp,
                        bottom = 10.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val refreshUi = state.launcherRefresh
                if (!compact && refreshUi != null && refreshUi.showRelayCard) {
                    LauncherRefreshRelayCard(
                        refresh = refreshUi,
                        isPaper = isPaperBar,
                        onOpenSettings = { onOpenLauncherRefresh(true) },
                        onDismiss = onDismissLauncherRefresh,
                    )
                } else {
                    if (!compact && state.status.isNotBlank()) {
                        Text(
                            text = state.status,
                            modifier = Modifier.fillMaxWidth(),
                            color = colors.onSurfaceVariantSummary,
                            style = MiuixTheme.textStyles.footnote1,
                            textAlign = TextAlign.Center,
                        )
                    }
                    if (isPaperBar) {
                        OblatumPrimaryButton(
                            text = state.action,
                            onClick = onApply,
                            enabled = state.canApply,
                            modifier = Modifier.fillMaxWidth(),
                            minHeight = 50.dp,
                        )
                    } else {
                        TextButton(
                            text = state.action,
                            onClick = onApply,
                            enabled = state.canApply,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            minHeight = 50.dp,
                        )
                    }
                }
            }
        }
    }
    val screenBody: @Composable (PaddingValues) -> Unit = { padding ->
        Box(
            Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .overScrollVertical()
                    .scrollEndHaptic()
                    .verticalScroll(scrollState)
                    .padding(horizontal = HyperOsTokens.PageHorizontalPadding)
                    .padding(
                        top = padding.calculateTopPadding() + 8.dp,
                        bottom = padding.calculateBottomPadding() + 10.dp,
                    ),
                verticalArrangement = Arrangement.spacedBy(HyperOsTokens.CardSpacing),
            ) {
                val refreshUi = state.launcherRefresh
                if (compact && refreshUi != null && refreshUi.showRelayCard) {
                    LauncherRefreshRelayCard(
                        refresh = refreshUi,
                        isPaper = LocalAppStyle.current == AppStyle.OBLATUM_PAPER,
                        onOpenSettings = { onOpenLauncherRefresh(true) },
                        onDismiss = onDismissLauncherRefresh,
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    switchable.forEach { system ->
                        val selected = state.selected == system.key
                        val isCurrent = state.currentKey == system.key
                        val isRecommended = state.recommendedKey == system.key
                        SystemPresetCard(
                            system = system,
                            selected = selected,
                            isCurrent = isCurrent,
                            isRecommended = isRecommended,
                            enabled = !state.busy,
                            onClick = { onChoose(system) },
                        )
                    }
                }

                if (compact && state.status.isNotBlank() && state.launcherRefresh?.showRelayCard != true) {
                    Text(
                        text = state.status,
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                }

                Text(
                    text = stringResource(R.string.icon_automatic_hint),
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )

                OblatumSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = HyperOsTokens.CardCornerRadius,
                ) {
                    OblatumSwitchPreference(
                        checked = state.autoRestore,
                        onCheckedChange = onRestore,
                        title = stringResource(R.string.icon_restore),
                        summary = stringResource(R.string.icon_restore_hint),
                        enabled = !state.busy,
                    )
                    state.launcherRefresh?.let { refreshUi ->
                        ArrowPreference(
                            title = stringResource(R.string.icon_refresh_entry_title),
                            summary = refreshUi.entrySummary,
                            enabled = !state.busy,
                            onClick = { onOpenLauncherRefresh(false) },
                        )
                    }
                    ArrowPreference(
                        title = stringResource(R.string.icon_diagnostics),
                        onClick = onDetails,
                    )
                }
            }
        }
    }
    HyperOsChromeScaffold(
        title = stringResource(R.string.icon_styles),
        scrollBehavior = scroll,
        compact = compact,
        isContentScrolled = isScrolled,
        navigationIcon = { MiuixBackButton(onBack) },
        bottomBar = if (compact && showRelay) ({}) else applyBar,
        dialogs = dialogs,
    ) { padding ->
        screenBody(padding)
    }
}

@Composable
private fun LauncherRefreshRelayCard(
    refresh: LauncherRefreshUi,
    isPaper: Boolean,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    OblatumSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = HyperOsTokens.CardCornerRadius,
        raised = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 6.dp, end = 4.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(colors.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Symbol(
                        symbol = MiuixIcons.Symbol.Ok,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = colors.primary,
                    )
                }
                Text(
                    text = refresh.title,
                    style = MiuixTheme.textStyles.headline2,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Symbol(
                        symbol = MiuixIcons.Symbol.Close1,
                        contentDescription = stringResource(R.string.icon_refresh_dismiss),
                        modifier = Modifier.size(16.dp),
                        tint = colors.onSurfaceVariantSummary,
                    )
                }
            }
            Text(
                text = refresh.message,
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 12.dp),
            )
            if (refresh.canOpenDirectly) {
                val btnModifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, end = 12.dp)
                if (isPaper) {
                    OblatumPrimaryButton(
                        text = refresh.openAction,
                        onClick = onOpenSettings,
                        modifier = btnModifier,
                        minHeight = 48.dp,
                    )
                } else {
                    TextButton(
                        text = refresh.openAction,
                        onClick = onOpenSettings,
                        modifier = btnModifier,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        minHeight = 48.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun SystemPresetCard(
    system: IconSystem,
    selected: Boolean,
    isCurrent: Boolean,
    isRecommended: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val isPaper = LocalAppStyle.current == AppStyle.OBLATUM_PAPER
    val dark = LocalOblatumDark.current
    val borderShape = remember { RoundedCornerShape(HyperOsTokens.CardCornerRadius) }
    val previewNames = remember(system.preview) { system.preview.take(6) }

    val cardContent: @Composable (Modifier) -> Unit = { cardModifier ->
        OblatumSurfaceCard(
            modifier = cardModifier.then(
                if (!isPaper && selected) Modifier.border(BorderStroke(1.5.dp, colors.primary), borderShape)
                else Modifier,
            ),
            cornerRadius = HyperOsTokens.CardCornerRadius,
            raised = selected,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (!isPaper && selected) Modifier.background(colors.primary.copy(alpha = 0.04f))
                        else Modifier,
                    )
                    .selectable(
                        selected = selected,
                        enabled = enabled,
                        role = Role.RadioButton,
                        onClick = onClick,
                    )
                    .padding(horizontal = 18.dp, vertical = 15.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = system.title,
                            style = MiuixTheme.textStyles.headline1,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (system.subtitle != system.title) {
                            Text(
                                text = system.subtitle,
                                style = MiuixTheme.textStyles.footnote1,
                                color = colors.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                        if (isRecommended) {
                            if (isPaper) {
                                OblatumPaperBadge(
                                    text = stringResource(R.string.icon_device_match_tag),
                                    highlighted = true,
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.primary.copy(alpha = 0.12f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.icon_device_match_tag),
                                        style = MiuixTheme.textStyles.footnote2,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.primary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (isCurrent) {
                            if (isPaper) {
                                OblatumPaperBadge(
                                    text = stringResource(R.string.icon_in_use),
                                    highlighted = false,
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(colors.onSurface.copy(alpha = 0.06f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.icon_in_use),
                                        style = MiuixTheme.textStyles.footnote2,
                                        color = colors.onSurfaceVariantSummary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        SelectionMark(selected = selected)
                    }
                }

                if (previewNames.isNotEmpty()) {
                    val iconRow: @Composable () -> Unit = {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            previewNames.forEach { resName ->
                                PreviewDrawableIcon(
                                    resName = resName,
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f),
                                )
                            }
                            repeat((6 - previewNames.size).coerceAtLeast(0)) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    if (isPaper) {
                        OblatumIconWell(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 16.dp,
                        ) {
                            iconRow()
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.onSurface.copy(alpha = 0.035f)),
                        ) {
                            iconRow()
                        }
                    }
                }
            }
        }
    }

    if (isPaper) {
        // Signature Oblatum stacked laminated accent peek edge animating strictly on GPU
        // (fixed 5.5.dp top reservation -> zero per-frame LazyColumn relayout!)
        val motionEnabled = LocalOblatumMotionConfig.current.enabled
        val peekShape = remember { OblatumSquircleShape(16.dp, topOnly = true) }
        val accentFill = if (dark) OblatumPaperPalette.DarkPrimaryFill else colors.primary
        val sandblast = remember(accentFill) { OblatumColorMath.resolveAutoSandblast(accentFill, mix = 0.72) }
        val riceAlpha = remember(accentFill, dark) {
            OblatumColorMath.suggestRicePaperAlpha(accentFill, darkTheme = dark)
        }
        val peekProgress by animateFloatAsState(
            targetValue = if (selected) 1f else 0f,
            animationSpec = if (motionEnabled) {
                spring(dampingRatio = 0.90f, stiffness = 560f)
            } else {
                tween(durationMillis = 0)
            },
            label = "SystemPresetPeekProgress",
        )
        val safeProgress = peekProgress.coerceIn(0f, 1f)
        val peekMaxDp = 5.5.dp
        val peekMaxPx = with(LocalDensity.current) { peekMaxDp.toPx() }
        Box(modifier = Modifier.fillMaxWidth().padding(top = peekMaxDp)) {
            if (safeProgress > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .height(22.dp)
                        .graphicsLayer {
                            translationY = -peekMaxPx * safeProgress
                            alpha = safeProgress
                        }
                        .clip(peekShape)
                        .drawWithCache {
                            val grad = Brush.verticalGradient(listOf(sandblast.baseColor, sandblast.targetColor))
                            val contact = Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.42f to Color.Transparent,
                                1.0f to Color.Black.copy(alpha = if (dark) 0.42f else 0.16f),
                            )
                            onDrawBehind {
                                drawRect(brush = grad)
                                if (riceAlpha > 0.01f) {
                                    drawRect(color = Color.White.copy(alpha = riceAlpha * 0.85f))
                                }
                                drawRect(brush = contact)
                            }
                        },
                )
            }
            cardContent(Modifier.fillMaxWidth())
        }
    } else {
        cardContent(Modifier.fillMaxWidth())
    }
}

@Composable
private fun SelectionMark(selected: Boolean) {
    if (LocalAppStyle.current == AppStyle.OBLATUM_PAPER) {
        OblatumSelectionMark(selected = selected, size = 22.dp)
        return
    }
    val colors = MiuixTheme.colorScheme
    if (selected) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(colors.primary),
            contentAlignment = Alignment.Center,
        ) {
            Symbol(
                symbol = MiuixIcons.Symbol.Ok,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = colors.onPrimary,
            )
        }
    } else {
        Box(
            modifier = Modifier
                .size(22.dp)
                .border(BorderStroke(1.5.dp, colors.outline), CircleShape),
        )
    }
}

@Composable
private fun PreviewDrawableIcon(
    resName: String,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
        modifier = modifier,
        update = { view ->
            if (view.tag != resName) {
                view.tag = resName
                val id = view.context.drawableRes(resName)
                if (id != 0) view.setImageResource(id) else view.setImageDrawable(null)
            }
        },
    )
}
