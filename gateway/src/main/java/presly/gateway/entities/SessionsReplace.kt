package presly.gateway.entities

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One entry of Discord's SESSIONS_REPLACE event: the activities each of your sessions currently shows. */
@Serializable
data class SessionReplaceEntry(
    @SerialName("session_id")
    val sessionId: String? = null,
    @SerialName("activities")
    val activities: List<SessionActivity> = emptyList(),
)

@Serializable
data class SessionActivity(
    @SerialName("name")
    val name: String? = null,
    @SerialName("type")
    val type: Int? = null,
    @SerialName("application_id")
    val applicationId: String? = null,
)
