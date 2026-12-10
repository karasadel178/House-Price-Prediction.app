package com.example.ui.components

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private val usdFormat = NumberFormat.getCurrencyInstance(Locale.US).apply {
    maximumFractionDigits = 0
    minimumFractionDigits = 0
}

private val intFormat = NumberFormat.getIntegerInstance(Locale.US)

fun formatUsd(amount: Double): String = usdFormat.format(amount.roundToInt())

fun formatInt(value: Int): String = intFormat.format(value)

fun formatDecimal(value: Double, decimals: Int = 2): String =
    String.format(Locale.US, "%.${decimals}f", value)

fun formatPercent(fraction: Double, decimals: Int = 0): String =
    String.format(Locale.US, "%.${decimals}f%%", fraction * 100.0)
