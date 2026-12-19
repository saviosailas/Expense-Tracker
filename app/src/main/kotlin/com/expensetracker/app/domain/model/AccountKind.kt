package com.expensetracker.app.domain.model

/**
 * Coarse account category used to make transfer/withdrawal behavior "intelligent" by default.
 * - CASH: physical cash in hand / wallet
 * - BANK: current/savings/checking accounts (including UPI-linked bank)
 * - CARD: credit or debit card account
 * - SAVINGS: FD/RD or other savings instruments
 * - DIGITAL_WALLET: wallets like Paytm/PhonePe wallet balance
 */
enum class AccountKind(val label: String) {
    CASH("Cash"),
    BANK("Bank account"),
    CARD("Credit/Debit card"),
    SAVINGS("Savings / FD"),
    DIGITAL_WALLET("Digital wallet");

    companion object {
        fun fromName(name: String): AccountKind =
            entries.firstOrNull { it.name == name } ?: BANK
    }
}
