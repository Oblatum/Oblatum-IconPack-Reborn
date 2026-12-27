package com.oblatum.iconpack.ui.miuix

import android.widget.ImageView
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.oblatum.iconpack.R
import dev.jahir.blueprint.R as BlueprintR
import dev.jahir.blueprint.data.models.AdaptationCoverage
import dev.jahir.blueprint.data.models.Launcher
import dev.jahir.blueprint.data.models.PlannedThemeApp
import dev.jahir.blueprint.data.models.buildApplyPageGroups
import dev.jahir.blueprint.data.models.isSystemIconModule
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun MiuixApplyTabContent(
    launchers: List<Pair<Launcher, Boolean>>,
    defaultLauncher: Launcher?,
    adaptationCoverage: AdaptationCoverage = AdaptationCoverage(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    bottomExtraPadding: Dp,
    listState: LazyListState = rememberLazyListState(),
    onLauncherClick: (Launcher, Boolean) -> Unit,
) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val appName = stringResource(R.string.app_name)

    val groups = remember(launchers, defaultLauncher) {
        buildApplyPageGroups(launchers, defaultLauncher)
    }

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
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + bottomExtraPadding + 8.dp,
            ),
        ) {
            // 1. Primary Hero Card (natural coverage copy, zero confusing ring)
            item(key = "apply_hero") {
                Box(modifier = Modifier.padding(bottom = HyperOsTokens.CardSpacing)) {
                    val heroLauncher = groups.hero
                    if (heroLauncher != null) {
                        ApplyHeroCard(
                            launcher = heroLauncher,
                            isDefault = defaultLauncher != null && heroLauncher == defaultLauncher,
                            appName = appName,
                            coverage = adaptationCoverage,
                            onApply = { onLauncherClick(heroLauncher, true) },
                        )
                    } else {
                        ApplyEmptyHeroCard()
                    }
                }
            }

            // 2. Other installed launchers/modules (only when 2+ are installed)
            if (groups.secondaryInstalled.isNotEmpty()) {
                item(key = "other_installed_block") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = HyperOsTokens.CardSpacing),
                    ) {
                        ApplySectionHeader(
                            title = stringResource(BlueprintR.string.apply_section_other_installed),
                        )
                        OblatumSurfaceCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = HyperOsTokens.CardCornerRadius,
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                groups.secondaryInstalled.forEachIndexed { index, launcher ->
                                    if (index > 0) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 70.dp, end = 18.dp),
                                            color = colors.dividerLine,
                                        )
                                    }
                                    ApplyUniformRow(
                                        launcher = launcher,
                                        subtitle = when {
                                            !launcher.isActuallySupported ->
                                                stringResource(BlueprintR.string.apply_desc_unsupported)
                                            launcher == Launcher.HYPERCHANGER ->
                                                stringResource(BlueprintR.string.apply_desc_hyperchanger, appName)
                                            launcher == Launcher.GIP ->
                                                stringResource(BlueprintR.string.apply_desc_gip, appName)
                                            else ->
                                                stringResource(BlueprintR.string.apply_desc_launcher, appName)
                                        },
                                        actionLabel = if (launcher.isActuallySupported) {
                                            stringResource(R.string.home_apply_action)
                                        } else null,
                                        onClick = { onLauncherClick(launcher, true) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2b. Planned OEM System Theme Stores (Xiaomi Themes, OPPO Theme Store, etc.)
            if (groups.plannedThemeApps.isNotEmpty()) {
                item(key = "planned_themes_block") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = HyperOsTokens.CardSpacing),
                    ) {
                        ApplySectionHeader(
                            title = stringResource(BlueprintR.string.apply_section_theme_stores),
                        )
                        OblatumSurfaceCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = HyperOsTokens.CardCornerRadius,
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                groups.plannedThemeApps.forEachIndexed { index, themeApp ->
                                    if (index > 0) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 70.dp, end = 18.dp),
                                            color = colors.dividerLine,
                                        )
                                    }
                                    val themeTitle = stringResource(themeApp.titleRes)
                                    val themeSub = stringResource(themeApp.subtitleRes)
                                    val themeBadge = stringResource(themeApp.badgeRes)
                                    ApplyPlannedThemeRow(
                                        themeApp = themeApp,
                                        title = themeTitle,
                                        subtitle = themeSub,
                                        badgeLabel = themeBadge,
                                        onClick = {
                                            Toast.makeText(
                                                context,
                                                context.getString(
                                                    themeApp.toastRes,
                                                    themeTitle,
                                                ),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Uninstalled system-level icon modules (HyperChanger / Global Icon Pack)
            if (groups.uninstalledModules.isNotEmpty()) {
                item(key = "system_modules_block") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = HyperOsTokens.CardSpacing),
                    ) {
                        ApplySectionHeader(
                            title = stringResource(BlueprintR.string.apply_section_system_modules),
                        )
                        OblatumSurfaceCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = HyperOsTokens.CardCornerRadius,
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                groups.uninstalledModules.forEachIndexed { index, module ->
                                    if (index > 0) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 70.dp, end = 18.dp),
                                            color = colors.dividerLine,
                                        )
                                    }
                                    ApplyUniformRow(
                                        launcher = module,
                                        subtitle = if (module == Launcher.HYPERCHANGER) {
                                            stringResource(BlueprintR.string.apply_module_hyperchanger_sub)
                                        } else {
                                            stringResource(BlueprintR.string.apply_module_gip_sub)
                                        },
                                        actionLabel = stringResource(BlueprintR.string.apply_get_action),
                                        onClick = { onLauncherClick(module, false) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Directly unfolded third-party launcher list (virtualized rows via itemsIndexed)
            if (groups.thirdPartyLaunchers.isNotEmpty()) {
                item(key = "third_party_header") {
                    ApplySectionHeader(
                        title = stringResource(BlueprintR.string.apply_section_third_party),
                        trailing = groups.thirdPartyLaunchers.size.toString(),
                    )
                }
                val lastThirdIndex = groups.thirdPartyLaunchers.lastIndex
                itemsIndexed(
                    items = groups.thirdPartyLaunchers,
                    key = { index, launcher -> "tp_${index}_${launcher.name}" },
                ) { index, launcher ->
                    val radius = HyperOsTokens.CardCornerRadius
                    val shape = when {
                        groups.thirdPartyLaunchers.size == 1 -> RoundedCornerShape(radius)
                        index == 0 -> RoundedCornerShape(topStart = radius, topEnd = radius)
                        index == lastThirdIndex -> RoundedCornerShape(bottomStart = radius, bottomEnd = radius)
                        else -> RoundedCornerShape(0.dp)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .oblatumGroupedPaperRow(
                                shape = shape,
                                isFirst = index == 0,
                                isLast = index == lastThirdIndex,
                                cornerRadius = radius,
                            ),
                    ) {
                        ApplyUniformRow(
                            launcher = launcher,
                            subtitle = if (!launcher.isActuallySupported) {
                                stringResource(BlueprintR.string.apply_desc_unsupported)
                            } else null,
                            actionLabel = null,
                            onClick = { onLauncherClick(launcher, false) },
                        )
                        if (index < lastThirdIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 70.dp, end = 18.dp),
                                color = colors.dividerLine,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApplyPlannedThemeRow(
    themeApp: PlannedThemeApp,
    title: String,
    subtitle: String,
    badgeLabel: String,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val isPaper = LocalAppStyle.current == AppStyle.OBLATUM_PAPER
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (isPaper) {
            OblatumIconWell(
                modifier = Modifier.size(38.dp),
                cornerRadius = 12.dp,
            ) {
                AndroidView(
                    factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
                    modifier = Modifier
                        .size(26.dp)
                        .alpha(0.92f),
                    update = { it.setImageResource(themeApp.iconRes) },
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(colors.onSurface.copy(alpha = 0.048f)),
                contentAlignment = Alignment.Center,
            ) {
                AndroidView(
                    factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
                    modifier = Modifier
                        .size(26.dp)
                        .alpha(0.92f),
                    update = { it.setImageResource(themeApp.iconRes) },
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MiuixTheme.textStyles.headline1,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isPaper) {
            OblatumPaperBadge(
                text = badgeLabel,
                highlighted = false,
            )
        } else {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.onSurface.copy(alpha = 0.06f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = badgeLabel,
                    style = MiuixTheme.textStyles.footnote2,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ApplySectionHeader(
    title: String,
    trailing: String? = null,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 6.dp, top = 2.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.SemiBold,
            color = colors.onSurfaceVariantSummary,
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = MiuixTheme.textStyles.footnote2,
                color = colors.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun ApplyHeroCard(
    launcher: Launcher,
    isDefault: Boolean,
    appName: String,
    coverage: AdaptationCoverage,
    onApply: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val badgeText = when {
        isDefault -> stringResource(BlueprintR.string.apply_badge_current_launcher)
        launcher.isSystemIconModule() -> stringResource(BlueprintR.string.apply_badge_system_module)
        else -> stringResource(BlueprintR.string.apply_badge_installed)
    }
    val description = if (coverage.hasData && coverage.adapted > 0) {
        stringResource(BlueprintR.string.apply_desc_coverage_replace, coverage.adapted, coverage.percent)
    } else {
        when (launcher) {
            Launcher.HYPERCHANGER -> stringResource(BlueprintR.string.apply_desc_hyperchanger, appName)
            Launcher.GIP -> stringResource(BlueprintR.string.apply_desc_gip, appName)
            else -> stringResource(BlueprintR.string.apply_desc_launcher, appName)
        }
    }

    OblatumSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = HyperOsTokens.HeroCornerRadius,
        raised = true,
        stacked = true,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (LocalAppStyle.current == AppStyle.OBLATUM_PAPER) {
                    OblatumIconWell(
                        modifier = Modifier.size(60.dp),
                        cornerRadius = 16.dp,
                    ) {
                        AndroidView(
                            factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
                            modifier = Modifier.size(42.dp),
                            update = { it.setImageResource(launcher.icon) },
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(colors.onSurface.copy(alpha = 0.048f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        AndroidView(
                            factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
                            modifier = Modifier.size(42.dp),
                            update = { it.setImageResource(launcher.icon) },
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = badgeText,
                        style = MiuixTheme.textStyles.footnote2,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = launcher.appName,
                        style = MiuixTheme.textStyles.title3,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = description,
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            OblatumPrimaryButton(
                text = stringResource(BlueprintR.string.apply_now),
                onClick = onApply,
                modifier = Modifier.fillMaxWidth(),
                minHeight = 48.dp,
            )
        }
    }
}

@Composable
private fun ApplyEmptyHeroCard() {
    val colors = MiuixTheme.colorScheme
    OblatumSurfaceCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = HyperOsTokens.HeroCornerRadius,
        raised = true,
        stacked = true,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (LocalAppStyle.current == AppStyle.OBLATUM_PAPER) {
                OblatumIconWell(
                    modifier = Modifier.size(56.dp),
                    cornerRadius = 16.dp,
                ) {
                    AndroidView(
                        factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
                        modifier = Modifier.size(40.dp),
                        update = { it.setImageResource(R.mipmap.ic_launcher) },
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.onSurface.copy(alpha = 0.048f)),
                    contentAlignment = Alignment.Center,
                ) {
                    AndroidView(
                        factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
                        modifier = Modifier.size(40.dp),
                        update = { it.setImageResource(R.mipmap.ic_launcher) },
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(BlueprintR.string.apply_empty_hero_title),
                    style = MiuixTheme.textStyles.headline1,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(BlueprintR.string.apply_empty_hero_desc),
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                )
            }
        }
    }
}

@Composable
private fun ApplyUniformRow(
    launcher: Launcher,
    subtitle: String?,
    actionLabel: String?,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (LocalAppStyle.current == AppStyle.OBLATUM_PAPER) {
            OblatumIconWell(
                modifier = Modifier.size(38.dp),
                cornerRadius = 12.dp,
            ) {
                AndroidView(
                    factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
                    modifier = Modifier
                        .size(26.dp)
                        .alpha(if (launcher.isActuallySupported) 1f else 0.45f),
                    update = { it.setImageResource(launcher.icon) },
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(colors.onSurface.copy(alpha = 0.048f)),
                contentAlignment = Alignment.Center,
            ) {
                AndroidView(
                    factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
                    modifier = Modifier
                        .size(26.dp)
                        .alpha(if (launcher.isActuallySupported) 1f else 0.45f),
                    update = { it.setImageResource(launcher.icon) },
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = launcher.appName,
                style = MiuixTheme.textStyles.headline1,
                fontWeight = if (subtitle != null) FontWeight.SemiBold else FontWeight.Medium,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!actionLabel.isNullOrBlank()) {
            if (LocalAppStyle.current == AppStyle.OBLATUM_PAPER) {
                OblatumSurfacePill(
                    text = actionLabel,
                    onClick = onClick,
                    horizontalPadding = 15.dp,
                    verticalPadding = 7.dp,
                    fontWeight = FontWeight.SemiBold,
                )
            } else {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.onSurface.copy(alpha = 0.065f))
                        .padding(horizontal = 15.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = actionLabel,
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 1,
                    )
                }
            }
        } else {
            Symbol(
                symbol = MiuixIcons.Symbol.ChevronForward,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
                tint = colors.onSurfaceVariantSummary,
            )
        }
    }
}
