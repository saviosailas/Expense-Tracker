package com.expensetracker.app.ui.util

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val german = Locale.GERMANY

private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", german)
private val dateFormatter = DateTimeFormatter.ofPattern("EEE, dd. MMM yyyy", german)
private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", german)
private val shortDateFormatter = DateTimeFormatter.ofPattern("dd. MMM", german)

fun YearMonth.label(): String = this.format(monthFormatter).replaceFirstChar { if (it.isLowerCase()) it.titlecase(german) else it.toString() }
fun LocalDateTime.dateLabel(): String = this.toLocalDate().format(dateFormatter)
fun LocalDateTime.timeLabel(): String = this.format(timeFormatter)
fun LocalDateTime.shortLabel(): String = this.format(DateTimeFormatter.ofPattern("dd. MMM, HH:mm", german))
fun LocalDate.shortLabel(): String = this.format(shortDateFormatter)
