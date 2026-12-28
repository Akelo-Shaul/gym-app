package app.gym.data

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import app.gym.model.Custom
import app.gym.model.Item
import app.gym.model.Session
import app.gym.model.SetLog
import app.gym.model.Settings
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import kotlin.time.Clock

/** Everything the app remembers. */
class Saved(val settings: Settings?, val edits: Map<String, List<Item>>, val customs: List<Custom>, val sessions: List<Session>)

/**
 * The database on the phone. Not safe for several threads, so [AppModel][app.gym.ui.AppModel] uses one at a time.
 *
 * Ids are random and every row knows when it changed, so that the backup can merge two phones. Only finished workouts go there.
 */
class Store(path: String) {
    @Serializable
    private class WorkoutRow(val name: String? = null, val items: List<Item>, val created: Long)

    @Serializable
    private class SessionRow(val workout: String, val title: String, val started: Long, val finished: Long, val sets: List<SetLog>)

    private val db: SQLiteConnection = BundledSQLiteDriver().open(path)
    private val json = Json { ignoreUnknownKeys = true }

    init {
        // Every set must survive an empty battery, so a write only counts when it is on the disk.
        db.execSQL("PRAGMA synchronous = FULL")
        db.execSQL("PRAGMA foreign_keys = ON")
        val version = db.prepare("PRAGMA user_version").use { it.step(); it.getLong(0) }
        if (version < 1) transaction {
            db.execSQL("CREATE TABLE setting (name TEXT PRIMARY KEY, value TEXT NOT NULL)")
            // name is null for the user's changes to a workout of a plan
            db.execSQL("CREATE TABLE workout (id TEXT PRIMARY KEY, name TEXT, items TEXT NOT NULL, created INTEGER NOT NULL, updated INTEGER NOT NULL)")
            db.execSQL(
                "CREATE TABLE session (id TEXT PRIMARY KEY, workout TEXT NOT NULL, title TEXT NOT NULL, started INTEGER NOT NULL, " +
                    "finished INTEGER, updated INTEGER NOT NULL)",
            )
            db.execSQL(
                "CREATE TABLE set_log (id TEXT PRIMARY KEY, session TEXT NOT NULL REFERENCES session(id) ON DELETE CASCADE, " +
                    "exercise TEXT NOT NULL, place INTEGER NOT NULL, idx INTEGER NOT NULL, rest INTEGER NOT NULL, " +
                    "kg REAL, reps INTEGER, seconds INTEGER, meters REAL, done INTEGER NOT NULL, updated INTEGER NOT NULL)",
            )
            db.execSQL("CREATE INDEX set_log_session ON set_log(session)")
            db.execSQL("PRAGMA user_version = 1")
        }
        if (version < 2) transaction {
            // What the backup doesn't have yet. A row that is only here was deleted.
            db.execSQL("CREATE TABLE unsent (kind TEXT NOT NULL, id TEXT NOT NULL, updated INTEGER NOT NULL, PRIMARY KEY (kind, id))")
            db.execSQL("PRAGMA user_version = 2")
        }
    }

    /** The latest change that came from the backup. Changes after it must count as later, even if the clock of this phone is behind. */
    private var latest = number("latest")

    fun load(): Saved {
        val settings = rows("SELECT value FROM setting WHERE name = 'settings'") { json.decodeFromString<Settings>(it.getText(0)) }.firstOrNull()
        val workouts = rows("SELECT id, name, items FROM workout ORDER BY created, rowid") {
            Triple(it.getText(0), if (it.isNull(1)) null else it.getText(1), json.decodeFromString<List<Item>>(it.getText(2)))
        }
        return Saved(
            settings,
            workouts.filter { it.second == null }.associate { it.first to it.third },
            workouts.mapNotNull { (id, name, items) -> name?.let { Custom(id, it, items) } },
            sessions(),
        )
    }

    private fun sessions(only: String? = null): List<Session> {
        val sets = rows("SELECT session, id, exercise, place, idx, rest, kg, reps, seconds, meters, done FROM set_log WHERE ?1 IS NULL OR session = ?1 ORDER BY place, idx", only) {
            it.getText(0) to SetLog(
                id = it.getText(1), exercise = it.getText(2), place = it.getLong(3).toInt(), index = it.getLong(4).toInt(), rest = it.getLong(5).toInt(),
                kg = if (it.isNull(6)) null else it.getDouble(6),
                reps = if (it.isNull(7)) null else it.getLong(7).toInt(),
                seconds = if (it.isNull(8)) null else it.getLong(8).toInt(),
                meters = if (it.isNull(9)) null else it.getDouble(9),
                done = it.getLong(10) == 1L,
            )
        }.groupBy({ it.first }, { it.second })
        return rows("SELECT id, workout, title, started, finished FROM session WHERE ?1 IS NULL OR id = ?1 ORDER BY started", only) {
            val id = it.getText(0)
            Session(id, it.getText(1), it.getText(2), it.getLong(3), if (it.isNull(4)) null else it.getLong(4), sets[id].orEmpty())
        }
    }

    fun save(settings: Settings) = transaction {
        put("settings", json.encodeToString(settings))
        changed("settings", "settings")
    }

    /** [name] is null for the changes to a workout of a plan. */
    fun saveWorkout(id: String, name: String?, items: List<Item>) = transaction {
        run(
            "INSERT INTO workout VALUES (?1, ?2, ?3, ?4, ?4) ON CONFLICT(id) DO UPDATE SET name = ?2, items = ?3, updated = ?4",
            id, name, json.encodeToString(items), now(),
        )
        changed("workout", id)
    }

    fun deleteWorkout(id: String) = transaction {
        run("DELETE FROM workout WHERE id = ?", id)
        changed("workout", id)
    }

    /** Writes the session and exactly these sets. */
    fun saveSession(session: Session) = transaction {
        write(session)
        if (session.finished != null) changed("session", session.id)
    }

    private fun write(session: Session) {
        run(
            "INSERT INTO session VALUES (?1, ?2, ?3, ?4, ?5, ?6) ON CONFLICT(id) DO UPDATE SET finished = ?5, updated = ?6",
            session.id, session.workout, session.title, session.started, session.finished, now(),
        )
        run("DELETE FROM set_log WHERE session = ?", session.id)
        session.sets.forEach { write(session.id, it) }
    }

    fun saveSet(session: String, set: SetLog) = transaction {
        write(session, set)
        if (isFinished(session)) changed("session", session)
    }

    private fun write(session: String, set: SetLog) = run(
        "INSERT OR REPLACE INTO set_log VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
        set.id, session, set.exercise, set.place, set.index, set.rest, set.kg, set.reps, set.seconds, set.meters, if (set.done) 1 else 0, now(),
    )

    fun deleteSession(id: String) = transaction {
        if (isFinished(id)) changed("session", id)
        run("DELETE FROM session WHERE id = ?", id)
    }

    private fun isFinished(session: String) = rows("SELECT 1 FROM session WHERE id = ? AND finished IS NOT NULL", session) {}.isNotEmpty()

    fun deleteEverything() = transaction {
        for (table in listOf("setting", "workout", "set_log", "session", "unsent")) db.execSQL("DELETE FROM $table")
    }

    // The backup

    fun login(): Login? = text("login")?.let { json.decodeFromString<Login>(it) }

    fun save(login: Login) = put("login", json.encodeToString(login))

    /** The version of the last row that came from the backup. */
    fun version(): Long = number("version")

    private fun changed(kind: String, id: String) = run("INSERT OR REPLACE INTO unsent VALUES (?, ?, ?)", kind, id, maxOf(now(), latest + 1))

    /** For the first sign-in on this phone. The settings count as old, because those in an existing backup were chosen with more care. */
    fun queueEverything() = transaction {
        db.execSQL("DELETE FROM unsent")
        db.execSQL("INSERT INTO unsent SELECT 'settings', 'settings', 1 FROM setting WHERE name = 'settings'")
        db.execSQL("INSERT INTO unsent SELECT 'workout', id, updated FROM workout")
        db.execSQL("INSERT INTO unsent SELECT 'session', id, updated FROM session WHERE finished IS NOT NULL")
    }

    fun unsent(most: Int): List<Row> =
        rows("SELECT kind, id, updated FROM unsent ORDER BY updated LIMIT ?", most) { Row(it.getText(0), it.getText(1), null, it.getLong(2)) }
            .map { it.copy(data = read(it.kind, it.id)) }

    /** What changed again in the meantime stays in the queue. */
    fun sent(rows: List<Row>) = transaction {
        for (row in rows) run("DELETE FROM unsent WHERE kind = ? AND id = ? AND updated = ?", row.kind, row.id, row.updated)
    }

    /** Takes over what is newer in the backup. False if that changed nothing here. */
    fun merge(rows: List<Row>): Boolean {
        var any = false
        transaction {
            for (row in rows) {
                latest = maxOf(latest, row.updated)
                val mine = rows("SELECT updated FROM unsent WHERE kind = ? AND id = ?", row.kind, row.id) { it.getLong(0) }.firstOrNull()
                // With the same time the backup wins. That is how its settings beat those of a phone that just signed in.
                if (mine != null && mine > row.updated) continue
                // What a newer version of the app wrote may be unreadable here. It stays safe in the backup.
                val new = try {
                    row.data?.let { understand(row.kind, it) }
                } catch (_: IllegalArgumentException) {
                    continue
                }
                run("DELETE FROM unsent WHERE kind = ? AND id = ?", row.kind, row.id)
                if (new == read(row.kind, row.id)) continue
                write(row.kind, row.id, new, row.updated)
                any = true
            }
            put("latest", "$latest")
            rows.lastOrNull()?.let { put("version", "${it.version}") }
        }
        return any
    }

    /** The same data in the form that [read] gives, or an exception. */
    private fun understand(kind: String, data: JsonObject): JsonObject = when (kind) {
        "settings" -> json.encodeToJsonElement(json.decodeFromJsonElement<Settings>(data))
        "workout" -> json.encodeToJsonElement(json.decodeFromJsonElement<WorkoutRow>(data))
        "session" -> json.encodeToJsonElement(json.decodeFromJsonElement<SessionRow>(data))
        else -> throw IllegalArgumentException(kind)
    }.jsonObject

    /** Null if there is no such thing on this phone. */
    private fun read(kind: String, id: String): JsonObject? = when (kind) {
        "settings" -> text("settings")?.let { json.parseToJsonElement(it) }
        "workout" -> rows("SELECT name, items, created FROM workout WHERE id = ?", id) {
            json.encodeToJsonElement(WorkoutRow(if (it.isNull(0)) null else it.getText(0), json.decodeFromString(it.getText(1)), it.getLong(2)))
        }.firstOrNull()
        else -> sessions(id).firstOrNull()?.let { s ->
            s.finished?.let { json.encodeToJsonElement(SessionRow(s.workout, s.title, s.started, it, s.sets)) }
        }
    }?.jsonObject

    private fun write(kind: String, id: String, data: JsonObject?, updated: Long) {
        when (kind) {
            "settings" -> if (data != null) put("settings", data.toString())
            "workout" -> {
                run("DELETE FROM workout WHERE id = ?", id)
                if (data != null) json.decodeFromJsonElement<WorkoutRow>(data).let {
                    run("INSERT INTO workout VALUES (?, ?, ?, ?, ?)", id, it.name, json.encodeToString(it.items), it.created, updated)
                }
            }
            "session" -> {
                run("DELETE FROM session WHERE id = ?", id)
                if (data != null) json.decodeFromJsonElement<SessionRow>(data).let { write(Session(id, it.workout, it.title, it.started, it.finished, it.sets)) }
            }
        }
    }

    private fun put(name: String, value: String) = run("INSERT OR REPLACE INTO setting VALUES (?, ?)", name, value)
    private fun text(name: String): String? = rows("SELECT value FROM setting WHERE name = ?", name) { it.getText(0) }.firstOrNull()
    private fun number(name: String): Long = text(name)?.toLong() ?: 0

    fun close() = db.close()

    private fun now() = Clock.System.now().toEpochMilliseconds()

    private fun <T> rows(sql: String, vararg values: Any?, read: (SQLiteStatement) -> T): List<T> = db.prepare(sql).use { statement ->
        statement.bind(values)
        buildList { while (statement.step()) add(read(statement)) }
    }

    private fun run(sql: String, vararg values: Any?) {
        db.prepare(sql).use { statement ->
            statement.bind(values)
            statement.step()
        }
    }

    private fun SQLiteStatement.bind(values: Array<out Any?>) = values.forEachIndexed { i, value ->
        when (value) {
            null -> bindNull(i + 1)
            is String -> bindText(i + 1, value)
            is Double -> bindDouble(i + 1, value)
            is Int -> bindLong(i + 1, value.toLong())
            is Long -> bindLong(i + 1, value)
            else -> error("Can't store $value")
        }
    }

    private fun transaction(block: () -> Unit) {
        db.execSQL("BEGIN IMMEDIATE")
        try {
            block()
            db.execSQL("COMMIT")
        } catch (error: Throwable) {
            db.execSQL("ROLLBACK")
            throw error
        }
    }
}
