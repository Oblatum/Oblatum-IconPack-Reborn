package com.oblatum.iconpack.ui.help

import android.content.Context
import androidx.annotation.StringRes
import com.oblatum.iconpack.R
import dev.jahir.blueprint.R as BlueprintR
import dev.jahir.blueprint.data.models.ExtraChannelItem
import dev.jahir.blueprint.data.models.ExtraChannelSection
import dev.jahir.blueprint.data.models.HelpAction
import dev.jahir.blueprint.data.models.HelpActionType
import dev.jahir.blueprint.data.models.HelpItem
import dev.jahir.blueprint.data.models.HelpSection
import dev.jahir.blueprint.ui.activities.HelpActivity

internal object OblatumHelpCatalog {

    const val SECTION_INSTALL = "install"
    const val SECTION_SYSTEM = "system"
    const val SECTION_DISPLAY = "display"
    const val SECTION_PRIVACY = "privacy"

    const val ID_APPLY_PACK = "apply_pack"
    const val ID_KEEP_INSTALLED = "keep_installed"
    const val ID_SINGLE_ICON_EDIT = "single_icon_edit"
    const val ID_SYSTEM_ICONS_SCOPE = "system_icons_scope"
    const val ID_OEM_REFRESH = "oem_refresh"
    const val ID_ICON_NOT_APPLIED = "icon_not_applied"
    const val ID_MASK_CROP_BLUR = "mask_crop_blur"
    const val ID_DYNAMIC_ICONS = "dynamic_icons"
    const val ID_REQUEST_ICONS = "request_icons"
    const val ID_INSTALL_PERMISSION = "install_permission"
    const val ID_PRIVACY_PERMISSIONS = "privacy_permissions"
    const val ID_APPEARANCE_PREVIEW_WALLPAPER = "appearance_preview_wallpaper"

    internal data class ItemSpec(
        val id: String,
        @StringRes val questionRes: Int,
        @StringRes val answerRes: Int,
        @StringRes val keywordsRes: Int,
        val formatWithEmail: Boolean = false,
        val actionType: HelpActionType? = null,
        @StringRes val actionLabelRes: Int = 0,
    )

    internal data class SectionSpec(
        val id: String,
        @StringRes val titleRes: Int,
        val items: List<ItemSpec>,
    )

    internal val schema: List<SectionSpec> = listOf(
        SectionSpec(
            id = SECTION_INSTALL,
            titleRes = R.string.oblatum_faq_section_install,
            items = listOf(
                ItemSpec(
                    id = ID_APPLY_PACK,
                    questionRes = R.string.oblatum_faq_apply_pack_q,
                    answerRes = R.string.oblatum_faq_apply_pack_a,
                    keywordsRes = R.string.oblatum_faq_apply_pack_kw,
                    actionType = HelpActionType.OPEN_TAB_APPLY,
                    actionLabelRes = R.string.oblatum_faq_action_open_apply,
                ),
                ItemSpec(
                    id = ID_KEEP_INSTALLED,
                    questionRes = R.string.oblatum_faq_keep_installed_q,
                    answerRes = R.string.oblatum_faq_keep_installed_a,
                    keywordsRes = R.string.oblatum_faq_keep_installed_kw,
                ),
                ItemSpec(
                    id = ID_SINGLE_ICON_EDIT,
                    questionRes = R.string.oblatum_faq_single_icon_edit_q,
                    answerRes = R.string.oblatum_faq_single_icon_edit_a,
                    keywordsRes = R.string.oblatum_faq_single_icon_edit_kw,
                ),
            ),
        ),
        SectionSpec(
            id = SECTION_SYSTEM,
            titleRes = R.string.oblatum_faq_section_system,
            items = listOf(
                ItemSpec(
                    id = ID_SYSTEM_ICONS_SCOPE,
                    questionRes = R.string.oblatum_faq_system_icons_scope_q,
                    answerRes = R.string.oblatum_faq_system_icons_scope_a,
                    keywordsRes = R.string.oblatum_faq_system_icons_scope_kw,
                ),
                ItemSpec(
                    id = ID_OEM_REFRESH,
                    questionRes = R.string.oblatum_faq_oem_refresh_q,
                    answerRes = R.string.oblatum_faq_oem_refresh_a,
                    keywordsRes = R.string.oblatum_faq_oem_refresh_kw,
                    actionType = HelpActionType.OPEN_SYSTEM_STYLES,
                    actionLabelRes = R.string.oblatum_faq_action_open_system_styles,
                ),
            ),
        ),
        SectionSpec(
            id = SECTION_DISPLAY,
            titleRes = R.string.oblatum_faq_section_display,
            items = listOf(
                ItemSpec(
                    id = ID_ICON_NOT_APPLIED,
                    questionRes = R.string.oblatum_faq_icon_not_applied_q,
                    answerRes = R.string.oblatum_faq_icon_not_applied_a,
                    keywordsRes = R.string.oblatum_faq_icon_not_applied_kw,
                ),
                ItemSpec(
                    id = ID_MASK_CROP_BLUR,
                    questionRes = R.string.oblatum_faq_mask_crop_blur_q,
                    answerRes = R.string.oblatum_faq_mask_crop_blur_a,
                    keywordsRes = R.string.oblatum_faq_mask_crop_blur_kw,
                ),
                ItemSpec(
                    id = ID_DYNAMIC_ICONS,
                    questionRes = R.string.oblatum_faq_dynamic_icons_q,
                    answerRes = R.string.oblatum_faq_dynamic_icons_a,
                    keywordsRes = R.string.oblatum_faq_dynamic_icons_kw,
                ),
                ItemSpec(
                    id = ID_REQUEST_ICONS,
                    questionRes = R.string.oblatum_faq_request_icons_q,
                    answerRes = R.string.oblatum_faq_request_icons_a,
                    keywordsRes = R.string.oblatum_faq_request_icons_kw,
                    formatWithEmail = true,
                    actionType = HelpActionType.OPEN_TAB_REQUEST,
                    actionLabelRes = R.string.oblatum_faq_action_open_request,
                ),
            ),
        ),
        SectionSpec(
            id = SECTION_PRIVACY,
            titleRes = R.string.oblatum_faq_section_privacy,
            items = listOf(
                ItemSpec(
                    id = ID_INSTALL_PERMISSION,
                    questionRes = R.string.oblatum_faq_install_permission_q,
                    answerRes = R.string.oblatum_faq_install_permission_a,
                    keywordsRes = R.string.oblatum_faq_install_permission_kw,
                ),
                ItemSpec(
                    id = ID_PRIVACY_PERMISSIONS,
                    questionRes = R.string.oblatum_faq_privacy_permissions_q,
                    answerRes = R.string.oblatum_faq_privacy_permissions_a,
                    keywordsRes = R.string.oblatum_faq_privacy_permissions_kw,
                    actionType = HelpActionType.OPEN_PRIVACY_POLICY,
                    actionLabelRes = R.string.oblatum_faq_action_open_privacy,
                ),
                ItemSpec(
                    id = ID_APPEARANCE_PREVIEW_WALLPAPER,
                    questionRes = R.string.oblatum_faq_appearance_preview_wallpaper_q,
                    answerRes = R.string.oblatum_faq_appearance_preview_wallpaper_a,
                    keywordsRes = R.string.oblatum_faq_appearance_preview_wallpaper_kw,
                    actionType = HelpActionType.OPEN_SETTINGS,
                    actionLabelRes = R.string.oblatum_faq_action_open_settings,
                ),
            ),
        ),
    )

    fun load(
        context: Context,
        canNavigateTab: Boolean,
        hasPrivacyConsent: Boolean,
    ): List<HelpSection> {
        val email = runCatching { context.getString(BlueprintR.string.email).trim() }.getOrDefault("")
        return buildSections(
            canNavigateTab = canNavigateTab,
            hasPrivacyConsent = hasPrivacyConsent,
            contactEmail = email,
            resolveString = { resId -> context.getString(resId) },
            resolveFormatted = { resId, arg -> context.getString(resId, arg) },
        )
    }

    internal fun buildSections(
        canNavigateTab: Boolean,
        hasPrivacyConsent: Boolean,
        contactEmail: String,
        resolveString: (Int) -> String,
        resolveFormatted: (Int, String) -> String = { resId, arg ->
            String.format(resolveString(resId), arg)
        },
    ): List<HelpSection> = schema.mapNotNull { sectionSpec ->
        val items = sectionSpec.items.mapNotNull { spec ->
            val question = resolveString(spec.questionRes).trim()
            val answer = if (spec.formatWithEmail) {
                resolveFormatted(spec.answerRes, contactEmail).trim()
            } else {
                resolveString(spec.answerRes).trim()
            }
            if (question.isEmpty() || answer.isEmpty()) return@mapNotNull null
            val keywords = resolveString(spec.keywordsRes).trim()
            val action = resolveAction(
                spec = spec,
                canNavigateTab = canNavigateTab,
                hasPrivacyConsent = hasPrivacyConsent,
                resolveString = resolveString,
            )
            HelpItem(
                id = spec.id,
                question = question,
                answer = answer,
                keywords = keywords,
                action = action,
            )
        }
        if (items.isEmpty()) null
        else HelpSection(
            id = sectionSpec.id,
            title = resolveString(sectionSpec.titleRes).trim(),
            items = items,
        )
    }

    internal fun buildSupportSection(
        contactEmail: String,
        emailTitle: String,
        fallbackSectionTitle: String,
        extra: ExtraChannelSection,
    ): ExtraChannelSection {
        val trimmedEmail = contactEmail.trim()
        val items = buildList {
            if (trimmedEmail.isNotEmpty()) {
                add(
                    ExtraChannelItem(
                        id = HelpActivity.HELP_SUPPORT_EMAIL_ID,
                        title = emailTitle.trim(),
                        description = trimmedEmail,
                    ),
                )
            }
            addAll(extra.items)
        }
        val title = extra.sectionTitle.ifBlank { fallbackSectionTitle.trim() }
        return ExtraChannelSection(sectionTitle = title, items = items)
    }

    private fun resolveAction(
        spec: ItemSpec,
        canNavigateTab: Boolean,
        hasPrivacyConsent: Boolean,
        resolveString: (Int) -> String,
    ): HelpAction? {
        val type = spec.actionType ?: return null
        val allowed = when (type) {
            HelpActionType.OPEN_TAB_APPLY,
            HelpActionType.OPEN_TAB_REQUEST -> canNavigateTab
            HelpActionType.OPEN_SYSTEM_STYLES -> hasPrivacyConsent
            HelpActionType.OPEN_SETTINGS,
            HelpActionType.OPEN_PRIVACY_POLICY -> true
        }
        if (!allowed || spec.actionLabelRes == 0) return null
        val label = resolveString(spec.actionLabelRes).trim()
        return if (label.isEmpty()) null else HelpAction(type = type, label = label)
    }
}
