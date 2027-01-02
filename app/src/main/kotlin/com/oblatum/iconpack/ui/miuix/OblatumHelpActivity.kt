package com.oblatum.iconpack.ui.miuix

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.oblatum.iconpack.R
import com.oblatum.iconpack.ui.help.OblatumHelpCatalog
import com.oblatum.iconpack.variants.IconStylesActivity
import com.oblatum.iconpack.variants.IconUpdates
import dev.jahir.blueprint.R as BlueprintR
import dev.jahir.blueprint.data.models.ExtraChannelItem
import dev.jahir.blueprint.data.models.ExtraChannelSection
import dev.jahir.blueprint.data.models.HelpAction
import dev.jahir.blueprint.data.models.HelpActionType
import dev.jahir.blueprint.data.models.HelpItem
import dev.jahir.blueprint.data.models.HelpSection
import dev.jahir.blueprint.data.models.filterHelpSections
import dev.jahir.blueprint.data.models.findHelpHighlightRanges
import dev.jahir.blueprint.data.models.loadHelpExtraChannels
import dev.jahir.blueprint.data.models.tokenizeHelpQuery
import dev.jahir.blueprint.ui.activities.HelpActivity
import dev.jahir.frames.R as FramesR
import dev.jahir.frames.extensions.context.openLink
import dev.jahir.frames.extensions.context.string
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

internal class OblatumHelpActivity : HelpActivity() {
    private var styleAtCreate: AppStyle = AppStyle.OBLATUM_PAPER
    private var activeStyle by mutableStateOf(AppStyle.OBLATUM_PAPER)
    private var activeOled by mutableStateOf(false)
    private var activeVellum by mutableStateOf(OblatumVellumPreset.COTTON_WHISPER)
    private var activeAnimations by mutableStateOf(true)
    private var amoledAtCreate: Boolean = false
    private var monetAtCreate: Boolean = false
    private var coloredNavAtCreate: Boolean = false
    private var materialPrivacyDialog: AlertDialog? = null
    private var composePrivacyText by mutableStateOf<String?>(null)

    override fun defaultTheme() = HyperOsStyle.theme(this, R.style.MyApp_Default)

    override fun amoledTheme() = HyperOsStyle.theme(this, R.style.MyApp_Default_Amoled)

    override fun defaultMaterialYouTheme() = HyperOsStyle.theme(this, R.style.MyApp_Default_MaterialYou)

    override fun amoledMaterialYouTheme() = HyperOsStyle.theme(this, R.style.MyApp_Default_Amoled_MaterialYou)

    private fun canNavigateTab(): Boolean =
        intent.getBooleanExtra(EXTRA_CAN_NAVIGATE_TAB, false) && callingActivity != null

    override fun onCreate(savedInstanceState: Bundle?) {
        styleAtCreate = HyperOsStyle.current(this)
        activeStyle = styleAtCreate
        activeOled = HyperOsStyle.oledBackdrop(this)
        activeVellum = HyperOsStyle.vellumPreset(this)
        activeAnimations = preferences.animationsEnabled
        HyperOsStyle.ensureM3DefaultOnce(this, preferences)
        if (styleAtCreate.usesMiuixShell) HyperOsStyle.clearMaterialThemeOptions(this, preferences)
        amoledAtCreate = preferences.usesAmoledTheme
        monetAtCreate = preferences.useMaterialYou
        coloredNavAtCreate = preferences.shouldColorNavbar
        super.onCreate(savedInstanceState)
        if (!styleAtCreate.usesMiuixShell) return

        setSupportActionBar(null)
        enableEdgeToEdge()

        val faqSections = loadHelpSections()
        val supportSection = loadHelpSupportSection()

        setContentView(
            ComposeView(this).apply {
                id = R.id.oblatum_hyperos_help
                setContent {
                    OblatumTheme(
                        appStyle = activeStyle,
                        oledBackdrop = activeOled,
                        vellumPreset = activeVellum,
                        animationsEnabled = activeAnimations,
                        syncSystemBars = true,
                    ) {
                        MiuixHelpScreen(
                            sections = faqSections,
                            supportSection = supportSection,
                            privacyText = composePrivacyText,
                            onDismissPrivacy = { composePrivacyText = null },
                            onActionClick = ::onHelpActionClick,
                            onSendEmail = ::openSupportEmail,
                            onBack = ::finish,
                        )
                    }
                }
            },
        )
    }

    override fun onResume() {
        val baseWillRestart = amoledAtCreate != preferences.usesAmoledTheme ||
            monetAtCreate != preferences.useMaterialYou ||
            coloredNavAtCreate != preferences.shouldColorNavbar
        super.onResume()
        val currentStyle = HyperOsStyle.current(this)
        if (currentStyle.usesMiuixShell != styleAtCreate.usesMiuixShell) {
            if (!baseWillRestart && !isFinishing) recreate()
            return
        }
        if (styleAtCreate.usesMiuixShell) {
            activeStyle = currentStyle
            activeOled = HyperOsStyle.oledBackdrop(this)
            activeVellum = HyperOsStyle.vellumPreset(this)
            activeAnimations = preferences.animationsEnabled
        }
    }

    override fun onDestroy() {
        runCatching { materialPrivacyDialog?.dismiss() }
        materialPrivacyDialog = null
        super.onDestroy()
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        if (styleAtCreate.usesMiuixShell) return
        super.onRestoreInstanceState(savedInstanceState)
    }

    override fun loadHelpSections(): List<HelpSection> =
        OblatumHelpCatalog.load(
            context = this,
            canNavigateTab = canNavigateTab(),
            hasPrivacyConsent = IconUpdates.consent(this),
        )

    override fun loadHelpItems(): List<Pair<String, String>> =
        loadHelpSections().flatMap { section ->
            section.items.map { it.question to it.answer }
        }

    override fun loadHelpSupportSection(): ExtraChannelSection =
        OblatumHelpCatalog.buildSupportSection(
            contactEmail = string(BlueprintR.string.email),
            emailTitle = getString(R.string.oblatum_help_email_title),
            fallbackSectionTitle = getString(R.string.oblatum_help_support_section),
            extra = loadHelpExtraChannels(),
        )

    override fun onHelpActionClick(action: HelpAction) {
        when (action.type) {
            HelpActionType.OPEN_TAB_APPLY -> {
                if (!canNavigateTab()) return
                setResult(RESULT_OK, Intent().putExtra(EXTRA_NAVIGATE_TAB, TAB_APPLY))
                finish()
            }
            HelpActionType.OPEN_TAB_REQUEST -> {
                if (!canNavigateTab()) return
                setResult(RESULT_OK, Intent().putExtra(EXTRA_NAVIGATE_TAB, TAB_REQUEST))
                finish()
            }
            HelpActionType.OPEN_SYSTEM_STYLES -> {
                if (!IconUpdates.consent(this)) return
                startActivity(Intent(this, IconStylesActivity::class.java))
            }
            HelpActionType.OPEN_SETTINGS -> {
                startActivity(Intent(this, OblatumSettingsActivity::class.java))
            }
            HelpActionType.OPEN_PRIVACY_POLICY -> {
                val policy = readPrivacyPolicyText() ?: return
                if (styleAtCreate.usesMiuixShell) {
                    composePrivacyText = policy
                } else {
                    showMaterialPrivacyDialog(policy)
                }
            }
        }
    }

    private fun readPrivacyPolicyText(): String? = runCatching {
        assets.open("privacy.txt").bufferedReader().use { it.readText() }
    }.getOrNull()?.takeIf { it.isNotBlank() }

    private fun showMaterialPrivacyDialog(policy: String) {
        if (isFinishing || isDestroyed) return
        runCatching { materialPrivacyDialog?.dismiss() }
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.privacy_title)
            .setMessage(policy)
            .setPositiveButton(FramesR.string.close, null)
            .create()
        dialog.setOnDismissListener {
            if (materialPrivacyDialog === dialog) materialPrivacyDialog = null
        }
        materialPrivacyDialog = dialog
        dialog.show()
    }

    companion object {
        const val EXTRA_CAN_NAVIGATE_TAB = "com.oblatum.iconpack.extra.CAN_NAVIGATE_TAB"
        const val EXTRA_NAVIGATE_TAB = "com.oblatum.iconpack.extra.NAVIGATE_TAB"
        const val TAB_APPLY = "apply"
        const val TAB_REQUEST = "request"

        fun createIntent(context: Context, canNavigateTab: Boolean): Intent =
            Intent(context, OblatumHelpActivity::class.java).apply {
                putExtra(EXTRA_CAN_NAVIGATE_TAB, canNavigateTab)
            }
    }
}

@Composable
private fun MiuixHelpScreen(
    sections: List<HelpSection>,
    supportSection: ExtraChannelSection,
    privacyText: String?,
    onDismissPrivacy: () -> Unit,
    onActionClick: (HelpAction) -> Unit,
    onSendEmail: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val scrollBehavior = MiuixScrollBehavior()
    val scrollState = rememberScrollState()
    val isScrolled by remember { derivedStateOf { scrollState.value > 0 } }
    val compact = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height.toDp() < 480.dp || fontScale > 1.4f
    }

    var query by rememberSaveable { mutableStateOf("") }
    var expandedIds by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var collapsedInSearchIds by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var noticeChannel by remember { mutableStateOf<ExtraChannelItem?>(null) }
    var lastPrivacyText by remember { mutableStateOf("") }
    LaunchedEffect(privacyText) {
        if (privacyText != null) lastPrivacyText = privacyText
    }

    val tokens = remember(query) { tokenizeHelpQuery(query) }
    val searching = tokens.isNotEmpty()
    val filteredSections = remember(sections, query) {
        filterHelpSections(sections, query)
    }

    HyperOsChromeScaffold(
        title = stringResource(BlueprintR.string.help),
        scrollBehavior = scrollBehavior,
        compact = compact,
        isContentScrolled = isScrolled,
        navigationIcon = { MiuixBackButton(onBack) },
        dialogs = {
            val item = noticeChannel
            OblatumDialog(
                show = item != null,
                title = item?.title.orEmpty(),
                message = item?.notice.orEmpty(),
                secondary = stringResource(FramesR.string.close),
                onSecondary = { noticeChannel = null },
                primary = item?.noticeActionLabel?.ifBlank { stringResource(android.R.string.ok) }.orEmpty(),
                onPrimary = {
                    val url = item?.url
                    noticeChannel = null
                    if (!url.isNullOrBlank()) context.openLink(url)
                },
                onDismiss = { noticeChannel = null },
            )

            OblatumOverlayDialog(
                show = privacyText != null,
                title = stringResource(R.string.privacy_title),
                onDismissRequest = onDismissPrivacy,
            ) {
                val maxDialogHeight = with(LocalDensity.current) {
                    LocalWindowInfo.current.containerSize.height.toDp() * 0.52f
                }
                Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Text(
                        text = privacyText ?: lastPrivacyText,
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
                            onClick = onDismissPrivacy,
                            modifier = Modifier.fillMaxWidth(),
                            minHeight = 46.dp,
                        )
                    } else {
                        TextButton(
                            text = stringResource(FramesR.string.close),
                            onClick = onDismissPrivacy,
                            modifier = Modifier.fillMaxWidth(),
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
                verticalArrangement = Arrangement.spacedBy(HyperOsTokens.CardSpacing),
            ) {
                MiuixSearchField(
                    query = query,
                    onQueryChange = {
                        query = it
                        collapsedInSearchIds = emptyList()
                    },
                    placeholder = stringResource(R.string.oblatum_help_search_hint),
                )

                if (filteredSections.isEmpty()) {
                    MiuixEmptyState(stringResource(R.string.oblatum_help_no_results))
                } else {
                    filteredSections.forEach { section ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (section.title.isNotBlank()) {
                                SmallTitle(
                                    text = section.title,
                                    insideMargin = PaddingValues(start = 6.dp, top = 2.dp, bottom = 0.dp),
                                    textColor = colors.onSurfaceVariantSummary,
                                )
                            }
                            OblatumSurfaceCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = HyperOsTokens.CardCornerRadius,
                            ) {
                                section.items.forEachIndexed { index, item ->
                                    if (index > 0) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 18.dp),
                                            color = colors.dividerLine,
                                        )
                                    }
                                    val expanded = if (searching) {
                                        item.id !in collapsedInSearchIds
                                    } else {
                                        item.id in expandedIds
                                    }
                                    FaqRow(
                                        item = item,
                                        highlightTokens = tokens,
                                        expanded = expanded,
                                        onToggle = {
                                            if (searching) {
                                                collapsedInSearchIds = if (item.id in collapsedInSearchIds) {
                                                    collapsedInSearchIds - item.id
                                                } else {
                                                    collapsedInSearchIds + item.id
                                                }
                                            } else {
                                                expandedIds = if (item.id in expandedIds) {
                                                    expandedIds - item.id
                                                } else {
                                                    expandedIds + item.id
                                                }
                                            }
                                        },
                                        onActionClick = onActionClick,
                                    )
                                }
                            }
                        }
                    }
                }

                if (supportSection.isNotEmpty) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (supportSection.sectionTitle.isNotBlank()) {
                            SmallTitle(
                                text = supportSection.sectionTitle,
                                insideMargin = PaddingValues(start = 6.dp, top = 2.dp, bottom = 0.dp),
                                textColor = colors.onSurfaceVariantSummary,
                            )
                        }
                        OblatumSurfaceCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = HyperOsTokens.CardCornerRadius,
                        ) {
                            supportSection.items.forEachIndexed { index, item ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 18.dp),
                                        color = colors.dividerLine,
                                    )
                                }
                                ArrowPreference(
                                    title = item.title,
                                    summary = item.description.ifBlank { null },
                                    onClick = {
                                        when {
                                            item.id == HelpActivity.HELP_SUPPORT_EMAIL_ID -> onSendEmail()
                                            item.hasNotice -> noticeChannel = item
                                            item.url.isNotBlank() -> context.openLink(item.url)
                                        }
                                    },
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
private fun FaqRow(
    item: HelpItem,
    highlightTokens: List<String>,
    expanded: Boolean,
    onToggle: () -> Unit,
    onActionClick: (HelpAction) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val motionEnabled = LocalOblatumMotionConfig.current.enabled
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = if (motionEnabled) tween(180) else snap(),
        label = "FaqChevron",
    )
    val questionText = remember(item.question, highlightTokens, colors.primaryContainer, colors.onPrimaryContainer) {
        buildHighlightedText(
            text = item.question,
            tokens = highlightTokens,
            highlightBg = colors.primaryContainer,
            highlightFg = colors.onPrimaryContainer,
        )
    }
    val answerText = remember(item.answer, highlightTokens, colors.primaryContainer, colors.onPrimaryContainer) {
        buildHighlightedText(
            text = item.answer,
            tokens = highlightTokens,
            highlightBg = colors.primaryContainer,
            highlightFg = colors.onPrimaryContainer,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 18.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = questionText,
                style = MiuixTheme.textStyles.headline1,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
                modifier = Modifier.weight(1f),
            )
            Symbol(
                symbol = MiuixIcons.Symbol.ChevronForward,
                contentDescription = null,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer { rotationZ = rotation },
                tint = colors.onSurfaceVariantSummary,
            )
        }
        val enterAnim = remember(motionEnabled) {
            if (motionEnabled) expandVertically(tween(180)) + fadeIn(tween(180))
            else expandVertically(snap()) + fadeIn(snap())
        }
        val exitAnim = remember(motionEnabled) {
            if (motionEnabled) shrinkVertically(tween(160)) + fadeOut(tween(140))
            else shrinkVertically(snap()) + fadeOut(snap())
        }
        AnimatedVisibility(
            visible = expanded,
            enter = enterAnim,
            exit = exitAnim,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = answerText,
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = 10.dp),
                )
                val action = item.action
                if (action != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HelpActionPill(
                        label = action.label,
                        onClick = { onActionClick(action) },
                    )
                }
            }
        }
    }
}

@Composable
private fun HelpActionPill(
    label: String,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    if (LocalAppStyle.current == AppStyle.OBLATUM_PAPER) {
        OblatumSurfacePill(
            text = label,
            onClick = onClick,
            horizontalPadding = 14.dp,
            verticalPadding = 8.dp,
            minHeight = 36.dp,
            fontWeight = FontWeight.SemiBold,
        )
    } else {
        Box(
            modifier = Modifier
                .heightIn(min = 36.dp)
                .clip(CircleShape)
                .background(colors.onSurface.copy(alpha = 0.065f))
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MiuixTheme.textStyles.footnote1,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
                maxLines = 1,
            )
        }
    }
}

private fun buildHighlightedText(
    text: String,
    tokens: List<String>,
    highlightBg: Color,
    highlightFg: Color,
): AnnotatedString {
    val ranges = findHelpHighlightRanges(text, tokens)
    if (ranges.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        val style = SpanStyle(
            background = highlightBg,
            color = highlightFg,
            fontWeight = FontWeight.SemiBold,
        )
        for (range in ranges) {
            addStyle(style, start = range.first, end = range.last + 1)
        }
    }
}
