package io.github.me7aben.knack.ui.live

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.me7aben.knack.live.JoinLink
import io.github.me7aben.knack.live.LiveClient
import io.github.me7aben.knack.live.LiveMessage
import io.github.me7aben.knack.live.LiveStatus
import io.github.me7aben.knack.live.MessageType
import io.github.me7aben.knack.live.RoomCode
import io.github.me7aben.knack.live.stringField
import io.github.me7aben.knack.resources.Res
import io.github.me7aben.knack.resources.live_connected
import io.github.me7aben.knack.resources.live_connecting
import io.github.me7aben.knack.resources.live_default_name
import io.github.me7aben.knack.resources.live_hide
import io.github.me7aben.knack.resources.live_hint
import io.github.me7aben.knack.resources.live_host
import io.github.me7aben.knack.resources.live_idle
import io.github.me7aben.knack.resources.live_join
import io.github.me7aben.knack.resources.live_joined
import io.github.me7aben.knack.resources.live_leave
import io.github.me7aben.knack.resources.live_left
import io.github.me7aben.knack.resources.live_link_name
import io.github.me7aben.knack.resources.live_name
import io.github.me7aben.knack.resources.live_ping
import io.github.me7aben.knack.resources.live_ping_from
import io.github.me7aben.knack.resources.live_pong_from
import io.github.me7aben.knack.resources.live_port
import io.github.me7aben.knack.resources.live_retrying
import io.github.me7aben.knack.resources.live_show
import io.github.me7aben.knack.resources.live_ticket
import io.github.me7aben.knack.resources.live_title
import io.github.me7aben.knack.resources.live_wrong_room
import io.github.me7aben.knack.ui.theme.BenchOutlinedButton
import io.github.me7aben.knack.ui.theme.BrassButton
import io.github.me7aben.knack.ui.theme.InkWidth
import io.github.me7aben.knack.ui.theme.KnackTheme
import io.github.me7aben.knack.ui.theme.PaperCard
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.jetbrains.compose.resources.stringResource

private const val RECENT_MESSAGES = 5

/**
 * The student's way into the teacher's live class. Practice never needs it (decision 22). A [link]
 * (from the teacher's QR code) fills it in and joins right away when it carries the learner's name;
 * otherwise only the name is left to write. With [onClose] the form is open from the start and
 * "Hide" closes the whole card: the catalog's join button already asked for it.
 */
@Composable
fun JoinLiveCard(
    client: LiveClient,
    modifier: Modifier = Modifier,
    link: JoinLink? = null,
    onClose: (() -> Unit)? = null,
) {
    val status by client.status.collectAsState()
    var expanded by remember { mutableStateOf(link != null || onClose != null) }
    val form = remember(link) { JoinForm(link) }
    val recent = remember { mutableStateListOf<LiveMessage>() }
    val names = remember { mutableStateMapOf<String, String>() }
    val defaultName = stringResource(Res.string.live_default_name)

    LaunchedEffect(client) {
        client.messages.collect { message ->
            val payload = message.envelope.payload
            when (message.envelope.type) {
                // The welcome only teaches us who was already here; it is not worth a line.
                MessageType.WELCOME -> {
                    payload.members().forEach { (id, name) -> names[id] = name }
                    return@collect
                }
                MessageType.JOINED ->
                    payload.stringField("clientId")?.let { id ->
                        names[id] =
                            payload.stringField("name") ?: id
                    }
            }
            recent.add(0, message)
            while (recent.size > RECENT_MESSAGES) recent.removeAt(recent.lastIndex)
        }
    }
    val nameFocus = rememberFollowLink(client, link)

    val bench = KnackTheme.bench
    PaperCard(modifier) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(Res.string.live_title),
                    style = KnackTheme.type.bodyBold,
                    color = bench.onPaper,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = { if (onClose != null) onClose() else expanded = !expanded },
                    modifier = Modifier.testTag("live-toggle"),
                ) {
                    Text(
                        stringResource(if (expanded) Res.string.live_hide else Res.string.live_show),
                        style = KnackTheme.type.captionBold,
                        color = bench.onPaper,
                    )
                }
            }
            if (expanded) {
                val askName = link != null && link.name == null && status == LiveStatus.Idle
                JoinForm(form, status, nameFocus, askName, onJoin = {
                    client.join(it, form.name.ifBlank { defaultName })
                }, onLeave = client::leave, onPing = { client.ping() })
                StatusLine(status, client.name)
                recent.forEach { MessageLine(it, names) }
            }
        }
    }
}

/** What the student typed; [link] is null until it makes a valid join link. */
private class JoinForm(
    link: JoinLink?,
) {
    var host by mutableStateOf(link?.host ?: "")
    var port by mutableStateOf((link?.port ?: JoinLink.DEFAULT_PORT).toString())
    var room by mutableStateOf(link?.room?.digits ?: "")
    var name by mutableStateOf(link?.name ?: "")

    val link: JoinLink?
        get() {
            val code = RoomCode.parse(room) ?: return null
            val number = port.toIntOrNull() ?: return null
            return if (JoinLink.isValidHost(host.trim())) JoinLink(host.trim(), number, code) else null
        }
}

@Composable
private fun JoinForm(
    form: JoinForm,
    status: LiveStatus,
    nameFocus: FocusRequester,
    askName: Boolean,
    onJoin: (JoinLink) -> Unit,
    onLeave: () -> Unit,
    onPing: () -> Unit,
) {
    val bench = KnackTheme.bench
    val active = status != LiveStatus.Idle && status != LiveStatus.WrongRoom
    if (askName) {
        Text(
            stringResource(Res.string.live_link_name),
            style = KnackTheme.type.captionBold,
            color = bench.onPaper,
            modifier = Modifier.testTag("live-link-name"),
        )
    } else {
        Text(stringResource(Res.string.live_hint), style = KnackTheme.type.help, color = bench.onPaperMuted)
    }
    Text(
        stringResource(Res.string.live_ticket),
        style = KnackTheme.type.label,
        color = bench.onPaperMuted,
    )
    RoomCodeBoxes(
        value = form.room,
        onValueChange = { form.room = it.filter { c -> c in '0'..'9' }.take(RoomCode.LENGTH) },
        enabled = !active,
        wrong = status == LiveStatus.WrongRoom,
        modifier = Modifier.testTag("live-room"),
    )
    // Typing with the on-screen keyboard: the fields and the join button stay above it.
    Column(Modifier.keepAboveKeyboard(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PaperField(
            value = form.host,
            onValueChange = { form.host = it.trim() },
            label = stringResource(Res.string.live_host),
            enabled = !active,
            modifier = Modifier.fillMaxWidth().testTag("live-host"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PaperField(
                value = form.port,
                onValueChange = { form.port = it.filter(Char::isDigit).take(MAX_PORT_DIGITS) },
                label = stringResource(Res.string.live_port),
                enabled = !active,
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f),
            )
            PaperField(
                value = form.name,
                onValueChange = { form.name = it.take(MAX_NAME) },
                label = stringResource(Res.string.live_name),
                enabled = !active,
                modifier = Modifier.weight(2f).focusRequester(nameFocus).testTag("live-name"),
            )
        }
        JoinButtons(status, form.link, onJoin, onLeave, onPing)
    }
}

/**
 * While something inside has focus, scrolls the screen so all of it shows above the on-screen
 * keyboard, again each time the keyboard changes height (it slides in after the focus).
 */
@Composable
private fun Modifier.keepAboveKeyboard(): Modifier {
    val requester = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    val keyboard = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(focused, keyboard) { if (focused) requester.bringIntoView() }
    return bringIntoViewRequester(requester).onFocusChanged { focused = it.hasFocus }
}

@Composable
private fun JoinButtons(
    status: LiveStatus,
    link: JoinLink?,
    onJoin: (JoinLink) -> Unit,
    onLeave: () -> Unit,
    onPing: () -> Unit,
) {
    val bench = KnackTheme.bench
    val active = status != LiveStatus.Idle && status != LiveStatus.WrongRoom
    if (active) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BenchOutlinedButton(
                stringResource(Res.string.live_leave),
                onLeave,
                Modifier.testTag("live-leave"),
                color = bench.onPaper,
                textColor = bench.onPaper,
            )
            if (status is LiveStatus.Connected) {
                BenchOutlinedButton(
                    stringResource(Res.string.live_ping),
                    onPing,
                    Modifier.testTag("live-ping"),
                    color = bench.onPaper,
                    textColor = bench.onPaper,
                )
            }
        }
    } else {
        BrassButton(
            stringResource(Res.string.live_join),
            onClick = { link?.let(onJoin) },
            enabled = link != null,
            modifier = Modifier.fillMaxWidth().testTag("live-join"),
        )
    }
}

/** The room code typed into one ink box per digit, like a ticket. */
@Composable
private fun RoomCodeBoxes(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    wrong: Boolean,
    modifier: Modifier = Modifier,
) {
    val bench = KnackTheme.bench
    val outline = if (wrong) KnackTheme.feedback.mistake else bench.ink
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = modifier,
        decorationBox = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(RoomCode.LENGTH) { i ->
                    val current = i == value.length && enabled
                    Box(
                        Modifier
                            .size(width = 56.dp, height = 68.dp)
                            .background(if (current) bench.brassButton.copy(alpha = 0.25f) else bench.paper, BoxShape)
                            .border(
                                if (current) MarkWidthDp else InkWidth,
                                if (current) bench.brass else outline,
                                BoxShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            value.getOrNull(i)?.toString() ?: "",
                            style = KnackTheme.type.title,
                            color = bench.onPaper,
                        )
                    }
                }
            }
        },
    )
}

private val BoxShape = RoundedCornerShape(12.dp)
private val MarkWidthDp = 3.dp

/** A text field on paper: ink outline, brass when focused. */
@Composable
private fun PaperField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    val bench = KnackTheme.bench
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = KnackTheme.type.smallBold) },
        singleLine = true,
        enabled = enabled,
        textStyle = KnackTheme.type.body,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(12.dp),
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedTextColor = bench.onPaper,
                unfocusedTextColor = bench.onPaper,
                disabledTextColor = bench.onPaperMuted,
                focusedBorderColor = bench.brass,
                unfocusedBorderColor = bench.ink,
                disabledBorderColor = bench.onPaperMuted,
                focusedLabelColor = bench.onPaper,
                unfocusedLabelColor = bench.onPaperMuted,
                disabledLabelColor = bench.onPaperMuted,
                cursorColor = bench.ink,
            ),
        modifier = modifier,
    )
}

/**
 * Follows a [link] from the teacher's QR code: joins right away when it names the learner (unless
 * already in that room); otherwise the returned requester puts the cursor in the name field.
 */
@Composable
private fun rememberFollowLink(
    client: LiveClient,
    link: JoinLink?,
): FocusRequester {
    val nameFocus = remember { FocusRequester() }
    LaunchedEffect(link) {
        when {
            link == null || client.isIn(link) -> Unit
            link.name != null -> client.join(link, link.name)
            else ->
                try {
                    nameFocus.requestFocus()
                } catch (_: IllegalStateException) {
                    // The form is not on screen yet: the learner taps the name field.
                }
        }
    }
    return nameFocus
}

/** True when [client] is already in (or reaching) the room of [link], whatever name it used. */
private fun LiveClient.isIn(link: JoinLink): Boolean {
    val current = this.link ?: return false
    val active = status.value != LiveStatus.Idle && status.value != LiveStatus.WrongRoom
    return active && current.host == link.host && current.port == link.port && current.room == link.room
}

private const val MAX_PORT_DIGITS = 5
private const val MAX_NAME = 40

@Composable
private fun StatusLine(
    status: LiveStatus,
    name: String?,
) {
    val text =
        when (status) {
            LiveStatus.Idle -> stringResource(Res.string.live_idle)
            LiveStatus.Connecting -> stringResource(Res.string.live_connecting)
            is LiveStatus.Retrying -> stringResource(Res.string.live_retrying)
            // The learner's own name, never the server's internal id.
            is LiveStatus.Connected -> stringResource(Res.string.live_connected, name ?: status.clientId)
            LiveStatus.WrongRoom -> stringResource(Res.string.live_wrong_room)
        }
    val dot =
        when (status) {
            is LiveStatus.Connected -> KnackTheme.feedback.correct
            LiveStatus.WrongRoom -> KnackTheme.feedback.mistake
            LiveStatus.Idle -> KnackTheme.bench.onPaperMuted
            else -> KnackTheme.bench.brass
        }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(12.dp).background(dot, CircleShape).border(1.5.dp, KnackTheme.bench.ink, CircleShape))
        Text(
            text,
            style = KnackTheme.type.captionBold,
            color = KnackTheme.bench.onPaper,
            modifier = Modifier.testTag("live-status"),
        )
    }
}

@Composable
private fun MessageLine(
    message: LiveMessage,
    names: Map<String, String>,
) {
    val envelope = message.envelope
    val sender = envelope.from?.let { names[it] ?: it } ?: "?"
    val text =
        when (envelope.type) {
            MessageType.PING -> stringResource(Res.string.live_ping_from, sender)
            MessageType.PONG -> stringResource(Res.string.live_pong_from, sender, message.roundTripMillis ?: 0L)
            MessageType.JOINED -> stringResource(Res.string.live_joined, envelope.payload.stringField("name") ?: sender)
            MessageType.LEFT -> stringResource(Res.string.live_left)
            else -> envelope.type
        }
    Text(
        text,
        style = KnackTheme.type.small,
        color = KnackTheme.bench.onPaperMuted,
        modifier = Modifier.testTag("live-message"),
    )
}

/** `(clientId, name)` of the `members` listed in a welcome payload. */
private fun JsonElement.members(): List<Pair<String, String>> {
    val list = (this as? JsonObject)?.get("members") as? JsonArray ?: return emptyList()
    return list.mapNotNull { member ->
        member.stringField("clientId")?.let { id ->
            id to
                (member.stringField("name") ?: id)
        }
    }
}
