package com.oblatum.iconpack.variants

import dev.jahir.blueprint.data.models.IconSystem

internal const val DEFAULT_SYSTEM = "standard"

/** A static-only system needs no installation when the default aliases are active. */
internal val IconSystem.profile: String get() = if (icons.isEmpty()) DEFAULT_SYSTEM else key
internal val IconSystem.automatic: Boolean get() = icons.isEmpty() && key != DEFAULT_SYSTEM
internal val IconSystem.label: String get() = listOf(title, subtitle).distinct().joinToString(" ")

internal fun List<IconSystem>.recommended(manufacturer: String, brand: String): IconSystem? =
    listOf(brand, manufacturer).firstNotNullOfOrNull { value ->
        find { value.trim().lowercase() in it.brands }
    }

/** Migrate the original two independent switches only when the entire pair was chosen. */
internal fun legacyChoice(aliases: Set<String>): String? = when (aliases) {
    setOf("ob_slot_miui_clock", "ob_slot_miui_browser") -> "miui"
    else -> null
}

/** Resolve resources, not saved options. An unrecognized mix must never count as success. */
internal fun List<IconSystem>.detectProfile(path: (String) -> String): String {
    val defaults = flatMap { it.icons }.associate { it.alias to it.standard }
    require(defaults.isNotEmpty())
    val actual = defaults.keys.associateWith(path)
    return single { system ->
        if (system.automatic) return@single false
        val selected = system.icons.associate { it.alias to it.variant }
        defaults.all { (alias, standard) -> actual[alias] == path(selected[alias] ?: standard) }
    }.key
}
