package com.oblatum.iconpack.variants

import dev.jahir.blueprint.data.models.IconSystem
import dev.jahir.blueprint.data.models.IconVariant
import org.junit.Assert.*
import org.junit.Test

class IconRecommendationTest {
    private val browser = IconVariant("browser_slot", "pkg/pkg.Browser", "browser", "miui_browser")
    private val clock = IconVariant("clock_slot", "pkg/pkg.Clock", "clock", "miui_clock")
    private val systems = listOf(
        IconSystem("standard", "Default", "", emptyList(), emptyList(), emptyList()),
        IconSystem("miui", "Xiaomi", "", listOf("xiaomi", "redmi", "poco"), emptyList(), listOf(clock, browser)),
        IconSystem("smartisan", "Smartisan", "", listOf("smartisan"), emptyList(),
            listOf(browser.copy(variant = "smartisan_browser"))),
        IconSystem("sony", "Sony", "", listOf("sony"), emptyList(), emptyList())
    )

    @Test fun exactBrandTakesPriorityOverManufacturer() {
        for (brand in listOf("Xiaomi", "REDMI", " POCO ")) {
            assertEquals("miui", systems.recommended("unknown", brand)?.key)
            assertEquals("miui", systems.recommended(brand, "unknown")?.key)
        }
        assertEquals("sony", systems.recommended("Xiaomi", "Sony")?.key)
        assertNull(systems.recommended("unknown", "XiaomiClone"))
    }

    @Test fun completeSelectionUsesActualPathsIncludingFallbacks() {
        val active = mutableMapOf("clock_slot" to "clock", "browser_slot" to "browser")
        fun current() = systems.detectProfile { active[it] ?: it }
        assertEquals("standard", current())
        active["clock_slot"] = "miui_clock"
        active["browser_slot"] = "miui_browser"
        assertEquals("miui", current())
        active["browser_slot"] = "smartisan_browser"
        assertThrows(NoSuchElementException::class.java) { current() }
        active["clock_slot"] = "clock"
        assertEquals("smartisan", current())
        assertEquals("standard", systems.last().profile)
        assertTrue(systems.last().automatic)
        assertFalse(systems.first().automatic)
    }

    @Test fun activeLabelDoesNotRepeatTheSameBrandTwice() {
        val item = systems.first().copy(title = "Nokia", subtitle = "Nokia")
        assertEquals("Nokia", item.label)
        assertEquals("诺基亚 Nokia", item.copy(title = "诺基亚").label)
    }

    @Test fun aLegacyPartialChoiceNeverSilentlyEnablesTheWholePack() {
        assertNull(legacyChoice(setOf("ob_slot_miui_clock")))
        assertNull(legacyChoice(setOf("ob_slot_miui_browser")))
        assertEquals("miui", legacyChoice(setOf("ob_slot_miui_clock", "ob_slot_miui_browser")))
    }

    @Test fun sharedSemanticSlotsAndTierTwoAliasesDetectEverySelectableProfile() {
        val miuiMusic = IconVariant("ob_slot_music", "com.miui.player/com.miui.player.Main", "music", "miui_music", "music")
        val oppoMusic = IconVariant("ob_slot_music", "com.oppo.music/com.oppo.music.Main", "music", "oppo_music", "music")
        val oneplusMusic = IconVariant("ob_slot_music", "net.oneplus.music/net.oneplus.music.Main", "music", "oneplus_music", "music")

        val notesMiuiAsMiui = IconVariant("ob_slot_notes_miui", "com.miui.notes/com.miui.notes.Main", "miui_note", "miui_note", "notes")
        val notesOppoAsMiui = IconVariant("ob_slot_notes_oppo", "com.coloros.note/com.coloros.note.Main", "oppo_notes", "miui_note", "notes")
        val notesMiuiAsOppo = notesMiuiAsMiui.copy(variant = "oppo_notes")
        val notesOppoAsOppo = notesOppoAsMiui.copy(variant = "oppo_notes")
        val notesMiuiAsOnePlus = notesMiuiAsMiui.copy(variant = "oneplus_note")
        val notesOppoAsOnePlus = notesOppoAsMiui.copy(variant = "oneplus_note")
        val notesMiuiAsSmartisan = notesMiuiAsMiui.copy(variant = "smartisan_notes")
        val notesOppoAsSmartisan = notesOppoAsMiui.copy(variant = "smartisan_notes")
        val notesMiuiAsVivo = notesMiuiAsMiui.copy(variant = "vivo_notes")
        val notesOppoAsVivo = notesOppoAsMiui.copy(variant = "vivo_notes")

        val universal = listOf(
            IconSystem("standard", "Default", "Android", emptyList(), emptyList(), emptyList()),
            IconSystem(
                "miui", "Xiaomi", "HyperOS", listOf("xiaomi"), emptyList(),
                listOf(miuiMusic, oppoMusic.copy(variant = "miui_music"), notesMiuiAsMiui, notesOppoAsMiui)
            ),
            IconSystem(
                "coloros", "OPPO", "ColorOS", listOf("oppo", "realme"), emptyList(),
                listOf(miuiMusic.copy(variant = "oppo_music"), oppoMusic, notesMiuiAsOppo, notesOppoAsOppo)
            ),
            IconSystem(
                "oneplus", "OnePlus", "OxygenOS", listOf("oneplus"), emptyList(),
                listOf(oneplusMusic, miuiMusic.copy(variant = "oneplus_music"), notesMiuiAsOnePlus, notesOppoAsOnePlus)
            ),
            IconSystem(
                "smartisan", "Smartisan", "Smartisan OS", listOf("smartisan"), emptyList(),
                listOf(notesMiuiAsSmartisan, notesOppoAsSmartisan)
            ),
            IconSystem(
                "vivo", "vivo", "OriginOS", listOf("vivo", "iqoo"), emptyList(),
                listOf(miuiMusic.copy(variant = "vivo_music"), oppoMusic.copy(variant = "vivo_music"), notesMiuiAsVivo, notesOppoAsVivo)
            ),
        )

        val active = mutableMapOf(
            "ob_slot_music" to "music",
            "ob_slot_notes_miui" to "miui_note",
            "ob_slot_notes_oppo" to "oppo_notes",
        )
        fun current() = universal.detectProfile { active[it] ?: it }

        assertEquals("standard", current())

        active["ob_slot_music"] = "miui_music"
        active["ob_slot_notes_miui"] = "miui_note"
        active["ob_slot_notes_oppo"] = "miui_note"
        assertEquals("miui", current())

        active["ob_slot_music"] = "oppo_music"
        active["ob_slot_notes_miui"] = "oppo_notes"
        active["ob_slot_notes_oppo"] = "oppo_notes"
        assertEquals("coloros", current())

        active["ob_slot_music"] = "oneplus_music"
        active["ob_slot_notes_miui"] = "oneplus_note"
        active["ob_slot_notes_oppo"] = "oneplus_note"
        assertEquals("oneplus", current())

        active["ob_slot_music"] = "music"
        active["ob_slot_notes_miui"] = "smartisan_notes"
        active["ob_slot_notes_oppo"] = "smartisan_notes"
        assertEquals("smartisan", current())

        active["ob_slot_music"] = "vivo_music"
        active["ob_slot_notes_miui"] = "vivo_notes"
        active["ob_slot_notes_oppo"] = "vivo_notes"
        assertEquals("vivo", current())

        assertEquals("coloros", universal.recommended("Realme", "realme")?.key)
        assertEquals("oneplus", universal.recommended("OnePlus", "OnePlus")?.key)
        assertEquals("vivo", universal.recommended("vivo", "vivo")?.key)
        assertEquals("vivo", universal.recommended("vivo", "iQOO")?.key)
    }
}
