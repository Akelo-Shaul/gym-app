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
import kotlinx.serialization.json.Json
import kotlin.time.Clock

/** Everything the app remembers. */
class Saved(val settings: Settings?, val edits: Map<String, List<Item>>, val customs: List<Custom>, val sessions: List<Session>)

/**
 * The database on the phone. Not safe for several threads, so [AppModel][app.gym.ui.AppModel] uses one at a time.
 *
 * Ids are random and every row knows when it changed, so that a later sync can merge two phones.
 */
class Store(path: String) {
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
    }

    fun load(): Saved {
        val settings = rows("SELECT value FROM setting WHERE name = 'settings'") { json.decodeFromString<Settings>(it.getText(0)) }.firstOrNull()
        val workouts = rows("SELECT id, name, items FROM workout ORDER BY created, rowid") {
            Triple(it.getText(0), if (it.isNull(1)) null else it.getText(1), json.decodeFromString<List<Item>>(it.getText(2)))
        }
        val sets = rows("SELECT session, id, exercise, place, idx, rest, kg, reps, seconds, meters, done FROM set_log ORDER BY place, idx") {
            it.getText(0) to SetLog(
                id = it.getText(1), exercise = it.getText(2), place = it.getLong(3).toInt(), index = it.getLong(4).toInt(), rest = it.getLong(5).toInt(),
                kg = if (it.isNull(6)) null else it.getDouble(6),
                reps = if (it.isNull(7)) null else it.getLong(7).toInt(),
                seconds = if (it.isNull(8)) null else it.getLong(8).toInt(),
                meters = if (it.isNull(9)) null else it.getDouble(9),
                done = it.getLong(10) == 1L,
            )
        }.groupBy({ it.first }, { it.second })
        val sessions = rows("SELECT id, workout, title, started, finished FROM session ORDER BY started") {
            val id = it.getText(0)
            Session(id, it.getText(1), it.getText(2), it.getLong(3), if (it.isNull(4)) null else it.getLong(4), sets[id].orEmpty())
        }
        return Saved(
            settings,
            workouts.filter { it.second == null }.associate { it.first to it.third },
            workouts.mapNotNull { (id, name, items) -> name?.let { Custom(id, it, items) } },
            sessions,
        )
    }

    fun save(settings: Settings) = run("INSERT OR REPLACE INTO setting VALUES ('settings', ?)", json.encodeToString(settings))

    /** [name] is null for the changes to a workout of a plan. */
    fun saveWorkout(id: String, name: String?, items: List<Item>) = run(
        "INSERT INTO workout VALUES (?1, ?2, ?3, ?4, ?4) ON CONFLICT(id) DO UPDATE SET name = ?2, items = ?3, updated = ?4",
        id, name, json.encodeToString(items), now(),
    )

    fun deleteWorkout(id: String) = run("DELETE FROM workout WHERE id = ?", id)

    /** Writes the session and exactly these sets. */
    fun saveSession(session: Session) = transaction {
        run(
            "INSERT INTO session VALUES (?1, ?2, ?3, ?4, ?5, ?6) ON CONFLICT(id) DO UPDATE SET finished = ?5, updated = ?6",
            session.id, session.workout, session.title, session.started, session.finished, now(),
        )
        run("DELETE FROM set_log WHERE session = ?", session.id)
        session.sets.forEach { saveSet(session.id, it) }
    }

    fun saveSet(session: String, set: SetLog) = run(
        "INSERT OR REPLACE INTO set_log VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
        set.id, session, set.exercise, set.place, set.index, set.rest, set.kg, set.reps, set.seconds, set.meters, if (set.done) 1 else 0, now(),
    )

    fun deleteSession(id: String) = run("DELETE FROM session WHERE id = ?", id)

    fun deleteEverything() = transaction {
        for (table in listOf("setting", "workout", "set_log", "session")) db.execSQL("DELETE FROM $table")
    }

    fun close() = db.close()

    private fun now() = Clock.System.now().toEpochMilliseconds()

    private fun <T> rows(sql: String, read: (SQLiteStatement) -> T): List<T> =
        db.prepare(sql).use { statement -> buildList { while (statement.step()) add(read(statement)) } }

    private fun run(sql: String, vararg values: Any?) {
        db.prepare(sql).use { statement ->
            values.forEachIndexed { i, value ->
                when (value) {
                    null -> statement.bindNull(i + 1)
                    is String -> statement.bindText(i + 1, value)
                    is Double -> statement.bindDouble(i + 1, value)
                    is Int -> statement.bindLong(i + 1, value.toLong())
                    is Long -> statement.bindLong(i + 1, value)
                    else -> error("Can't store $value")
                }
            }
            statement.step()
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
