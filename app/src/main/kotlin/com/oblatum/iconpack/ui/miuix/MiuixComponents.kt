package com.oblatum.iconpack.ui.miuix

import android.graphics.drawable.BitmapDrawable
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.oblatum.iconpack.R
import dev.jahir.blueprint.data.models.Icon
import dev.jahir.blueprint.extensions.asAdaptive
import dev.jahir.frames.extensions.context.drawable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.Back
import top.yukonga.miuix.kmp.icon.symbol.More
import top.yukonga.miuix.kmp.icon.symbol.Search
import top.yukonga.miuix.kmp.icon.symbol.SearchBoxClear
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal object HyperOsTokens {
    val PageHorizontalPadding = 16.dp
    val CardSpacing = 14.dp
    val HeroCornerRadius = 26.dp
    val CardCornerRadius = 22.dp
}

internal data class HyperOsDialogModel(
    val title: String? = null,
    val message: String,
    val cancelable: Boolean = true,
    val positiveText: String? = null,
    val onPositive: (() -> Unit)? = null,
    val negativeText: String? = null,
    val onNegative: (() -> Unit)? = null,
)

@Composable
internal fun MiuixHeaderIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    when {
        LocalAppStyle.current == AppStyle.OBLATUM_PAPER -> {
            OblatumVellumCircleButton(
                onClick = onClick,
                backdrop = LocalHyperOsBackdrop.current,
                modifier = modifier,
                size = 40.dp,
                content = content,
            )
        }
        supportsHyperOsGlass -> {
            HyperOsGlassChrome.HeaderIconButton(onClick = onClick, modifier = modifier, content = content)
        }
        else -> {
            IconButton(onClick = onClick, modifier = modifier.size(44.dp), content = content)
        }
    }
}

@Composable
internal fun MiuixBackButton(onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    MiuixHeaderIconButton(onClick = onClick) {
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        Symbol(
            symbol = MiuixIcons.Symbol.Back,
            contentDescription = stringResource(R.string.hyperos_back),
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer { scaleX = if (rtl) -1f else 1f },
            tint = colors.onSurface,
        )
    }
}

@Composable
internal fun MiuixMoreButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = MiuixTheme.colorScheme.onSurface
    MiuixHeaderIconButton(onClick = onClick, modifier = modifier) {
        Symbol(
            symbol = MiuixIcons.Symbol.More,
            contentDescription = stringResource(R.string.hyperos_more_options),
            modifier = Modifier.size(22.dp),
            tint = tint,
        )
    }
}

/** Authentic HyperOS rounded capsule search field placed inline under the collapsing TopAppBar. */
@Composable
internal fun MiuixSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val isPaper = LocalAppStyle.current == AppStyle.OBLATUM_PAPER
    val dark = LocalOblatumDark.current
    val shape = remember(isPaper) {
        if (isPaper) CircleShape else RoundedCornerShape(22.dp)
    }
    val recessMod = if (isPaper) {
        Modifier.drawWithCache {
            val innerShadow = Brush.verticalGradient(
                0f to Color.Black.copy(alpha = if (dark) 0.22f else 0.045f),
                0.24f to Color.Transparent,
            )
            onDrawBehind {
                drawRect(brush = innerShadow)
            }
        }
    } else {
        Modifier
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(shape)
            .background(colors.surfaceContainerHigh)
            .then(recessMod)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Symbol(
            symbol = MiuixIcons.Symbol.Search,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = colors.onSurfaceVariantSummary,
        )
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MiuixTheme.textStyles.body2.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable { onQueryChange("") },
                contentAlignment = Alignment.Center,
            ) {
                Symbol(
                    symbol = MiuixIcons.Symbol.SearchBoxClear,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = colors.onSurfaceVariantSummary,
                )
            }
        }
    }
}

internal object PackIconCache {
    private val maxKb = (Runtime.getRuntime().maxMemory() / 1024L / 16L)
        .toInt()
        .coerceIn(4 * 1024, 24 * 1024)

    var generation by mutableIntStateOf(0)
        private set

    @Volatile
    private var lastSystemKey: String? = null

    private val cache = object : LruCache<String, Pair<ImageBitmap, Boolean>>(maxKb) {
        override fun sizeOf(key: String, value: Pair<ImageBitmap, Boolean>): Int {
            val bmp = value.first
            return maxOf(1, (bmp.width * bmp.height * 4) / 1024)
        }
    }

    fun get(key: String): Pair<ImageBitmap, Boolean>? = cache.get(key)

    fun put(key: String, value: Pair<ImageBitmap, Boolean>) {
        cache.put(key, value)
    }

    fun syncSystem(systemKey: String?) {
        if (systemKey == null) return
        val prev = lastSystemKey
        lastSystemKey = systemKey
        if (prev != null && prev != systemKey) {
            clear()
        }
    }

    fun clear() {
        generation++
        cache.evictAll()
    }
}

/** Renders an icon pack entry with native Compose Image + bounded LRU bitmap cache. */
@Composable
internal fun PackIconImage(
    icon: Icon,
    shapeIndex: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cacheKey = "${PackIconCache.generation}_${icon.resId}_$shapeIndex"
    val cached = remember(cacheKey) { PackIconCache.get(cacheKey) }
    val loaded by produceState<Pair<ImageBitmap, Boolean>?>(
        initialValue = cached,
        key1 = cacheKey,
    ) {
        if (cached != null) {
            value = cached
            return@produceState
        }
        value = withContext(Dispatchers.Default) {
            runCatching {
                val (drawable, adaptive) = context.drawable(icon.resId)?.asAdaptive(context)
                    ?: return@runCatching null
                val resolved = drawable ?: return@runCatching null
                val bitmap = when (resolved) {
                    is BitmapDrawable -> resolved.bitmap
                    else -> resolved.toBitmap(
                        width = resolved.intrinsicWidth.takeIf { it > 0 } ?: 192,
                        height = resolved.intrinsicHeight.takeIf { it > 0 } ?: 192,
                    )
                } ?: return@runCatching null
                val entry = bitmap.asImageBitmap() to adaptive
                PackIconCache.put(cacheKey, entry)
                entry
            }.getOrNull()
        }
    }
    val pad = if (loaded?.second == true) 5.dp else 2.dp
    val bitmap = loaded?.first
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier.padding(pad),
        )
    } else {
        Box(modifier = modifier.padding(pad))
    }
}

@Composable
internal fun MiuixEmptyState(
    message: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 48.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
internal fun HyperOsStatusDialog(
    model: HyperOsDialogModel?,
    onDismiss: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val density = LocalDensity.current
    val maxHeight = with(density) {
        LocalWindowInfo.current.containerSize.height.toDp() * 0.48f
    }
    var lastModel by remember { mutableStateOf<HyperOsDialogModel?>(null) }
    LaunchedEffect(model) {
        if (model != null) lastModel = model
    }
    val display = model ?: lastModel

    OblatumOverlayDialog(
        show = model != null,
        title = display?.title,
        onDismissRequest = if (display?.cancelable != false) onDismiss else null,
    ) {
        val current = display ?: return@OblatumOverlayDialog
        val isPaper = LocalAppStyle.current == AppStyle.OBLATUM_PAPER
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Text(
                text = current.message,
                style = MiuixTheme.textStyles.body1,
                color = colors.onSurfaceSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxHeight)
                    .verticalScroll(rememberScrollState()),
            )
            val hasPositive = current.positiveText != null
            val hasNegative = current.negativeText != null
            if (hasPositive && hasNegative) {
                val posLabel = current.positiveText.orEmpty()
                val negLabel = current.negativeText.orEmpty()
                val onPos = {
                    val cb = current.onPositive
                    onDismiss()
                    cb?.invoke()
                    Unit
                }
                val onNeg = {
                    val cb = current.onNegative
                    onDismiss()
                    cb?.invoke()
                    Unit
                }
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val measurer = rememberTextMeasurer()
                    val style = MiuixTheme.textStyles.button
                    val widest = maxOf(
                        measurer.measure(posLabel, style).size.width,
                        measurer.measure(negLabel, style).size.width,
                    )
                    val stackVertically = with(density) { widest.toDp() * 2 + 80.dp } > maxWidth
                    if (isPaper) {
                        if (stackVertically) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OblatumPrimaryButton(posLabel, onPos, Modifier.fillMaxWidth(), minHeight = 46.dp)
                                OblatumSurfacePill(negLabel, onNeg, Modifier.fillMaxWidth(), minHeight = 46.dp, textStyle = style)
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                OblatumSurfacePill(negLabel, onNeg, Modifier.weight(1f), minHeight = 46.dp, textStyle = style)
                                OblatumPrimaryButton(posLabel, onPos, Modifier.weight(1f), minHeight = 46.dp)
                            }
                        }
                    } else if (stackVertically) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            TextButton(
                                text = posLabel,
                                onClick = onPos,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                            )
                            TextButton(
                                text = negLabel,
                                onClick = onNeg,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            TextButton(
                                text = negLabel,
                                onClick = onNeg,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                text = posLabel,
                                onClick = onPos,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                            )
                        }
                    }
                }
            } else if (hasPositive) {
                val onPos = {
                    val cb = current.onPositive
                    onDismiss()
                    cb?.invoke()
                    Unit
                }
                if (isPaper) {
                    OblatumPrimaryButton(
                        text = current.positiveText.orEmpty(),
                        onClick = onPos,
                        modifier = Modifier.fillMaxWidth(),
                        minHeight = 46.dp,
                    )
                } else {
                    TextButton(
                        text = current.positiveText.orEmpty(),
                        onClick = onPos,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }
    }
}
