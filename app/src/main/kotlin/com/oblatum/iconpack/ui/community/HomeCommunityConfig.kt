package com.oblatum.iconpack.ui.community

import android.content.Context
import androidx.annotation.DrawableRes
import com.oblatum.iconpack.R
import dev.jahir.blueprint.data.models.HomeCommunityItem
import dev.jahir.blueprint.data.models.HomeCommunitySection
import dev.jahir.blueprint.data.models.HomeDonationCard
import dev.jahir.blueprint.extensions.drawableRes

internal enum class DonateChannel {
    WECHAT,
    ALIPAY,
}

internal data class OblatumDonateChannelOption(
    val channel: DonateChannel,
    val label: String,
    @DrawableRes val qrResId: Int,
    @DrawableRes val badgeIconResId: Int,
    val hint: String,
    val openActionLabel: String,
    val directUrl: String = "",
)

internal data class OblatumDonateConfig(
    val cardTitle: String,
    val cardSubtitle: String,
    val cardActionLabel: String,
    val sheetTitle: String,
    val sheetSubtitle: String,
    val channels: List<OblatumDonateChannelOption>,
) {
    val isAvailable: Boolean
        get() = channels.isNotEmpty()

    fun toBlueprintCard(): HomeDonationCard? = if (!isAvailable) {
        null
    } else {
        HomeDonationCard(
            title = cardTitle,
            subtitle = cardSubtitle,
            actionLabel = cardActionLabel,
            badgeResIds = channels.mapNotNull { opt -> opt.badgeIconResId.takeIf { it != 0 } },
        )
    }
}

/**
 * Pure array-alignment parser exposed internally for unit tests.
 */
internal fun parseCommunityEntries(
    titles: Array<String>,
    subtitles: Array<String>,
    images: Array<String>,
    imageModes: Array<String>,
    links: Array<String>,
    resolveDrawable: (String) -> Int,
): List<HomeCommunityItem> = titles.mapIndexedNotNull { index, rawTitle ->
    val title = rawTitle.trim()
    val url = links.getOrNull(index).orEmpty().trim()
    if (title.isEmpty() || url.isEmpty()) return@mapIndexedNotNull null
    val subtitle = subtitles.getOrNull(index).orEmpty().trim()
    val imageName = images.getOrNull(index).orEmpty().trim()
    val mode = imageModes.getOrNull(index).orEmpty().trim()
    val imageResId = if (imageName.isNotEmpty()) resolveDrawable(imageName) else 0
    HomeCommunityItem(
        title = title,
        subtitle = subtitle,
        imageResId = imageResId,
        url = url,
        isPhoto = mode.equals("photo", ignoreCase = true),
    )
}

internal fun Context.loadOblatumCommunitySection(): HomeCommunitySection {
    val sectionTitle = runCatching { getString(R.string.home_community_section_title).trim() }.getOrDefault("")
    val titles = runCatching { resources.getStringArray(R.array.home_community_titles) }.getOrDefault(emptyArray())
    val subtitles = runCatching { resources.getStringArray(R.array.home_community_subtitles) }.getOrDefault(emptyArray())
    val images = runCatching { resources.getStringArray(R.array.home_community_images) }.getOrDefault(emptyArray())
    val modes = runCatching { resources.getStringArray(R.array.home_community_image_modes) }.getOrDefault(emptyArray())
    val links = runCatching { resources.getStringArray(R.array.home_community_links) }.getOrDefault(emptyArray())
    val items = parseCommunityEntries(
        titles = titles,
        subtitles = subtitles,
        images = images,
        imageModes = modes,
        links = links,
        resolveDrawable = { name -> drawableRes(name) },
    )
    return HomeCommunitySection(
        titleRes = R.string.home_community_section_title,
        title = sectionTitle,
        items = items,
    )
}

internal fun Context.loadOblatumDonateConfig(): OblatumDonateConfig {
    val wechatQrName = runCatching { getString(R.string.home_donate_wechat_qr).trim() }.getOrDefault("")
    val alipayQrName = runCatching { getString(R.string.home_donate_alipay_qr).trim() }.getOrDefault("")
    val alipayUrl = runCatching { getString(R.string.home_donate_alipay_url).trim() }.getOrDefault("")

    val wechatQrRes = if (wechatQrName.isNotEmpty()) drawableRes(wechatQrName) else 0
    val alipayQrRes = if (alipayQrName.isNotEmpty()) drawableRes(alipayQrName) else 0

    val channels = buildList {
        if (wechatQrRes != 0) {
            add(
                OblatumDonateChannelOption(
                    channel = DonateChannel.WECHAT,
                    label = getString(R.string.home_donate_wechat_label),
                    qrResId = wechatQrRes,
                    badgeIconResId = drawableRes("weixin"),
                    hint = getString(R.string.home_donate_wechat_hint),
                    openActionLabel = getString(R.string.home_donate_open_wechat),
                ),
            )
        }
        if (alipayQrRes != 0) {
            add(
                OblatumDonateChannelOption(
                    channel = DonateChannel.ALIPAY,
                    label = getString(R.string.home_donate_alipay_label),
                    qrResId = alipayQrRes,
                    badgeIconResId = drawableRes("alipay"),
                    hint = if (alipayUrl.isNotEmpty()) {
                        getString(R.string.home_donate_alipay_direct_hint)
                    } else {
                        getString(R.string.home_donate_alipay_hint)
                    },
                    openActionLabel = getString(R.string.home_donate_open_alipay),
                    directUrl = alipayUrl,
                ),
            )
        }
    }

    return OblatumDonateConfig(
        cardTitle = getString(R.string.home_donate_title),
        cardSubtitle = getString(R.string.home_donate_subtitle),
        cardActionLabel = getString(R.string.home_donate_action),
        sheetTitle = getString(R.string.home_donate_sheet_title),
        sheetSubtitle = getString(R.string.home_donate_sheet_subtitle),
        channels = channels,
    )
}
