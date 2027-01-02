package com.oblatum.iconpack.ui.miuix

import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.oblatum.iconpack.R
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

/** A separate modal window keeps the original activity inaccessible until an explicit choice. */
internal fun AppCompatActivity.showPrivacyPolicy(
    useHyperOs: Boolean = HyperOsStyle.enabled(this),
    accept: () -> Unit,
): AlertDialog? {
    val policy = runCatching {
        assets.open("privacy.txt").bufferedReader().use { it.readText() }
    }.getOrDefault("")
    if (!useHyperOs) {
        return MaterialAlertDialogBuilder(this)
            .setTitle(R.string.privacy_title)
            .setMessage(policy)
            .setCancelable(false)
            .setNegativeButton(R.string.privacy_exit) { _, _ -> finish() }
            .setPositiveButton(R.string.privacy_accept) { _, _ -> accept() }
            .show()
    }
    val host = ComposeView(this)
    host.setContent {
        var open by remember { mutableStateOf(true) }
        OblatumTheme {
            WindowDialog(
                show = open,
                title = stringResource(R.string.privacy_title),
                onDismissRequest = null,
                onDismissFinished = { host.post { (host.parent as? ViewGroup)?.removeView(host) } },
            ) {
                DialogBody(
                    message = policy,
                    secondary = stringResource(R.string.privacy_exit),
                    onSecondary = { finish() },
                    primary = stringResource(R.string.privacy_accept),
                    onPrimary = {
                        accept()
                        open = false
                    },
                )
            }
        }
    }
    addContentView(host, ViewGroup.LayoutParams(0, 0))
    return null
}

@Composable
internal fun OblatumDialog(
    show: Boolean,
    title: String,
    message: String,
    secondary: String? = null,
    onSecondary: (() -> Unit)? = null,
    primary: String,
    onPrimary: () -> Unit,
    onDismiss: () -> Unit,
) {
    // Keep last visible text and secondary-action layout cached during exit animation so closing
    // never flashes blank or jumps between dual-button and single-button layouts.
    val hasSecondaryNow = !secondary.isNullOrBlank() && onSecondary != null
    var lastTitle by remember { mutableStateOf(title) }
    var lastMessage by remember { mutableStateOf(message) }
    var lastSecondary by remember { mutableStateOf(if (hasSecondaryNow) secondary else null) }
    var lastPrimary by remember { mutableStateOf(primary) }
    LaunchedEffect(show, title, message, secondary, primary, hasSecondaryNow) {
        if (show) {
            lastTitle = title
            lastMessage = message
            lastSecondary = if (hasSecondaryNow) secondary else null
            lastPrimary = primary
        }
    }
    val shownTitle = if (show) title else lastTitle
    val shownMessage = if (show) message else lastMessage
    val shownSecondary = if (show) (if (hasSecondaryNow) secondary else null) else lastSecondary
    val shownPrimary = if (show) primary else lastPrimary

    OblatumOverlayDialog(show = show, title = shownTitle, onDismissRequest = { if (show) onDismiss() }) {
        DialogBody(
            message = shownMessage,
            secondary = shownSecondary,
            onSecondary = if (shownSecondary != null) ({ if (show) onSecondary?.invoke() }) else null,
            primary = shownPrimary,
            onPrimary = { if (show) onPrimary() },
        )
    }
}

@Composable
private fun DialogBody(
    message: String,
    secondary: String?,
    onSecondary: (() -> Unit)?,
    primary: String,
    onPrimary: () -> Unit,
) {
    val isPaper = LocalAppStyle.current == AppStyle.OBLATUM_PAPER
    val height = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val gap = Arrangement.spacedBy(12.dp)
    val colors = ButtonDefaults.textButtonColorsPrimary()
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text(
            text = message,
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurfaceSecondary,
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
                .heightIn(max = height * 0.52f).verticalScroll(rememberScrollState()),
        )
        if (secondary.isNullOrBlank() || onSecondary == null) {
            if (isPaper) {
                OblatumPrimaryButton(primary, onPrimary, Modifier.fillMaxWidth(), minHeight = 46.dp)
            } else {
                TextButton(primary, onPrimary, Modifier.fillMaxWidth(), colors = colors)
            }
        } else {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val measurer = rememberTextMeasurer()
                val style = MiuixTheme.textStyles.button
                val widest = maxOf(
                    measurer.measure(primary, style).size.width,
                    measurer.measure(secondary, style).size.width,
                )
                val stacked = with(LocalDensity.current) { widest.toDp() * 2 + 80.dp } > maxWidth
                if (isPaper) {
                    if (stacked) {
                        Column(verticalArrangement = gap) {
                            OblatumPrimaryButton(primary, onPrimary, Modifier.fillMaxWidth(), minHeight = 46.dp)
                            OblatumSurfacePill(
                                text = secondary,
                                onClick = onSecondary,
                                modifier = Modifier.fillMaxWidth(),
                                minHeight = 46.dp,
                                textStyle = style,
                            )
                        }
                    } else {
                        Row(horizontalArrangement = gap) {
                            OblatumSurfacePill(
                                text = secondary,
                                onClick = onSecondary,
                                modifier = Modifier.weight(1f),
                                minHeight = 46.dp,
                                textStyle = style,
                            )
                            OblatumPrimaryButton(primary, onPrimary, Modifier.weight(1f), minHeight = 46.dp)
                        }
                    }
                } else if (stacked) {
                    Column(verticalArrangement = gap) {
                        TextButton(primary, onPrimary, Modifier.fillMaxWidth(), colors = colors)
                        TextButton(secondary, onSecondary, Modifier.fillMaxWidth())
                    }
                } else {
                    Row(horizontalArrangement = gap) {
                        TextButton(secondary, onSecondary, Modifier.weight(1f))
                        TextButton(primary, onPrimary, Modifier.weight(1f), colors = colors)
                    }
                }
            }
        }
    }
}
