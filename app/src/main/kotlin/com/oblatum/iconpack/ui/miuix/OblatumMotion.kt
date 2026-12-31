package com.oblatum.iconpack.ui.miuix

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import dev.jahir.blueprint.data.models.Icon
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils

/**
 * Crisp 300g cotton cardstock GPU motion specs shared across Oblatum Paper controls:
 * zero sluggish tails, zero jelly overshoot, strict `AppStyle.OBLATUM_PAPER` scope.
 */
internal object OblatumMotionSpecs {
    val ExtractDeck: SpringSpec<Float> = spring(dampingRatio = 0.90f, stiffness = 560f, visibilityThreshold = 0.008f)
    val ReturnTuck: SpringSpec<Float> = spring(dampingRatio = 0.98f, stiffness = 760f, visibilityThreshold = 0.01f)
    val TapCrisp: SpringSpec<Float> = spring(dampingRatio = 0.90f, stiffness = 640f, visibilityThreshold = 0.008f)
    val XuanLift: SpringSpec<Float> = spring(dampingRatio = 0.92f, stiffness = 720f, visibilityThreshold = 0.01f)
    val Instant: AnimationSpec<Float> = tween(durationMillis = 0)
}

/**
 * Decodes an Android [Drawable] (e.g. wallpaper) once on [Dispatchers.Default] into a capped
 * [ImageBitmap] so Oblatum cards avoid live `AndroidView` surface jank.
 */
@Composable
internal fun rememberDrawableAsImageBitmap(
    drawable: Drawable?,
    maxDimensionPx: Int = 960,
): ImageBitmap? {
    var bitmap by remember(drawable) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(drawable, maxDimensionPx) {
        if (drawable == null) {
            bitmap = null
            return@LaunchedEffect
        }
        bitmap = withContext(Dispatchers.Default) {
            runCatching {
                val iw = drawable.intrinsicWidth.takeIf { it > 0 } ?: maxDimensionPx
                val ih = drawable.intrinsicHeight.takeIf { it > 0 } ?: maxDimensionPx
                val scale = min(1f, maxDimensionPx.toFloat() / max(iw, ih).toFloat())
                val tw = (iw * scale).roundToInt().coerceIn(64, maxDimensionPx)
                val th = (ih * scale).roundToInt().coerceIn(64, maxDimensionPx)
                drawable.toBitmap(width = tw, height = th, config = Bitmap.Config.ARGB_8888).asImageBitmap()
            }.getOrNull()
        }
    }
    return bitmap
}

/**
 * Shared-element flying icon state: flies clicked icon smoothly from its grid/home bounds
 * onto the Detail modal stage (`-12dp` gentle upward arc), and symmetrically flies back on dismiss.
 */
@Stable
internal class OblatumSharedIconFlightState(
    private val scope: CoroutineScope,
) {
    var activeIcon by mutableStateOf<Icon?>(null)
        private set
    var flyingBitmap by mutableStateOf<ImageBitmap?>(null)
        private set
    var sourceBounds by mutableStateOf<Rect?>(null)
        private set
    var targetBounds by mutableStateOf<Rect?>(null)
        private set
    var isFlying by mutableStateOf(false)
        private set
    var isReturning by mutableStateOf(false)
        private set
    var hiddenTargetResId by mutableIntStateOf(0)
        private set
    var hiddenSourceResId by mutableIntStateOf(0)
        private set

    val progress = Animatable(0f)
    private var flightJob: Job? = null

    fun prepareOpen(
        icon: Icon,
        bounds: Rect?,
        bitmap: ImageBitmap?,
        motionEnabled: Boolean,
    ) {
        flightJob?.cancel()
        if (!motionEnabled || bounds == null || bounds.isEmpty || bitmap == null) {
            clear()
            return
        }
        activeIcon = icon
        flyingBitmap = bitmap
        sourceBounds = bounds
        targetBounds = null
        isReturning = false
        isFlying = true
        hiddenSourceResId = icon.resId
        hiddenTargetResId = icon.resId
        scope.launch { progress.snapTo(0f) }
    }

    fun onDetailTargetPositioned(iconResId: Int, targetRect: Rect) {
        if (!isFlying || isReturning || activeIcon?.resId != iconResId || targetRect.isEmpty) return
        if (targetBounds != null) return
        targetBounds = targetRect
        flightJob?.cancel()
        flightJob = scope.launch {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = OblatumMotionSpecs.ExtractDeck,
                initialVelocity = 0.6f,
            )
            hiddenTargetResId = 0
            isFlying = false
        }
    }

    fun startReturnIfPossible(
        iconResId: Int,
        fromRect: Rect?,
        canReturnToSource: Boolean,
        motionEnabled: Boolean,
    ) {
        val src = sourceBounds
        val bmp = flyingBitmap
        if (!motionEnabled || !canReturnToSource || activeIcon?.resId != iconResId ||
            src == null || src.isEmpty || fromRect == null || fromRect.isEmpty || bmp == null
        ) {
            clear()
            return
        }
        flightJob?.cancel()
        targetBounds = fromRect
        isReturning = true
        isFlying = true
        hiddenSourceResId = iconResId
        hiddenTargetResId = iconResId
        flightJob = scope.launch {
            progress.snapTo(1f)
            progress.animateTo(
                targetValue = 0f,
                animationSpec = OblatumMotionSpecs.ReturnTuck,
                initialVelocity = -0.8f,
            )
            clear()
        }
    }

    fun cancelTargetHide() {
        hiddenTargetResId = 0
        if (!isReturning) {
            flightJob?.cancel()
            isFlying = false
        }
    }

    fun clear() {
        flightJob?.cancel()
        activeIcon = null
        flyingBitmap = null
        sourceBounds = null
        targetBounds = null
        isFlying = false
        isReturning = false
        hiddenTargetResId = 0
        hiddenSourceResId = 0
    }
}

@Composable
internal fun rememberOblatumSharedIconFlightState(): OblatumSharedIconFlightState {
    val scope = rememberCoroutineScope()
    return remember(scope) { OblatumSharedIconFlightState(scope) }
}

@Composable
internal fun OblatumSharedIconFlightOverlay(
    flightState: OblatumSharedIconFlightState,
) {
    val bmp = flightState.flyingBitmap ?: return
    val src = flightState.sourceBounds ?: return
    val dst = flightState.targetBounds ?: return
    if (!flightState.isFlying) return

    val density = LocalDensity.current
    val visibleState = remember { mutableStateOf(true) }
    LaunchedEffect(flightState.isFlying) {
        visibleState.value = flightState.isFlying
    }

    var hostOrigin by remember { mutableStateOf(Offset.Zero) }

    MiuixPopupUtils.PopupLayout(
        visible = visibleState,
        enterTransition = EnterTransition.None,
        exitTransition = ExitTransition.None,
        enableWindowDim = false,
        enableBackHandler = false,
        renderInRootScaffold = true,
    ) {
        val t = flightState.progress.value.coerceIn(0f, 1f)
        val arcPx = -sin(t * PI).toFloat() * with(density) { 12.dp.toPx() }
        val curL = (src.left - hostOrigin.x) + ((dst.left - hostOrigin.x) - (src.left - hostOrigin.x)) * t
        val curT = (src.top - hostOrigin.y) + ((dst.top - hostOrigin.y) - (src.top - hostOrigin.y)) * t + arcPx
        val curW = (src.width + (dst.width - src.width) * t).coerceAtLeast(1f)
        val curH = (src.height + (dst.height - src.height) * t).coerceAtLeast(1f)

        val baseW = max(dst.width, src.width).coerceAtLeast(1f)
        val baseH = max(dst.height, src.height).coerceAtLeast(1f)
        val baseWDp = with(density) { baseW.toDp() }
        val baseHDp = with(density) { baseH.toDp() }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    val b = coords.boundsInWindow()
                    hostOrigin = Offset(b.left, b.top)
                },
        ) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(width = baseWDp, height = baseHDp)
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0f, 0f)
                        translationX = curL
                        translationY = curT
                        scaleX = curW / baseW
                        scaleY = curH / baseH
                    },
            )
        }
    }
}
