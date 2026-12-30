package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        GroupEntity::class,
        GroupMemberEntity::class,
        ApprovalVoteEntity::class,
        AlbumEntity::class,
        MomentPostEntity::class,
        CommentEntity::class,
        ReactionEntity::class,
        PeerEndpointEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class OnceAWeekDatabase : RoomDatabase() {
    abstract fun dao(): OnceAWeekDao

    companion object {
        @Volatile
        private var instance: OnceAWeekDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE moment_posts ADD COLUMN locationName TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE moment_posts ADD COLUMN latitude REAL DEFAULT NULL")
                db.execSQL("ALTER TABLE moment_posts ADD COLUMN longitude REAL DEFAULT NULL")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE groups ADD COLUMN coverPhotoFileName TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE groups ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE groups ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE group_members ADD COLUMN bio TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN selectedBadgesCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE group_members ADD COLUMN selectedBadgesCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE group_members ADD COLUMN globalBestStreak INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE group_members ADD COLUMN globalMemoryPoints INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE group_members ADD COLUMN globalTotalMoments INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE group_members ADD COLUMN globalGroupCount INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE group_members ADD COLUMN memberSinceEpochMillis INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE moment_posts ADD COLUMN countryCode TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE group_members ADD COLUMN globalCountriesCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE group_members ADD COLUMN globalContinentsCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE group_members ADD COLUMN globalPlacesCount INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE moment_posts ADD COLUMN extraMediaJson TEXT NOT NULL DEFAULT '[]'")
            }
        }

        fun getInstance(context: Context): OnceAWeekDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    OnceAWeekDatabase::class.java,
                    "once_a_week_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
    }
}
