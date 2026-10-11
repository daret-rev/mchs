package com.dar.daret_rev.models

import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.javatime.date
import java.time.LocalDate

object Persons : Table("Persons") {
    val id = integer("id").autoIncrement()
    val name = varchar("name", 50)
    val position = varchar("position", 50)
    val scoreOfSkydiving =  integer("scoreOfSkydiving") // изначальное кол-во прыжков
    val scoreOfSkydivingYear =  integer("scoreOfSkydivingYear")
    val scoreOfSkydivingMonth = integer("scoreOfSkydivingMonth")
    val addedDate = date("addedDate").default(LocalDate.of(1900, 1, 1))

    override val primaryKey = PrimaryKey(id)
}

data class PersonItem(
    val id: Int,
    val name: String,
    val position: String,
    val scoreOfSkydiving: Int,
    val scoreOfSkydivingYear: Int?,
    val scoreOfSkydivingMonth: Int?,
    val addedDate: LocalDate
)