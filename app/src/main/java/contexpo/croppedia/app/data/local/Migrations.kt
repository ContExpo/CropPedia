package contexpo.croppedia.app.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import contexpo.croppedia.app.core.text.normalizeForSearch

/**
 * Computes the `nameNormalized` value for existing varieties, given (id, name) pairs in id order.
 *
 * The form has always refused duplicate names, so collisions are not expected. If one is found
 * anyway, the later variety gets "#id" appended to its key: the unique index can then be created
 * and no variety is lost or renamed.
 */
internal fun planNormalizedNames(rows: List<Pair<Long, String>>): Map<Long, String> {
    val used = mutableSetOf<String>()
    val result = LinkedHashMap<Long, String>()
    for ((id, name) in rows) {
        val key = name.normalizeForSearch()
        val unique = if (used.add(key)) key else "$key#$id".also { used.add(it) }
        result[id] = unique
    }
    return result
}

object Migrations {

    /** v1 -> v2: adds the unique natural key `varieties.nameNormalized`. */
    val MIGRATION_1_2: Migration = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE `varieties` ADD COLUMN `nameNormalized` TEXT NOT NULL DEFAULT ''")

            val rows = mutableListOf<Pair<Long, String>>()
            db.query("SELECT `id`, `name` FROM `varieties` ORDER BY `id`").use { cursor ->
                while (cursor.moveToNext()) {
                    rows += cursor.getLong(0) to cursor.getString(1)
                }
            }
            for ((id, key) in planNormalizedNames(rows)) {
                db.execSQL("UPDATE `varieties` SET `nameNormalized` = ? WHERE `id` = ?", arrayOf<Any>(key, id))
            }

            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_varieties_nameNormalized` ON `varieties` (`nameNormalized`)",
            )
        }
    }
}
