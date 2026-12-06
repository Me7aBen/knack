package io.github.me7aben.knack.ui.catalog

import androidx.compose.runtime.Composable
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.catalog_from_teacher
import io.github.me7aben.knack.resources.catalog_section_peru
import io.github.me7aben.knack.resources.catalog_section_skills
import org.jetbrains.compose.resources.stringResource

/** One shelf of the catalog: its title, a test tag and its kits, in the order given. */
internal class KitSection(
    val title: String,
    val tag: String,
    val kits: List<KitCard>,
)

/**
 * The kits on their shelves: everyday safety in Peru first, then technical skills, then the kits a
 * teacher shared. Empty shelves are left out.
 */
@Composable
internal fun kitSections(kits: List<KitCard>): List<KitSection> {
    val (teacher, bundled) = kits.partition { it.fromTeacher }
    return listOf(
        KitSection(
            stringResource(Res.string.catalog_section_peru),
            "section-peru",
            bundled.filter { it.category == KitCategory.Peru },
        ),
        KitSection(
            stringResource(Res.string.catalog_section_skills),
            "section-skills",
            bundled.filter { it.category == KitCategory.Skills },
        ),
        KitSection(stringResource(Res.string.catalog_from_teacher), "section-teacher", teacher),
    ).filter { it.kits.isNotEmpty() }
}
