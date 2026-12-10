package contexpo.croppedia.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import contexpo.croppedia.app.data.local.dao.JournalDao
import contexpo.croppedia.app.data.local.dao.SeedCodeDao
import contexpo.croppedia.app.data.local.dao.SowingBatchDao
import contexpo.croppedia.app.data.local.dao.VarietyDao
import contexpo.croppedia.app.data.model.JournalEntry
import contexpo.croppedia.app.data.model.SeedCode
import contexpo.croppedia.app.data.model.SowingBatch
import contexpo.croppedia.app.data.model.Variety

@Database(
    entities = [
        Variety::class,
        SeedCode::class,
        SowingBatch::class,
        JournalEntry::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class CropPediaDatabase : RoomDatabase() {
    abstract fun varietyDao(): VarietyDao
    abstract fun seedCodeDao(): SeedCodeDao
    abstract fun sowingBatchDao(): SowingBatchDao
    abstract fun journalDao(): JournalDao

    companion object {
        const val DATABASE_NAME = "croppedia.db"
    }
}
