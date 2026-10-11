package com.dar.daret_rev.database

import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.update
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import com.dar.daret_rev.models.Persons
import com.dar.daret_rev.models.SkydivingDay
import org.jetbrains.exposed.sql.Table

fun initDatabase() {
    Database.connect("jdbc:sqlite:mchs.db", driver = "org.sqlite.JDBC")
    transaction {
        SchemaUtils.createMissingTablesAndColumns(Persons, SkydivingDay, AppMigrations)

        val baselineMigration = "baseline-counter-v1"
        val alreadyMigrated = AppMigrations.selectAll()
            .any { it[AppMigrations.name] == baselineMigration }
        if (!alreadyMigrated) {
            val recordedJumpsByPerson = SkydivingDay.selectAll()
                .groupBy { it[SkydivingDay.personID] }
                .mapValues { (_, records) -> records.sumOf { it[SkydivingDay.count] } }

            Persons.selectAll().forEach { person ->
                val personId = person[Persons.id]
                val initialCount = (person[Persons.scoreOfSkydiving] -
                    recordedJumpsByPerson.getOrDefault(personId, 0)).coerceAtLeast(0)
                Persons.update({ Persons.id eq personId }) {
                    it[Persons.scoreOfSkydiving] = initialCount
                }
            }

            AppMigrations.insert {
                it[name] = baselineMigration
            }
        }
    }
}

private object AppMigrations : Table("AppMigrations") {
    val id = integer("id").autoIncrement()
    val name = varchar("name", 100).uniqueIndex()

    override val primaryKey = PrimaryKey(id)
}