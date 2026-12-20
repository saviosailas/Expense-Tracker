package com.expensetracker.app.ui.util

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private fun locale(): Locale = Locale.getDefault()

private fun monthFormatter() = DateTimeFormatter.ofPattern("MMMM yyyy", locale())
private fun dateFormatter() = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", locale())
private fun timeFormatter() = DateTimeFormatter.ofPattern("HH:mm", locale())
private fun shortDateFormatter() = DateTimeFormatter.ofPattern("dd MMM", locale())
private fun shortDateTimeFormatter() = DateTimeFormatter.ofPattern("dd MMM, HH:mm", locale())

fun YearMonth.label(): String = format(monthFormatter()).replaceFirstChar {
    val l = locale()
    if (it.isLowerCase()) it.titlecase(l) else it.toString()
}
fun LocalDateTime.dateLabel(): String = toLocalDate().format(dateFormatter())
fun LocalDateTime.timeLabel(): String = format(timeFormatter())
fun LocalDateTime.shortLabel(): String = format(shortDateTimeFormatter())
fun LocalDate.shortLabel(): String = format(shortDateFormatter())
