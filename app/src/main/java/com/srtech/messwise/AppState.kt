package com.srtech.messwise

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.srtech.messwise.data.Api
import com.srtech.messwise.data.ApiException
import com.srtech.messwise.data.Invitation
import com.srtech.messwise.data.Mess
import com.srtech.messwise.data.SessionStore
import com.srtech.messwise.data.User
import com.srtech.messwise.data.obj
import com.srtech.messwise.data.str
import org.json.JSONObject

enum class Section(val label: String) {
    Dashboard("Dashboard"),
    Transactions("Transactions"),
    Meals("Meals"),
    Members("Members"),
    Summary("Monthly Summary"),
}

sealed interface Route {
    data class Login(val notice: String? = null) : Route
    data object Register : Route
    data class ForgotPassword(val email: String = "") : Route
    data object Messes : Route
    data class MessPage(val messId: String, val section: Section = Section.Dashboard) : Route
}

class AppState(context: Context) {
    val session = SessionStore(context)
    var user by mutableStateOf(session.user)
        private set

    val api = Api(session) { Handler(Looper.getMainLooper()).post { onSessionEnded() } }

    val stack = mutableStateListOf<Route>(if (session.accessToken != null) Route.Messes else Route.Login())
    val current: Route get() = stack.last()

    /** Shared by every mess page, like the web pages that each load these lists. */
    var messes by mutableStateOf<List<Mess>>(emptyList())
    var invitations by mutableStateOf<List<Invitation>>(emptyList())

    val isSignedIn: Boolean get() = user != null && session.accessToken != null

    fun navigate(route: Route) {
        stack.add(route)
    }

    fun replace(route: Route) {
        stack[stack.lastIndex] = route
    }

    fun resetTo(route: Route) {
        stack.clear()
        stack.add(route)
    }

    /** Returns false when there is nothing left to go back to. */
    fun back(): Boolean {
        if (stack.size <= 1) return false
        stack.removeAt(stack.lastIndex)
        return true
    }

    /** Stores the tokens from a login, Google login or refresh response. */
    fun startSession(response: JSONObject) {
        val access = response.str("accessToken") ?: throw ApiException("The server did not return a session.")
        val account = response.obj("user")?.let(User::from)
        session.save(access, response.str("refreshToken"), account)
        user = account ?: session.user
        resetTo(Route.Messes)
    }

    suspend fun logout() {
        val refresh = session.refreshToken
        if (refresh != null) runCatching { api.logout(refresh) }
        session.clear()
        user = null
        messes = emptyList()
        invitations = emptyList()
        resetTo(Route.Login())
    }

    private fun onSessionEnded() {
        user = null
        messes = emptyList()
        invitations = emptyList()
        resetTo(Route.Login("Your session has expired. Please sign in again."))
    }
}
