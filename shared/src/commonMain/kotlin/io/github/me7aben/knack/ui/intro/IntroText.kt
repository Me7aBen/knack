package io.github.me7aben.knack.ui.intro

import io.github.me7aben.knack.model.IntroModels
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.intro_caption
import io.github.me7aben.knack.resources.intro_model_mosquito
import io.github.me7aben.knack.resources.intro_model_multimeter
import io.github.me7aben.knack.resources.intro_title_mosquito
import io.github.me7aben.knack.resources.intro_title_multimeter
import org.jetbrains.compose.resources.StringResource

/** The app's own words for the bundled models: the intro's title and the model's name in the editor. */
internal object IntroText {
    /** The title of an intro of [model]. */
    fun title(model: String): StringResource =
        when (model) {
            IntroModels.MULTIMETER -> Res.string.intro_title_multimeter
            IntroModels.MOSQUITO -> Res.string.intro_title_mosquito
            else -> Res.string.intro_caption
        }

    /** The name of [model] in a list of models. */
    fun modelName(model: String): StringResource? =
        when (model) {
            IntroModels.MULTIMETER -> Res.string.intro_model_multimeter
            IntroModels.MOSQUITO -> Res.string.intro_model_mosquito
            else -> null
        }
}
