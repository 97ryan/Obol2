package app.obol.data.local

import app.obol.domain.model.Category
import app.obol.domain.model.IntervalUnit
import app.obol.domain.model.PeriodicExpense
import app.obol.domain.model.Transaction
import app.obol.domain.model.TransactionType
import java.math.BigDecimal
import java.time.LocalDate

fun TransactionEntity.toDomain() = Transaction(
    id = id,
    amountCents = amountCents,
    type = runCatching { TransactionType.valueOf(type) }.getOrDefault(TransactionType.EXPENSE),
    categoryId = categoryId,
    note = note,
    date = LocalDate.ofEpochDay(dateEpochDay),
    createdAtMillis = createdAt,
    periodicExpenseId = periodicExpenseId,
)

fun Transaction.toEntity() = TransactionEntity(
    id = id,
    amountCents = amountCents,
    type = type.name,
    categoryId = categoryId,
    note = note,
    dateEpochDay = date.toEpochDay(),
    createdAt = createdAtMillis,
    periodicExpenseId = periodicExpenseId,
)

fun CategoryEntity.toDomain() = Category(
    id = id,
    name = name,
    iconKey = iconKey,
    colorIndex = colorIndex,
    sortOrder = sortOrder,
    isHidden = isHidden,
)

fun Category.toEntity() = CategoryEntity(
    id = id,
    name = name,
    iconKey = iconKey,
    colorIndex = colorIndex,
    sortOrder = sortOrder,
    isHidden = isHidden,
)

fun PeriodicExpenseEntity.toDomain() = PeriodicExpense(
    id = id,
    name = name,
    totalCostCents = totalCostCents,
    categoryId = categoryId,
    intervalValue = BigDecimal(intervalValue),
    intervalUnit = runCatching { IntervalUnit.valueOf(intervalUnit) }.getOrDefault(IntervalUnit.MONTHS),
    startDate = LocalDate.ofEpochDay(startEpochDay),
    endDate = endEpochDay?.let(LocalDate::ofEpochDay),
    lastPurchaseDate = lastPurchaseEpochDay?.let(LocalDate::ofEpochDay),
    note = note,
    createdAtMillis = createdAt,
)

fun PeriodicExpense.toEntity() = PeriodicExpenseEntity(
    id = id,
    name = name,
    totalCostCents = totalCostCents,
    categoryId = categoryId,
    intervalValue = intervalValue.stripTrailingZeros().toPlainString(),
    intervalUnit = intervalUnit.name,
    startEpochDay = startDate.toEpochDay(),
    endEpochDay = endDate?.toEpochDay(),
    lastPurchaseEpochDay = lastPurchaseDate?.toEpochDay(),
    note = note,
    createdAt = createdAtMillis,
)
