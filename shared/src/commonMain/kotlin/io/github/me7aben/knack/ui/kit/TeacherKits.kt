package io.github.me7aben.knack.ui.kit

import io.github.me7aben.knack.history.SavedKit
import io.github.me7aben.knack.model.LoadResult
import io.github.me7aben.knack.model.PackageLoader
import io.github.me7aben.knack.ui.catalog.KitArt

/** Where kits from a teacher live among the [BundledKit] folders; nothing is read from it. */
private const val TEACHER_FOLDER = "teacher"

/** This saved kit, ready to practice: drawn as a toolbox, with no step art of its own. */
internal fun SavedKit.toKitState(): KitState {
    val kit = BundledKit(folder = "$TEACHER_FOLDER/$procedureId", art = KitArt.Toolbox)
    return when (val result = PackageLoader.load(procedureJson, files = emptySet())) {
        is LoadResult.Loaded -> KitState.Ready(kit, result.procedure)
        is LoadResult.Invalid -> KitState.Broken(kit, result.errors)
    }
}

/** True for a kit downloaded from a teacher, false for one bundled with the app. */
val KitState.isFromTeacher: Boolean get() = kit.folder.startsWith("$TEACHER_FOLDER/")
