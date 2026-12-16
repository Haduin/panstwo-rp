package pl.panstworp.persistence.tables

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.javatime.date

// Osoby i ich role (poseł, minister).

internal object PersonTable : Table("person") {
    val id = long("id").autoIncrement()
    val firstName = text("first_name")
    val secondName = text("second_name").nullable()
    val lastName = text("last_name")
    val firstLastName = text("first_last_name")
    val accusativeName = text("accusative_name").nullable()
    val birthDate = date("birth_date").nullable()
    override val primaryKey = PrimaryKey(id)
}

internal object PersonRoleTable : Table("person_role") {
    val id = long("id").autoIncrement()
    val personId = long("person_id")
    val kind = text("kind")
    val term = integer("term").nullable()
    val sourceId = text("source_id")
    val active = bool("active")
    val startedOn = date("started_on").nullable()
    val endedOn = date("ended_on").nullable()
    val endReason = text("end_reason").nullable()
    val endSource = text("end_source").nullable()
    val club = text("club").nullable()
    val districtNum = integer("district_num").nullable()
    val districtName = text("district_name").nullable()
    val voivodeship = text("voivodeship").nullable()
    val office = text("office").nullable()
    val rawResponseId = long("raw_response_id")
    override val primaryKey = PrimaryKey(id)
}

/** Rodzaje ról w `person_role.kind`. */
internal const val MP_ROLE = "mp"
internal const val MINISTER_ROLE = "minister"
