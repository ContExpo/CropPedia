package contexpo.croppedia.app.core.di

import android.content.Context
import androidx.room.Room
import contexpo.croppedia.app.data.local.CropPediaDatabase
import contexpo.croppedia.app.data.local.Migrations
import contexpo.croppedia.app.data.local.dao.JournalDao
import contexpo.croppedia.app.data.local.dao.SeedCodeDao
import contexpo.croppedia.app.data.local.dao.SowingBatchDao
import contexpo.croppedia.app.data.local.dao.VarietyDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    // No fallbackToDestructiveMigration: schema changes need explicit migrations
    // so user data is never wiped silently.
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): CropPediaDatabase =
        Room.databaseBuilder(context, CropPediaDatabase::class.java, CropPediaDatabase.DATABASE_NAME)
            .addMigrations(Migrations.MIGRATION_1_2)
            .build()

    @Provides
    fun provideVarietyDao(db: CropPediaDatabase): VarietyDao = db.varietyDao()

    @Provides
    fun provideSeedCodeDao(db: CropPediaDatabase): SeedCodeDao = db.seedCodeDao()

    @Provides
    fun provideSowingBatchDao(db: CropPediaDatabase): SowingBatchDao = db.sowingBatchDao()

    @Provides
    fun provideJournalDao(db: CropPediaDatabase): JournalDao = db.journalDao()
}
