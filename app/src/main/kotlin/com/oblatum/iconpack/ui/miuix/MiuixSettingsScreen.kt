package com.oblatum.iconpack.ui.miuix

import android.content.Context
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.booleanResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.oblatum.iconpack.R
import dev.jahir.blueprint.data.models.loadAboutLegalInfo
import dev.jahir.blueprint.extensions.DesktopWallpaperResolver
import dev.jahir.frames.R as FramesR
import dev.jahir.frames.data.Preferences
import dev.jahir.frames.data.viewmodels.LocalesViewModel
import dev.jahir.frames.data.viewmodels.ReadableLocale
import dev.jahir.frames.extensions.context.currentVersionCode
import dev.jahir.frames.extensions.context.currentVersionName
import dev.jahir.frames.extensions.context.dataCacheSize
import dev.jahir.frames.extensions.context.openLink
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.RadioButtonPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

@Composable
internal fun MiuixSettingsScreen(
    preferences: Preferences,
    localesViewModel: LocalesViewModel,
    dashboardName: String,
    dashboardVersion: String,
    wallpaperRevision: Int = 0,
    onPickPreviewWallpaper: () -> Unit = {},
    onResetPreviewWallpaper: () -> Unit = {},
    onBack: () -> Unit,
    onStyleChanged: (AppStyle) -> Unit,
    onOledChanged: (Boolean) -> Unit = {},
    onVellumPresetChanged: (OblatumVellumPreset) -> Unit = {},
) {
    val context = LocalContext.current
    val scrollBehavior = MiuixScrollBehavior()
    val scrollState = rememberScrollState()
    val isScrolled by remember { derivedStateOf { scrollState.value > 0 } }
    val colors = MiuixTheme.colorScheme
    val compact = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height.toDp() < 480.dp || fontScale > 1.4f
    }

    var currentTheme by remember { mutableStateOf(preferences.currentTheme) }
    var currentStyle by remember { mutableStateOf(HyperOsStyle.current(context)) }
    var oledBackdrop by remember { mutableStateOf(HyperOsStyle.oledBackdrop(context)) }
    var vellumPreset by remember { mutableStateOf(HyperOsStyle.vellumPreset(context)) }
    var animationsEnabled by remember { mutableStateOf(preferences.animationsEnabled) }
    var fullResPreviews by remember { mutableStateOf(preferences.shouldLoadFullResPictures) }
    var wifiOnly by remember { mutableStateOf(preferences.shouldDownloadOnWiFiOnly) }
    var cropPictures by remember { mutableStateOf(preferences.shouldCropWallpaperBeforeApply) }
    var notificationsEnabled by remember { mutableStateOf(preferences.notificationsEnabled) }
    var cacheSize by remember { mutableStateOf<String?>(null) }
    var clearingCache by remember { mutableStateOf(false) }
    var cacheRevision by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        val appCtx = context.applicationContext
        val initialSize = withContext(Dispatchers.IO) { appCtx.dataCacheSize }
        if (cacheRevision == 0) {
            cacheSize = initialSize
        }
    }

    var locales by remember { mutableStateOf<List<ReadableLocale>>(localesViewModel.locales) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showClearCacheDialog by remember { mutableStateOf(false) }
    var showWallpaperDialog by remember { mutableStateOf(false) }
    var privacyText by remember { mutableStateOf<String?>(null) }
    var lastPrivacyText by remember { mutableStateOf("") }
    LaunchedEffect(privacyText) {
        if (privacyText != null) lastPrivacyText = privacyText.orEmpty()
    }
    val hasCustomWallpaper = remember(context, wallpaperRevision) {
        DesktopWallpaperResolver.hasCustomPreviewWallpaper(context)
    }
    val hasDirectWallpaper by produceState(
        initialValue = false,
        key1 = wallpaperRevision,
    ) {
        value = withContext(Dispatchers.IO) {
            DesktopWallpaperResolver.hasDirectDesktopWallpaperAccess(context.applicationContext)
        }
    }

    LaunchedEffect(localesViewModel, showLanguageDialog) {
        if (locales.isEmpty()) {
            localesViewModel.loadAppLocales()
            repeat(60) {
                val loaded = localesViewModel.locales
                if (loaded.isNotEmpty()) {
                    locales = loaded
                    return@LaunchedEffect
                }
                delay(100)
            }
        }
    }

    val systemLanguageLabel = stringResource(R.string.hyperos_language_system)
    val currentLocale = AppCompatDelegate.getApplicationLocales().get(0)
    val currentLocaleLabel = remember(currentLocale, locales, systemLanguageLabel) {
        if (currentLocale == null) {
            systemLanguageLabel
        } else {
            val tag = currentLocale.toLanguageTag()
            locales.firstOrNull { it.tag.equals(tag, ignoreCase = true) }?.name
                ?: currentLocale.getDisplayName(currentLocale)
                    .replaceFirstChar { if (it.isLowerCase()) it.titlecase(currentLocale) else it.toString() }
        }
    }

    val themeEntries = listOf(
        Preferences.ThemeKey.LIGHT to stringResource(FramesR.string.light_theme),
        Preferences.ThemeKey.DARK to stringResource(FramesR.string.dark_theme),
        Preferences.ThemeKey.FOLLOW_SYSTEM to stringResource(FramesR.string.follow_system_theme),
    )
    val selectedThemeIndex = themeEntries.indexOfFirst { it.first == currentTheme }.coerceAtLeast(0)

    val styleEntries = listOf(
        AppStyle.OBLATUM_PAPER to stringResource(R.string.app_style_oblatum),
        AppStyle.HYPEROS to stringResource(R.string.app_style_hyperos),
        AppStyle.MATERIAL to stringResource(R.string.app_style_material),
    )
    val selectedStyleIndex = styleEntries.indexOfFirst { it.first == currentStyle }.coerceAtLeast(0)

    val vellumEntries = listOf(
        OblatumVellumPreset.COTTON_WHISPER to stringResource(R.string.oblatum_vellum_cotton_whisper),
        OblatumVellumPreset.XUAN_COARSE to stringResource(R.string.oblatum_vellum_xuan_coarse),
        OblatumVellumPreset.MIST_SOFT to stringResource(R.string.oblatum_vellum_mist_soft),
    )
    val selectedVellumIndex = vellumEntries.indexOfFirst { it.first == vellumPreset }.coerceAtLeast(0)

    val privacyLink = stringResource(FramesR.string.privacy_policy_link).trim().trim('"')
    val termsLink = stringResource(FramesR.string.terms_conditions_link).trim().trim('"')
    val showVersions = booleanResource(FramesR.bool.show_versions_in_settings)
    val downloadLocation = remember(preferences) {
        preferences.downloadsFolder?.absolutePath.orEmpty()
    }

    HyperOsChromeScaffold(
        title = stringResource(FramesR.string.settings),
        scrollBehavior = scrollBehavior,
        compact = compact,
        isContentScrolled = isScrolled,
        navigationIcon = { MiuixBackButton(onBack) },
        dialogs = {
            LanguagePickerDialog(
                show = showLanguageDialog,
                locales = locales,
                currentLocale = currentLocale,
                onSelect = { tag ->
                    showLanguageDialog = false
                    val target = if (tag.isNullOrBlank()) {
                        LocaleListCompat.getEmptyLocaleList()
                    } else {
                        LocaleListCompat.forLanguageTags(tag)
                    }
                    AppCompatDelegate.setApplicationLocales(target)
                },
                onDismiss = { showLanguageDialog = false },
            )

            OblatumDialog(
                show = showClearCacheDialog,
                title = stringResource(FramesR.string.clear_data_cache),
                message = stringResource(R.string.hyperos_clear_cache_confirm),
                secondary = stringResource(android.R.string.cancel),
                onSecondary = { showClearCacheDialog = false },
                primary = stringResource(android.R.string.ok),
                onPrimary = {
                    if (clearingCache) return@OblatumDialog
                    clearingCache = true
                    showClearCacheDialog = false
                    val opRev = ++cacheRevision
                    val appCtx = context.applicationContext
                    scope.launch {
                        val updatedSize = try {
                            withContext(Dispatchers.IO) {
                                clearAppCacheOnly(appCtx)
                                appCtx.dataCacheSize
                            }
                        } finally {
                            clearingCache = false
                        }
                        if (cacheRevision == opRev) {
                            cacheSize = updatedSize
                        }
                        Toast.makeText(appCtx, R.string.hyperos_cache_cleared, Toast.LENGTH_SHORT).show()
                    }
                },
                onDismiss = { showClearCacheDialog = false },
            )

            OblatumDialog(
                show = showWallpaperDialog,
                title = stringResource(R.string.preview_wallpaper_title),
                message = stringResource(R.string.preview_wallpaper_dialog_message),
                secondary = if (hasCustomWallpaper) {
                    stringResource(R.string.preview_wallpaper_reset_action)
                } else {
                    stringResource(android.R.string.cancel)
                },
                onSecondary = {
                    if (hasCustomWallpaper) {
                        onResetPreviewWallpaper()
                    }
                    showWallpaperDialog = false
                },
                primary = stringResource(R.string.preview_wallpaper_pick_action),
                onPrimary = {
                    showWallpaperDialog = false
                    onPickPreviewWallpaper()
                },
                onDismiss = { showWallpaperDialog = false },
            )

            val policy = privacyText
            OblatumOverlayDialog(
                show = policy != null,
                title = stringResource(R.string.privacy_title),
                onDismissRequest = { privacyText = null },
            ) {
                val maxDialogHeight = with(LocalDensity.current) {
                    LocalWindowInfo.current.containerSize.height.toDp() * 0.52f
                }
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Text(
                        text = policy ?: lastPrivacyText,
                        style = MiuixTheme.textStyles.body1,
                        color = colors.onSurfaceSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = maxDialogHeight)
                            .verticalScroll(rememberScrollState()),
                    )
                    if (LocalAppStyle.current == AppStyle.OBLATUM_PAPER) {
                        OblatumPrimaryButton(
                            text = stringResource(FramesR.string.close),
                            onClick = { privacyText = null },
                            modifier = Modifier.fillMaxWidth(),
                            minHeight = 46.dp,
                        )
                    } else {
                        TextButton(
                            text = stringResource(FramesR.string.close),
                            onClick = { privacyText = null },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                    }
                }
            }
        },
    ) { padding ->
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
                        top = padding.calculateTopPadding() + 6.dp,
                        bottom = padding.calculateBottomPadding() + 12.dp,
                    ),
            ) {
                // Interface
                SettingsSectionHeader(stringResource(FramesR.string.interface_title), topPadding = 4.dp)
                OblatumSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = HyperOsTokens.CardCornerRadius,
                ) {
                    ArrowPreference(
                        title = stringResource(FramesR.string.app_language),
                        summary = currentLocaleLabel,
                        onClick = {
                            if (locales.isEmpty()) locales = localesViewModel.locales
                            showLanguageDialog = true
                        },
                    )
                    OblatumDropdownPreference(
                        items = themeEntries.map { it.second },
                        selectedIndex = selectedThemeIndex,
                        title = stringResource(FramesR.string.app_theme),
                        onSelectedIndexChange = { index ->
                            val picked = themeEntries.getOrNull(index)?.first ?: return@OblatumDropdownPreference
                            if (picked != currentTheme) {
                                currentTheme = picked
                                // SettingsActivity's preference listener applies the new night mode
                                // and restarts the activity once; avoid a competing night-mode call here.
                                preferences.currentTheme = picked
                            }
                        },
                    )
                    OblatumDropdownPreference(
                        items = styleEntries.map { it.second },
                        selectedIndex = selectedStyleIndex,
                        title = stringResource(R.string.app_style_title),
                        summary = stringResource(
                            when (currentStyle) {
                                AppStyle.OBLATUM_PAPER -> R.string.app_style_summary_oblatum
                                AppStyle.HYPEROS -> R.string.app_style_summary_hyperos
                                AppStyle.MATERIAL -> R.string.app_style_summary_material
                            },
                        ),
                        onSelectedIndexChange = { index ->
                            val picked = styleEntries.getOrNull(index)?.first ?: return@OblatumDropdownPreference
                            if (picked != currentStyle) {
                                currentStyle = picked
                                HyperOsStyle.setStyle(context, picked)
                                onStyleChanged(picked)
                            }
                        },
                    )
                    if (currentStyle == AppStyle.OBLATUM_PAPER) {
                        OblatumDropdownPreference(
                            items = vellumEntries.map { it.second },
                            selectedIndex = selectedVellumIndex,
                            title = stringResource(R.string.oblatum_vellum_preset_title),
                            onSelectedIndexChange = { index ->
                                val picked = vellumEntries.getOrNull(index)?.first ?: return@OblatumDropdownPreference
                                if (picked != vellumPreset) {
                                    vellumPreset = picked
                                    HyperOsStyle.setVellumPreset(context, picked)
                                    onVellumPresetChanged(picked)
                                }
                            },
                        )
                        OblatumSwitchPreference(
                            checked = oledBackdrop,
                            onCheckedChange = { enabled ->
                                oledBackdrop = enabled
                                HyperOsStyle.setOledBackdrop(context, enabled)
                                onOledChanged(enabled)
                            },
                            title = stringResource(R.string.oblatum_oled_title),
                            summary = stringResource(R.string.oblatum_oled_summary),
                        )
                    }
                    ArrowPreference(
                        title = stringResource(R.string.preview_wallpaper_title),
                        summary = stringResource(
                            when {
                                hasCustomWallpaper -> R.string.preview_wallpaper_summary_custom
                                hasDirectWallpaper -> R.string.preview_wallpaper_summary_direct
                                else -> R.string.preview_wallpaper_summary_palette
                            },
                        ),
                        onClick = { showWallpaperDialog = true },
                    )
                    OblatumSwitchPreference(
                        checked = animationsEnabled,
                        onCheckedChange = { enabled ->
                            animationsEnabled = enabled
                            preferences.animationsEnabled = enabled
                        },
                        title = stringResource(FramesR.string.interface_animations),
                        summary = stringResource(FramesR.string.interface_animations_summary),
                    )
                }

                // Data & Storage
                SettingsSectionHeader(stringResource(FramesR.string.data_and_storage))
                OblatumSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = HyperOsTokens.CardCornerRadius,
                ) {
                    OblatumSwitchPreference(
                        checked = fullResPreviews,
                        onCheckedChange = { enabled ->
                            fullResPreviews = enabled
                            preferences.shouldLoadFullResPictures = enabled
                        },
                        title = stringResource(FramesR.string.display_full_res_previews),
                        summary = stringResource(FramesR.string.display_full_res_previews_summary),
                    )
                    OblatumSwitchPreference(
                        checked = wifiOnly,
                        onCheckedChange = { enabled ->
                            wifiOnly = enabled
                            preferences.shouldDownloadOnWiFiOnly = enabled
                        },
                        title = stringResource(FramesR.string.download_on_wifi_only),
                        summary = stringResource(FramesR.string.download_on_wifi_only_summary),
                    )
                    OblatumSwitchPreference(
                        checked = cropPictures,
                        onCheckedChange = { enabled ->
                            cropPictures = enabled
                            preferences.shouldCropWallpaperBeforeApply = enabled
                        },
                        title = stringResource(FramesR.string.crop_pictures),
                        summary = stringResource(FramesR.string.crop_pictures_summary),
                    )
                    if (downloadLocation.isNotBlank()) {
                        SettingsInfoRow(
                            title = stringResource(FramesR.string.download_location),
                            summary = downloadLocation,
                        )
                    }
                    ArrowPreference(
                        title = stringResource(FramesR.string.clear_data_cache),
                        summary = cacheSize?.let { stringResource(FramesR.string.clear_data_cache_summary, it) },
                        enabled = !clearingCache,
                        onClick = { showClearCacheDialog = true },
                    )
                }

                // Notifications
                SettingsSectionHeader(stringResource(FramesR.string.notifications))
                OblatumSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = HyperOsTokens.CardCornerRadius,
                ) {
                    OblatumSwitchPreference(
                        checked = notificationsEnabled,
                        onCheckedChange = { enabled ->
                            notificationsEnabled = enabled
                            preferences.notificationsEnabled = enabled
                        },
                        title = stringResource(FramesR.string.enable_notifications),
                    )
                }

                // Legal
                SettingsSectionHeader(stringResource(FramesR.string.legal))
                OblatumSurfaceCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = HyperOsTokens.CardCornerRadius,
                ) {
                    ArrowPreference(
                        title = stringResource(FramesR.string.privacy_policy),
                        onClick = {
                            if (privacyLink.isNotBlank()) {
                                context.openLink(privacyLink)
                            } else {
                                privacyText = runCatching {
                                    context.assets.open("privacy.txt").bufferedReader().use { it.readText() }
                                }.getOrNull()
                            }
                        },
                    )
                    if (termsLink.isNotBlank()) {
                        ArrowPreference(
                            title = stringResource(FramesR.string.terms_conditions),
                            onClick = { context.openLink(termsLink) },
                        )
                    }
                    val legalInfo = remember(context) { context.loadAboutLegalInfo() }
                    if (legalInfo.hasContent) {
                        ArrowPreference(
                            title = stringResource(R.string.oblatum_icp_title),
                            summary = legalInfo.label,
                            onClick = {
                                if (legalInfo.url.isNotBlank()) context.openLink(legalInfo.url)
                            },
                        )
                    }
                }

                // Versions
                if (showVersions) {
                    SettingsSectionHeader(stringResource(FramesR.string.versions))
                    OblatumSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = HyperOsTokens.CardCornerRadius,
                    ) {
                        SettingsInfoRow(
                            title = stringResource(R.string.app_name),
                            summary = "${context.currentVersionName} (${context.currentVersionCode})",
                        )
                        if (dashboardName.isNotBlank() && dashboardVersion.isNotBlank()) {
                            SettingsInfoRow(
                                title = dashboardName,
                                summary = dashboardVersion,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String, topPadding: androidx.compose.ui.unit.Dp = 16.dp) {
    SmallTitle(
        text = title,
        insideMargin = PaddingValues(start = 6.dp, top = topPadding, bottom = 8.dp),
        textColor = MiuixTheme.colorScheme.onSurfaceVariantSummary,
    )
}

@Composable
private fun SettingsInfoRow(title: String, summary: String) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = title,
            style = MiuixTheme.textStyles.headline1,
            fontWeight = FontWeight.Medium,
            color = colors.onSurface,
        )
        Text(
            text = summary,
            style = MiuixTheme.textStyles.body2,
            color = colors.onSurfaceVariantSummary,
        )
    }
}

@Composable
private fun LanguagePickerDialog(
    show: Boolean,
    locales: List<ReadableLocale>,
    currentLocale: Locale?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val currentTag = currentLocale?.toLanguageTag().orEmpty()
    val maxListHeight = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height.toDp() * 0.50f
    }
    val isPaper = LocalAppStyle.current == AppStyle.OBLATUM_PAPER
    val colors = MiuixTheme.colorScheme
    OblatumOverlayDialog(
        show = show,
        title = stringResource(FramesR.string.app_language),
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxListHeight)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (isPaper) {
                    OblatumDialogRadioRow(
                        title = stringResource(R.string.hyperos_language_system),
                        selected = currentTag.isEmpty(),
                        onClick = { onSelect(null) },
                    )
                    locales.forEach { locale ->
                        val selected = currentTag.isNotEmpty() && (
                            locale.tag.equals(currentTag, ignoreCase = true) ||
                                Locale.forLanguageTag(locale.tag).toLanguageTag()
                                    .equals(currentTag, ignoreCase = true)
                            )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 6.dp),
                            color = colors.dividerLine,
                        )
                        OblatumDialogRadioRow(
                            title = locale.name,
                            selected = selected,
                            onClick = { onSelect(locale.tag) },
                        )
                    }
                } else {
                    RadioButtonPreference(
                        title = stringResource(R.string.hyperos_language_system),
                        selected = currentTag.isEmpty(),
                        onClick = { onSelect(null) },
                    )
                    locales.forEach { locale ->
                        val selected = currentTag.isNotEmpty() && (
                            locale.tag.equals(currentTag, ignoreCase = true) ||
                                Locale.forLanguageTag(locale.tag).toLanguageTag()
                                    .equals(currentTag, ignoreCase = true)
                            )
                        RadioButtonPreference(
                            title = locale.name,
                            selected = selected,
                            onClick = { onSelect(locale.tag) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(if (isPaper) 2.dp else 4.dp))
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

/**
 * Clears ONLY temporary cache directories (`cacheDir` and `externalCacheDir`) without touching
 * `shared_prefs/` (`privacy.xml`, `icon_install.xml`, `oblatum_appearance.xml`,
 * `oblatum_changelog_state.xml`) or `files/` (saved custom preview wallpaper).
 */
internal fun clearAppCacheOnly(context: Context) {
    fun clearChildren(dir: File?) {
        dir?.listFiles()?.forEach { child ->
            runCatching { child.deleteRecursively() }
        }
    }
    clearChildren(context.cacheDir)
    clearChildren(context.externalCacheDir)
}
