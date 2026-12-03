package com.khmarigou.weekdish.data.local

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.khmarigou.weekdish.core.units.MeasurementUnit
import com.khmarigou.weekdish.data.repository.RoomShoppingRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ShoppingDaoAndMigrationTest {

    private lateinit var context: Context
    private lateinit var database: WeekDishDatabase
    private lateinit var repository: RoomShoppingRepository

    private val week = LocalDate.of(2026, 11, 30)

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, WeekDishDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RoomShoppingRepository(database.shoppingDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `migration 5 to 6 adds shopping tables`() = runTest {
        val dbName = "migration_5_to_6_test.db"
        context.deleteDatabase(dbName)

        val v5Config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `app_meta` (`key` TEXT NOT NULL, `value` TEXT NOT NULL, PRIMARY KEY(`key`))"
                    )
                    WeekDishDatabase.MIGRATION_1_2.migrate(db)
                    WeekDishDatabase.MIGRATION_2_3.migrate(db)
                    WeekDishDatabase.MIGRATION_3_4.migrate(db)
                    WeekDishDatabase.MIGRATION_4_5.migrate(db)
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        FrameworkSQLiteOpenHelperFactory().create(v5Config).use { helper ->
            helper.writableDatabase.close()
        }

        // Room validates the migrated schema against the v6 entities when the database opens.
        val migratedDb = Room.databaseBuilder(context, WeekDishDatabase::class.java, dbName)
            .addMigrations(*WeekDishDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            val migratedRepo = RoomShoppingRepository(migratedDb.shoppingDao())
            migratedRepo.setChecked(week, "farine|MASS", true)
            assertEquals(setOf("farine|MASS"), migratedRepo.observeCheckedKeys(week).first())
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `migration 6 to 7 adds removed lines and keeps the shopping data`() = runTest {
        val dbName = "migration_6_to_7_test.db"
        context.deleteDatabase(dbName)

        val v6Config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(6) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `app_meta` (`key` TEXT NOT NULL, `value` TEXT NOT NULL, PRIMARY KEY(`key`))"
                    )
                    WeekDishDatabase.MIGRATION_1_2.migrate(db)
                    WeekDishDatabase.MIGRATION_2_3.migrate(db)
                    WeekDishDatabase.MIGRATION_3_4.migrate(db)
                    WeekDishDatabase.MIGRATION_4_5.migrate(db)
                    WeekDishDatabase.MIGRATION_5_6.migrate(db)
                    db.execSQL("INSERT INTO shopping_checks (weekStartEpochDay, itemKey) VALUES (${week.toEpochDay()}, 'sel|NONE')")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        FrameworkSQLiteOpenHelperFactory().create(v6Config).use { helper ->
            helper.writableDatabase.close()
        }

        val migratedDb = Room.databaseBuilder(context, WeekDishDatabase::class.java, dbName)
            .addMigrations(*WeekDishDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            val migratedRepo = RoomShoppingRepository(migratedDb.shoppingDao())
            assertEquals(setOf("sel|NONE"), migratedRepo.observeCheckedKeys(week).first())
            migratedRepo.setRemoved(week, "farine|MASS", removed = true)
            assertEquals(setOf("farine|MASS"), migratedRepo.observeRemovedLines(week).first().keys)
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `migration 8 to 9 keeps removed lines hidden without a quantity`() = runTest {
        val dbName = "migration_8_to_9_test.db"
        context.deleteDatabase(dbName)

        val v8Config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(8) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS `app_meta` (`key` TEXT NOT NULL, `value` TEXT NOT NULL, PRIMARY KEY(`key`))"
                    )
                    WeekDishDatabase.ALL_MIGRATIONS.filter { it.endVersion <= 8 }.forEach { it.migrate(db) }
                    db.execSQL("INSERT INTO shopping_removed (weekStartEpochDay, itemKey) VALUES (${week.toEpochDay()}, 'farine|MASS')")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        FrameworkSQLiteOpenHelperFactory().create(v8Config).use { helper ->
            helper.writableDatabase.close()
        }

        val migratedDb = Room.databaseBuilder(context, WeekDishDatabase::class.java, dbName)
            .addMigrations(*WeekDishDatabase.ALL_MIGRATIONS)
            .allowMainThreadQueries()
            .build()
        try {
            val migratedRepo = RoomShoppingRepository(migratedDb.shoppingDao())
            assertEquals(mapOf("farine|MASS" to null), migratedRepo.observeRemovedLines(week).first())
            migratedRepo.setRemoved(week, "oeufs|PIECE", removed = true, quantity = 4.0)
            assertEquals(4.0, migratedRepo.observeRemovedLines(week).first()["oeufs|PIECE"])
        } finally {
            migratedDb.close()
            context.deleteDatabase(dbName)
        }
    }

    @Test
    fun `removed lines are stored per week and can be restored`() = runTest {
        repository.setRemoved(week, "farine|MASS", removed = true, quantity = 250.0)
        repository.setRemoved(week, "farine|MASS", removed = true, quantity = 500.0)
        assertEquals(mapOf("farine|MASS" to 500.0), repository.observeRemovedLines(week).first())
        assertTrue(repository.observeRemovedLines(week.plusWeeks(1)).first().isEmpty())

        repository.setRemoved(week, "farine|MASS", removed = false)
        assertTrue(repository.observeRemovedLines(week).first().isEmpty())
    }

    @Test
    fun `checks are stored per week and can be removed`() = runTest {
        repository.setChecked(week, "farine|MASS", true)
        repository.setChecked(week, "farine|MASS", true)
        repository.setChecked(week, "oeufs|PIECE", true)
        assertEquals(setOf("farine|MASS", "oeufs|PIECE"), repository.observeCheckedKeys(week).first())
        assertTrue(repository.observeCheckedKeys(week.plusWeeks(1)).first().isEmpty())

        repository.setChecked(week, "farine|MASS", false)
        assertEquals(setOf("oeufs|PIECE"), repository.observeCheckedKeys(week).first())
    }

    @Test
    fun `manual items can be added, checked and deleted`() = runTest {
        repository.addManualItem(week, "  Éponges ", 2.0, MeasurementUnit.PIECE)
        repository.addManualItem(week.plusWeeks(1), "Café", 250.0, MeasurementUnit.GRAM)

        val item = repository.observeManualItems(week).first().single()
        assertEquals("Éponges", item.name)
        assertEquals(2.0, requireNotNull(item.quantity), 0.0)

        repository.setManualItemChecked(item.id, true)
        assertTrue(repository.observeManualItems(week).first().single().checked)

        repository.deleteManualItem(item.id)
        assertTrue(repository.observeManualItems(week).first().isEmpty())
        assertEquals(1, repository.observeManualItems(week.plusWeeks(1)).first().size)
    }
}
