package io.github.me7aben.knack.ui.system

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.first_account
import io.github.me7aben.knack.resources.first_body
import io.github.me7aben.knack.resources.first_live
import io.github.me7aben.knack.resources.first_offline
import io.github.me7aben.knack.resources.first_start
import io.github.me7aben.knack.resources.first_title
import io.github.me7aben.knack.ui.buddy.BenchBuddy
import io.github.me7aben.knack.ui.buddy.BuddyState
import io.github.me7aben.knack.ui.buddy.Mood
import io.github.me7aben.knack.ui.theme.Bench
import io.github.me7aben.knack.ui.theme.BenchPanel
import io.github.me7aben.knack.ui.theme.BrassButton
import io.github.me7aben.knack.ui.theme.CuttingMat
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.drawCheck
import org.jetbrains.compose.resources.stringResource

/** The first screen after installing: what Knack is, that it needs nothing, and Start. */
@Composable
fun FirstRunScreen(
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bench = KnackTheme.bench
    CuttingMat(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .safeContentPadding()
                .padding(horizontal = Bench.Gutter),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // The pitch scrolls on its own above the button, so long text or large fonts never run under Start.
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = Bench.Gutter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                BenchBuddy(BuddyState(Mood.Celebrating), Modifier.size(HeroBuddy), belly = null)
                Text(
                    stringResource(Res.string.first_title),
                    style = KnackTheme.type.hero,
                    color = bench.title,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 10.dp),
                )
                Text(
                    stringResource(Res.string.first_body),
                    style = KnackTheme.type.body,
                    color = bench.help,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp).widthIn(max = 420.dp),
                )
                BenchPanel(Modifier.padding(top = 26.dp).widthIn(max = 420.dp).fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (line in Promises) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Canvas(Modifier.padding(top = 3.dp).size(14.dp)) { drawCheck(bench.title) }
                                Text(stringResource(line), style = KnackTheme.type.caption, color = bench.title)
                            }
                        }
                    }
                }
            }
            BrassButton(
                stringResource(Res.string.first_start),
                onStart,
                Modifier
                    .padding(bottom = Bench.ButtonBottom)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .testTag("first-start"),
            )
        }
    }
}

private val HeroBuddy = 220.dp

/** The three lines under the buddy: works without internet, no account, joins the teacher's live class. */
private val Promises = listOf(Res.string.first_offline, Res.string.first_account, Res.string.first_live)
