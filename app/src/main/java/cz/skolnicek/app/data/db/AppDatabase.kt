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
        HomeworkEntity::class,
        BellEntity::class,
        MetaEntity::class,
        DemoMarkerEntity::class,
    ],
    version = 3,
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

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `homework` (" +
                        "`id` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, " +
                        "`subjectId` TEXT NOT NULL, `date` TEXT NOT NULL, `lessonId` TEXT, " +
                        "`done` INTEGER NOT NULL, `periodId` TEXT NOT NULL, PRIMARY KEY(`id`))",
                )
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "skolnicek.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
    }
}
