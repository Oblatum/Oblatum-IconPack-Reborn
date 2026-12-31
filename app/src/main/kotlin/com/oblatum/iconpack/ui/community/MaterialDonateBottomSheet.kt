package com.oblatum.iconpack.ui.community

import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.annotation.ColorInt
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.toColorInt
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.NestedScrollView
import androidx.fragment.app.FragmentManager
import androidx.lifecycle.lifecycleScope
import com.google.android.material.R as MaterialR
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.MaterialColors
import com.google.android.material.textview.MaterialTextView
import com.oblatum.iconpack.R
import dev.jahir.frames.extensions.resources.dpToPx
import kotlinx.coroutines.launch

/**
 * Material 3 bottom sheet for dual WeChat / Alipay QR code donations used in Classic Blueprint mode.
 * Reads all configuration exclusively from the Oblatum layer (`community_setup.xml`).
 */
class MaterialDonateBottomSheet : BottomSheetDialogFragment() {

    private var selectedIndex: Int = 0
    private var busy: Boolean = false

    private var channels: List<OblatumDonateChannelOption> = emptyList()
    private val segmentViews = mutableListOf<LinearLayout>()
    private val segmentLabels = mutableListOf<MaterialTextView>()
    private var qrImageView: AppCompatImageView? = null
    private var hintView: MaterialTextView? = null
    private var saveButton: MaterialButton? = null
    private var openButton: MaterialButton? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        selectedIndex = savedInstanceState?.getInt(KEY_SELECTED_INDEX, 0) ?: 0
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(KEY_SELECTED_INDEX, selectedIndex)
        super.onSaveInstanceState(outState)
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState) as BottomSheetDialog
        dialog.behavior.apply {
            state = BottomSheetBehavior.STATE_EXPANDED
            skipCollapsed = true
            isDraggable = true
        }
        dialog.setOnShowListener {
            val ctx = context ?: return@setOnShowListener
            val surface = resolveSurface(ctx)
            val cornerPx = 28.dpToPx.toFloat()
            val sheet = dialog.findViewById<FrameLayout>(MaterialR.id.design_bottom_sheet)
            sheet?.apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    setColor(surface)
                    cornerRadii = floatArrayOf(cornerPx, cornerPx, cornerPx, cornerPx, 0f, 0f, 0f, 0f)
                }
                BottomSheetBehavior.from(this).apply {
                    state = BottomSheetBehavior.STATE_EXPANDED
                    skipCollapsed = true
                    isDraggable = true
                }
            }
            @Suppress("DEPRECATION")
            dialog.window?.navigationBarColor = surface
        }
        return dialog
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        val ctx = requireContext()
        val config = ctx.loadOblatumDonateConfig()
        channels = config.channels
        if (channels.isEmpty()) {
            dismissAllowingStateLoss()
            return View(ctx)
        }
        selectedIndex = selectedIndex.coerceIn(0, channels.lastIndex)

        val surface = resolveSurface(ctx)
        val onSurface = resolveOnSurface(ctx)
        val onSurfaceVariant = resolveOnSurfaceVariant(ctx, onSurface)
        val isDark = ColorUtils.calculateLuminance(surface) < 0.35
        val containerHigh = resolveSurfaceContainerHigh(ctx, surface, onSurface, isDark)

        val scroll = NestedScrollView(ctx).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            isFillViewport = false
        }

        val root = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(22.dpToPx, 12.dpToPx, 22.dpToPx, 20.dpToPx)
        }
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val navBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            view.setPadding(22.dpToPx, 12.dpToPx, 22.dpToPx, 20.dpToPx + navBottom)
            insets
        }

        // Drag handle
        root.addView(
            View(ctx).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 999.dpToPx.toFloat()
                    setColor(ColorUtils.setAlphaComponent(onSurfaceVariant, 92))
                }
            },
            LinearLayout.LayoutParams(38.dpToPx, 4.dpToPx).apply {
                bottomMargin = 14.dpToPx
            },
        )

        // Title & Subtitle
        root.addView(
            MaterialTextView(ctx).apply {
                text = config.sheetTitle
                setTextColor(onSurface)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
                setTypeface(typeface, Typeface.BOLD)
                gravity = Gravity.CENTER
            },
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ),
        )
        if (config.sheetSubtitle.isNotBlank()) {
            root.addView(
                MaterialTextView(ctx).apply {
                    text = config.sheetSubtitle
                    setTextColor(onSurfaceVariant)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    gravity = Gravity.CENTER
                },
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply {
                    topMargin = 4.dpToPx
                },
            )
        }

        // Segmented toggle (only when 2+ channels exist)
        segmentViews.clear()
        segmentLabels.clear()
        if (channels.size > 1) {
            val segTrack = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(4.dpToPx, 4.dpToPx, 4.dpToPx, 4.dpToPx)
                background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 999.dpToPx.toFloat()
                    setColor(containerHigh)
                }
            }
            channels.forEachIndexed { idx, opt ->
                val tabLabel = MaterialTextView(ctx).apply {
                    text = opt.label
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                    setTypeface(typeface, Typeface.BOLD)
                    maxLines = 1
                }
                val tabRow = LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER
                    setPadding(12.dpToPx, 9.dpToPx, 12.dpToPx, 9.dpToPx)
                    isClickable = true
                    isFocusable = true
                    if (opt.badgeIconResId != 0) {
                        addView(
                            AppCompatImageView(ctx).apply {
                                scaleType = ImageView.ScaleType.FIT_CENTER
                                setImageResource(opt.badgeIconResId)
                            },
                            LinearLayout.LayoutParams(18.dpToPx, 18.dpToPx).apply {
                                marginEnd = 6.dpToPx
                            },
                        )
                    }
                    addView(tabLabel)
                    setOnClickListener {
                        if (selectedIndex != idx) {
                            selectedIndex = idx
                            bindActiveChannel(ctx, isDark)
                        }
                    }
                }
                segmentViews.add(tabRow)
                segmentLabels.add(tabLabel)
                segTrack.addView(
                    tabRow,
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        if (idx > 0) marginStart = 4.dpToPx
                    },
                )
            }
            root.addView(
                segTrack,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply {
                    topMargin = 16.dpToPx
                },
            )
        }

        // Pure-white QR quiet zone card (always pure #FFFFFF even in Dark/AMOLED mode!)
        val qrCard = MaterialCardView(ctx).apply {
            radius = 22.dpToPx.toFloat()
            cardElevation = 0f
            setCardBackgroundColor(Color.WHITE)
            strokeWidth = 1.dpToPx
            strokeColor = if (isDark) {
                ColorUtils.setAlphaComponent(Color.WHITE, 46)
            } else {
                ColorUtils.setAlphaComponent(onSurface, 20)
            }
        }
        val qrInner = FrameLayout(ctx).apply {
            setPadding(14.dpToPx, 14.dpToPx, 14.dpToPx, 14.dpToPx)
        }
        val qrImg = AppCompatImageView(ctx).apply {
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        qrImageView = qrImg
        qrInner.addView(qrImg, FrameLayout.LayoutParams(212.dpToPx, 212.dpToPx, Gravity.CENTER))
        qrCard.addView(qrInner)
        root.addView(
            qrCard,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = 18.dpToPx
            },
        )

        // Hint caption
        val hint = MaterialTextView(ctx).apply {
            setTextColor(onSurfaceVariant)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            gravity = Gravity.CENTER
        }
        hintView = hint
        root.addView(
            hint,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = 12.dpToPx
            },
        )

        // Capsule Action Buttons
        val actionsRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val btnSave = MaterialButton(ctx, null, MaterialR.attr.materialButtonTonalStyle).apply {
            text = ctx.getString(R.string.home_donate_save_qr)
            setIconResource(R.drawable.ic_oblatum_save)
            iconSize = 16.dpToPx
            iconPadding = 6.dpToPx
            iconGravity = MaterialButton.ICON_GRAVITY_TEXT_START
            cornerRadius = 999.dpToPx
            insetTop = 0
            insetBottom = 0
            minHeight = 44.dpToPx
            isAllCaps = false
            backgroundTintList = ColorStateList.valueOf(containerHigh)
            setTextColor(onSurface)
            iconTint = ColorStateList.valueOf(onSurface)
            setOnClickListener { triggerSaveOnly() }
        }
        saveButton = btnSave

        val btnOpen = MaterialButton(ctx).apply {
            setIconResource(R.drawable.ic_oblatum_scan)
            iconSize = 16.dpToPx
            iconPadding = 6.dpToPx
            iconGravity = MaterialButton.ICON_GRAVITY_TEXT_START
            cornerRadius = 999.dpToPx
            insetTop = 0
            insetBottom = 0
            minHeight = 44.dpToPx
            isAllCaps = false
            setTextColor(Color.WHITE)
            iconTint = ColorStateList.valueOf(Color.WHITE)
            setOnClickListener { triggerOpenChannel() }
        }
        openButton = btnOpen

        actionsRow.addView(
            btnSave,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = 10.dpToPx
            },
        )
        actionsRow.addView(
            btnOpen,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.2f),
        )
        root.addView(
            actionsRow,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                topMargin = 18.dpToPx
            },
        )

        scroll.addView(root)
        bindActiveChannel(ctx, isDark)
        return scroll
    }

    override fun onDestroyView() {
        segmentViews.clear()
        segmentLabels.clear()
        qrImageView = null
        hintView = null
        saveButton = null
        openButton = null
        super.onDestroyView()
    }

    private fun bindActiveChannel(ctx: Context, isDark: Boolean) {
        val active = channels.getOrNull(selectedIndex) ?: return
        val onSurface = resolveOnSurface(ctx)
        val onSurfaceVariant = resolveOnSurfaceVariant(ctx, onSurface)
        val activeSurface = if (isDark) "#2E3545".toColorInt() else Color.WHITE

        segmentViews.forEachIndexed { idx, row ->
            val opt = channels[idx]
            val selected = idx == selectedIndex
            row.isSelected = selected
            row.background = if (selected) {
                GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 999.dpToPx.toFloat()
                    setColor(activeSurface)
                }
            } else {
                null
            }
            segmentLabels[idx].setTextColor(
                if (selected) channelAccentText(opt.channel, isDark) else onSurfaceVariant,
            )
        }

        qrImageView?.apply {
            setImageResource(active.qrResId)
            contentDescription = active.label
        }
        hintView?.text = active.hint
        openButton?.apply {
            text = active.openActionLabel
            backgroundTintList = ColorStateList.valueOf(channelAccentFill(active.channel, isDark))
        }
    }

    private fun setBusyState(inProgress: Boolean) {
        busy = inProgress
        val ctx = context ?: return
        saveButton?.isEnabled = !inProgress
        openButton?.isEnabled = !inProgress
        saveButton?.text = ctx.getString(
            if (inProgress) R.string.home_donate_saving_qr else R.string.home_donate_save_qr,
        )
    }

    private fun triggerSaveOnly() {
        if (busy) return
        val active = channels.getOrNull(selectedIndex) ?: return
        val ctx = context ?: return
        setBusyState(true)
        viewLifecycleOwner.lifecycleScope.launch {
            val result = OblatumDonateActions.saveQrDrawable(ctx, active.qrResId, active.channel)
            if (isAdded) {
                setBusyState(false)
                OblatumDonateActions.handleSaveFeedback(requireContext(), result)
            }
        }
    }

    private fun triggerOpenChannel() {
        if (busy) return
        val active = channels.getOrNull(selectedIndex) ?: return
        val ctx = context ?: return
        if (active.channel == DonateChannel.ALIPAY && active.directUrl.isNotBlank()) {
            if (!OblatumDonateActions.launchAlipay(ctx, active.directUrl)) {
                triggerSaveAndLaunch(active)
            }
            return
        }
        triggerSaveAndLaunch(active)
    }

    private fun triggerSaveAndLaunch(active: OblatumDonateChannelOption) {
        val ctx = context ?: return
        setBusyState(true)
        viewLifecycleOwner.lifecycleScope.launch {
            val saved = OblatumDonateActions.saveQrDrawable(ctx, active.qrResId, active.channel)
            if (!isAdded) return@launch
            setBusyState(false)
            val hostCtx = requireContext()
            if (saved is SaveQrResult.ReadyToShare) {
                OblatumDonateActions.launchShareImage(hostCtx, saved.uri)
                return@launch
            }
            val launched = when (active.channel) {
                DonateChannel.WECHAT -> OblatumDonateActions.launchWeChatScanner(hostCtx)
                DonateChannel.ALIPAY -> OblatumDonateActions.launchAlipay(hostCtx, active.directUrl)
            }
            if (launched) {
                if (saved == SaveQrResult.SavedToGallery) {
                    Toast.makeText(hostCtx, R.string.home_donate_saved_toast, Toast.LENGTH_SHORT).show()
                }
            } else {
                val missingRes = if (active.channel == DonateChannel.WECHAT) {
                    R.string.home_donate_wechat_missing
                } else {
                    R.string.home_donate_alipay_missing
                }
                Toast.makeText(hostCtx, missingRes, Toast.LENGTH_LONG).show()
            }
        }
    }

    @ColorInt
    private fun channelAccentText(channel: DonateChannel, isDark: Boolean): Int = when (channel) {
        DonateChannel.WECHAT -> if (isDark) "#46CE82".toColorInt() else "#079A4C".toColorInt()
        DonateChannel.ALIPAY -> if (isDark) "#5EB4FF".toColorInt() else "#1677FF".toColorInt()
    }

    @ColorInt
    private fun channelAccentFill(channel: DonateChannel, isDark: Boolean): Int = when (channel) {
        DonateChannel.WECHAT -> if (isDark) "#1D8A4E".toColorInt() else "#07B359".toColorInt()
        DonateChannel.ALIPAY -> if (isDark) "#2176C7".toColorInt() else "#1677FF".toColorInt()
    }

    @ColorInt
    private fun resolveSurface(ctx: Context): Int =
        MaterialColors.getColor(ctx, MaterialR.attr.colorSurface, Color.WHITE)

    @ColorInt
    private fun resolveOnSurface(ctx: Context): Int =
        MaterialColors.getColor(ctx, MaterialR.attr.colorOnSurface, "#1F1F1F".toColorInt())

    @ColorInt
    private fun resolveOnSurfaceVariant(ctx: Context, @ColorInt onSurface: Int): Int =
        MaterialColors.getColor(
            ctx,
            MaterialR.attr.colorOnSurfaceVariant,
            ColorUtils.setAlphaComponent(onSurface, 166),
        )

    @ColorInt
    private fun resolveSurfaceContainerHigh(
        ctx: Context,
        @ColorInt surface: Int,
        @ColorInt onSurface: Int,
        isDark: Boolean,
    ): Int {
        val attr = MaterialColors.getColor(ctx, MaterialR.attr.colorSurfaceContainerHigh, Color.TRANSPARENT)
        if (attr != Color.TRANSPARENT) return attr
        return ColorUtils.blendARGB(
            surface,
            ColorUtils.setAlphaComponent(onSurface, 255),
            if (isDark) 0.14f else 0.075f,
        )
    }

    companion object {
        const val TAG = "oblatum_material_donate_sheet"
        private const val KEY_SELECTED_INDEX = "selected_channel_index"

        fun show(fragmentManager: FragmentManager) {
            if (fragmentManager.isStateSaved) return
            if (fragmentManager.findFragmentByTag(TAG) != null) return
            MaterialDonateBottomSheet().show(fragmentManager, TAG)
        }
    }
}
