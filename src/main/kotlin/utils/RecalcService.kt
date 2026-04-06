package com.dar.daret_rev.utils

import com.dar.daret_rev.models.Persons
import com.dar.daret_rev.models.SkydivingDay
import org.jetbrains.exposed.sql.SqlExpressionBuilder.greater
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.select
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.update
import java.time.LocalDate

data class RecalcResult(
    val success: Boolean,
    val message: String
)

object RecalcService {

    fun recalculate(
        currentReportDate: LocalDate,
        changes: Map<Int, Int>  // personId -> delta
    ): RecalcResult {
        return try {
            transaction {
                changes.forEach { (personId, delta) ->
                    // Найти все отчёты человека после даты отчёта
                    val laterReports = SkydivingDay.select {
                        (SkydivingDay.personID eq personId) and
                                (SkydivingDay.date greater currentReportDate)
                    }.toList()

                    // Для каждого отчёта обновить count и диапазоны
                    laterReports.forEach { report ->
                        val newTotalAll = shiftRange(report[SkydivingDay.numScoreAll], delta)
                        val newTotalYear = shiftRange(report[SkydivingDay.numScoreYear], delta)
                        val newTotalPay = shiftRange(report[SkydivingDay.numScorePay], delta)

                        SkydivingDay.update({ SkydivingDay.dayID eq report[SkydivingDay.dayID] }) {
                            it[SkydivingDay.numScoreAll] = newTotalAll
                            it[SkydivingDay.numScoreYear] = newTotalYear
                            it[SkydivingDay.numScorePay] = newTotalPay
                        }
                    }
                }
            }
            RecalcResult(true, "Отчёты обновлены")
        } catch (e: Exception) {
            RecalcResult(false, e.message ?: "Ошибка")
        }
    }

    private fun shiftRange(range: String, delta: Int): String {
        if (range.isEmpty()) return ""
        val parts = range.split("-")
        return if (parts.size == 1) {
            val num = parts[0].toIntOrNull() ?: return range
            (num + delta).toString()
        } else {
            val start = parts[0].toIntOrNull() ?: return range
            val end = parts[1].toIntOrNull() ?: return range
            "${start + delta}-${end + delta}"
        }
    }
}