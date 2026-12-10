package com.khmarigou.weekdish.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.khmarigou.weekdish.data.local.dao.BackupDao
import com.khmarigou.weekdish.data.local.dao.IngredientDao
import com.khmarigou.weekdish.data.local.dao.MealPlanDao
import com.khmarigou.weekdish.data.local.dao.PantryDao
import com.khmarigou.weekdish.data.local.dao.RecipeDao
import com.khmarigou.weekdish.data.local.dao.ShoppingDao
import com.khmarigou.weekdish.data.local.entity.IngredientEntity
import com.khmarigou.weekdish.data.local.entity.MealPlanWeekEntity
import com.khmarigou.weekdish.data.local.entity.PantryItemEntity
import com.khmarigou.weekdish.data.local.entity.PlannedMealEntity
import com.khmarigou.weekdish.data.local.entity.RecipeEntity
import com.khmarigou.weekdish.data.local.entity.RecipeIngredientEntity
import com.khmarigou.weekdish.data.local.entity.RecipeStepEntity
import com.khmarigou.weekdish.data.local.entity.RecipeTagEntity
import com.khmarigou.weekdish.data.local.entity.ShoppingCheckEntity
import com.khmarigou.weekdish.data.local.entity.ShoppingManualItemEntity
import com.khmarigou.weekdish.data.local.entity.ShoppingRemovedEntity

@Database(
    entities = [
        IngredientEntity::class,
        RecipeEntity::class,
        RecipeIngredientEntity::class,
        RecipeStepEntity::class,
        RecipeTagEntity::class,
        PantryItemEntity::class,
        MealPlanWeekEntity::class,
        PlannedMealEntity::class,
        ShoppingCheckEntity::class,
        ShoppingManualItemEntity::class,
        ShoppingRemovedEntity::class
    ],
    version = 10,
    exportSchema = true
)
@TypeConverters(RoomTypeConverters::class)
abstract class WeekDishDatabase : RoomDatabase() {
    abstract fun recipeDao(): RecipeDao
    abstract fun ingredientDao(): IngredientDao
    abstract fun pantryDao(): PantryDao
    abstract fun mealPlanDao(): MealPlanDao
    abstract fun shoppingDao(): ShoppingDao
    abstract fun backupDao(): BackupDao

    companion object {
        const val DATABASE_NAME = "weekdish.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ingredients` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `normalizedName` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `defaultUnit` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_ingredients_normalizedName` ON `ingredients` (`normalizedName`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recipes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `baseServings` INTEGER NOT NULL,
                        `prepTimeMinutes` INTEGER NOT NULL,
                        `cookTimeMinutes` INTEGER NOT NULL,
                        `imageUri` TEXT,
                        `sourceUrl` TEXT
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recipe_ingredients` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `recipeId` INTEGER NOT NULL,
                        `ingredientId` INTEGER NOT NULL,
                        `quantity` REAL,
                        `unit` TEXT NOT NULL,
                        `note` TEXT,
                        `position` INTEGER NOT NULL,
                        FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE ,
                        FOREIGN KEY(`ingredientId`) REFERENCES `ingredients`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_recipe_ingredients_recipeId` ON `recipe_ingredients` (`recipeId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_recipe_ingredients_ingredientId` ON `recipe_ingredients` (`ingredientId`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recipe_steps` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `recipeId` INTEGER NOT NULL,
                        `position` INTEGER NOT NULL,
                        `instruction` TEXT NOT NULL,
                        FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_recipe_steps_recipeId` ON `recipe_steps` (`recipeId`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recipe_tags` (
                        `recipeId` INTEGER NOT NULL,
                        `tag` TEXT NOT NULL,
                        PRIMARY KEY(`recipeId`, `tag`),
                        FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_recipe_tags_recipeId` ON `recipe_tags` (`recipeId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_recipe_tags_tag` ON `recipe_tags` (`tag`)"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ingredients_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `normalizedName` TEXT NOT NULL,
                        `defaultUnit` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `ingredients_new` (`id`, `name`, `normalizedName`, `defaultUnit`)
                    SELECT `id`, `name`, `normalizedName`, `defaultUnit` FROM `ingredients`
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TEMP TABLE `recipe_ingredients_backup` AS
                    SELECT `id`, `recipeId`, `ingredientId`, `quantity`, `unit`, `note`, `position`
                    FROM `recipe_ingredients`
                    """.trimIndent()
                )

                db.execSQL("DROP TABLE `recipe_ingredients`")
                db.execSQL("DROP TABLE `ingredients`")
                db.execSQL("ALTER TABLE `ingredients_new` RENAME TO `ingredients`")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recipe_ingredients` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `recipeId` INTEGER NOT NULL,
                        `ingredientId` INTEGER NOT NULL,
                        `quantity` REAL,
                        `unit` TEXT NOT NULL,
                        `note` TEXT,
                        `position` INTEGER NOT NULL,
                        FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE ,
                        FOREIGN KEY(`ingredientId`) REFERENCES `ingredients`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `recipe_ingredients` (`id`, `recipeId`, `ingredientId`, `quantity`, `unit`, `note`, `position`)
                    SELECT `id`, `recipeId`, `ingredientId`, `quantity`, `unit`, `note`, `position`
                    FROM `recipe_ingredients_backup`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `recipe_ingredients_backup`")

                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_ingredients_normalizedName` ON `ingredients` (`normalizedName`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_recipe_ingredients_recipeId` ON `recipe_ingredients` (`recipeId`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_recipe_ingredients_ingredientId` ON `recipe_ingredients` (`ingredientId`)"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pantry_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `ingredientId` INTEGER NOT NULL,
                        `quantity` REAL,
                        `unit` TEXT NOT NULL,
                        `expiryDate` INTEGER,
                        FOREIGN KEY(`ingredientId`) REFERENCES `ingredients`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_pantry_items_ingredientId` ON `pantry_items` (`ingredientId`)"
                )
                // app_meta was a placeholder table from the initial scaffold and was never read.
                db.execSQL("DROP TABLE IF EXISTS `app_meta`")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `meal_plan_weeks` (
                        `weekStartEpochDay` INTEGER NOT NULL,
                        `defaultServings` INTEGER NOT NULL,
                        `selectedSlots` TEXT NOT NULL,
                        PRIMARY KEY(`weekStartEpochDay`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `planned_meals` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `weekStartEpochDay` INTEGER NOT NULL,
                        `dayOfWeek` INTEGER NOT NULL,
                        `mealType` TEXT NOT NULL,
                        `recipeId` INTEGER NOT NULL,
                        `servingsOverride` INTEGER,
                        `locked` INTEGER NOT NULL,
                        FOREIGN KEY(`recipeId`) REFERENCES `recipes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_planned_meals_weekStartEpochDay_dayOfWeek_mealType` ON `planned_meals` (`weekStartEpochDay`, `dayOfWeek`, `mealType`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_planned_meals_recipeId` ON `planned_meals` (`recipeId`)"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `shopping_checks` (
                        `weekStartEpochDay` INTEGER NOT NULL,
                        `itemKey` TEXT NOT NULL,
                        PRIMARY KEY(`weekStartEpochDay`, `itemKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `shopping_manual_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `weekStartEpochDay` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `quantity` REAL,
                        `unit` TEXT NOT NULL,
                        `checked` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_shopping_manual_items_weekStartEpochDay` ON `shopping_manual_items` (`weekStartEpochDay`)"
                )
            }
        }

        /** Lines of recipes removed from a week's shopping list. */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `shopping_removed` (
                        `weekStartEpochDay` INTEGER NOT NULL,
                        `itemKey` TEXT NOT NULL,
                        PRIMARY KEY(`weekStartEpochDay`, `itemKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        /** Spoons, cups and pinches already in the pantry or the shopping list move to units sold in shops. */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) = KitchenMeasureMigration.migrate(db)
        }

        /** Removed shopping lines remember what they needed, to come back when the plan needs more. */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `shopping_removed` ADD COLUMN `quantity` REAL")
            }
        }

        /** Each step can have its own photo. */
        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `recipe_steps` ADD COLUMN `imageUri` TEXT")
            }
        }

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10
        )
    }
}
