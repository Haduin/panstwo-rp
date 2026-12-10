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
    val votingSitting = integer("voting_sitting").nullable()
    val votingNumber = integer("voting_number").nullable()
    val rapporteurMpId = integer("rapporteur_mp_id").nullable()
    val rapporteurName = text("rapporteur_name").nullable()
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

internal object BudgetItemTable : Table("budget_item") {
    val id = long("id").autoIncrement()
    val report = text("report")
    val year = integer("year")
    val month = integer("month")
    val disposerId = integer("disposer_id")
    val aggregate = bool("aggregate")
    val part = text("part")
    val division = text("division")
    val chapter = text("chapter")
    val paragraph = text("paragraph")
    val plan = decimal("plan", 18, 2)
    val executed = decimal("executed", 18, 2)
    val rawResponseId = long("raw_response_id")
    override val primaryKey = PrimaryKey(id)
}

internal object BudgetMonthlyTotalView : Table("budget_monthly_total") {
    val year = integer("year")
    val month = integer("month")
    val revenuePlan = decimal("revenue_plan", 18, 2)
    val revenueExecuted = decimal("revenue_executed", 18, 2)
    val expenditurePlan = decimal("expenditure_plan", 18, 2)
    val expenditureExecuted = decimal("expenditure_executed", 18, 2)
    val deficitPlan = decimal("deficit_plan", 18, 2)
    val deficitExecuted = decimal("deficit_executed", 18, 2)
}

internal object BudgetRevenueBySourceView : Table("budget_revenue_by_source") {
    val year = integer("year")
    val month = integer("month")
    val revenueSource = text("source")
    val plan = decimal("plan", 18, 2)
    val executed = decimal("executed", 18, 2)
}

internal object BudgetExpenditureByDivisionView : Table("budget_expenditure_by_division") {
    val year = integer("year")
    val month = integer("month")
    val division = text("division")
    val name = text("name").nullable()
    val plan = decimal("plan", 18, 2)
    val executed = decimal("executed", 18, 2)
}

internal object BudgetTransferView : Table("budget_transfer") {
    val year = integer("year")
    val month = integer("month")
    val recipient = text("recipient")
    val plan = decimal("plan", 18, 2)
    val executed = decimal("executed", 18, 2)
}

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
    val club = text("club").nullable()
    val districtNum = integer("district_num").nullable()
    val districtName = text("district_name").nullable()
    val voivodeship = text("voivodeship").nullable()
    val office = text("office").nullable()
    val rawResponseId = long("raw_response_id")
    override val primaryKey = PrimaryKey(id)
}

internal object ClubTable : Table("club") {
    val term = integer("term")
    val id = text("id")
    val name = text("name")
    override val primaryKey = PrimaryKey(term, id)
}

internal object ClubMemberTable : Table("club_member") {
    val term = integer("term")
    val clubId = text("club_id")
    val mpId = integer("mp_id")
    val function = text("function").nullable()
    val joinDate = date("join_date").nullable()
    override val primaryKey = PrimaryKey(term, clubId, mpId)
}

internal object CommitteeTable : Table("committee") {
    val term = integer("term")
    val code = text("code")
    val name = text("name")
    val nameGenitive = text("name_genitive").nullable()
    val type = text("type")
    val scope = text("scope").nullable()
    val appointmentDate = date("appointment_date").nullable()
    val compositionDate = date("composition_date").nullable()
    override val primaryKey = PrimaryKey(term, code)
}

internal object CommitteeMemberTable : Table("committee_member") {
    val term = integer("term")
    val code = text("code")
    val mpId = integer("mp_id")
    val club = text("club").nullable()
    val function = text("function").nullable()
    val joinDate = date("join_date").nullable()
    override val primaryKey = PrimaryKey(term, code, mpId)
}

internal object VotingTable : Table("voting") {
    val term = integer("term")
    val sitting = integer("sitting")
    val number = integer("number")
    val sittingDay = integer("sitting_day")
    val votedAt = timestampWithTimeZone("voted_at")
    val kind = text("kind")
    val title = text("title")
    val topic = text("topic").nullable()
    val description = text("description").nullable()
    val majorityType = text("majority_type").nullable()
    val majorityVotes = integer("majority_votes").nullable()
    val yes = integer("yes")
    val no = integer("no")
    val abstain = integer("abstain")
    val notParticipating = integer("not_participating")
    val totalVoted = integer("total_voted")
    val votingOptions = jsonb<String>("options", { it }, { it }).nullable()
    val rawResponseId = long("raw_response_id")
    override val primaryKey = PrimaryKey(term, sitting, number)
}

internal object VoteTable : Table("vote") {
    val term = integer("term")
    val sitting = integer("sitting")
    val number = integer("number")
    val mpId = integer("mp_id")
    val club = text("club").nullable()
    val vote = text("vote")
    val listVotes = jsonb<String>("list_votes", { it }, { it }).nullable()
    override val primaryKey = PrimaryKey(term, sitting, number, mpId)
}

internal object SponsorTable : Table("sponsor") {
    val term = integer("term")
    val number = text("number")
    val position = integer("position")
    val name = text("name")
    val mpId = integer("mp_id").nullable()
    val representative = bool("representative")
    override val primaryKey = PrimaryKey(term, number, position)
}

internal object GovernmentRepresentativeTable : Table("government_representative") {
    val term = integer("term")
    val number = text("number")
    val position = integer("position")
    val office = text("office")
    val mention = text("mention")
    override val primaryKey = PrimaryKey(term, number, position)
}
