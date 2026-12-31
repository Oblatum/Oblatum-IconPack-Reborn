package com.oblatum.iconpack.ui.miuix

import android.widget.ImageView
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.oblatum.iconpack.R
import com.oblatum.iconpack.ui.community.DonateChannel
import com.oblatum.iconpack.ui.community.OblatumDonateActions
import com.oblatum.iconpack.ui.community.OblatumDonateChannelOption
import com.oblatum.iconpack.ui.community.OblatumDonateConfig
import com.oblatum.iconpack.ui.community.SaveQrResult
import dev.jahir.frames.R as FramesR
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Close1
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun MiuixDonateSheet(
    show: Boolean,
    config: OblatumDonateConfig,
    onDismiss: () -> Unit,
) {
    val channels = config.channels
    if (!config.isAvailable) return

    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val isPaper = LocalAppStyle.current == AppStyle.OBLATUM_PAPER
    val dark = LocalOblatumDark.current
    val scope = rememberCoroutineScope()

    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }

    val safeIndex = selectedIndex.coerceIn(0, channels.lastIndex)
    val active = channels[safeIndex]

    val triggerSaveOnly: () -> Unit = {
        if (!busy) {
            busy = true
            scope.launch {
                val res = OblatumDonateActions.saveQrDrawable(context, active.qrResId, active.channel)
                busy = false
                OblatumDonateActions.handleSaveFeedback(context, res)
            }
        }
    }

    val triggerOpenChannel: () -> Unit = {
        if (!busy) {
            if (active.channel == DonateChannel.ALIPAY && active.directUrl.isNotBlank()) {
                val ok = OblatumDonateActions.launchAlipay(context, active.directUrl)
                if (!ok) {
                    busy = true
                    scope.launch {
                        val saved = OblatumDonateActions.saveQrDrawable(context, active.qrResId, active.channel)
                        busy = false
                        if (saved is SaveQrResult.ReadyToShare) {
                            OblatumDonateActions.launchShareImage(context, saved.uri)
                        } else {
                            Toast.makeText(context, R.string.home_donate_alipay_missing, Toast.LENGTH_LONG).show()
                        }
                    }
                }
            } else {
                busy = true
                scope.launch {
                    val saved = OblatumDonateActions.saveQrDrawable(context, active.qrResId, active.channel)
                    busy = false
                    if (saved is SaveQrResult.ReadyToShare) {
                        OblatumDonateActions.launchShareImage(context, saved.uri)
                        return@launch
                    }
                    val launched = when (active.channel) {
                        DonateChannel.WECHAT -> OblatumDonateActions.launchWeChatScanner(context)
                        DonateChannel.ALIPAY -> OblatumDonateActions.launchAlipay(context, active.directUrl)
                    }
                    if (launched) {
                        if (saved == SaveQrResult.SavedToGallery) {
                            Toast.makeText(context, R.string.home_donate_saved_toast, Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        val missingRes = if (active.channel == DonateChannel.WECHAT) {
                            R.string.home_donate_wechat_missing
                        } else {
                            R.string.home_donate_alipay_missing
                        }
                        Toast.makeText(context, missingRes, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    HyperOsFullBottomSheet(
        show = show,
        title = config.sheetTitle,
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
        val bottomPad = maxOf(sheetPadding.calculateBottomPadding(), navBottom) + 18.dp
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(
                    top = sheetPadding.calculateTopPadding() + 4.dp,
                    bottom = bottomPad,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (config.sheetSubtitle.isNotBlank()) {
                Text(
                    text = config.sheetSubtitle,
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (channels.size > 1) {
                DonateChannelSegmentedSwitch(
                    channels = channels,
                    selectedIndex = safeIndex,
                    isPaper = isPaper,
                    dark = dark,
                    onSelect = { idx ->
                        if (!busy) selectedIndex = idx
                    },
                )
            }

            // Locked pure-white QR quiet zone (essential for scannability in Dark / OLED modes)
            val qrShape = remember(isPaper) {
                if (isPaper) OblatumSquircleShape(22.dp) else RoundedCornerShape(22.dp)
            }
            val qrBorder = if (dark) {
                BorderStroke(1.5.dp, Color(0x33D6E0F5))
            } else {
                BorderStroke(1.dp, Color(0x1411161E))
            }
            Box(
                modifier = Modifier
                    .shadow(
                        elevation = if (dark) 8.dp else 4.dp,
                        shape = qrShape,
                        ambientColor = Color.Black.copy(alpha = if (dark) 0.45f else 0.12f),
                        spotColor = Color.Black.copy(alpha = if (dark) 0.45f else 0.12f),
                    )
                    .clip(qrShape)
                    .background(Color.White)
                    .border(qrBorder, qrShape)
                    .padding(14.dp),
                contentAlignment = Alignment.Center,
            ) {
                AndroidView(
                    factory = { ctx ->
                        ImageView(ctx).apply {
                            scaleType = ImageView.ScaleType.FIT_CENTER
                        }
                    },
                    modifier = Modifier
                        .size(216.dp)
                        .semantics { contentDescription = active.label },
                    update = { view ->
                        if (view.tag != active.qrResId) {
                            view.tag = active.qrResId
                            view.setImageResource(active.qrResId)
                        }
                    },
                )
            }

            Text(
                text = active.hint,
                style = MiuixTheme.textStyles.footnote2,
                color = colors.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val saveText = stringResource(
                    if (busy) R.string.home_donate_saving_qr else R.string.home_donate_save_qr,
                )
                DonateActionCapsule(
                    text = saveText,
                    iconRes = R.drawable.ic_oblatum_save,
                    containerColor = when {
                        isPaper && dark -> OblatumPaperPalette.DarkSurfaceRaised
                        isPaper -> OblatumPaperPalette.LightSurfacePeekMid
                        dark -> colors.surfaceContainerHigh
                        else -> Color(0xFFECEEF2)
                    },
                    contentColor = colors.onSurface,
                    enabled = !busy,
                    modifier = Modifier.weight(1f),
                    onClick = triggerSaveOnly,
                )

                DonateActionCapsule(
                    text = active.openActionLabel,
                    iconRes = R.drawable.ic_oblatum_scan,
                    containerColor = channelFillColor(active.channel, dark),
                    contentColor = Color.White,
                    enabled = !busy,
                    modifier = Modifier.weight(1.22f),
                    onClick = triggerOpenChannel,
                )
            }
        }
    }
}

@Composable
private fun DonateChannelSegmentedSwitch(
    channels: List<OblatumDonateChannelOption>,
    selectedIndex: Int,
    isPaper: Boolean,
    dark: Boolean,
    onSelect: (Int) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val trackColor = when {
        isPaper && dark -> OblatumPaperPalette.DarkSurfaceSunken
        isPaper -> OblatumPaperPalette.LightSurfaceSunken
        dark -> colors.surfaceContainerHigh
        else -> Color(0xFFEAEDF2)
    }
    val activePillColor = when {
        isPaper && dark -> OblatumPaperPalette.DarkSurfaceRaised
        isPaper -> OblatumPaperPalette.LightSurfaceRaised
        dark -> Color(0xFF2D3342)
        else -> Color.White
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(trackColor)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        channels.forEachIndexed { idx, opt ->
            val selected = idx == selectedIndex
            val labelColor = if (selected) {
                channelAccentTextColor(opt.channel, dark)
            } else {
                colors.onSurfaceVariantSummary
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 38.dp)
                    .then(
                        if (selected) {
                            Modifier
                                .shadow(
                                    elevation = if (dark) 4.dp else 2.dp,
                                    shape = CircleShape,
                                    ambientColor = Color.Black.copy(alpha = if (dark) 0.4f else 0.1f),
                                    spotColor = Color.Black.copy(alpha = if (dark) 0.4f else 0.1f),
                                )
                                .clip(CircleShape)
                                .background(activePillColor)
                        } else {
                            Modifier.clip(CircleShape)
                        },
                    )
                    .selectable(
                        selected = selected,
                        role = Role.Tab,
                        onClick = { onSelect(idx) },
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (opt.badgeIconResId != 0) {
                    AndroidView(
                        factory = { ctx ->
                            ImageView(ctx).apply { scaleType = ImageView.ScaleType.FIT_CENTER }
                        },
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(18.dp),
                        update = { view ->
                            if (view.tag != opt.badgeIconResId) {
                                view.tag = opt.badgeIconResId
                                view.setImageResource(opt.badgeIconResId)
                            }
                        },
                    )
                }
                Text(
                    text = opt.label,
                    style = MiuixTheme.textStyles.footnote1,
                    fontWeight = FontWeight.SemiBold,
                    color = labelColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DonateActionCapsule(
    text: String,
    iconRes: Int,
    containerColor: Color,
    contentColor: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val effContainer = if (enabled) containerColor else containerColor.copy(alpha = 0.55f)
    val effContent = if (enabled) contentColor else contentColor.copy(alpha = 0.65f)
    Row(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(CircleShape)
            .background(effContainer)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MiuixIcon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier
                .padding(end = 6.dp)
                .size(16.dp),
            tint = effContent,
        )
        Text(
            text = text,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.SemiBold,
            color = effContent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun channelAccentTextColor(channel: DonateChannel, dark: Boolean): Color = when (channel) {
    DonateChannel.WECHAT -> if (dark) Color(0xFF46CE82) else Color(0xFF079A4C)
    DonateChannel.ALIPAY -> if (dark) Color(0xFF5EB4FF) else Color(0xFF1677FF)
}

private fun channelFillColor(channel: DonateChannel, dark: Boolean): Color = when (channel) {
    DonateChannel.WECHAT -> if (dark) Color(0xFF1D8A4E) else Color(0xFF07B359)
    DonateChannel.ALIPAY -> if (dark) Color(0xFF2176C7) else Color(0xFF1677FF)
}
