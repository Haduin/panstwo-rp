package pl.panstworp.api.di

import io.ktor.server.application.Application
import io.ktor.server.application.install
import kotlinx.coroutines.CoroutineScope
import org.jetbrains.exposed.v1.jdbc.Database
import org.koin.core.module.Module
import org.koin.dsl.module
import org.koin.ktor.plugin.Koin
import pl.panstworp.api.services.BudgetService
import pl.panstworp.api.services.GovernmentService
import pl.panstworp.api.services.ImportService
import pl.panstworp.api.services.NightlyImport
import pl.panstworp.api.services.ProcessService
import pl.panstworp.api.services.PublicFinanceService
import pl.panstworp.api.services.SourceService
import pl.panstworp.api.services.VotingService
import pl.panstworp.importbudget.ConsumerPriceImport
import pl.panstworp.importbudget.PublicFinanceSeriesImport
import pl.panstworp.importbudget.TrezorImport
import pl.panstworp.importcore.RawFetcher
import pl.panstworp.importcore.SourceClient
import pl.panstworp.importeli.EliImport
import pl.panstworp.importeli.GovernmentImport
import pl.panstworp.importsejm.MpImport
import pl.panstworp.importsejm.SejmImport
import pl.panstworp.persistence.repositories.BudgetRepository
import pl.panstworp.persistence.repositories.ExposedBudgetRepository
import pl.panstworp.persistence.repositories.ExposedGovernmentRepository
import pl.panstworp.persistence.repositories.ExposedImportRunRepository
import pl.panstworp.persistence.repositories.ExposedParliamentRepository
import pl.panstworp.persistence.repositories.ExposedProcessRepository
import pl.panstworp.persistence.repositories.ExposedPriceIndexRepository
import pl.panstworp.persistence.repositories.ExposedPublicFinanceRepository
import pl.panstworp.persistence.repositories.ExposedRawResponseRepository
import pl.panstworp.persistence.repositories.GovernmentRepository
import pl.panstworp.persistence.repositories.ImportRunRepository
import pl.panstworp.persistence.repositories.ParliamentRepository
import pl.panstworp.persistence.repositories.ProcessRepository
import pl.panstworp.persistence.repositories.PriceIndexRepository
import pl.panstworp.persistence.repositories.PublicFinanceRepository
import pl.panstworp.persistence.repositories.RawResponseRepository
import java.time.Clock

/** Ustawienia nocnego importu: kadencja i rok. */
data class NightlyImportSettings(val term: Int, val year: Int)

/**
 * Graf zależności: repozytoria Exposed, importy, serwisy API.
 * [sourceClient] i [clock] z parametru, żeby testy podstawiały nagrania i stały zegar; [scope]: zasięg importów w tle (aplikacja).
 */
fun appModule(database: Database, sourceClient: SourceClient, clock: Clock, scope: CoroutineScope, nightly: NightlyImportSettings): Module = module {
    single { database }
    single { clock }
    single { sourceClient }

    // repozytoria
    single<ImportRunRepository> { ExposedImportRunRepository(get()) }
    single<RawResponseRepository> { ExposedRawResponseRepository(get()) }
    single<ProcessRepository> { ExposedProcessRepository(get()) }
    single<ParliamentRepository> { ExposedParliamentRepository(get()) }
    single<GovernmentRepository> { ExposedGovernmentRepository(get()) }
    single<BudgetRepository> { ExposedBudgetRepository(get()) }
    single<PublicFinanceRepository> { ExposedPublicFinanceRepository(get()) }
    single<PriceIndexRepository> { ExposedPriceIndexRepository(get()) }

    // importy
    single { RawFetcher(get(), get()) }
    single { SejmImport(get(), get(), get(), get(), get()) }
    single { MpImport(get(), get(), get(), get()) }
    single { EliImport(get(), get(), get(), get(), clock = get()) }
    single { GovernmentImport(get(), get(), get(), get(), clock = get()) }
    single { TrezorImport(get(), get(), get(), get()) }
    single { PublicFinanceSeriesImport(get(), get(), get(), get()) }
    single { ConsumerPriceImport(get(), get(), get(), get()) }

    // serwisy
    single { ImportService(get(), get(), get(), get(), get(), get(), get(), get(), scope, get()) }
    single { NightlyImport(get(), get(), nightly.term, nightly.year) }
    single { ProcessService(get(), get()) }
    single { VotingService(get()) }
    single { GovernmentService(get()) }
    single { SourceService(get()) }
    single { BudgetService(get(), get()) }
    single { PublicFinanceService(get()) }
}

fun Application.configureDI(module: Module) {
    install(Koin) { modules(module) }
}
