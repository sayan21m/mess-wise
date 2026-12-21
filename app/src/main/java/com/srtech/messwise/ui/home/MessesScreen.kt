package com.srtech.messwise.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.srtech.messwise.AppState
import com.srtech.messwise.Route
import com.srtech.messwise.data.Mess
import com.srtech.messwise.data.messageOr
import com.srtech.messwise.ui.components.Spinner
import com.srtech.messwise.ui.icons.LIcon
import com.srtech.messwise.ui.icons.Lucide
import com.srtech.messwise.ui.theme.C
import com.srtech.messwise.ui.theme.ts
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

private val dText = Color(0xFF17251E)
private val dMuted = Color(0xFF66736C)
private val dBorder = Color(0xFFE0EBE4)
private val dGreen = Color(0xFF13865C)
private val dGreenDark = Color(0xFF075B3A)
private val dGreenLight = Color(0xFFE9F7ED)

private fun formatRole(role: String?): String =
    (role ?: "MEMBER").lowercase().replace("_", " ").replaceFirstChar { it.uppercase() }

/** .app-topbar from AppShell. */
@Composable
fun AppTopBar(app: AppState) {
    val scope = rememberCoroutineScope()
    val user = app.user
    val fullName = listOfNotNull(user?.firstName, user?.lastName).joinToString(" ")
    Column(
        Modifier
            .fillMaxWidth()
            .background(C.surface)
            .drawBehind {
                drawLine(C.line, Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), 1.dp.toPx())
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier
                        .size(40.dp)
                        .shadow(6.dp, RoundedCornerShape(12.dp), ambientColor = C.brand.copy(alpha = 0.3f), spotColor = C.brand.copy(alpha = 0.3f))
                        .clip(RoundedCornerShape(12.dp))
                        .background(C.brand),
                    contentAlignment = Alignment.Center,
                ) {
                    LIcon(Lucide.UtensilsCrossed, 20.dp, Color.White)
                }
                Text(
                    androidx.compose.ui.text.buildAnnotatedString {
                        append("Mess")
                        pushStyle(androidx.compose.ui.text.SpanStyle(color = C.brand))
                        append("Wise")
                        pop()
                    },
                    style = ts(20f, 800, C.ink, letter = -0.04f),
                )
            }
            Text(
                "My messes",
                style = ts(13f, 600, C.brandDark),
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(C.brandSoft).padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(fullName.ifEmpty { "Member" }, style = ts(13f, 700), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(user?.mail.orEmpty(), style = ts(12f, 400, C.secondary), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(
                Modifier
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .border(1.dp, C.line, RoundedCornerShape(12.dp))
                    .clickable { scope.launch { app.logout() } }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LIcon(Lucide.LogOut, 16.dp, C.ink)
                Text("Logout", style = ts(12f, 600))
            }
        }
    }
}

@Composable
fun MessesScreen(app: AppState) {
    val scope = rememberCoroutineScope()
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf("") }
    var messName by remember { mutableStateOf("") }
    var creating by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var notice by remember { mutableStateOf("") }
    var created by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        try {
            val messes = async { app.api.listMesses() }
            val invites = async { app.api.listInvitations() }
            app.messes = messes.await()
            app.invitations = invites.await()
        } catch (err: Exception) {
            loadError = err.messageOr("Unable to load your messes and invitations.")
        } finally {
            loading = false
        }
    }

    fun create() {
        notice = ""
        created = ""
        error = ""
        val name = messName.trim()
        if (name.length < 3) {
            error = "Mess name must contain at least 3 characters."
            return
        }
        creating = true
        scope.launch {
            try {
                val mess = app.api.createMess(name)
                app.messes = app.messes + mess.copy(role = "ADMIN")
                messName = ""
                created = "\"${mess.messName}\" created."
            } catch (err: Exception) {
                error = err.messageOr("Unable to create mess.")
            } finally {
                creating = false
            }
        }
    }

    val createPanel: @Composable () -> Unit = {
        DashCard(Brush.linearGradient(listOf(Color.White, Color(0xFFFBFEFB)))) {
            CardHeading(Lucide.Plus, "Create a Mess", "Start a new shared kitchen and become its admin.")
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Mess name", style = ts(14f, 700, Color(0xFF26332B)))
                CreateInput(messName) { if (it.length <= 50) messName = it }
                if (error.isNotEmpty()) DashAlert(error, isError = true)
                if (created.isNotEmpty()) DashAlert(created)
                Row(
                    Modifier
                        .padding(top = 5.dp)
                        .fillMaxWidth()
                        .heightIn(min = 53.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF199B68), Color(0xFF087047))
                                    .map { if (creating) it.copy(alpha = 0.65f).compositeOver(Color.White) else it },
                            ),
                        )
                        .clickable(enabled = !creating) { create() }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LIcon(Lucide.Plus, 19.dp, Color.White)
                    Text(if (creating) "Creating..." else "Create Mess", style = ts(15f, 750, Color.White))
                }
            }
        }
    }

    val invitesPanel: @Composable () -> Unit = {
        DashCard(Brush.linearGradient(listOf(Color.White, Color(0xFFFBFEFB)))) {
            CardHeading(Lucide.Mail, "Pending Invitations", "Use the invitation link from your mess admin to join.") {
                CountPill(app.invitations.size.toString(), Modifier.widthIn(min = 35.dp))
            }
            if (app.invitations.isEmpty()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 135.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(Color(0xFFFBFEFB))
                        .dashedBorder(Color(0xFFB8D3C1), 17.dp)
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier.padding(bottom = 10.dp).size(46.dp).clip(RoundedCornerShape(15.dp)).background(Color(0xFFEAF8E7)),
                        contentAlignment = Alignment.Center,
                    ) { LIcon(Lucide.Mail, 25.dp, dGreen) }
                    Text("No pending invitations", style = ts(15f, 700, Color(0xFF26372D)), modifier = Modifier.padding(bottom = 5.dp))
                    Text(
                        "When you receive an invite, it will appear here.",
                        style = ts(12f, 400, Color(0xFF758078), lineHeight = 1.5f),
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    app.invitations.forEach { invite ->
                        val sender = invite.invitedBy?.let { listOfNotNull(it.firstName, it.lastName).joinToString(" ") }.orEmpty()
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .border(1.dp, dBorder, RoundedCornerShape(14.dp))
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(dGreenLight),
                                contentAlignment = Alignment.Center,
                            ) { LIcon(Lucide.Mail, 20.dp, dGreen) }
                            Column(Modifier.weight(1f)) {
                                Text(invite.messName ?: "Mess invite", style = ts(15f, 750, Color(0xFF18251E)), modifier = Modifier.padding(bottom = 7.dp))
                                if (sender.isNotEmpty()) Text("From $sender", style = ts(11f, 400, Color(0xFF627168), lineHeight = 1.6f))
                                if (invite.messCode != null) Text("Code: ${invite.messCode}", style = ts(11f, 400, Color(0xFF627168), lineHeight = 1.6f))
                            }
                            Text(
                                "How to join",
                                style = ts(12f, 650, Color(0xFF13794F)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFEAF7ED))
                                    .border(1.dp, Color(0xFFD7EDDD), RoundedCornerShape(10.dp))
                                    .clickable {
                                        error = ""
                                        notice = "Open the invitation link from your email to accept this invite."
                                    }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                            )
                        }
                    }
                }
            }
            if (notice.isNotEmpty()) DashAlert(notice)
        }
    }

    val joinedPanel: @Composable () -> Unit = {
        DashCard(SolidColor(Color.White)) {
            val count = app.messes.size
            CardHeading(Lucide.Users, "Joined Messes", "The messes you are a member of.") {
                CountPill("$count ${if (count == 1) "mess" else "messes"}", small = true)
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                app.messes.forEach { mess -> MessRow(mess) { app.navigate(Route.MessPage(mess.messId)) } }
            }
        }
    }

    Column(Modifier.fillMaxSize()) {
        AppTopBar(app)
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(top = 24.dp, bottom = 64.dp)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Hero()
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                if (loading || loadError.isNotEmpty()) {
                    if (loadError.isNotEmpty()) {
                        DashAlert(loadError, isError = true)
                    } else {
                        DashCard(SolidColor(Color.White)) {
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 78.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Spinner(23.dp, Color(0xFFDCEEE1), dGreen)
                                Text("Loading your messes and invitations...", style = ts(14f, 400, Color(0xFF617269)))
                            }
                        }
                    }
                    createPanel()
                } else if (app.messes.isNotEmpty()) {
                    joinedPanel()
                    FeaturePanel()
                    invitesPanel()
                    createPanel()
                } else {
                    createPanel()
                    invitesPanel()
                    FeaturePanel()
                }
            }
        }
    }
}

@Composable
private fun Hero() {
    BoxWithConstraints(
        Modifier
            .padding(bottom = 20.dp)
            .fillMaxWidth()
            .heightIn(min = 190.dp)
            .clip(RoundedCornerShape(bottomStart = 23.dp, bottomEnd = 23.dp))
            .background(Brush.linearGradient(listOf(Color(0xFFF0F8F1), Color(0xFFE2F3E6))))
            .drawBehind {
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0x3D74C589), Color.Transparent),
                        center = Offset(size.width * 0.8f, size.height * 0.9f),
                        radius = size.width * 0.5f,
                    ),
                    radius = size.width * 0.5f,
                    center = Offset(size.width * 0.8f, size.height * 0.9f),
                )
            },
    ) {
        val narrow = maxWidth <= 460.dp
        HeroArt(
            Modifier
                .align(Alignment.BottomEnd)
                .offset(x = maxWidth * (if (narrow) 0.38f else 0.22f))
                .width(maxWidth * 0.65f)
                .height(190.dp)
                .alpha(if (narrow) 0.3f else 0.5f),
        )
        Column(Modifier.padding(horizontal = 22.dp, vertical = 32.dp)) {
            Text("YOUR SHARED KITCHEN", style = ts(11f, 800, dGreen, letter = 0.136f), modifier = Modifier.padding(bottom = 12.dp))
            Text(
                androidx.compose.ui.text.buildAnnotatedString {
                    append("Your Messes ")
                    pushStyle(androidx.compose.ui.text.SpanStyle(fontSize = androidx.compose.ui.unit.TextUnit(32f, androidx.compose.ui.unit.TextUnitType.Sp)))
                    append("👋")
                    pop()
                },
                style = ts(31f, 800, Color(0xFF103C29), letter = -0.048f),
            )
            Text(
                "Your shared kitchens and invitations, all in one place.",
                style = ts(13f, 400, Color(0xFF53665B), lineHeight = 1.6f),
                modifier = Modifier.padding(top = 12.dp).widthIn(max = 270.dp),
            )
        }
    }
}

@Composable
private fun HeroArt(modifier: Modifier) {
    Box(modifier) {
        // Window
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-40).dp, y = (-35).dp)
                .size(155.dp, 190.dp)
                .drawBehind {
                    val white = Color.White.copy(alpha = 0.6f)
                    val stroke = 13.dp.toPx()
                    val path = androidx.compose.ui.graphics.Path().apply {
                        moveTo(stroke / 2, size.height)
                        lineTo(stroke / 2, size.width / 2)
                        arcTo(
                            androidx.compose.ui.geometry.Rect(stroke / 2, stroke / 2, size.width - stroke / 2, size.width - stroke / 2),
                            180f, 180f, false,
                        )
                        lineTo(size.width - stroke / 2, size.height)
                    }
                    drawPath(path, white, style = Stroke(stroke))
                    drawRect(white, Offset(0f, size.height / 2), androidx.compose.ui.geometry.Size(size.width, 9.dp.toPx()))
                    drawRect(white, Offset(size.width / 2, 0f), androidx.compose.ui.geometry.Size(9.dp.toPx(), size.height))
                },
        )
        // Chairs and table
        Box(
            Modifier.align(Alignment.BottomStart).offset(x = 20.dp, y = (-28).dp).size(65.dp, 85.dp).rotate(-5f)
                .border(BorderStroke(9.dp, Color(0xFF62A978)), RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)),
        )
        Box(
            Modifier.align(Alignment.BottomEnd).offset(x = (-30).dp, y = (-28).dp).size(65.dp, 85.dp).rotate(5f)
                .border(BorderStroke(9.dp, Color(0xFF62A978)), RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)),
        )
        Row(
            Modifier.align(Alignment.BottomCenter).offset(y = (-30).dp).width(240.dp),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            listOf("☕", "🍲", "🥣").forEach { Text(it, style = ts(34f)) }
        }
        Box(
            Modifier.align(Alignment.BottomCenter).offset(y = (-30).dp).size(240.dp, 12.dp)
                .clip(RoundedCornerShape(10.dp)).background(Color(0xFFC78C3D)),
        )
        Text("🌿", style = ts(70f), modifier = Modifier.align(Alignment.BottomEnd).offset(y = (-35).dp))
    }
}

@Composable
private fun DashCard(background: Brush, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(18.dp), ambientColor = Color(0x1A1F4A31), spotColor = Color(0x1A1F4A31))
            .clip(RoundedCornerShape(18.dp))
            .background(background)
            .border(1.dp, dBorder, RoundedCornerShape(18.dp))
            .padding(20.dp),
        content = content,
    )
}

@Composable
private fun CardHeading(icon: Lucide, title: String, text: String, trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(45.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFE8F8DF)), contentAlignment = Alignment.Center) {
            LIcon(icon, 24.dp, dGreenDark)
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = ts(18f, 750, dText, letter = -0.028f), modifier = Modifier.padding(bottom = 6.dp))
            Text(text, style = ts(12f, 400, dMuted, lineHeight = 1.5f))
        }
        trailing?.invoke()
    }
}

@Composable
private fun CountPill(text: String, modifier: Modifier = Modifier, small: Boolean = false) {
    Text(
        text,
        style = ts(if (small) 10f else 12f, 750, Color(0xFF176238)),
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(30.dp))
            .background(Color(0xFFEAF7E5))
            .padding(horizontal = if (small) 9.dp else 13.dp, vertical = if (small) 6.dp else 7.dp),
    )
}

@Composable
private fun MessRow(mess: Mess, onOpen: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(listOf(Color.White, Color(0xFFF7FBF8))))
            .border(1.dp, Color(0xFFDCEBE1), RoundedCornerShape(18.dp))
            .clickable(onClick = onOpen)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFE6F6DC)), contentAlignment = Alignment.Center) {
            LIcon(Lucide.CookingPot, 29.dp, Color(0xFF187444))
        }
        Column(Modifier.weight(1f)) {
            Text(mess.messName, style = ts(15f, 750, Color(0xFF18251E)), modifier = Modifier.padding(bottom = 7.dp))
            Text(
                formatRole(mess.role) + (mess.messCode?.let { "  ·  Code: $it" } ?: ""),
                style = ts(11f, 400, Color(0xFF627168), lineHeight = 1.6f),
            )
        }
        LIcon(Lucide.ArrowRight, 22.dp, Color(0xFF16865B))
    }
}

@Composable
private fun FeaturePanel() {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF145B3E), Color(0xFF20835B))))
            .drawBehind {
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color(0x666BC277), Color.Transparent),
                        center = Offset(size.width * 0.9f, size.height * 0.9f),
                        radius = size.width * 0.45f,
                    ),
                    radius = size.width * 0.45f,
                    center = Offset(size.width * 0.9f, size.height * 0.9f),
                )
            }
            .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(22.dp))
            .padding(23.dp),
    ) {
        Row(Modifier.padding(bottom = 15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            LIcon(Lucide.Sparkles, 15.dp, Color(0xFFB5E8C2))
            Text("MEET MESSWISE", style = ts(10f, 800, Color(0xFFB5E8C2), letter = 0.14f))
        }
        Text(
            "Manage your mess\nsmarter with MessWise",
            style = ts(23f, 800, Color.White, lineHeight = 1.25f, letter = -0.035f),
            modifier = Modifier.padding(bottom = 20.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
            listOf("Track shared expenses", "Plan and manage meals", "Keep everyone in sync").forEach {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LIcon(Lucide.CircleCheck, 21.dp, Color(0xFFB6EDC1))
                    Text(it, style = ts(12f, 550, Color(0xFFF0FFF4)))
                }
            }
        }
    }
}

@Composable
private fun CreateInput(value: String, onChange: (String) -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 53.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(Color.White)
            .border(1.dp, if (focused) Color(0xFF23996C) else Color(0xFFDCE6DF), RoundedCornerShape(13.dp))
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) Text("e.g. North Hostel Mess", style = ts(14f, 400, Color(0xFFA0AAA3)))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = ts(14f, 400, Color(0xFF26332B)),
            cursorBrush = SolidColor(C.brandDark),
            modifier = Modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
        )
    }
}

@Composable
private fun DashAlert(text: String, isError: Boolean = false) {
    val (fg, bg, border) = if (isError) Triple(Color(0xFFA32F2F), Color(0xFFFFF0F0), Color(0xFFF5D1D1))
    else Triple(Color(0xFF17643F), Color(0xFFEAF7ED), Color(0xFFD1E9D7))
    Text(
        text,
        style = ts(13f, 400, fg, lineHeight = 1.5f),
        modifier = Modifier
            .padding(top = 12.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(11.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    )
}

private fun Modifier.dashedBorder(color: Color, radius: Dp): Modifier = drawBehind {
    drawRoundRect(
        color = color,
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius.toPx()),
        style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
    )
}
