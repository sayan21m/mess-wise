package com.srtech.messwise.ui.mess

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import com.srtech.messwise.AppState
import com.srtech.messwise.Route
import com.srtech.messwise.Section
import com.srtech.messwise.data.messageOr
import com.srtech.messwise.ui.components.AppIconButton
import com.srtech.messwise.ui.components.ButtonKind
import com.srtech.messwise.ui.components.EmptyState
import com.srtech.messwise.ui.components.HostFab
import com.srtech.messwise.ui.components.HostSnackbar
import com.srtech.messwise.ui.components.LocalScreenHost
import com.srtech.messwise.ui.components.Loading
import com.srtech.messwise.ui.components.MessButton
import com.srtech.messwise.ui.components.MessCard
import com.srtech.messwise.ui.components.rememberScreenHost
import com.srtech.messwise.ui.icons.LIcon
import com.srtech.messwise.ui.icons.Lucide
import com.srtech.messwise.ui.shell.MessSwitcherSheet
import com.srtech.messwise.ui.shell.MessTitle
import com.srtech.messwise.ui.shell.TopBarActions
import com.srtech.messwise.ui.shell.isWideScreen
import com.srtech.messwise.ui.theme.C
import com.srtech.messwise.ui.theme.ts
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

private val TAB_ICONS = mapOf(
    Section.Dashboard to Lucide.House,
    Section.Transactions to Lucide.Wallet,
    Section.Meals to Lucide.UtensilsCrossed,
    Section.Members to Lucide.Users,
    Section.Summary to Lucide.ChartColumn,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MessScreen(app: AppState, messId: String, section: Section) {
    val host = rememberScreenHost()
    var loading by remember { mutableStateOf(app.messes.none { it.messId == messId }) }
    var loadError by remember { mutableStateOf("") }
    var switching by remember { mutableStateOf(false) }
    val wide = isWideScreen()
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()

    LaunchedEffect(host.refreshTick) {
        try {
            coroutineScope {
                val messes = async { app.api.listMesses() }
                val invites = async { app.api.listInvitations() }
                app.messes = messes.await()
                app.invitations = invites.await()
            }
            loadError = ""
        } catch (err: Exception) {
            loadError = err.messageOr("Unable to load your messes.")
        } finally {
            loading = false
        }
    }

    // Back from another tab returns to the dashboard before leaving the mess.
    BackHandler(enabled = section != Section.Dashboard) { app.replace(Route.MessPage(messId, Section.Dashboard)) }

    val mess = app.messes.firstOrNull { it.messId == messId }
    fun open(target: Section) {
        if (target != section) app.replace(Route.MessPage(messId, target))
    }
    fun leave() {
        if (!app.back()) app.resetTo(Route.Messes)
    }

    CompositionLocalProvider(LocalScreenHost provides host) {
        Scaffold(
            modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = C.canvas,
            topBar = {
                TopAppBar(
                    navigationIcon = { AppIconButton(Lucide.ArrowLeft, "All messes", ::leave) },
                    title = {
                        if (mess != null) MessTitle(mess.messName, section.label) { switching = true }
                        else Text(section.label, style = ts(17f, 700))
                    },
                    actions = { TopBarActions(app) },
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = C.canvas, scrolledContainerColor = C.surface),
                )
            },
            bottomBar = {
                if (!wide) {
                    NavigationBar(containerColor = C.surface, tonalElevation = 0.dp) {
                        Section.entries.forEach { item ->
                            NavigationBarItem(
                                selected = item == section,
                                onClick = { open(item) },
                                icon = { LIcon(TAB_ICONS.getValue(item), 22.dp) },
                                label = { Text(item.tab, style = ts(12f, if (item == section) 700 else 500), maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = C.brandDark,
                                    selectedTextColor = C.brandDark,
                                    indicatorColor = C.brandSoft,
                                    unselectedIconColor = C.secondary,
                                    unselectedTextColor = C.secondary,
                                ),
                            )
                        }
                    }
                }
            },
            floatingActionButton = { HostFab(host) },
            snackbarHost = { HostSnackbar(host) },
        ) { padding ->
            Row(Modifier.fillMaxSize().padding(padding)) {
                if (wide) {
                    NavigationRail(containerColor = C.canvas, windowInsets = WindowInsets(0)) {
                        Section.entries.forEach { item ->
                            NavigationRailItem(
                                selected = item == section,
                                onClick = { open(item) },
                                icon = { LIcon(TAB_ICONS.getValue(item), 22.dp) },
                                label = { Text(item.tab, style = ts(12f, if (item == section) 700 else 500)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = C.brandDark,
                                    selectedTextColor = C.brandDark,
                                    indicatorColor = C.brandSoft,
                                    unselectedIconColor = C.secondary,
                                    unselectedTextColor = C.secondary,
                                ),
                            )
                        }
                    }
                }
                PullToRefreshBox(
                    isRefreshing = host.refreshing,
                    onRefresh = host::refresh,
                    modifier = Modifier.weight(1f).fillMaxSize(),
                ) {
                    Box(
                        Modifier.fillMaxSize().verticalScroll(key(section) { rememberScrollState() }),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Column(
                            Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            when {
                                loading -> MessCard { Loading("Loading your mess…") }
                                mess == null -> MessCard {
                                    EmptyState(
                                        Lucide.CookingPot,
                                        "Mess not found",
                                        loadError.ifEmpty { "You are not a member of this mess, or it no longer exists." },
                                    ) {
                                        MessButton("Back to my messes", { app.resetTo(Route.Messes) }, kind = ButtonKind.Secondary, icon = Lucide.ArrowLeft)
                                    }
                                }
                                else -> key(messId) {
                                    when (section) {
                                        Section.Dashboard -> OverviewPage(app, mess) { open(it) }
                                        Section.Transactions -> TransactionsPage(app, mess)
                                        Section.Meals -> MealsPage(app, mess)
                                        Section.Members -> MembersPage(app, mess)
                                        Section.Summary -> SummaryPage(app, mess)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (switching) {
        MessSwitcherSheet(
            app, messId,
            onSelect = { id ->
                switching = false
                if (id != messId) app.replace(Route.MessPage(id, section))
            },
            onAllMesses = {
                switching = false
                app.resetTo(Route.Messes)
            },
        ) { switching = false }
    }
}
