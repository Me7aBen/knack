package io.github.me7aben.knack.ui.system

import androidx.compose.runtime.Composable
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.buddy_streak_done
import io.github.me7aben.knack.resources.buddy_streak_keep
import io.github.me7aben.knack.resources.catalog_critical
import io.github.me7aben.knack.resources.catalog_steps
import io.github.me7aben.knack.resources.catalog_streak
import io.github.me7aben.knack.resources.catalog_streak_short
import io.github.me7aben.knack.resources.count_buddy_streak_done
import io.github.me7aben.knack.resources.count_buddy_streak_keep
import io.github.me7aben.knack.resources.count_catalog_critical
import io.github.me7aben.knack.resources.count_catalog_steps
import io.github.me7aben.knack.resources.count_catalog_streak
import io.github.me7aben.knack.resources.count_catalog_streak_short
import io.github.me7aben.knack.resources.count_editor_problems
import io.github.me7aben.knack.resources.count_editor_ready
import io.github.me7aben.knack.resources.count_progress_streak
import io.github.me7aben.knack.resources.editor_problems
import io.github.me7aben.knack.resources.editor_ready
import io.github.me7aben.knack.resources.progress_streak
import org.jetbrains.compose.resources.PluralStringResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/** The plain string each plural has for Quechua. */
private val QuechuaCounts: Map<PluralStringResource, StringResource> =
    mapOf(
        Res.plurals.buddy_streak_done to Res.string.count_buddy_streak_done,
        Res.plurals.buddy_streak_keep to Res.string.count_buddy_streak_keep,
        Res.plurals.catalog_critical to Res.string.count_catalog_critical,
        Res.plurals.catalog_steps to Res.string.count_catalog_steps,
        Res.plurals.catalog_streak to Res.string.count_catalog_streak,
        Res.plurals.catalog_streak_short to Res.string.count_catalog_streak_short,
        Res.plurals.editor_problems to Res.string.count_editor_problems,
        Res.plurals.editor_ready to Res.string.count_editor_ready,
        Res.plurals.progress_streak to Res.string.count_progress_streak,
    )

/**
 * A count in words, as [pluralStringResource] gives it. Compose has no plural rules for Quechua and
 * fails on a plural there; Quechua does not mark the plural after a number anyway, so in Quechua the
 * count comes from a plain string with the same arguments.
 */
@Composable
internal fun countString(
    resource: PluralStringResource,
    quantity: Int,
    vararg args: Any,
): String {
    val plain = QuechuaCounts[resource]
    return if (plain != null && languageOf(currentAppLocale()) == AppLanguage.Quechua.tag) {
        stringResource(plain, *args)
    } else {
        pluralStringResource(resource, quantity, *args)
    }
}
