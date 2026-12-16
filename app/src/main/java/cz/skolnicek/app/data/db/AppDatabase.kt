package cz.skolnicek.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        SubjectEntity::class,
        LessonEntity::class,
        DayExceptionEntity::class,
        LessonChangeEntity::class,
        HolidayEntity::class,
        GradeEntity::class,
        ExamEntity::class,
        BellEntity::class,
        MetaEntity::class,
        DemoMarkerEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun dao(): SkolnicekDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE grades ADD COLUMN periodId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE exams ADD COLUMN periodId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE app_meta ADD COLUMN schoolYear TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE app_meta ADD COLUMN semester INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_meta ADD COLUMN semesterBreak TEXT NOT NULL DEFAULT ''")
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "skolnicek.db")
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
