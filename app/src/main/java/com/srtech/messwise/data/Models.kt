package com.srtech.messwise.data

import org.json.JSONArray
import org.json.JSONObject

fun JSONObject.str(key: String): String? =
    if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }

fun JSONObject.num(key: String): Double {
    if (!has(key) || isNull(key)) return 0.0
    return when (val value = opt(key)) {
        is Number -> value.toDouble()
        is String -> value.toDoubleOrNull() ?: 0.0
        else -> 0.0
    }
}

fun JSONObject.int(key: String): Int = num(key).toInt()

fun JSONObject.obj(key: String): JSONObject? = if (!has(key) || isNull(key)) null else optJSONObject(key)

fun <T> JSONArray?.mapObjects(transform: (JSONObject) -> T): List<T> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { index -> optJSONObject(index)?.let(transform) }
}

data class User(
    val userId: Int,
    val firstName: String?,
    val lastName: String?,
    val mail: String?,
) {
    val fullName: String get() = listOfNotNull(firstName, lastName).joinToString(" ")

    fun toJson(): JSONObject = JSONObject()
        .put("user_id", userId)
        .put("first_name", firstName ?: JSONObject.NULL)
        .put("last_name", lastName ?: JSONObject.NULL)
        .put("mail", mail ?: JSONObject.NULL)

    companion object {
        fun from(json: JSONObject) = User(
            userId = json.int("user_id"),
            firstName = json.str("first_name"),
            lastName = json.str("last_name"),
            mail = json.str("mail"),
        )
    }
}

fun personName(user: User?): String =
    user?.fullName?.takeIf { it.isNotBlank() } ?: user?.mail ?: "Member"

data class Mess(
    val messId: String,
    val messName: String,
    val messCode: String?,
    val role: String,
    val membershipId: Int?,
) {
    companion object {
        fun from(json: JSONObject) = Mess(
            messId = json.str("mess_id") ?: "",
            messName = json.str("mess_name") ?: "",
            messCode = json.str("mess_code"),
            role = json.str("role") ?: "MEMBER",
            membershipId = if (json.has("membership_id")) json.int("membership_id") else null,
        )
    }
}

data class Invitation(
    val invitationId: Int,
    val messName: String?,
    val messCode: String?,
    val invitedBy: User?,
) {
    companion object {
        fun from(json: JSONObject) = Invitation(
            invitationId = json.int("invitation_id"),
            messName = json.obj("mess")?.str("mess_name"),
            messCode = json.obj("mess")?.str("mess_code"),
            invitedBy = json.obj("invited_by")?.let(User::from),
        )
    }
}

data class Member(
    val membershipId: Int,
    val role: String,
    val joinedAt: String,
    val user: User,
) {
    companion object {
        fun from(json: JSONObject) = Member(
            membershipId = json.int("membership_id"),
            role = json.str("role") ?: "MEMBER",
            joinedAt = json.str("joined_at") ?: "",
            user = json.obj("user")?.let(User::from) ?: User(json.int("user_id"), null, null, null),
        )
    }
}

data class Transaction(
    val transactionId: Int,
    val type: String,
    val amount: Double,
    val category: String?,
    val description: String?,
    val date: String,
    val userId: Int,
    val user: User?,
) {
    val isCashIn: Boolean get() = type == "CASH_IN"

    companion object {
        fun from(json: JSONObject) = Transaction(
            transactionId = json.int("transaction_id"),
            type = json.str("transaction_type") ?: "CASH_IN",
            amount = json.num("amount"),
            category = json.str("category"),
            description = json.str("description"),
            date = json.str("transaction_date") ?: "",
            userId = json.int("user_id"),
            user = json.obj("user")?.let(User::from),
        )
    }
}

data class MealRecord(
    val mealId: Int,
    val userId: Int,
    val recordDate: String,
    val mealCount: Int,
    val user: User?,
) {
    val dayKey: String get() = recordDate.take(10)
    val monthKey: String get() = recordDate.take(7)

    companion object {
        fun from(json: JSONObject) = MealRecord(
            mealId = json.int("meal_id"),
            userId = json.int("user_id"),
            recordDate = json.str("record_date") ?: "",
            mealCount = json.int("meal_count"),
            user = json.obj("user")?.let(User::from),
        )
    }
}

data class MealRate(val mealRate: Double, val totalCashOut: Double)

data class DueMonth(
    val month: String,
    val totalMealCount: Int,
    val mealCost: Double,
    val totalCashIn: Double,
    val totalCleared: Double,
    val due: Double,
) {
    companion object {
        fun from(json: JSONObject) = DueMonth(
            month = json.str("month") ?: "",
            totalMealCount = json.int("total_meal_count"),
            mealCost = json.num("meal_cost"),
            totalCashIn = json.num("total_cash_in"),
            totalCleared = json.num("total_cleared"),
            due = json.num("due"),
        )
    }
}

data class SummaryTotals(
    val cashIn: Double,
    val expenses: Double,
    val openingBalance: Double,
    val balance: Double,
    val avgExpensePerDay: Double,
    val totalMeals: Int,
    val mealRate: Double,
    val memberCount: Int,
    val activeMembers: Int,
    val avgContribution: Double,
)

data class SummaryPrevious(val cashIn: Double, val expenses: Double, val balance: Double)

data class BreakdownItem(val name: String, val amount: Double, val percent: Double)

data class DailyItem(val day: Int, val cashIn: Double, val cashOut: Double, val balance: Double)

data class SummaryMember(
    val userId: Int,
    val name: String,
    val mealCount: Int,
    val mealCost: Double,
    val given: Double,
    val cleared: Double,
    val due: Double,
)

data class MonthlySummary(
    val messName: String,
    val month: String,
    val days: Int,
    val elapsed: Int,
    val isCurrent: Boolean,
    val canViewAll: Boolean,
    val totals: SummaryTotals,
    val previous: SummaryPrevious,
    val daily: List<DailyItem>,
    val breakdown: List<BreakdownItem>,
    val members: List<SummaryMember>,
) {
    companion object {
        fun from(json: JSONObject): MonthlySummary {
            val totals = json.obj("totals") ?: JSONObject()
            val previous = json.obj("previous") ?: JSONObject()
            return MonthlySummary(
                messName = json.str("mess_name") ?: "",
                month = json.str("month") ?: "",
                days = json.int("days"),
                elapsed = json.int("elapsed"),
                isCurrent = json.optBoolean("isCurrent"),
                canViewAll = json.optBoolean("can_view_all"),
                totals = SummaryTotals(
                    cashIn = totals.num("cash_in"),
                    expenses = totals.num("expenses"),
                    openingBalance = totals.num("opening_balance"),
                    balance = totals.num("balance"),
                    avgExpensePerDay = totals.num("avg_expense_per_day"),
                    totalMeals = totals.int("total_meals"),
                    mealRate = totals.num("meal_rate"),
                    memberCount = totals.int("member_count"),
                    activeMembers = totals.int("active_members"),
                    avgContribution = totals.num("avg_contribution"),
                ),
                previous = SummaryPrevious(
                    cashIn = previous.num("cash_in"),
                    expenses = previous.num("expenses"),
                    balance = previous.num("balance"),
                ),
                daily = json.optJSONArray("daily").mapObjects {
                    DailyItem(it.int("day"), it.num("cash_in"), it.num("cash_out"), it.num("balance"))
                },
                breakdown = json.optJSONArray("breakdown").mapObjects {
                    BreakdownItem(it.str("name") ?: "Others", it.num("amount"), it.num("percent"))
                },
                members = json.optJSONArray("members").mapObjects {
                    SummaryMember(
                        userId = it.int("user_id"),
                        name = it.str("name") ?: "Member",
                        mealCount = it.int("meal_count"),
                        mealCost = it.num("meal_cost"),
                        given = it.num("given"),
                        cleared = it.num("cleared"),
                        due = it.num("due"),
                    )
                },
            )
        }
    }
}

object Roles {
    const val ADMIN = "ADMIN"
    const val MEMBER = "MEMBER"
    const val MEAL_MANAGER = "MEAL_MANAGER"
    const val FUND_MANAGER = "FUND_MANAGER"

    fun label(role: String?): String = when (role) {
        ADMIN -> "Admin"
        MEMBER -> "Member"
        MEAL_MANAGER -> "Meal Manager"
        FUND_MANAGER -> "Fund Manager"
        else -> role ?: "Member"
    }
}
