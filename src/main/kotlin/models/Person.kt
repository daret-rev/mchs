package com.dar.daret_rev.models

import org.jetbrains.exposed.sql.*

object Persons : Table("Persons") {
    val id = integer("id").autoIncrement()
    val name = varchar("name", 50)
    val scoreOfSkydiving =  integer("scoreOfSkydiving")
    val scoreOfSkydivingYear =  integer("scoreOfSkydivingYear")

    override val primaryKey = PrimaryKey(id)
}

data class PersonItem(
    val id: Int,
    val name: String,
    val scoreOfSkydiving: Int,
    val scoreOfSkydivingYear: Int
)