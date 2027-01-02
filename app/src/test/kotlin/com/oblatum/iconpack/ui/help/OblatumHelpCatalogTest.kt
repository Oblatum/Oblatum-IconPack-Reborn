package com.oblatum.iconpack.ui.help

import dev.jahir.blueprint.data.models.ExtraChannelItem
import dev.jahir.blueprint.data.models.ExtraChannelSection
import dev.jahir.blueprint.data.models.HelpActionType
import dev.jahir.blueprint.data.models.HelpSection
import dev.jahir.blueprint.data.models.filterHelpSections
import dev.jahir.blueprint.ui.activities.HelpActivity
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OblatumHelpCatalogTest {

    @Test
    fun schemaHasFourSectionsTwelveUniqueItemsAndFiveActions() {
        assertEquals(4, OblatumHelpCatalog.schema.size)
        val sectionIds = OblatumHelpCatalog.schema.map { it.id }
        assertEquals(sectionIds.distinct(), sectionIds)

        val items = OblatumHelpCatalog.schema.flatMap { it.items }
        assertEquals(12, items.size)
        val itemIds = items.map { it.id }
        assertEquals(itemIds.distinct(), itemIds)

        val actionItems = items.filter { it.actionType != null }
        assertEquals(5, actionItems.size)
        actionItems.forEach { spec ->
            assertTrue("Action label missing for ${spec.id}", spec.actionLabelRes != 0)
        }
    }

    @Test
    fun capabilityAndPrivacyGuardsHideDisallowedActionsAndFormatEmail() {
        val fakeResolve: (Int) -> String = { resId -> "text_${resId}_%1\$s" }

        val fullAllowed = OblatumHelpCatalog.buildSections(
            canNavigateTab = true,
            hasPrivacyConsent = true,
            contactEmail = "oblatum@qq.com",
            resolveString = fakeResolve,
        )
        val fullActions = fullAllowed.flatMap { it.items }.associate { it.id to it.action?.type }
        assertEquals(HelpActionType.OPEN_TAB_APPLY, fullActions[OblatumHelpCatalog.ID_APPLY_PACK])
        assertEquals(HelpActionType.OPEN_SYSTEM_STYLES, fullActions[OblatumHelpCatalog.ID_OEM_REFRESH])
        assertEquals(HelpActionType.OPEN_TAB_REQUEST, fullActions[OblatumHelpCatalog.ID_REQUEST_ICONS])
        assertEquals(HelpActionType.OPEN_PRIVACY_POLICY, fullActions[OblatumHelpCatalog.ID_PRIVACY_PERMISSIONS])
        assertEquals(HelpActionType.OPEN_SETTINGS, fullActions[OblatumHelpCatalog.ID_APPEARANCE_PREVIEW_WALLPAPER])

        val requestItem = fullAllowed.flatMap { it.items }.first { it.id == OblatumHelpCatalog.ID_REQUEST_ICONS }
        assertTrue(requestItem.answer.contains("oblatum@qq.com"))

        val noTab = OblatumHelpCatalog.buildSections(
            canNavigateTab = false,
            hasPrivacyConsent = true,
            contactEmail = "oblatum@qq.com",
            resolveString = fakeResolve,
        ).flatMap { it.items }.associate { it.id to it.action?.type }
        assertNull(noTab[OblatumHelpCatalog.ID_APPLY_PACK])
        assertNull(noTab[OblatumHelpCatalog.ID_REQUEST_ICONS])
        assertEquals(HelpActionType.OPEN_SYSTEM_STYLES, noTab[OblatumHelpCatalog.ID_OEM_REFRESH])
        assertEquals(HelpActionType.OPEN_PRIVACY_POLICY, noTab[OblatumHelpCatalog.ID_PRIVACY_PERMISSIONS])
        assertEquals(HelpActionType.OPEN_SETTINGS, noTab[OblatumHelpCatalog.ID_APPEARANCE_PREVIEW_WALLPAPER])

        val noConsent = OblatumHelpCatalog.buildSections(
            canNavigateTab = true,
            hasPrivacyConsent = false,
            contactEmail = "oblatum@qq.com",
            resolveString = fakeResolve,
        ).flatMap { it.items }.associate { it.id to it.action?.type }
        assertNull(noConsent[OblatumHelpCatalog.ID_OEM_REFRESH])
        assertEquals(HelpActionType.OPEN_TAB_APPLY, noConsent[OblatumHelpCatalog.ID_APPLY_PACK])
        assertEquals(HelpActionType.OPEN_PRIVACY_POLICY, noConsent[OblatumHelpCatalog.ID_PRIVACY_PERMISSIONS])
    }

    @Test
    fun supportSectionHandlesEmptyExtraChannelsAndFallbackTitle() {
        val emailOnly = OblatumHelpCatalog.buildSupportSection(
            contactEmail = "oblatum@qq.com",
            emailTitle = "发送反馈邮件",
            fallbackSectionTitle = "更多支持",
            extra = ExtraChannelSection(sectionTitle = "", items = emptyList()),
        )
        assertTrue(emailOnly.isNotEmpty)
        assertEquals("更多支持", emailOnly.sectionTitle)
        assertEquals(1, emailOnly.items.size)
        assertEquals(HelpActivity.HELP_SUPPORT_EMAIL_ID, emailOnly.items[0].id)
        assertEquals("oblatum@qq.com", emailOnly.items[0].description)

        val both = OblatumHelpCatalog.buildSupportSection(
            contactEmail = "oblatum@qq.com",
            emailTitle = "发送反馈邮件",
            fallbackSectionTitle = "更多支持",
            extra = ExtraChannelSection(
                sectionTitle = "更多帮助",
                items = listOf(ExtraChannelItem(title = "加入 QQ 群", url = "https://qm.qq.com/q/hEzYZz86wU")),
            ),
        )
        assertEquals("更多帮助", both.sectionTitle)
        assertEquals(2, both.items.size)
        assertEquals(HelpActivity.HELP_SUPPORT_EMAIL_ID, both.items[0].id)
        assertEquals("加入 QQ 群", both.items[1].title)

        val empty = OblatumHelpCatalog.buildSupportSection(
            contactEmail = "   ",
            emailTitle = "发送反馈邮件",
            fallbackSectionTitle = "更多支持",
            extra = ExtraChannelSection(),
        )
        assertFalse(empty.isNotEmpty)
    }

    @Test
    fun colloquialChineseSearchBenchmarkHitsExactTargetsInBothFlavors() {
        val fullSections = loadZhCnSectionsFromXml(includeStoreOverlay = false)
        val storeSections = loadZhCnSectionsFromXml(includeStoreOverlay = true)

        val benchmark = listOf(
            Triple("怎么用", OblatumHelpCatalog.ID_APPLY_PACK, 2),
            Triple("换不掉", OblatumHelpCatalog.ID_APPLY_PACK, 3),
            Triple("没变化", OblatumHelpCatalog.ID_OEM_REFRESH, 2),
            Triple("小米 刷新", OblatumHelpCatalog.ID_OEM_REFRESH, 2),
            Triple("卸载", OblatumHelpCatalog.ID_KEEP_INSTALLED, 2),
            Triple("重启", OblatumHelpCatalog.ID_KEEP_INSTALLED, 2),
            Triple("备选", OblatumHelpCatalog.ID_SINGLE_ICON_EDIT, 3),
            Triple("单换", OblatumHelpCatalog.ID_SINGLE_ICON_EDIT, 3),
            Triple("红米", OblatumHelpCatalog.ID_APPLY_PACK, 3),
            Triple("澎湃", OblatumHelpCatalog.ID_APPLY_PACK, 3),
            Triple("OPPO", OblatumHelpCatalog.ID_APPLY_PACK, 4),
            Triple("一加", OblatumHelpCatalog.ID_APPLY_PACK, 4),
            Triple("vivo", OblatumHelpCatalog.ID_APPLY_PACK, 4),
            Triple("iQOO", OblatumHelpCatalog.ID_APPLY_PACK, 4),
            Triple("三星", OblatumHelpCatalog.ID_APPLY_PACK, 3),
            Triple("华为", OblatumHelpCatalog.ID_APPLY_PACK, 2),
            Triple("荣耀", OblatumHelpCatalog.ID_APPLY_PACK, 2),
            Triple("系统图标", OblatumHelpCatalog.ID_SYSTEM_ICONS_SCOPE, 5),
            Triple("系统图标 更新", OblatumHelpCatalog.ID_SYSTEM_ICONS_SCOPE, 3),
            Triple("闪退", OblatumHelpCatalog.ID_SYSTEM_ICONS_SCOPE, 2),
            Triple("分身", OblatumHelpCatalog.ID_ICON_NOT_APPLIED, 2),
            Triple("模糊", OblatumHelpCatalog.ID_MASK_CROP_BLUR, 2),
            Triple("裁剪", OblatumHelpCatalog.ID_MASK_CROP_BLUR, 2),
            Triple("遮罩", OblatumHelpCatalog.ID_MASK_CROP_BLUR, 2),
            Triple("时钟", OblatumHelpCatalog.ID_DYNAMIC_ICONS, 3),
            Triple("日历", OblatumHelpCatalog.ID_DYNAMIC_ICONS, 3),
            Triple("缺图", OblatumHelpCatalog.ID_REQUEST_ICONS, 3),
            Triple("收费", OblatumHelpCatalog.ID_REQUEST_ICONS, 2),
            Triple("冷却", OblatumHelpCatalog.ID_REQUEST_ICONS, 2),
            Triple("报毒", OblatumHelpCatalog.ID_INSTALL_PERMISSION, 2),
            Triple("存储权限", OblatumHelpCatalog.ID_PRIVACY_PERMISSIONS, 3),
            Triple("安装 权限", OblatumHelpCatalog.ID_INSTALL_PERMISSION, 2),
            Triple("未知来源", OblatumHelpCatalog.ID_INSTALL_PERMISSION, 2),
            Triple("预览壁纸", OblatumHelpCatalog.ID_APPEARANCE_PREVIEW_WALLPAPER, 2),
            Triple("纯黑", OblatumHelpCatalog.ID_APPEARANCE_PREVIEW_WALLPAPER, 2),
            Triple("糯米纸艺", OblatumHelpCatalog.ID_APPEARANCE_PREVIEW_WALLPAPER, 2),
        )

        for ((label, sections) in listOf("full" to fullSections, "store" to storeSections)) {
            for ((query, expectedId, maxHits) in benchmark) {
                val hits = filterHelpSections(sections, query).flatMap { it.items }.map { it.id }
                assertTrue(
                    "[$label] query='$query' expected '$expectedId', got $hits",
                    expectedId in hits,
                )
                assertTrue(
                    "[$label] query='$query' matched too many items (${hits.size} > $maxHits): $hits",
                    hits.size <= maxHits,
                )
            }
        }

        // Full channel hits HyperChanger/GIP; store channel strips them from both body and keywords.
        val fullHcHits = filterHelpSections(fullSections, "HyperChanger").flatMap { it.items }.map { it.id }
        assertTrue(OblatumHelpCatalog.ID_OEM_REFRESH in fullHcHits)
        for (forbidden in listOf("HyperChanger", "全局图标包", "xposed", "root", "PY小店", "Google Play")) {
            val storeHits = filterHelpSections(storeSections, forbidden)
            assertTrue(
                "store catalog must have zero hits for '$forbidden', got $storeHits",
                storeHits.isEmpty(),
            )
        }
    }

    private fun loadZhCnSectionsFromXml(includeStoreOverlay: Boolean): List<HelpSection> {
        val mainFile = resolveAppFile("src/main/res/values-zh-rCN/help_strings.xml")
        val map = parseStringXml(mainFile).toMutableMap()
        if (includeStoreOverlay) {
            val storeFile = resolveAppFile("src/store/res/values-zh-rCN/help_strings.xml")
            map.putAll(parseStringXml(storeFile))
        }
        val byName: (String) -> String = { key ->
            val value = map[key]
            assertNotNull("Missing string key '$key' in help_strings.xml", value)
            value!!
        }
        return OblatumHelpCatalog.schema.map { section ->
            HelpSection(
                id = section.id,
                title = byName("oblatum_faq_section_${section.id}"),
                items = section.items.map { spec ->
                    val rawAnswer = byName("oblatum_faq_${spec.id}_a")
                    dev.jahir.blueprint.data.models.HelpItem(
                        id = spec.id,
                        question = byName("oblatum_faq_${spec.id}_q"),
                        answer = if (spec.formatWithEmail) {
                            String.format(rawAnswer, "oblatum@qq.com")
                        } else {
                            rawAnswer
                        },
                        keywords = byName("oblatum_faq_${spec.id}_kw"),
                    )
                },
            )
        }
    }

    private fun resolveAppFile(relativeToApp: String): File {
        val candidates = listOf(
            File(relativeToApp),
            File("app", relativeToApp),
            File("code/app", relativeToApp),
        )
        return candidates.firstOrNull { it.isFile }
            ?: error("Could not locate $relativeToApp from ${File(".").absolutePath}")
    }

    private fun parseStringXml(file: File): Map<String, String> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.getElementsByTagName("string")
        val result = LinkedHashMap<String, String>()
        for (i in 0 until nodes.length) {
            val node = nodes.item(i)
            val name = node.attributes.getNamedItem("name")?.nodeValue ?: continue
            result[name] = node.textContent.replace("\\n", "\n")
        }
        return result
    }
}
