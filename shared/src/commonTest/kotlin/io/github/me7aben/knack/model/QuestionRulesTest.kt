package io.github.me7aben.knack.model

import io.github.me7aben.knack.Fixtures
import io.github.me7aben.knack.QuestionFixtures
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** The validator's rules for the question steps: swipe cards, lines to match and a question to answer. */
class QuestionRulesTest {
    private fun codes(step: Step) = ProcedureValidator.validate(Fixtures.procedure(listOf(step))).map { it.code }

    @Test
    fun theQuestionFixturesAreValid() {
        assertEquals(emptyList(), ProcedureValidator.validate(Fixtures.procedure(QuestionFixtures.all)))
    }

    @Test
    fun aSwipeNeedsExactlyTwoPiles() {
        val swipe = QuestionFixtures.swipe
        val three = swipe.copy(targets = swipe.targets + Fixtures.choice("maybe"))
        assertEquals(listOf(ValidationCode.SceneTargetCount), codes(three))
        val error = ProcedureValidator.validate(Fixtures.procedure(listOf(three))).single()
        assertEquals(listOf("swipe", "2", "3"), error.args)
    }

    @Test
    fun aSwipeNeedsThreeToEightCards() {
        val swipe = QuestionFixtures.swipe
        val two = swipe.copy(pieces = swipe.pieces.take(2), placement = swipe.placement - "bare-wire")
        assertEquals(listOf(ValidationCode.ScenePieceCount), codes(two))
        val cards = (1..9).map { Fixtures.choice("c$it") }
        val nine = swipe.copy(pieces = cards, placement = cards.associate { it.id to "safe" })
        assertEquals(listOf(ValidationCode.ScenePieceCount), codes(nine))
    }

    @Test
    fun aSwipeCardOnAnUnknownPileIsReported() {
        val swipe = QuestionFixtures.swipe
        assertEquals(
            listOf(ValidationCode.UnknownTargetIds),
            codes(swipe.copy(placement = swipe.placement + ("power-off" to "elsewhere"))),
        )
    }

    @Test
    fun aMatchIsOneToOne() {
        val match = QuestionFixtures.match
        val shared = match.copy(placement = match.placement + ("tester" to "seat-plug"))
        assertEquals(listOf(ValidationCode.MatchNotOneToOne), codes(shared))
        val extra = match.copy(targets = match.targets + Fixtures.choice("spare"))
        assertEquals(listOf(ValidationCode.MatchNotOneToOne), codes(extra))
    }

    @Test
    fun aMatchNeedsTwoToSixPairs() {
        val one = Fixtures.choice("only")
        val single =
            QuestionFixtures.match.copy(
                pieces = listOf(one),
                targets = listOf(Fixtures.choice("its")),
                placement = mapOf("only" to "its"),
            )
        assertEquals(listOf(ValidationCode.ScenePieceCount), codes(single))
    }

    @Test
    fun aQuestionNeedsThreeOrFourAnswers() {
        val choose = QuestionFixtures.choose
        assertEquals(listOf(ValidationCode.OptionCount), codes(choose.copy(options = choose.options.take(2))))
        val five = choose.options + listOf(Fixtures.choice("d"), Fixtures.choice("e"))
        assertEquals(listOf(ValidationCode.OptionCount), codes(choose.copy(options = five)))
    }

    @Test
    fun aQuestionNeedsAKnownRightAnswerAndAWrongOne() {
        val choose = QuestionFixtures.choose
        assertEquals(listOf(ValidationCode.NoCorrectOption), codes(choose.copy(correctOptionIds = emptySet())))
        assertEquals(listOf(ValidationCode.UnknownOptionIds), codes(choose.copy(correctOptionIds = setOf("nope"))))
        val all = choose.options.mapTo(mutableSetOf()) { it.id }
        assertEquals(listOf(ValidationCode.NoWrongOption), codes(choose.copy(correctOptionIds = all)))
    }

    @Test
    fun aChooseStepReadsFromJson() {
        val json =
            """
            {"schemaVersion":1,"id":"k","title":{"en":"K"},"summary":{"en":"S"},"steps":[
              {"type":"choose","id":"q","instruction":{"en":"Which?"},
               "options":[{"id":"a","label":{"en":"A"}},{"id":"b","label":{"en":"B"},"explain":{"en":"No"}},
                          {"id":"c","label":{"en":"C"}}],
               "correctOptionIds":["a"]}]}
            """.trimIndent()
        val loaded = PackageLoader.load(json, emptySet())
        val step = assertIs<LoadResult.Loaded>(loaded).procedure.steps.single()
        assertEquals(setOf("a"), assertIs<Step.Choose>(step).correctOptionIds)
    }
}
