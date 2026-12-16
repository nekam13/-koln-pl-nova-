package cz.skolnicek.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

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
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun dao(): SkolnicekDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "skolnicek.db")
                .build()
    }
}
