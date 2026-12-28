package com.oblatum.iconpack.ui.miuix

import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.oblatum.iconpack.R
import dev.jahir.blueprint.R as BlueprintR
import dev.jahir.blueprint.data.models.AdaptationCoverage
import dev.jahir.blueprint.data.models.ExtraChannelItem
import dev.jahir.blueprint.data.models.RequestApp
import dev.jahir.blueprint.data.models.loadRequestExtraChannels
import dev.jahir.frames.extensions.resources.lower
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun MiuixRequestTabContent(
    apps: List<RequestApp>,
    appsLoaded: Boolean,
    selectedApps: List<RequestApp>,
    adaptationCoverage: AdaptationCoverage = AdaptationCoverage(),
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    bottomExtraPadding: Dp,
    listState: LazyListState = rememberLazyListState(),
    onToggleApp: (RequestApp, Boolean) -> Unit,
    onToggleSelectAll: () -> Unit,
    onScanShortcuts: (() -> Unit)? = null,
    onExtraChannelClick: (ExtraChannelItem) -> Unit,
) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val extraSection = remember(context) { context.loadRequestExtraChannels() }
    val trimmed = searchQuery.trim()
    val selectedSet = remember(selectedApps) { selectedApps.toSet() }
    val filtered = remember(apps, trimmed) {
        if (trimmed.isEmpty()) apps
        else {
            val q = trimmed.lower()
            apps.filter {
                it.name.lower().contains(q) ||
                    it.packageName.lower().contains(q) ||
                    it.component.lower().contains(q)
            }
        }
    }
    val requestLimit = integerResource(BlueprintR.integer.max_apps_to_request)
    val allSelected = apps.isNotEmpty() &&
        (selectedApps.size >= apps.size || (requestLimit > 0 && selectedApps.size >= requestLimit))

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .overScrollVertical()
                .scrollEndHaptic(),
            contentPadding = PaddingValues(
                start = HyperOsTokens.PageHorizontalPadding,
                end = HyperOsTokens.PageHorizontalPadding,
                top = contentPadding.calculateTopPadding() + 6.dp,
                bottom = contentPadding.calculateBottomPadding() + bottomExtraPadding + 8.dp,
            ),
        ) {
            item(key = "request_search") {
                MiuixSearchField(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    placeholder = stringResource(BlueprintR.string.search_apps),
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }

            // Quiet inline status (including real coverage %) + wrapping pill actions
            item(key = "request_controls_bar") {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 2.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    val statusLabel = when {
                        !appsLoaded -> stringResource(R.string.hyperos_loading)
                        selectedApps.isNotEmpty() && adaptationCoverage.hasData -> stringResource(
                            BlueprintR.string.request_selected_coverage,
                            selectedApps.size,
                            apps.size,
                            adaptationCoverage.percent,
                        )
                        selectedApps.isNotEmpty() -> stringResource(
                            R.string.hyperos_request_selected_of_total,
                            selectedApps.size,
                            apps.size,
                        )
                        adaptationCoverage.hasData -> stringResource(
                            BlueprintR.string.request_pending_coverage,
                            filtered.size,
                            adaptationCoverage.percent,
                        )
                        else -> stringResource(R.string.hyperos_request_pending_count, filtered.size)
                    }
                    Text(
                        text = statusLabel,
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = if (selectedApps.isNotEmpty()) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selectedApps.isNotEmpty()) colors.primary else colors.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(end = 8.dp),
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (onScanShortcuts != null) {
                            RequestActionChip(
                                label = stringResource(BlueprintR.string.scan_shortcuts),
                                enabled = true,
                                onClick = onScanShortcuts,
                            )
                        }
                        RequestActionChip(
                            label = stringResource(
                                if (allSelected) R.string.hyperos_deselect_all
                                else BlueprintR.string.select_all,
                            ),
                            enabled = apps.isNotEmpty(),
                            onClick = onToggleSelectAll,
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "request_empty") {
                    MiuixEmptyState(
                        message = when {
                            !appsLoaded && trimmed.isEmpty() -> stringResource(R.string.hyperos_loading)
                            apps.isEmpty() -> stringResource(R.string.hyperos_no_apps_to_request)
                            else -> stringResource(R.string.hyperos_no_icons_found)
                        },
                    )
                }
            } else {
                val lastIndex = filtered.lastIndex
                itemsIndexed(
                    items = filtered,
                    key = { index, app -> "${index}_${app.component}_${app.shortcutId.orEmpty()}" },
                ) { index, app ->
                    val isSelected = app in selectedSet
                    val radius = HyperOsTokens.CardCornerRadius
                    val shape = when {
                        filtered.size == 1 -> RoundedCornerShape(radius)
                        index == 0 -> RoundedCornerShape(topStart = radius, topEnd = radius)
                        index == lastIndex -> RoundedCornerShape(bottomStart = radius, bottomEnd = radius)
                        else -> RoundedCornerShape(0.dp)
                    }
                    RequestAppRow(
                        app = app,
                        selected = isSelected,
                        shape = shape,
                        isFirst = index == 0,
                        isLast = index == lastIndex,
                        showDivider = index < lastIndex,
                        onToggle = { onToggleApp(app, !isSelected) },
                    )
                }
            }

            // XML-configured extra channels shared with Blueprint Classic
            if (extraSection.isNotEmpty) {
                item(key = "request_tools_section") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp),
                    ) {
                        if (extraSection.sectionTitle.isNotBlank()) {
                            SmallTitle(
                                text = extraSection.sectionTitle,
                                insideMargin = PaddingValues(start = 6.dp, top = 0.dp, bottom = 8.dp),
                                textColor = colors.onSurfaceVariantSummary,
                            )
                        }
                        OblatumSurfaceCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = HyperOsTokens.CardCornerRadius,
                        ) {
                            extraSection.items.forEach { item ->
                                ArrowPreference(
                                    title = item.title,
                                    summary = item.description.ifBlank { null },
                                    onClick = { onExtraChannelClick(item) },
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
private fun RequestActionChip(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    OblatumSurfacePill(
        text = label,
        onClick = onClick,
        enabled = enabled,
        horizontalPadding = 13.dp,
        verticalPadding = 7.dp,
    )
}

@Composable
private fun RequestAppRow(
    app: RequestApp,
    selected: Boolean,
    shape: RoundedCornerShape,
    isFirst: Boolean,
    isLast: Boolean,
    showDivider: Boolean,
    onToggle: () -> Unit,
) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val appIcon by produceState<Drawable?>(
        initialValue = app.icon,
        key1 = app.component,
        key2 = app.shortcutId,
    ) {
        if (value == null) {
            value = withContext(Dispatchers.IO) {
                runCatching {
                    app.loadIcon(context)
                    app.icon
                }.getOrNull()
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .oblatumGroupedPaperRow(
                shape = shape,
                isFirst = isFirst,
                isLast = isLast,
                cornerRadius = HyperOsTokens.CardCornerRadius,
            )
            .background(if (selected) colors.primary.copy(alpha = 0.055f) else colors.surfaceContainer.copy(alpha = 0f))
            .toggleable(
                value = selected,
                role = Role.Checkbox,
                onValueChange = { onToggle() },
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            AndroidView(
                factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
                modifier = Modifier.size(42.dp),
                update = { it.setImageDrawable(appIcon) },
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = app.name,
                        style = MiuixTheme.textStyles.headline1,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (app.isShortcut) {
                        if (LocalAppStyle.current == AppStyle.OBLATUM_PAPER) {
                            OblatumPaperBadge(
                                text = stringResource(BlueprintR.string.shortcut_entry_tag),
                                highlighted = true,
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(colors.tertiaryContainer)
                                    .padding(horizontal = 7.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = stringResource(BlueprintR.string.shortcut_entry_tag),
                                    style = MiuixTheme.textStyles.footnote2,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.primary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                Text(
                    text = app.packageName.ifBlank { app.component },
                    style = MiuixTheme.textStyles.footnote2,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (LocalAppStyle.current == AppStyle.OBLATUM_PAPER) {
                OblatumSelectionMark(
                    selected = selected,
                    onClick = null,
                )
            } else {
                Checkbox(
                    state = ToggleableState(selected),
                    onClick = null,
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(start = 74.dp, end = 18.dp),
                color = colors.dividerLine,
            )
        }
    }
}
