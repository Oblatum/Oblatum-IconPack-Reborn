package com.oblatum.iconpack.ui.miuix

import android.os.Bundle
import android.widget.ImageView
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.oblatum.iconpack.R
import dev.jahir.blueprint.BuildConfig as BlueprintBuildConfig
import dev.jahir.blueprint.data.models.AboutLegalInfo
import dev.jahir.blueprint.data.models.ExtraChannelItem
import dev.jahir.blueprint.data.models.ExtraChannelSection
import dev.jahir.blueprint.data.models.loadAboutLegalInfo
import dev.jahir.blueprint.data.models.loadAboutProjectChannels
import dev.jahir.blueprint.data.models.loadAboutTagline
import dev.jahir.frames.R as FramesR
import dev.jahir.frames.data.models.AboutItem
import dev.jahir.frames.extensions.context.currentVersionCode
import dev.jahir.frames.extensions.context.currentVersionName
import dev.jahir.frames.extensions.context.openLink
import dev.jahir.frames.extensions.context.stringArray
import dev.jahir.frames.ui.activities.AboutActivity
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

internal class OblatumAboutActivity : AboutActivity() {
    override val dashboardName: String = BlueprintBuildConfig.DASHBOARD_NAME

    private var styleAtCreate: AppStyle = AppStyle.OBLATUM_PAPER

    override fun defaultTheme() = HyperOsStyle.theme(this, R.style.MyApp_Default)

    override fun amoledTheme() = HyperOsStyle.theme(this, R.style.MyApp_Default_Amoled)

    override fun defaultMaterialYouTheme() = HyperOsStyle.theme(this, R.style.MyApp_Default_MaterialYou)

    override fun amoledMaterialYouTheme() = HyperOsStyle.theme(this, R.style.MyApp_Default_Amoled_MaterialYou)

    /** Reads project links & legal info from XML config when running in Blueprint Material mode too. */
    override fun getAdditionalInternalAboutItems(): ArrayList<AboutItem> {
        val projectSection = loadAboutProjectChannels()
        val tagline = loadAboutTagline()
        val legal = loadAboutLegalInfo()
        val links = ArrayList(
            projectSection.items
                .filter { it.url.isNotBlank() }
                .map { it.title to it.url }
        )
        val descParts = buildList {
            if (tagline.isNotBlank()) add(tagline)
            projectSection.items.firstOrNull { it.hasNotice }?.let { item ->
                if (item.description.isNotBlank()) add("${item.title}: ${item.description}")
            }
            if (legal.hasContent) add(legal.label)
        }
        return if (links.isEmpty() && descParts.isEmpty()) {
            arrayListOf()
        } else {
            arrayListOf(
                AboutItem(
                    name = getString(R.string.app_name),
                    description = descParts.joinToString(" · "),
                    links = links,
                ),
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        styleAtCreate = HyperOsStyle.current(this)
        if (styleAtCreate.usesMiuixShell) HyperOsStyle.clearMaterialThemeOptions(preferences)
        super.onCreate(savedInstanceState)
        if (!styleAtCreate.usesMiuixShell) return

        supportFragmentManager.executePendingTransactions()
        val existing = supportFragmentManager.fragments.toList()
        if (existing.isNotEmpty()) {
            supportFragmentManager.beginTransaction().apply {
                existing.forEach { remove(it) }
                commitNowAllowingStateLoss()
            }
            supportFragmentManager.executePendingTransactions()
        }
        setSupportActionBar(null)
        enableEdgeToEdge()

        val credits = loadCredits()
        val projectSection = loadAboutProjectChannels()
        val tagline = loadAboutTagline()
        val legalInfo = loadAboutLegalInfo()
        setContentView(
            ComposeView(this).apply {
                id = R.id.oblatum_hyperos_about
                setContent {
                    OblatumTheme(appStyle = styleAtCreate, syncSystemBars = true) {
                        MiuixAboutScreen(
                            tagline = tagline,
                            projectSection = projectSection,
                            legalInfo = legalInfo,
                            credits = credits,
                            onBack = ::finish,
                        )
                    }
                }
            }
        )
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        if (styleAtCreate.usesMiuixShell) return
        super.onRestoreInstanceState(savedInstanceState)
    }

    private fun loadCredits(): List<CreditPerson> {
        val titles = stringArray(FramesR.array.credits_titles)
        val descriptions = stringArray(FramesR.array.credits_descriptions)
        val buttons = stringArray(FramesR.array.credits_buttons)
        val links = stringArray(FramesR.array.credits_links)
        return titles.mapIndexedNotNull { index, rawName ->
            val name = rawName.trim()
            if (name.isEmpty()) return@mapIndexedNotNull null
            val desc = descriptions.getOrNull(index).orEmpty().trim()
            val btnLabels = buttons.getOrNull(index).orEmpty().split('|').map { it.trim() }
            val btnUrls = links.getOrNull(index).orEmpty().split('|').map { it.trim() }
            val pairs = btnLabels.zip(btnUrls).filter { (l, u) -> l.isNotEmpty() && u.isNotEmpty() }
            CreditPerson(name = name, description = desc, links = pairs)
        }
    }
}

private data class CreditPerson(
    val name: String,
    val description: String,
    val links: List<Pair<String, String>>,
)

@Composable
private fun MiuixAboutScreen(
    tagline: String,
    projectSection: ExtraChannelSection,
    legalInfo: AboutLegalInfo,
    credits: List<CreditPerson>,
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

    var noticeChannel by remember { mutableStateOf<ExtraChannelItem?>(null) }
    var privacyText by remember { mutableStateOf<String?>(null) }
    var lastPrivacyText by remember { mutableStateOf("") }
    LaunchedEffect(privacyText) {
        if (privacyText != null) lastPrivacyText = privacyText.orEmpty()
    }

    HyperOsChromeScaffold(
        title = stringResource(FramesR.string.about),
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
                        top = padding.calculateTopPadding() + 12.dp,
                        bottom = padding.calculateBottomPadding() + 12.dp,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Brand header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AndroidView(
                        factory = { ImageView(it).apply { scaleType = ImageView.ScaleType.FIT_CENTER } },
                        modifier = Modifier.size(84.dp),
                        update = { it.setImageResource(R.mipmap.ic_launcher) },
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MiuixTheme.textStyles.title3,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    if (LocalAppStyle.current == AppStyle.OBLATUM_PAPER) {
                        OblatumPaperBadge(
                            text = "v${context.currentVersionName} · ${context.currentVersionCode}",
                            highlighted = false,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(colors.onSurface.copy(alpha = 0.06f))
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "v${context.currentVersionName} · ${context.currentVersionCode}",
                                style = MiuixTheme.textStyles.footnote2,
                                color = colors.onSurfaceVariantSummary,
                            )
                        }
                    }
                    if (tagline.isNotBlank()) {
                        Text(
                            text = tagline,
                            style = MiuixTheme.textStyles.body2,
                            color = colors.onSurfaceSecondary,
                        )
                    }
                }

                // XML-configured project & community channels
                if (projectSection.isNotEmpty) {
                    if (projectSection.sectionTitle.isNotBlank()) {
                        SmallTitle(
                            text = projectSection.sectionTitle,
                            insideMargin = PaddingValues(start = 6.dp, top = 4.dp, bottom = 8.dp),
                            textColor = colors.onSurfaceVariantSummary,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    OblatumSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = HyperOsTokens.CardCornerRadius,
                    ) {
                        projectSection.items.forEach { item ->
                            ArrowPreference(
                                title = item.title,
                                summary = item.description.ifBlank { null },
                                onClick = {
                                    if (item.hasNotice) noticeChannel = item
                                    else if (item.url.isNotBlank()) context.openLink(item.url)
                                },
                            )
                        }
                    }
                }

                // Credits
                if (credits.isNotEmpty()) {
                    SmallTitle(
                        text = stringResource(R.string.oblatum_credits_section),
                        insideMargin = PaddingValues(start = 6.dp, top = 18.dp, bottom = 8.dp),
                        textColor = colors.onSurfaceVariantSummary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OblatumSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = HyperOsTokens.CardCornerRadius,
                    ) {
                        credits.forEachIndexed { index, person ->
                            if (index > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                    color = colors.dividerLine,
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 15.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = person.name,
                                    style = MiuixTheme.textStyles.headline1,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                )
                                if (person.description.isNotEmpty()) {
                                    Text(
                                        text = person.description,
                                        style = MiuixTheme.textStyles.body2,
                                        color = colors.onSurfaceVariantSummary,
                                    )
                                }
                                if (person.links.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(top = 4.dp),
                                    ) {
                                        person.links.forEach { (label, url) ->
                                            if (LocalAppStyle.current == AppStyle.OBLATUM_PAPER) {
                                                OblatumSurfacePill(
                                                    text = label,
                                                    onClick = { context.openLink(url) },
                                                    horizontalPadding = 13.dp,
                                                    verticalPadding = 5.5.dp,
                                                    textStyle = MiuixTheme.textStyles.footnote1,
                                                    fontWeight = FontWeight.Medium,
                                                )
                                            } else {
                                                Text(
                                                    text = label,
                                                    style = MiuixTheme.textStyles.footnote1,
                                                    fontWeight = FontWeight.Medium,
                                                    color = colors.onSurface,
                                                    modifier = Modifier
                                                        .clip(CircleShape)
                                                        .background(colors.onSurface.copy(alpha = 0.06f))
                                                        .clickable { context.openLink(url) }
                                                        .padding(horizontal = 12.dp, vertical = 5.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            color = colors.dividerLine,
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 15.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.oblatum_open_source_title),
                                style = MiuixTheme.textStyles.headline1,
                                fontWeight = FontWeight.Medium,
                                color = colors.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.oblatum_open_source_summary),
                                style = MiuixTheme.textStyles.body2,
                                color = colors.onSurfaceVariantSummary,
                            )
                        }
                    }
                }

                // Quiet legal footer
                Spacer(modifier = Modifier.height(22.dp))
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(FramesR.string.privacy_policy),
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                privacyText = runCatching {
                                    context.assets.open("privacy.txt").bufferedReader().use { it.readText() }
                                }.getOrNull()
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                    if (legalInfo.hasContent) {
                        Text(
                            text = "·",
                            style = MiuixTheme.textStyles.footnote1,
                            color = colors.onSurfaceVariantSummary,
                        )
                        Text(
                            text = legalInfo.label,
                            style = MiuixTheme.textStyles.footnote1,
                            color = colors.onSurfaceVariantSummary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable(enabled = legalInfo.url.isNotBlank()) {
                                    if (legalInfo.url.isNotBlank()) context.openLink(legalInfo.url)
                                }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
