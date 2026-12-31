package site.lagnaatelier.app.ui.landing

import androidx.compose.ui.platform.LocalDensity
import androidx.activity.compose.LocalActivity
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import site.lagnaatelier.app.data.AppLanguage
import site.lagnaatelier.app.ui.account.languageLabel
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import site.lagnaatelier.app.R
import site.lagnaatelier.app.data.SampleChart
import site.lagnaatelier.app.data.TodaySky
import site.lagnaatelier.app.data.weekdayDayMonth
import site.lagnaatelier.app.ui.components.CardLabel
import site.lagnaatelier.app.ui.components.FloatCard
import site.lagnaatelier.app.ui.components.GhostChip
import site.lagnaatelier.app.ui.components.Glow
import site.lagnaatelier.app.ui.components.PillButton
import site.lagnaatelier.app.ui.components.TickBadge
import site.lagnaatelier.app.ui.reading.nakshatraName
import site.lagnaatelier.app.ui.reading.signName
import site.lagnaatelier.app.ui.theme.CardWhite
import site.lagnaatelier.app.ui.theme.Canvas
import site.lagnaatelier.app.ui.theme.GeistMono
import site.lagnaatelier.app.ui.theme.Hairline
import site.lagnaatelier.app.ui.theme.Ink
import site.lagnaatelier.app.ui.theme.LagnaAtelierTheme
import site.lagnaatelier.app.ui.theme.LiquidType
import site.lagnaatelier.app.ui.theme.Muted

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LandingScreen(
    today: TodaySky?,
    todayUnavailable: Boolean,
    onStart: () -> Unit,
    onOpenSaved: () -> Unit,
    onSignIn: () -> Unit,
    /** The signed-in account's name or address; null when signed out. */
    signedInAs: String? = null,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(Canvas)
            .safeDrawingPadding(),
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                )
                LanguageChip()
            }

            Column(
                Modifier.padding(start = 20.dp, end = 20.dp, top = 26.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(stringResource(R.string.landing_headline), style = MaterialTheme.typography.displaySmall)
                Text(
                    stringResource(R.string.landing_copy),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Muted,
                    modifier = Modifier.widthIn(max = 280.dp),
                )
                PillButton(stringResource(R.string.landing_start), onClick = onStart)
            }

            CardCluster(today, todayUnavailable)

            ProofRow(Modifier.padding(horizontal = 20.dp))
        }

        /* The two go one under the other when larger text leaves no room for both on a line. */
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            GoogleSignIn(signedInAs, onSignIn)
            GhostChip(stringResource(R.string.landing_saved), onClick = onOpenSaved)
        }
    }
}

/*
 * The language the app is in, as a chip that opens the same choice as
 * Account > Look: following the phone, or one of the seven languages.
 */
@Composable
private fun LanguageChip() {
    val activity = LocalActivity.current
    val context = LocalContext.current
    val chosen = remember(context) { AppLanguage.chosen(context) }
    var open by remember { mutableStateOf(false) }
    val description = stringResource(R.string.account_language)
    Box {
        GhostChip(
            stringResource(R.string.landing_language),
            modifier = Modifier.semantics { contentDescription = description },
            onClick = { open = true },
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = CardWhite) {
            (listOf<String?>(null) + AppLanguage.SUPPORTED).forEach { tag ->
                DropdownMenuItem(
                    text = { Text(languageLabel(tag), color = if (tag == chosen) Ink else Muted) },
                    onClick = {
                        open = false
                        if (tag != chosen && activity != null) AppLanguage.choose(activity, tag)
                    },
                )
            }
        }
    }
}

/* Marks inside a disc of fixed size stay in proportion to it, so larger phone text never spills over the edge. */
@Composable
private fun discText(size: Dp) = with(LocalDensity.current) { size.toSp() }

@Composable
private fun MoonDisc() {
    Box(Modifier.size(28.dp).background(Ink, CircleShape), contentAlignment = Alignment.Center) {
        Text("☽", color = CardWhite, fontSize = discText(15.dp), lineHeight = discText(20.dp))
    }
}

/* The gap between the cluster's cards, across and down. */
private val ClusterGap = 12.dp

/* The narrowest a card reads well at with the phone's text at its normal size. */
private val ClusterMinColumn = 150.dp

/*
 * Three cards over the glow, which never overlap: today's sky with the chapter
 * under it on the left, the traditions as tall as both on the right. The
 * columns share the page's margins and its width, so they fit any phone. When
 * larger text or a narrow screen leaves a column too tight to read, the cards
 * go one under another at full width instead.
 */
@Composable
private fun CardCluster(today: TodaySky?, todayUnavailable: Boolean) {
    Layout(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        content = {
            Glow(Modifier.fillMaxSize())
            ClusterCards(today, todayUnavailable)
        },
    ) { measurables, constraints ->
        val (glow, todayCard, traditionsCard) = measurables
        val nowCard = measurables[3]
        val width = constraints.maxWidth
        val gap = ClusterGap.roundToPx()
        val top = 22.dp.roundToPx()
        val foot = 18.dp.roundToPx()
        val glowTop = 6.dp.roundToPx()
        val column = (width - gap) / 2
        val sideBySide = column >= ClusterMinColumn.toPx() * fontScale.coerceAtLeast(1f)

        if (sideBySide) {
            val right = width - gap - column
            val todayHeight = todayCard.minIntrinsicHeight(column)
            val nowHeight = nowCard.minIntrinsicHeight(column)
            val height = maxOf(todayHeight + gap + nowHeight, traditionsCard.minIntrinsicHeight(right))
            val sky = todayCard.measure(Constraints.fixed(column, todayHeight))
            /* The left column's last card takes up any difference, so both columns end on one line. */
            val now = nowCard.measure(Constraints.fixed(column, height - todayHeight - gap))
            val traditions = traditionsCard.measure(Constraints.fixed(right, height))
            val total = top + height + foot
            val light = glow.measure(Constraints.fixed(width, total - glowTop))
            layout(width, total) {
                light.place(0, glowTop)
                sky.placeRelative(0, top)
                now.placeRelative(0, top + todayHeight + gap)
                traditions.placeRelative(column + gap, top)
            }
        } else {
            val cards = listOf(todayCard, nowCard, traditionsCard).map { it.measure(Constraints.fixedWidth(width)) }
            val total = top + cards.sumOf { it.height } + gap * (cards.size - 1) + foot
            val light = glow.measure(Constraints.fixed(width, total - glowTop))
            layout(width, total) {
                light.place(0, glowTop)
                var y = top
                cards.forEach { card ->
                    card.placeRelative(0, y)
                    y += card.height + gap
                }
            }
        }
    }
}

/* The cluster's three cards, in the order CardCluster places them. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClusterCards(today: TodaySky?, todayUnavailable: Boolean) {
    FloatCard(
        spacing = 6.dp,
    ) {
        if (today != null) {
            CardLabel(stringResource(R.string.landing_today_label, today.date.weekdayDayMonth()))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MoonDisc()
                Text(
                    stringResource(R.string.landing_today_moon, signName(today.moonSign)),
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 17.sp),
                )
            }
            Text(
                stringResource(R.string.landing_today_detail, nakshatraName(today.moonNakshatra), signName(today.sunSign)),
                style = MaterialTheme.typography.bodySmall,
                color = Muted,
            )
        } else {
            /* Never a stale sky: until today's has loaded, the card says so. */
            CardLabel(stringResource(R.string.landing_today_plain))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MoonDisc()
                Text(
                    stringResource(if (todayUnavailable) R.string.landing_today_unavailable else R.string.landing_today_loading),
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                )
            }
        }
    }

    FloatCard(
        spacing = 10.dp,
    ) {
        Text(stringResource(R.string.landing_traditions_title), style = MaterialTheme.typography.titleSmall)
        Text(
            stringResource(R.string.landing_traditions_copy),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp, lineHeight = 14.sp),
            color = Muted,
        )
        CardLabel(stringResource(R.string.landing_traditions_label))
        /* The coins go under the figure when larger text leaves no room beside it. */
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.Bottom,
        ) {
            Text(stringResource(R.string.landing_traditions_count), style = LiquidType.figure.copy(fontSize = 38.sp))
            TraditionCoins()
        }
    }

    FloatCard(
        spacing = 4.dp,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CardLabel(stringResource(R.string.landing_now_label))
            TickBadge(18.dp)
        }
        Text(
            stringResource(R.string.landing_now_copy),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 13.sp, lineHeight = 17.sp),
        )
    }
}

/*
 * Discs that overlap, like the reference's coin row and avatar stack. Each
 * disc is placed by offset inside a box exactly as wide as the stack, so the
 * overlap is real in the layout and nothing beside it is pushed or clipped.
 */
@Composable
private fun OverlapStack(
    labels: List<String>,
    size: Dp,
    step: Dp,
    modifier: Modifier = Modifier,
    disc: @Composable (String) -> Unit,
) {
    Box(modifier.width(size + step * (labels.size - 1)).height(size)) {
        labels.forEachIndexed { index, label ->
            Box(Modifier.offset(x = step * index).size(size), contentAlignment = Alignment.Center) {
                disc(label)
            }
        }
    }
}

/* The reference's coin row: here, the first five traditions' initials. */
@Composable
private fun TraditionCoins() {
    val description = stringResource(R.string.landing_traditions_initials_description)
    OverlapStack(
        listOf("La", "Ra", "KP", "FB", "Pu"),
        size = 22.dp,
        step = 16.dp,
        modifier = Modifier.semantics { contentDescription = description },
    ) { initials ->
        Box(
            Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(Ink)
                .border(1.5.dp, CardWhite, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(initials, color = CardWhite, style = MaterialTheme.typography.labelSmall.copy(fontSize = discText(8.5.dp), lineHeight = discText(14.dp), fontFamily = GeistMono))
        }
    }
}

/* The avatar stack, made factual: planet glyphs and a number the app stands behind. */
@Composable
private fun ProofRow(modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OverlapStack(listOf("☉", "☽", "♃", "♄"), size = 28.dp, step = 20.dp) { glyph ->
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(CardWhite)
                    .border(1.dp, Hairline, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(glyph, fontSize = discText(14.dp), lineHeight = discText(20.dp), color = Ink)
            }
        }
        Text(
            buildAnnotatedString {
                append(stringResource(R.string.landing_proof))
                withStyle(SpanStyle(color = Muted)) { append(stringResource(R.string.landing_proof_tail)) }
            },
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
        )
    }
}

@Composable
private fun GoogleSignIn(signedInAs: String?, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .size(18.dp)
                .border(
                    width = 3.dp,
                    brush = Brush.sweepGradient(
                        listOf(Color(0xFFEA4335), Color(0xFFFBBC05), Color(0xFF34A853), Color(0xFF4285F4), Color(0xFFEA4335)),
                    ),
                    shape = CircleShape,
                ),
        )
        Text(
            signedInAs?.let { stringResource(R.string.accounts_landing_signed_in, it) }
                ?: stringResource(R.string.landing_google),
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, fontWeight = FontWeight.Medium),
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun LandingPreview() {
    LagnaAtelierTheme {
        LandingScreen(SampleChart.today, todayUnavailable = false, onStart = {}, onOpenSaved = {}, onSignIn = {})
    }
}
