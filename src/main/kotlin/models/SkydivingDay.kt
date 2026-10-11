package com.dar.daret_rev.models

import org.jetbrains.exposed.sql.*
import java.time.LocalDate
import org.jetbrains.exposed.sql.javatime.date

object SkydivingDay : Table("SkydivingDay") {
    val dayID = integer("dayID").autoIncrement()
    val personID = integer("personID").references(Persons.id)
    val date = date("date")
    val exercise = varchar("exercise", 50)
    val count = integer("count")
    val complexities = integer("complexities").default(0)
    val numScoreAll = varchar("numScoreAll", 50)
    val numScoreYear = varchar("numScoreYear", 50)
    val numScorePay = varchar("numScorePay", 50)

    override val primaryKey = PrimaryKey(dayID)
}