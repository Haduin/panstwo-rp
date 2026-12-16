@file:OptIn(ExperimentalSerializationApi::class)

package pl.panstworp.api.models

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.EncodeDefault.Mode.NEVER
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import pl.panstworp.persistence.repositories.StoredMinisterRole

/**
 * Urząd osoby w Radzie Ministrów z postanowień Prezydenta. `startedOn` brak: powołanie sprzed zakresu danych (od 2023 r.);
 * `endedOn` brak: urząd sprawowany dziś, inaczej dzień odwołania (tego dnia urząd sprawuje już następca). `source`: ELI postanowienia (M.P.),
 * które urząd otwiera (albo zamyka, gdy powołanie jest sprzed zakresu danych); `endSource`: ELI postanowienia, które urząd zamyka (odwołanie albo powołanie nowego premiera).
 */
@Serializable
data class MinisterRoleDto(
    val office: String,
    val person: String,
    @EncodeDefault(NEVER) val startedOn: String? = null,
    @EncodeDefault(NEVER) val endedOn: String? = null,
    val source: String,
    @EncodeDefault(NEVER) val endSource: String? = null,
)

fun StoredMinisterRole.toDto() = MinisterRoleDto(office, person, startedOn?.toString(), endedOn?.toString(), source, endSource)
