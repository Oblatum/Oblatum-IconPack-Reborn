package com.oblatum.iconpack.variants

import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.MaterialColors
import com.google.android.material.textview.MaterialTextView
import com.oblatum.iconpack.R
import dev.jahir.blueprint.extensions.drawableRes
import dev.jahir.frames.extensions.resources.dpToPx

/**
 * Material 3 large-rounded tonal card entry rendered inside Blueprint's Icons tab.
 */
internal class IconStylesHeader : RecyclerView.Adapter<IconStylesHeader.Holder>() {

    class Holder(view: View) : RecyclerView.ViewHolder(view),
        SharedPreferences.OnSharedPreferenceChangeListener {
        private val context = view.context
        val prefs: SharedPreferences = IconUpdates.prefs(context)
        private val card: MaterialCardView = view.findViewById(R.id.icon_styles_entry_card)
        private val title: MaterialTextView = view.findViewById(R.id.icon_styles_entry_title)
        private val subtitle: MaterialTextView = view.findViewById(R.id.icon_styles_entry_subtitle)
        private val previews: LinearLayout = view.findViewById(R.id.icon_styles_entry_previews)
        private val chevron: AppCompatImageView = view.findViewById(R.id.icon_styles_entry_chevron)
        private var lastRevision: Long = Long.MIN_VALUE

        init {
            val surface = MaterialColors.getColor(context, com.google.android.material.R.attr.colorSurface, Color.WHITE)
            val onSurface = MaterialColors.getColor(context, com.google.android.material.R.attr.colorOnSurface, Color.BLACK)
            val onSurfaceVariant = MaterialColors.getColor(
                context,
                com.google.android.material.R.attr.colorOnSurfaceVariant,
                ColorUtils.setAlphaComponent(onSurface, 166),
            )
            val dark = ColorUtils.calculateLuminance(surface) < 0.35
            val resolvedLow = MaterialColors.getColor(
                context,
                com.google.android.material.R.attr.colorSurfaceContainerLow,
                Color.TRANSPARENT,
            )
            val cardBg = if (resolvedLow != Color.TRANSPARENT) resolvedLow
            else ColorUtils.blendARGB(surface, ColorUtils.setAlphaComponent(onSurface, 255), if (dark) 0.08f else 0.045f)

            card.setCardBackgroundColor(cardBg)
            title.setTextColor(onSurface)
            subtitle.setTextColor(onSurfaceVariant)
            chevron.imageTintList = ColorStateList.valueOf(onSurfaceVariant)

            card.setOnClickListener {
                context.startActivity(Intent(context, IconStylesActivity::class.java))
            }
        }

        fun refresh(force: Boolean = false) {
            val rev = prefs.getLong("revision", 0L)
            if (!force && rev == lastRevision) return
            val active = runCatching { InstalledIcons(context).activeSystem }.getOrNull()
            if (active != null) lastRevision = rev
            subtitle.text = active?.label ?: context.getString(R.string.icon_read_error)

            previews.removeAllViews()
            val iconSize = 24.dpToPx
            val gap = 6.dpToPx
            active?.preview?.take(3)?.forEachIndexed { idx, resName ->
                val resId = context.drawableRes(resName)
                if (resId != 0) {
                    val img = AppCompatImageView(context).apply {
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        setImageResource(resId)
                    }
                    previews.addView(
                        img,
                        LinearLayout.LayoutParams(iconSize, iconSize).apply {
                            if (idx > 0) marginStart = gap
                        },
                    )
                }
            }
        }

        override fun onSharedPreferenceChanged(prefs: SharedPreferences, key: String?) {
            if (key == "revision") refresh(force = true)
        }
    }

    override fun getItemCount() = 1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(
            LayoutInflater.from(parent.context)
                .inflate(R.layout.item_icon_styles_entry_m3, parent, false),
        )

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.refresh()
    }

    override fun onViewAttachedToWindow(holder: Holder) {
        holder.prefs.registerOnSharedPreferenceChangeListener(holder)
        holder.refresh()
    }

    override fun onViewDetachedFromWindow(holder: Holder) {
        holder.prefs.unregisterOnSharedPreferenceChangeListener(holder)
    }
}
