package com.expensetracker.app.ui.util

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())
private val dateFormatter = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.getDefault())
private val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a", Locale.getDefault())
private val shortDateFormatter = DateTimeFormatter.ofPattern("dd MMM", Locale.getDefault())

fun YearMonth.label(): String = this.format(monthFormatter)
fun LocalDateTime.dateLabel(): String = this.toLocalDate().format(dateFormatter)
fun LocalDateTime.timeLabel(): String = this.format(timeFormatter)
fun LocalDateTime.shortLabel(): String = this.format(DateTimeFormatter.ofPattern("dd MMM, hh:mm a", Locale.getDefault()))
fun LocalDate.shortLabel(): String = this.format(shortDateFormatter)
