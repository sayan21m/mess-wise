package com.srtech.messwise.data

import com.srtech.messwise.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiException(message: String, val status: Int = 0) : Exception(message)

fun Throwable.messageOr(fallback: String): String = message?.takeIf { it.isNotBlank() } ?: fallback

/**
 * Talks to the MessWise Express API. Access tokens are short-lived, so a 401 on a normal
 * request triggers one refresh with the stored refresh token and a retry, like the web app.
 */
class Api(private val session: SessionStore, private val onSessionEnded: () -> Unit) {

    private val baseUrl = BuildConfig.API_BASE_URL.trimEnd('/')
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()
    private val refreshLock = Mutex()

    private class Response(val status: Int, val body: JSONObject)

    suspend fun request(
        method: String,
        path: String,
        body: JSONObject? = null,
        query: Map<String, String?> = emptyMap(),
        authenticated: Boolean = true,
    ): JSONObject {
        val tokenUsed = if (authenticated) session.accessToken else null
        var response = send(method, path, body, query, tokenUsed)

        if (response.status == 401 && authenticated && path !in AUTH_ROUTES) {
            val renewed = renewAccessToken(tokenUsed)
            if (renewed == null) {
                endSession()
                throw ApiException(errorMessage(response.body, "Your session has expired. Please sign in again."), 401)
            }
            response = send(method, path, body, query, renewed)
            if (response.status == 401) {
                endSession()
                throw ApiException(errorMessage(response.body, "Your session has expired. Please sign in again."), 401)
            }
        }

        if (response.status !in 200..299) {
            throw ApiException(errorMessage(response.body, "Something went wrong."), response.status)
        }
        return response.body
    }

    private suspend fun send(
        method: String,
        path: String,
        body: JSONObject?,
        query: Map<String, String?>,
        token: String?,
    ): Response = withContext(Dispatchers.IO) {
        val url = "$baseUrl$path".toHttpUrl().newBuilder().apply {
            query.forEach { (key, value) -> if (value != null) addQueryParameter(key, value) }
        }.build()

        val requestBody = when {
            body != null -> body.toString().toRequestBody(JSON)
            method == "GET" || method == "DELETE" -> null
            else -> "{}".toRequestBody(JSON)
        }

        val request = Request.Builder()
            .url(url)
            .method(method, requestBody)
            .header("Accept", "application/json")
            .apply { if (token != null) header("Authorization", "Bearer $token") }
            .build()

        try {
            client.newCall(request).execute().use { raw ->
                val text = raw.body?.string().orEmpty()
                val json = runCatching { JSONObject(text) }.getOrElse { JSONObject() }
                Response(raw.code, json)
            }
        } catch (error: IOException) {
            throw ApiException("Unable to reach the server. Check your connection and try again.")
        }
    }

    private suspend fun renewAccessToken(failedToken: String?): String? = refreshLock.withLock {
        // Another request may already have refreshed while this one waited.
        val current = session.accessToken
        if (current != null && current != failedToken) return@withLock current

        val refreshToken = session.refreshToken ?: return@withLock null
        val response = runCatching {
            send("POST", "/refresh", JSONObject().put("refresh_token", refreshToken), emptyMap(), null)
        }.getOrNull() ?: return@withLock null

        if (response.status !in 200..299) return@withLock null
        val access = response.body.str("accessToken") ?: return@withLock null
        session.save(
            access,
            response.body.str("refreshToken") ?: refreshToken,
            response.body.obj("user")?.let(User::from) ?: session.user,
        )
        access
    }

    private fun endSession() {
        session.clear()
        onSessionEnded()
    }

    // --- Auth ---

    suspend fun login(mail: String, password: String, remember: Boolean): JSONObject =
        request("POST", "/login", JSONObject().put("mail", mail).put("password", password).put("remember", remember), authenticated = false)

    suspend fun register(firstName: String, lastName: String, mail: String, password: String): JSONObject =
        request(
            "POST",
            "/register",
            JSONObject().put("first_name", firstName).put("last_name", lastName).put("mail", mail).put("password", password),
            authenticated = false,
        )

    suspend fun googleLogin(idToken: String): JSONObject =
        request("POST", "/google-login", JSONObject().put("id_token", idToken), authenticated = false)

    suspend fun logout(refreshToken: String) {
        request("POST", "/logout", JSONObject().put("refresh_token", refreshToken), authenticated = false)
    }

    suspend fun requestPasswordReset(mail: String): String =
        request("POST", "/forgot-password", JSONObject().put("mail", mail), authenticated = false)
            .str("message") ?: "If an account exists for this email, a reset link has been sent."

    // --- Messes ---

    suspend fun listMesses(): List<Mess> = try {
        request("GET", "/mess").optJSONArray("data").mapObjects(Mess::from)
    } catch (error: ApiException) {
        if (error.status == 404) emptyList() else throw error
    }

    suspend fun createMess(name: String): Mess =
        Mess.from(request("POST", "/mess", JSONObject().put("mess_name", name)).obj("data") ?: JSONObject())

    suspend fun listInvitations(): List<Invitation> =
        request("GET", "/mess/invitations").optJSONArray("data").mapObjects(Invitation::from)

    suspend fun listMembers(messId: String): List<Member> =
        request("GET", "/mess/$messId/members").optJSONArray("data").mapObjects(Member::from)

    /** Returns whether the invitation email was sent. */
    suspend fun sendInvitation(messId: String, email: String): Boolean {
        val data = request("POST", "/mess/$messId/invitations", JSONObject().put("invited_email", email)).obj("data")
        return data?.optBoolean("invitation_send", true) ?: true
    }

    suspend fun updateMemberRole(messId: String, userId: Int, role: String) {
        request("PATCH", "/mess/$messId/members/$userId", JSONObject().put("role", role))
    }

    suspend fun removeMember(messId: String, userId: Int) {
        request("DELETE", "/mess/$messId/members/$userId")
    }

    // --- Transactions ---

    suspend fun listTransactions(messId: String): List<Transaction> =
        request("GET", "/mess/$messId/all-transactions").optJSONArray("data").mapObjects(Transaction::from)

    suspend fun messBalance(messId: String): Double = request("GET", "/mess/$messId/total-balance").num("data")

    suspend fun cashIn(messId: String, payload: JSONObject) {
        request("POST", "/mess/$messId/cashin", payload)
    }

    suspend fun cashOut(messId: String, payload: JSONObject) {
        request("POST", "/mess/$messId/cashout", payload)
    }

    suspend fun updateTransaction(messId: String, transactionId: Int, payload: JSONObject) {
        request("PATCH", "/mess/$messId/$transactionId/update-transaction", payload)
    }

    suspend fun deleteTransaction(messId: String, transactionId: Int) {
        request("DELETE", "/mess/$messId/$transactionId")
    }

    suspend fun due(messId: String, userId: Int? = null, month: String? = null): Double =
        (request("GET", "/mess/$messId/due", query = mapOf("user_id" to userId?.toString(), "month" to month))
            .obj("data") ?: JSONObject()).num("due")

    suspend fun dueHistory(messId: String, userId: Int?): List<DueMonth> =
        request("GET", "/mess/$messId/due/history", query = mapOf("user_id" to userId?.toString()))
            .optJSONArray("data").mapObjects(DueMonth::from)

    suspend fun clearDue(messId: String, userId: Int, month: String) {
        request("POST", "/mess/$messId/due/clear", JSONObject().put("user_id", userId).put("month", month))
    }

    // --- Meals ---

    suspend fun listMeals(messId: String): List<MealRecord> =
        request("GET", "/mess/$messId/meals").optJSONArray("data").mapObjects(MealRecord::from)

    suspend fun mealTotal(messId: String, month: String): Int =
        (request("GET", "/mess/$messId/meals/total", query = mapOf("month" to month)).obj("data") ?: JSONObject())
            .int("total_meal_count")

    suspend fun mealRate(messId: String, month: String): MealRate {
        val data = request("GET", "/mess/$messId/meals/rate", query = mapOf("month" to month)).obj("data") ?: JSONObject()
        return MealRate(data.num("meal_rate"), data.num("total_cash_out"))
    }

    suspend fun createMeal(messId: String, userId: Int, date: String, count: Int) {
        request(
            "POST",
            "/mess/$messId/meals",
            JSONObject().put("meal_count", count).put("record_date", date).put("user_id", userId),
        )
    }

    suspend fun updateMeal(messId: String, mealId: Int, count: Int) {
        request("PATCH", "/mess/$messId/meals/$mealId", JSONObject().put("meal_count", count))
    }

    suspend fun deleteMeal(messId: String, mealId: Int) {
        request("DELETE", "/mess/$messId/meals/$mealId")
    }

    // --- Summary ---

    suspend fun monthlySummary(messId: String, month: String): MonthlySummary =
        MonthlySummary.from(request("GET", "/mess/$messId/summary", query = mapOf("month" to month)).obj("data") ?: JSONObject())

    // --- App updates ---

    /** Public: which app versions exist, and where the latest APK is. */
    suspend fun appVersion(): JSONObject =
        request("GET", "/app/version", authenticated = false).obj("data") ?: JSONObject()

    companion object {
        private val JSON = "application/json; charset=utf-8".toMediaType()

        private val AUTH_ROUTES = setOf(
            "/login", "/register", "/verify-email", "/google-login",
            "/refresh", "/logout", "/forgot-password", "/reset-password",
        )

        fun errorMessage(body: JSONObject, fallback: String): String {
            val errors = body.optJSONArray("errors")
            if (errors != null && errors.length() > 0) {
                val joined = (0 until errors.length())
                    .mapNotNull { errors.optJSONObject(it)?.str("message") }
                    .joinToString(" ")
                if (joined.isNotBlank()) return joined
            }
            return body.str("message")?.takeIf { it.isNotBlank() } ?: fallback
        }
    }
}
