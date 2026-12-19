package com.expensetracker.app.data.local

import com.expensetracker.app.domain.model.Account
import com.expensetracker.app.domain.model.AccountKind
import com.expensetracker.app.domain.model.Category
import com.expensetracker.app.domain.model.Transaction
import com.expensetracker.app.domain.model.TransactionType
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

private val zone: ZoneId = ZoneId.systemDefault()

fun Long.toLocalDateTime(): LocalDateTime =
    LocalDateTime.ofInstant(Instant.ofEpochMilli(this), zone)

fun LocalDateTime.toEpochMillis(): Long =
    this.atZone(zone).toInstant().toEpochMilli()

fun AccountEntity.toDomain(): Account = Account(
    id = id,
    name = name,
    kind = AccountKind.fromName(kind),
    isArchived = isArchived,
)

fun Account.toEntity(): AccountEntity = AccountEntity(
    id = id,
    name = name,
    kind = kind.name,
    isArchived = isArchived,
)

fun CategoryEntity.toDomain(): Category = Category(
    id = id,
    name = name,
    iconKey = iconKey,
    isDefault = isDefault,
)

fun Category.toEntity(): CategoryEntity = CategoryEntity(
    id = id,
    name = name,
    iconKey = iconKey,
    isDefault = isDefault,
)

fun TransactionEntity.toDomain(): Transaction = Transaction(
    id = id,
    type = TransactionType.fromName(type),
    amountMinor = amountMinor,
    accountId = accountId,
    toAccountId = toAccountId,
    categoryId = categoryId,
    note = note,
    occurredAt = occurredAtEpochMillis.toLocalDateTime(),
    createdAt = createdAtEpochMillis.toLocalDateTime(),
)

fun Transaction.toEntity(): TransactionEntity = TransactionEntity(
    id = id,
    type = type.name,
    amountMinor = amountMinor,
    accountId = accountId,
    toAccountId = toAccountId,
    categoryId = categoryId,
    note = note,
    occurredAtEpochMillis = occurredAt.toEpochMillis(),
    createdAtEpochMillis = createdAt.toEpochMillis(),
)
