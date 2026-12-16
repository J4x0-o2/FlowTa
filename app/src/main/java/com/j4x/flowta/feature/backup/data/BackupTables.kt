package com.j4x.flowta.feature.backup.data

import com.j4x.flowta.database.Account
import com.j4x.flowta.database.Transaction_type
import com.j4x.flowta.database.Goal
import com.j4x.flowta.database.Debt
import com.j4x.flowta.database.User_transaction
import com.j4x.flowta.database.Internal_transfer
import com.j4x.flowta.database.Goal_contribution
import com.j4x.flowta.database.Debt_payment
import com.j4x.flowta.database.Integration_link
import com.j4x.flowta.feature.accounts.domain.model.AccountType
import com.j4x.flowta.feature.types.domain.model.TypeCategory
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Every row of every table. Parents come before the rows that reference them. */
data class BackupTables(
    val accounts: List<Account>,
    val types: List<Transaction_type>,
    val goals: List<Goal>,
    val debts: List<Debt>,
    val transactions: List<User_transaction>,
    val transfers: List<Internal_transfer>,
    val contributions: List<Goal_contribution>,
    val debtPayments: List<Debt_payment>,
    val links: List<Integration_link>,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("account", rows(accounts) { it.toJson() })
        .put("transaction_type", rows(types) { it.toJson() })
        .put("goal", rows(goals) { it.toJson() })
        .put("debt", rows(debts) { it.toJson() })
        .put("user_transaction", rows(transactions) { it.toJson() })
        .put("internal_transfer", rows(transfers) { it.toJson() })
        .put("goal_contribution", rows(contributions) { it.toJson() })
        .put("debt_payment", rows(debtPayments) { it.toJson() })
        .put("integration_link", rows(links) { it.toJson() })

    /** Ignores the order, which the database does not guarantee. */
    fun hasSameRowsAs(other: BackupTables): Boolean = allRows().zip(other.allRows()).all { (mine, theirs) ->
        mine.size == theirs.size && mine.toSet() == theirs.toSet()
    }

    private fun allRows(): List<List<Any>> =
        listOf(accounts, types, goals, debts, transactions, transfers, contributions, debtPayments, links)

    companion object {
        /** Throws [JSONException] when a table or a column is missing or has an unusable value. */
        fun fromJson(tables: JSONObject) = BackupTables(
            accounts = tables.rows("account") { it.toAccount() },
            types = tables.rows("transaction_type") { it.toTransactiontype() },
            goals = tables.rows("goal") { it.toGoal() },
            debts = tables.rows("debt") { it.toDebt() },
            transactions = tables.rows("user_transaction") { it.toUsertransaction() },
            transfers = tables.rows("internal_transfer") { it.toInternaltransfer() },
            contributions = tables.rows("goal_contribution") { it.toGoalcontribution() },
            debtPayments = tables.rows("debt_payment") { it.toDebtpayment() },
            links = tables.rows("integration_link") { it.toIntegrationlink() },
        )
    }
}

private fun <T> rows(rows: List<T>, toJson: (T) -> JSONObject): JSONArray =
    JSONArray().apply { rows.forEach { put(toJson(it)) } }

private fun <T> JSONObject.rows(table: String, read: (JSONObject) -> T): List<T> =
    getJSONArray(table).let { array -> List(array.length()) { read(array.getJSONObject(it)) } }

private fun JSONObject.text(column: String): String =
    if (isNull(column)) throw JSONException("Missing $column") else getString(column)

private fun JSONObject.integer(column: String): Long = getLong(column)

private fun JSONObject.real(column: String): Double =
    getDouble(column).also { if (!it.isFinite()) throw JSONException("Not a number: $column") }

private fun <T> JSONObject.optional(column: String, read: JSONObject.(String) -> T): T? =
    if (isNull(column)) null else read(column)

/** The app reads these columns with `valueOf`: an unknown name would crash it after the restore. */
private inline fun <reified E : Enum<E>> JSONObject.oneOf(column: String): String =
    text(column).also { name ->
        if (enumValues<E>().none { it.name == name }) throw JSONException("Unknown $column: $name")
    }

private fun Account.toJson() = JSONObject()
    .put("id", id)
    .put("name", name)
    .put("type", type)
    .put("balance", balance)
    .put("meta_amount", meta_amount ?: JSONObject.NULL)
    .put("meta_periodicity", meta_periodicity ?: JSONObject.NULL)
    .put("created_at", created_at)

private fun Transaction_type.toJson() = JSONObject()
    .put("id", id)
    .put("name", name)
    .put("category", category)
    .put("created_at", created_at)

private fun Goal.toJson() = JSONObject()
    .put("id", id)
    .put("name", name)
    .put("target_amount", target_amount)
    .put("current_amount", current_amount)
    .put("mode", mode)
    .put("periodicity", periodicity)
    .put("deadline", deadline ?: JSONObject.NULL)
    .put("created_at", created_at)

private fun Debt.toJson() = JSONObject()
    .put("id", id)
    .put("name", name)
    .put("creditor", creditor)
    .put("total_amount", total_amount)
    .put("balance", balance)
    .put("deadline", deadline ?: JSONObject.NULL)
    .put("reminder_frequency", reminder_frequency ?: JSONObject.NULL)
    .put("reminder_day", reminder_day ?: JSONObject.NULL)
    .put("reminder_date", reminder_date ?: JSONObject.NULL)
    .put("reminder_minute_of_day", reminder_minute_of_day ?: JSONObject.NULL)
    .put("paid_off_at", paid_off_at ?: JSONObject.NULL)
    .put("created_at", created_at)

private fun User_transaction.toJson() = JSONObject()
    .put("id", id)
    .put("amount", amount)
    .put("flow_type", flow_type)
    .put("transaction_type_id", transaction_type_id)
    .put("source_type_id", source_type_id ?: JSONObject.NULL)
    .put("account_id", account_id)
    .put("note", note ?: JSONObject.NULL)
    .put("created_at", created_at)
    .put("source_app", source_app ?: JSONObject.NULL)
    .put("external_id", external_id ?: JSONObject.NULL)

private fun Internal_transfer.toJson() = JSONObject()
    .put("id", id)
    .put("from_account_id", from_account_id)
    .put("to_account_id", to_account_id)
    .put("transfer_type_id", transfer_type_id ?: JSONObject.NULL)
    .put("amount", amount)
    .put("note", note ?: JSONObject.NULL)
    .put("created_at", created_at)

private fun Goal_contribution.toJson() = JSONObject()
    .put("id", id)
    .put("goal_id", goal_id)
    .put("from_account_id", from_account_id)
    .put("amount", amount)
    .put("note", note ?: JSONObject.NULL)
    .put("created_at", created_at)

private fun Debt_payment.toJson() = JSONObject()
    .put("id", id)
    .put("debt_id", debt_id)
    .put("from_account_id", from_account_id)
    .put("transaction_id", transaction_id ?: JSONObject.NULL)
    .put("amount", amount)
    .put("note", note ?: JSONObject.NULL)
    .put("created_at", created_at)

private fun Integration_link.toJson() = JSONObject()
    .put("source_app", source_app)
    .put("income_type_id", income_type_id)
    .put("cash_account_id", cash_account_id)
    .put("transfer_account_id", transfer_account_id)
    .put("created_at", created_at)

private fun JSONObject.toAccount() = Account(
    id = text("id"),
    name = text("name"),
    type = oneOf<AccountType>("type"),
    balance = real("balance"),
    meta_amount = optional("meta_amount") { real(it) },
    meta_periodicity = optional("meta_periodicity") { text(it) },
    created_at = integer("created_at")
)

private fun JSONObject.toTransactiontype() = Transaction_type(
    id = text("id"),
    name = text("name"),
    category = oneOf<TypeCategory>("category"),
    created_at = integer("created_at")
)

private fun JSONObject.toGoal() = Goal(
    id = text("id"),
    name = text("name"),
    target_amount = real("target_amount"),
    current_amount = real("current_amount"),
    mode = text("mode"),
    periodicity = text("periodicity"),
    deadline = optional("deadline") { integer(it) },
    created_at = integer("created_at")
)

private fun JSONObject.toDebt() = Debt(
    id = text("id"),
    name = text("name"),
    creditor = text("creditor"),
    total_amount = real("total_amount"),
    balance = real("balance"),
    deadline = optional("deadline") { integer(it) },
    reminder_frequency = optional("reminder_frequency") { text(it) },
    reminder_day = optional("reminder_day") { integer(it) },
    reminder_date = optional("reminder_date") { integer(it) },
    reminder_minute_of_day = optional("reminder_minute_of_day") { integer(it) },
    paid_off_at = optional("paid_off_at") { integer(it) },
    created_at = integer("created_at")
)

private fun JSONObject.toUsertransaction() = User_transaction(
    id = text("id"),
    amount = real("amount"),
    flow_type = text("flow_type"),
    transaction_type_id = text("transaction_type_id"),
    source_type_id = optional("source_type_id") { text(it) },
    account_id = text("account_id"),
    note = optional("note") { text(it) },
    created_at = integer("created_at"),
    source_app = optional("source_app") { text(it) },
    external_id = optional("external_id") { text(it) }
)

private fun JSONObject.toInternaltransfer() = Internal_transfer(
    id = text("id"),
    from_account_id = text("from_account_id"),
    to_account_id = text("to_account_id"),
    transfer_type_id = optional("transfer_type_id") { text(it) },
    amount = real("amount"),
    note = optional("note") { text(it) },
    created_at = integer("created_at")
)

private fun JSONObject.toGoalcontribution() = Goal_contribution(
    id = text("id"),
    goal_id = text("goal_id"),
    from_account_id = text("from_account_id"),
    amount = real("amount"),
    note = optional("note") { text(it) },
    created_at = integer("created_at")
)

private fun JSONObject.toDebtpayment() = Debt_payment(
    id = text("id"),
    debt_id = text("debt_id"),
    from_account_id = text("from_account_id"),
    transaction_id = optional("transaction_id") { text(it) },
    amount = real("amount"),
    note = optional("note") { text(it) },
    created_at = integer("created_at")
)

private fun JSONObject.toIntegrationlink() = Integration_link(
    source_app = text("source_app"),
    income_type_id = text("income_type_id"),
    cash_account_id = text("cash_account_id"),
    transfer_account_id = text("transfer_account_id"),
    created_at = integer("created_at")
)
