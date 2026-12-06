package pl.panstworp.persistence

import org.jetbrains.exposed.v1.core.DecimalColumnType
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.javatime.date
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone
import org.jetbrains.exposed.v1.json.jsonb

internal object ImportRunTable : Table("import_run") {
    val id = long("id").autoIncrement()
    val sourceName = text("source")
    val mode = text("mode")
    val startedAt = timestampWithTimeZone("started_at")
    val finishedAt = timestampWithTimeZone("finished_at").nullable()
    val recordCount = integer("record_count").nullable()
    override val primaryKey = PrimaryKey(id)
}

internal object ImportErrorTable : Table("import_error") {
    val id = long("id").autoIncrement()
    val runId = long("run_id")
    val key = text("key")
    val message = text("message")
    override val primaryKey = PrimaryKey(id)
}

internal object RawResponseTable : Table("raw_response") {
    val id = long("id").autoIncrement()
    val runId = long("run_id").nullable()
    val sourceName = text("source")
    val resource = text("resource")
    val url = text("url")
    val fetchedAt = timestampWithTimeZone("fetched_at")
    val status = integer("status")
    val contentType = text("content_type").nullable()
    val bodyJson = jsonb<String>("body_json", { it }, { it }).nullable()
    val bodyBytes = binary("body_bytes").nullable()
    override val primaryKey = PrimaryKey(id)
}

internal object LegislativeProcessTable : Table("legislative_process") {
    val term = integer("term")
    val number = text("number")
    val title = text("title")
    val proposer = text("proposer")
    val receivedOn = date("received_on").nullable()
    val passedOn = date("passed_on").nullable()
    val signedOn = date("signed_on").nullable()
    val changedAt = timestampWithTimeZone("changed_at").nullable()
    val fetchedAt = timestampWithTimeZone("fetched_at")
    val rawResponseId = long("raw_response_id")
    val status = text("status").nullable()
    val eli = text("eli").nullable()
    override val primaryKey = PrimaryKey(term, number)
}

internal object StageTable : Table("stage") {
    val id = long("id").autoIncrement()
    val term = integer("term")
    val number = text("number")
    val parentId = long("parent_id").nullable()
    val position = integer("position")
    val date = date("stage_date").nullable()
    val type = text("type").nullable()
    val name = text("name")
    val decision = text("decision").nullable()
    val printNumber = text("print_number").nullable()
    val votingYes = integer("voting_yes").nullable()
    val votingNo = integer("voting_no").nullable()
    val votingAbstain = integer("voting_abstain").nullable()
    override val primaryKey = PrimaryKey(id)
}

internal object LegalActTable : Table("legal_act") {
    val eli = text("eli")
    val title = text("title")
    val publishedIn = text("published_in").nullable()
    val status = text("status").nullable()
    val promulgatedOn = date("promulgated_on").nullable()
    val entryIntoForce = date("entry_into_force").nullable()
    val executiveActs = integer("executive_acts")
    val tribunalRulings = integer("tribunal_rulings")
    val isapId = text("isap_id").nullable()
    val rawResponseId = long("raw_response_id")
    override val primaryKey = PrimaryKey(eli)
}

internal object AmendmentTable : Table("amendment") {
    val term = integer("term")
    val number = text("number")
    val eli = text("eli")
    val entryIntoForce = date("entry_into_force").nullable()
    override val primaryKey = PrimaryKey(term, number, eli)
}

internal object CitationTable : Table("citation") {
    val term = integer("term")
    val number = text("number")
    val eli = text("eli")
    override val primaryKey = PrimaryKey(term, number, eli)
}

internal object OsrTable : Table("osr") {
    val term = integer("term")
    val number = text("number")
    val years = array<Int>("years")
    val rawText = text("raw_text")
    override val primaryKey = PrimaryKey(term, number)
}

internal object OsrRowTable : Table("osr_row") {
    val id = long("id").autoIncrement()
    val term = integer("term")
    val number = text("number")
    val position = integer("position")
    val section = text("section")
    val label = text("label")
    val amounts = array("amounts", DecimalColumnType(20, 3))
    val total = decimal("total", 20, 3)
    override val primaryKey = PrimaryKey(id)
}
