@file:Suppress("unused")

object Libs {
    // Kotlin
    const val kotlin = "org.jetbrains.kotlin:kotlin-stdlib-jdk7:${Versions.kotlin}"

    // Blueprint
    const val blueprint = "com.github.Oblatum:Blueprint"

    // Oblatum UI. Keep the dashboard library independent of Compose.
    const val miuix = "top.yukonga.miuix.kmp:miuix-ui:${Versions.miuix}"
    const val miuixPreference = "top.yukonga.miuix.kmp:miuix-preference:${Versions.miuix}"
    const val miuixBlur = "top.yukonga.miuix.kmp:miuix-blur:${Versions.miuix}"
    const val miuixGlass = "top.yukonga.miuix.kmp:miuix-glass:${Versions.miuix}"
    const val miuixIcons = "top.yukonga.miuix.kmp:miuix-icons-symbol:${Versions.miuix}"

    // OneSignal
    const val oneSignal = "com.onesignal:OneSignal:${Versions.oneSignal}"
}
