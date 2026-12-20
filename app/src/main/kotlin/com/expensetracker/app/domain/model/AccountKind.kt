package com.expensetracker.app.domain.model

/**
 * Coarse account type used to drive transfer rules and reporting.
 * - CASH: physical cash. Moving money from BANK -> CASH is a cash withdrawal (transfer).
 * - BANK: checking/current/savings-like bank accounts (UPI, card debits are expenses from here).
 * - CARD: credit card (paying the bill is a transfer from BANK -> CARD).
 * - WALLET: prepaid wallet.
 * - SAVINGS: longer-term savings/FD style accounts (transfers in/out, not daily spend).
 */
enum class AccountKind(val label: String) {
    CASH("Bargeld"),
    BANK("Bankkonto"),
    CARD("Karte"),
    WALLET("Wallet"),
    SAVINGS("Sparen");

    companion object {
        fun fromRaw(raw: String): AccountKind = when (raw) {
            "DIGITAL_WALLET" -> WALLET
            else -> entries.firstOrNull { it.name == raw } ?: BANK
        }

        fun fromName(raw: String): AccountKind = fromRaw(raw)
    }
}
