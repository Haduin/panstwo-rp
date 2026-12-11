package pl.panstworp.api.models

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Problem(val message: String)

@Serializable
data class Health(val status: AppStatus, val database: DatabaseStatus)

@Serializable
enum class AppStatus { @SerialName("ok") OK, @SerialName("degraded") DEGRADED }

@Serializable
enum class DatabaseStatus { @SerialName("up") UP, @SerialName("down") DOWN }
