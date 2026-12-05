package pl.panstworp.persistence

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
    override val primaryKey = PrimaryKey(term, number)
}
