package br.com.isol.flexscan.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import br.com.isol.flexscan.data.local.dao.DtcDao
import br.com.isol.flexscan.data.local.dao.SavedPlaceDao
import br.com.isol.flexscan.data.local.dao.TripDao
import br.com.isol.flexscan.data.local.entity.DtcEntity
import br.com.isol.flexscan.data.local.entity.SavedPlaceEntity
import br.com.isol.flexscan.data.local.entity.TripEntity

@Database(
    entities = [TripEntity::class, DtcEntity::class, SavedPlaceEntity::class],
    version = 5,
    exportSchema = false
)
abstract class FlexScanDatabase : RoomDatabase() {
    abstract fun tripDao(): TripDao
    abstract fun dtcDao(): DtcDao
    abstract fun savedPlaceDao(): SavedPlaceDao

    companion object {
        @Volatile
        private var INSTANCE: FlexScanDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DELETE FROM dtc_records")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Remove viagens de exemplo antigas para manter apenas trajetos reais
                db.execSQL("DELETE FROM dtc_records")
                db.execSQL(
                    "DELETE FROM trips WHERE title IN (" +
                        "'Casa → Centro (Marginal)', " +
                        "'Rodovia Castelo Branco', " +
                        "'Trajeto Trabalho • Trânsito', " +
                        "'Viagem Interior (Anhanguera)', " +
                        "'Circuito Misto Fim de Semana')"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trips ADD COLUMN originName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE trips ADD COLUMN destinationName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE trips ADD COLUMN routePointsJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS saved_places (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        category TEXT NOT NULL,
                        addressText TEXT NOT NULL,
                        latitude REAL NOT NULL,
                        longitude REAL NOT NULL,
                        createdAtMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE trips ADD COLUMN consumptionSamplesJson TEXT NOT NULL DEFAULT '[]'")
            }
        }

        fun getInstance(context: Context): FlexScanDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FlexScanDatabase::class.java,
                    "flexscan_database.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

