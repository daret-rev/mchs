package com.dar.daret_rev.models

import org.jetbrains.exposed.sql.*

object SkydivingDay : Table("SkydivingDay") {
    val dayID = integer("dayID").autoIncrement()
    val personID = integer("personID").references(Persons.id)
    val date = varchar("date", 20)
    val exercise = varchar("exercise", 50)
    val count = integer("count")
    val numScoreAll = varchar("numScoreAll", 50)
    val numScoreYear = varchar("numScoreYear", 50)
    val numScorePay = varchar("numScorePay", 50)

    override val primaryKey = PrimaryKey(dayID)
}