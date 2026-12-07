package io.github.me7aben.knack.ui.editor

import androidx.compose.runtime.Composable
import io.github.me7aben.knack.model.ValidationCode
import io.github.me7aben.knack.model.ValidationError
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.validation_duplicate_hotspot_ids
import io.github.me7aben.knack.resources.validation_duplicate_point_ids
import io.github.me7aben.knack.resources.validation_duplicate_step_ids
import io.github.me7aben.knack.resources.validation_empty_checklist
import io.github.me7aben.knack.resources.validation_empty_intro_text
import io.github.me7aben.knack.resources.validation_empty_point_text
import io.github.me7aben.knack.resources.validation_explore_point_count
import io.github.me7aben.knack.resources.validation_fill_not_positive
import io.github.me7aben.knack.resources.validation_image_outside_folder
import io.github.me7aben.knack.resources.validation_intro_hotspot_count
import io.github.me7aben.knack.resources.validation_match_not_one_to_one
import io.github.me7aben.knack.resources.validation_min_not_below_max
import io.github.me7aben.knack.resources.validation_missing_image
import io.github.me7aben.knack.resources.validation_negative_tolerance
import io.github.me7aben.knack.resources.validation_no_correct_option
import io.github.me7aben.knack.resources.validation_no_correct_zone
import io.github.me7aben.knack.resources.validation_no_steps
import io.github.me7aben.knack.resources.validation_no_wrong_option
import io.github.me7aben.knack.resources.validation_option_count
import io.github.me7aben.knack.resources.validation_order_not_permutation
import io.github.me7aben.knack.resources.validation_point_outside_drawing
import io.github.me7aben.knack.resources.validation_scene_item_count
import io.github.me7aben.knack.resources.validation_scene_piece_count
import io.github.me7aben.knack.resources.validation_scene_target_count
import io.github.me7aben.knack.resources.validation_target_out_of_range
import io.github.me7aben.knack.resources.validation_unknown_hotspot_ids
import io.github.me7aben.knack.resources.validation_unknown_intro_model
import io.github.me7aben.knack.resources.validation_unknown_option_ids
import io.github.me7aben.knack.resources.validation_unknown_piece_ids
import io.github.me7aben.knack.resources.validation_unknown_scene
import io.github.me7aben.knack.resources.validation_unknown_target_ids
import io.github.me7aben.knack.resources.validation_unknown_zone_ids
import io.github.me7aben.knack.resources.validation_unplaced_pieces
import io.github.me7aben.knack.resources.validation_unreadable_file
import io.github.me7aben.knack.resources.validation_unsupported_schema
import io.github.me7aben.knack.resources.validation_window_outside_gauge
import io.github.me7aben.knack.resources.validation_window_start_not_below_end
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The text of [code] in the app's language; null for [ValidationCode.Other], which only has its message. */
fun validationText(code: ValidationCode): StringResource? = Texts[code]

private val Texts: Map<ValidationCode, StringResource> =
    mapOf(
        ValidationCode.UnsupportedSchema to Res.string.validation_unsupported_schema,
        ValidationCode.NoSteps to Res.string.validation_no_steps,
        ValidationCode.DuplicateStepIds to Res.string.validation_duplicate_step_ids,
        ValidationCode.OrderNotPermutation to Res.string.validation_order_not_permutation,
        ValidationCode.UnknownScene to Res.string.validation_unknown_scene,
        ValidationCode.SceneItemCount to Res.string.validation_scene_item_count,
        ValidationCode.NoCorrectZone to Res.string.validation_no_correct_zone,
        ValidationCode.UnknownZoneIds to Res.string.validation_unknown_zone_ids,
        ValidationCode.UnplacedPieces to Res.string.validation_unplaced_pieces,
        ValidationCode.UnknownPieceIds to Res.string.validation_unknown_piece_ids,
        ValidationCode.UnknownTargetIds to Res.string.validation_unknown_target_ids,
        ValidationCode.MinNotBelowMax to Res.string.validation_min_not_below_max,
        ValidationCode.TargetOutOfRange to Res.string.validation_target_out_of_range,
        ValidationCode.NegativeTolerance to Res.string.validation_negative_tolerance,
        ValidationCode.FillNotPositive to Res.string.validation_fill_not_positive,
        ValidationCode.WindowOutsideGauge to Res.string.validation_window_outside_gauge,
        ValidationCode.WindowStartNotBelowEnd to Res.string.validation_window_start_not_below_end,
        ValidationCode.EmptyChecklist to Res.string.validation_empty_checklist,
        ValidationCode.SceneTargetCount to Res.string.validation_scene_target_count,
        ValidationCode.ScenePieceCount to Res.string.validation_scene_piece_count,
        ValidationCode.MatchNotOneToOne to Res.string.validation_match_not_one_to_one,
        ValidationCode.OptionCount to Res.string.validation_option_count,
        ValidationCode.NoCorrectOption to Res.string.validation_no_correct_option,
        ValidationCode.UnknownOptionIds to Res.string.validation_unknown_option_ids,
        ValidationCode.NoWrongOption to Res.string.validation_no_wrong_option,
        ValidationCode.ExplorePointCount to Res.string.validation_explore_point_count,
        ValidationCode.DuplicatePointIds to Res.string.validation_duplicate_point_ids,
        ValidationCode.PointOutsideDrawing to Res.string.validation_point_outside_drawing,
        ValidationCode.EmptyPointText to Res.string.validation_empty_point_text,
        ValidationCode.UnknownIntroModel to Res.string.validation_unknown_intro_model,
        ValidationCode.UnknownHotspotIds to Res.string.validation_unknown_hotspot_ids,
        ValidationCode.DuplicateHotspotIds to Res.string.validation_duplicate_hotspot_ids,
        ValidationCode.IntroHotspotCount to Res.string.validation_intro_hotspot_count,
        ValidationCode.EmptyIntroText to Res.string.validation_empty_intro_text,
        ValidationCode.UnreadableFile to Res.string.validation_unreadable_file,
        ValidationCode.ImageOutsideFolder to Res.string.validation_image_outside_folder,
        ValidationCode.MissingImage to Res.string.validation_missing_image,
    )

/** This problem worded in the app's language (English or Spanish), from its code and arguments. */
@Composable
internal fun ValidationError.localized(): String =
    validationText(code)?.let { stringResource(it, *args.toTypedArray()) } ?: message
