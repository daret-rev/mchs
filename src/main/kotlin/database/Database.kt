package com.dar.daret_rev.database

import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.transaction
import com.dar.daret_rev.models.Persons
import com.dar.daret_rev.models.SkydivingDay

fun initDatabase() {
    Database.connect("jdbc:sqlite:mchs.db", driver = "org.sqlite.JDBC")
    transaction {
        SchemaUtils.create(Persons, SkydivingDay)
    }
}