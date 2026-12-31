package com.oblatum.iconpack.ui.community

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeCommunityConfigTest {

    @Test
    fun parseCommunityEntries_mapsIconAndPhotoModesAndSkipsIncompleteRows() {
        val drawables = mapOf("qq" to 101, "telegram" to 102, "banner_group" to 103)
        val items = parseCommunityEntries(
            titles = arrayOf(" QQ 官方群 ", "Telegram", "Blank URL", "  ", "定制群图"),
            subtitles = arrayOf(" 交流反馈 ", "更新频道", "ignored", "ignored", ""),
            images = arrayOf("qq", "missing_img", "qq", "qq", "banner_group"),
            imageModes = arrayOf("icon", "ICON", "icon", "icon", "PHOTO"),
            links = arrayOf(" https://qm.qq.com/1 ", "https://t.me/oblatum", "   ", "https://x.test", "https://example.com"),
            resolveDrawable = { name -> drawables[name] ?: 0 },
        )

        assertEquals(3, items.size)

        assertEquals("QQ 官方群", items[0].title)
        assertEquals("交流反馈", items[0].subtitle)
        assertEquals(101, items[0].imageResId)
        assertEquals("https://qm.qq.com/1", items[0].url)
        assertFalse(items[0].isPhoto)

        assertEquals("Telegram", items[1].title)
        assertEquals(0, items[1].imageResId)
        assertFalse(items[1].isPhoto)

        assertEquals("定制群图", items[2].title)
        assertEquals("", items[2].subtitle)
        assertEquals(103, items[2].imageResId)
        assertTrue(items[2].isPhoto)
    }

    @Test
    fun parseCommunityEntries_handlesShorterOptionalArraysSafely() {
        val items = parseCommunityEntries(
            titles = arrayOf("QQ", "Telegram"),
            subtitles = arrayOf("Group"),
            images = arrayOf("qq"),
            imageModes = emptyArray(),
            links = arrayOf("https://qm.qq.com/1", "https://t.me/oblatum"),
            resolveDrawable = { if (it == "qq") 11 else 0 },
        )

        assertEquals(2, items.size)
        assertEquals(11, items[0].imageResId)
        assertEquals("", items[1].subtitle)
        assertEquals(0, items[1].imageResId)
        assertFalse(items[1].isPhoto)
    }

    @Test
    fun donateConfig_hidesCardWhenNoChannelsConfigured() {
        val emptyConfig = OblatumDonateConfig(
            cardTitle = "支持糯米纸",
            cardSubtitle = "请作者喝杯咖啡",
            cardActionLabel = "打赏",
            sheetTitle = "请作者喝杯咖啡",
            sheetSubtitle = "",
            channels = emptyList(),
        )
        assertFalse(emptyConfig.isAvailable)
        assertNull(emptyConfig.toBlueprintCard())
    }

    @Test
    fun donateConfig_mapsConfiguredChannelsToBlueprintCardBadges() {
        val config = OblatumDonateConfig(
            cardTitle = "支持糯米纸",
            cardSubtitle = "请作者喝杯咖啡",
            cardActionLabel = "打赏",
            sheetTitle = "请作者喝杯咖啡",
            sheetSubtitle = "感谢支持",
            channels = listOf(
                OblatumDonateChannelOption(
                    channel = DonateChannel.WECHAT,
                    label = "微信赞赏",
                    qrResId = 201,
                    badgeIconResId = 301,
                    hint = "hint",
                    openActionLabel = "打开微信扫一扫",
                ),
                OblatumDonateChannelOption(
                    channel = DonateChannel.ALIPAY,
                    label = "支付宝",
                    qrResId = 202,
                    badgeIconResId = 0,
                    hint = "hint",
                    openActionLabel = "打开支付宝",
                ),
            ),
        )
        assertTrue(config.isAvailable)
        val card = config.toBlueprintCard()
        assertNotNull(card)
        assertEquals("支持糯米纸", card!!.title)
        assertEquals("打赏", card.actionLabel)
        assertEquals(listOf(301), card.badgeResIds)
    }
}
