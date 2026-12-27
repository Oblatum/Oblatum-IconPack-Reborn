package com.oblatum.iconpack.ui.miuix

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.oblatum.iconpack.R
import dev.jahir.blueprint.R as BlueprintR
import dev.jahir.blueprint.data.models.loadHelpExtraChannels
import dev.jahir.blueprint.extensions.sendEmail
import dev.jahir.blueprint.ui.activities.HelpActivity
import dev.jahir.frames.extensions.context.getAppName
import dev.jahir.frames.extensions.context.openLink
import dev.jahir.frames.extensions.context.string
import dev.jahir.frames.extensions.context.stringArray
import dev.jahir.frames.extensions.resources.hasContent
import dev.jahir.frames.extensions.resources.lower
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronForward
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollVertical
import top.yukonga.miuix.kmp.utils.scrollEndHaptic

internal class OblatumHelpActivity : HelpActivity() {
    private var styleAtCreate: AppStyle = AppStyle.OBLATUM_PAPER

    override fun defaultTheme() = HyperOsStyle.theme(this, R.style.MyApp_Default)

    override fun amoledTheme() = HyperOsStyle.theme(this, R.style.MyApp_Default_Amoled)

    override fun defaultMaterialYouTheme() = HyperOsStyle.theme(this, R.style.MyApp_Default_MaterialYou)

    override fun amoledMaterialYouTheme() = HyperOsStyle.theme(this, R.style.MyApp_Default_Amoled_MaterialYou)

    override fun onCreate(savedInstanceState: Bundle?) {
        styleAtCreate = HyperOsStyle.current(this)
        if (styleAtCreate.usesMiuixShell) HyperOsStyle.clearMaterialThemeOptions(preferences)
        super.onCreate(savedInstanceState)
        if (!styleAtCreate.usesMiuixShell) return

        setSupportActionBar(null)
        enableEdgeToEdge()

        val faqItems = loadFaqItems()
        val email = string(BlueprintR.string.email).trim()
        val emailSubject = string(BlueprintR.string.email_subject).takeIf { it.hasContent() }
            ?: "${getAppName()} Support"

        setContentView(
            ComposeView(this).apply {
                id = R.id.oblatum_hyperos_help
                setContent {
                    OblatumTheme(appStyle = styleAtCreate, syncSystemBars = true) {
                        MiuixHelpScreen(
                            items = faqItems,
                            contactEmail = email,
                            onSendEmail = { if (email.hasContent()) sendEmail(email, emailSubject) },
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

    private fun loadFaqItems(): List<Pair<String, String>> {
        val questions = stringArray(BlueprintR.array.questions)
        val answers = stringArray(BlueprintR.array.answers)
        val count = minOf(questions.size, answers.size)
        return (0 until count).mapNotNull { i ->
            val q = questions[i].trim()
            val a = answers[i].trim()
            if (q.isNotEmpty() && a.isNotEmpty()) q to a else null
        }
    }
}

@Composable
private fun MiuixHelpScreen(
    items: List<Pair<String, String>>,
    contactEmail: String,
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
    var expandedQuestions by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var collapsedInSearch by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val trimmed = query.trim()
    val filtered = remember(items, trimmed) {
        if (trimmed.isEmpty()) items
        else {
            val q = trimmed.lower()
            items.filter { (question, answer) ->
                question.lower().contains(q) || answer.lower().contains(q)
            }
        }
    }

    HyperOsChromeScaffold(
        title = stringResource(BlueprintR.string.help),
        scrollBehavior = scrollBehavior,
        compact = compact,
        isContentScrolled = isScrolled,
        navigationIcon = { MiuixBackButton(onBack) },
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
                        collapsedInSearch = emptyList()
                    },
                    placeholder = stringResource(R.string.oblatum_help_search_hint),
                )

                if (filtered.isEmpty()) {
                    MiuixEmptyState(stringResource(R.string.oblatum_help_no_results))
                } else {
                    OblatumSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = HyperOsTokens.CardCornerRadius,
                    ) {
                        filtered.forEachIndexed { index, (question, answer) ->
                            if (index > 0) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                    color = colors.dividerLine,
                                )
                            }
                            val expanded = if (trimmed.isNotEmpty()) {
                                question !in collapsedInSearch
                            } else {
                                question in expandedQuestions
                            }
                            FaqRow(
                                question = question,
                                answer = answer,
                                expanded = expanded,
                                onToggle = {
                                    if (trimmed.isNotEmpty()) {
                                        collapsedInSearch = if (question in collapsedInSearch) {
                                            collapsedInSearch - question
                                        } else {
                                            collapsedInSearch + question
                                        }
                                    } else {
                                        expandedQuestions = if (question in expandedQuestions) {
                                            expandedQuestions - question
                                        } else {
                                            expandedQuestions + question
                                        }
                                    }
                                },
                            )
                        }
                    }
                }

                val extraHelp = remember(context) { context.loadHelpExtraChannels() }
                if (contactEmail.isNotEmpty() || extraHelp.isNotEmpty) {
                    val sectionTitle = extraHelp.sectionTitle.ifBlank {
                        stringResource(R.string.oblatum_help_support_section)
                    }
                    SmallTitle(
                        text = sectionTitle,
                        insideMargin = PaddingValues(start = 6.dp, top = 4.dp, bottom = 0.dp),
                        textColor = colors.onSurfaceVariantSummary,
                    )
                    OblatumSurfaceCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = HyperOsTokens.CardCornerRadius,
                    ) {
                        if (contactEmail.isNotEmpty()) {
                            ArrowPreference(
                                title = stringResource(R.string.oblatum_help_email_title),
                                summary = contactEmail,
                                onClick = onSendEmail,
                            )
                        }
                        extraHelp.items.forEach { item ->
                            ArrowPreference(
                                title = item.title,
                                summary = item.description.ifBlank { null },
                                onClick = { if (item.url.isNotBlank()) context.openLink(item.url) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FaqRow(
    question: String,
    answer: String,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 90f else 0f,
        animationSpec = tween(180),
        label = "FaqChevron",
    )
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
                text = question,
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
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(180)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(140)),
        ) {
            Text(
                text = answer,
                style = MiuixTheme.textStyles.body2,
                color = colors.onSurfaceVariantSummary,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}
