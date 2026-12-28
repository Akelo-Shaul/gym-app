package app.gym.data

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.content.TextContent
import io.ktor.http.isSuccess
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlin.time.Clock

/** Who is signed in. [access] is good for an hour, then [refresh] gets the next pair. */
@Serializable
data class Login(val id: String, val email: String, val access: String, val refresh: String, val expires: Long)

/** One thing in the backup. Without [data] it was deleted. The server counts the [version] up with every change. */
@Serializable
data class Row(val kind: String, val id: String, val data: JsonObject? = null, val updated: Long, val version: Long = 0)

class GoogleToken(val idToken: String, val nonce: String)

/** The server understood the question and said no. Without a connection the exception is another one. */
class CloudError(val status: Int, val code: String?) : Exception("$status $code")

/** The Supabase project: signing in, and one table with everyone's backup. See the supabase folder for its other side. */
class Cloud(http: HttpClient, private val url: String = URL, private val key: String = KEY) {
    private val http = http.config { install(HttpTimeout) { requestTimeoutMillis = 30_000 } }
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun sendCode(email: String) {
        call("/auth/v1/otp", body = buildJsonObject { put("email", email); put("create_user", true) })
    }

    suspend fun signIn(email: String, code: String) =
        login("/auth/v1/verify", buildJsonObject { put("type", "email"); put("email", email); put("token", code) })

    suspend fun signIn(google: GoogleToken) = login(
        "/auth/v1/token?grant_type=id_token",
        buildJsonObject { put("provider", "google"); put("id_token", google.idToken); put("nonce", google.nonce) },
    )

    suspend fun refresh(login: Login) = login("/auth/v1/token?grant_type=refresh_token", buildJsonObject { put("refresh_token", login.refresh) })

    suspend fun signOut(login: Login) {
        call("/auth/v1/logout?scope=local", login, JsonObject(emptyMap()))
    }

    /** The account and its backup. */
    suspend fun deleteAccount(login: Login) {
        call("/rest/v1/rpc/delete_account", login, JsonObject(emptyMap()))
    }

    /** What changed after [version], oldest first, at most [PAGE] rows. */
    suspend fun pull(login: Login, version: Long): List<Row> =
        json.decodeFromString(call("/rest/v1/backup?select=kind,id,data,updated,version&version=gt.$version&order=version.asc&limit=$PAGE", login))

    /** The server keeps the later change of each row, so sending the same twice does no harm. */
    suspend fun push(login: Login, rows: List<Row>) {
        val body = buildJsonArray {
            for (row in rows) add(buildJsonObject { put("kind", row.kind); put("id", row.id); put("data", row.data ?: JsonNull); put("updated", row.updated) })
        }
        call("/rest/v1/backup?on_conflict=owner,kind,id", login, body, "resolution=merge-duplicates,return=minimal")
    }

    @Serializable
    private class Answer(
        @SerialName("access_token") val access: String,
        @SerialName("refresh_token") val refresh: String,
        @SerialName("expires_in") val seconds: Long,
        val user: User,
    )

    @Serializable
    private class User(val id: String, val email: String? = null)

    private suspend fun login(path: String, body: JsonObject): Login {
        val answer = json.decodeFromString<Answer>(call(path, body = body))
        return Login(answer.user.id, answer.user.email.orEmpty(), answer.access, answer.refresh, Clock.System.now().toEpochMilliseconds() + answer.seconds * 1000)
    }

    private suspend fun call(path: String, login: Login? = null, body: JsonElement? = null, prefer: String? = null): String {
        val answer = http.request(url + path) {
            method = if (body == null) HttpMethod.Get else HttpMethod.Post
            header("apikey", key)
            if (login != null) header("Authorization", "Bearer ${login.access}")
            if (prefer != null) header("Prefer", prefer)
            if (body != null) setBody(TextContent(body.toString(), ContentType.Application.Json))
        }
        val text = answer.bodyAsText()
        if (!answer.status.isSuccess()) {
            val said = runCatching { json.parseToJsonElement(text).jsonObject }.getOrNull()
            throw CloudError(answer.status.value, ((said?.get("error_code") ?: said?.get("code")) as? JsonPrimitive)?.contentOrNull)
        }
        return text
    }

    companion object {
        const val PAGE = 500

        // Both are public: the rules in the database decide who can read what. Never put a secret key here.
        private const val URL = "https://oanghxlwqtsjqepydcxv.supabase.co"
        private const val KEY = "sb_publishable_JQgG6Y8NYH2kEwIAMnlS-g_OhLC35xw"
    }
}
