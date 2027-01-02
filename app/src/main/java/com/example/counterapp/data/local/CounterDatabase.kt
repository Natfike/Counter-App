package com.example.counterapp.data.local

import android.content.Context
import androidx.annotation.VisibleForTesting
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.counterapp.R

@Database(
    entities = [
        PageEntity::class,
        GroupEntity::class,
        CounterEntity::class,
        SoundEntity::class,
        ChangeEntity::class,
    ],
    version = 4,
)
@TypeConverters(SoundConverter::class)
abstract class CounterDatabase : RoomDatabase() {
    abstract fun pageDao(): PageDao
    abstract fun groupDao(): GroupDao
    abstract fun counterDao(): CounterDao
    abstract fun soundDao(): SoundDao
    abstract fun changeDao(): ChangeDao

    companion object {
        const val FILE_NAME = "counters.db"

        fun create(context: Context): CounterDatabase =
            Room.databaseBuilder(context, CounterDatabase::class.java, FILE_NAME)
                .configure(context)
                .build()

        @VisibleForTesting
        fun createInMemory(context: Context): CounterDatabase =
            Room.inMemoryDatabaseBuilder(context, CounterDatabase::class.java)
                .configure(context)
                .build()

        private fun Builder<CounterDatabase>.configure(context: Context) = apply {
            val pageName = context.getString(R.string.default_page_name)
            addMigrations(AddPages(pageName), AddSounds, AddHistory)
            addCallback(CreateFirstPage(pageName))
        }
    }
}

private const val FIRST_PAGE_ID = 1

private fun SupportSQLiteDatabase.insertFirstPage(name: String) = execSQL(
    "INSERT INTO pages (id, name, position) VALUES ($FIRST_PAGE_ID, ?, 0)",
    arrayOf<Any>(name),
)

/** Gives new installations the page that must always exist. */
private class CreateFirstPage(private val pageName: String) : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) = db.insertFirstPage(pageName)
}

/** Version 2 adds pages: everything that already exists goes to a first page. */
private class AddPages(private val pageName: String) : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE pages (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "name TEXT NOT NULL, position INTEGER NOT NULL)",
        )
        db.insertFirstPage(pageName)
        for (table in listOf("groups", "counters")) {
            db.execSQL(
                "ALTER TABLE $table ADD COLUMN pageId INTEGER NOT NULL DEFAULT $FIRST_PAGE_ID " +
                    "REFERENCES pages(id) ON UPDATE NO ACTION ON DELETE CASCADE",
            )
            db.execSQL("CREATE INDEX index_${table}_pageId ON $table (pageId)")
        }
    }
}

/** Version 3 adds sounds: existing pages stay silent, and everything follows its page. */
private object AddSounds : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE sounds (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "name TEXT NOT NULL, data BLOB NOT NULL)",
        )
        db.execSQL("ALTER TABLE pages ADD COLUMN sound TEXT NOT NULL DEFAULT 'NONE'")
        db.execSQL("ALTER TABLE groups ADD COLUMN sound TEXT")
        db.execSQL("ALTER TABLE counters ADD COLUMN sound TEXT")
    }
}

/** Version 4 adds the history, which starts empty. */
private object AddHistory : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE changes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "counterId INTEGER NOT NULL, time INTEGER NOT NULL, oldValue INTEGER NOT NULL, " +
                "newValue INTEGER NOT NULL, isReset INTEGER NOT NULL, " +
                "FOREIGN KEY(counterId) REFERENCES counters(id) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE)",
        )
        db.execSQL("CREATE INDEX index_changes_counterId ON changes (counterId)")
    }
}
